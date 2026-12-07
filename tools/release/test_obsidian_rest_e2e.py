#!/usr/bin/env python3
"""End-to-end live smoke test for Elthoria + Obsidian Local REST API & Web Harness.

Runs completely isolated under a temporary HOME and ELTHORIA_HOME (never modifies
the caller's ~/.elthoria or ~/.kompile/config/) against the real `elthoria` launcher
and installed `kompile` binary.
"""

from __future__ import annotations

import http.server
import json
import os
import shutil
import signal
import socket
import subprocess
import tempfile
import threading
import unittest
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ELTHORIA_BIN = ROOT / "elthoria-mcp-server" / "elthoria"
STUB_TOKEN = "obsidian-smoke-secret-token-987654"


def free_port() -> int:
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as sock:
        sock.bind(("127.0.0.1", 0))
        return int(sock.getsockname()[1])


def make_obsidian_stub_handler(vault_root: Path, expected_token: str):
    class ObsidianLocalRestHandler(http.server.BaseHTTPRequestHandler):
        def log_message(self, format: str, *args) -> None:
            return

        def _authorized(self) -> bool:
            auth = self.headers.get("Authorization", "")
            if auth != f"Bearer {expected_token}":
                self.send_response(401)
                self.send_header("Content-Type", "application/json")
                self.end_headers()
                self.wfile.write(b'{"errorCode":40101,"message":"Unauthorized"}')
                return False
            return True

        def _resolve_vault_file(self, raw_path: str) -> Path | None:
            rel = urllib.parse.unquote(raw_path).lstrip("/")
            candidate = (vault_root / rel).resolve()
            root_real = vault_root.resolve()
            if candidate != root_real and not str(candidate).startswith(str(root_real) + os.sep):
                return None
            return candidate

        def do_POST(self) -> None:
            if not self._authorized():
                return
            parsed = urllib.parse.urlparse(self.path)
            if parsed.path != "/search/simple/":
                self.send_response(404)
                self.end_headers()
                return
            length = int(self.headers.get("Content-Length", "0"))
            _ = self.rfile.read(length) if length > 0 else b""
            files = []
            for p in sorted(vault_root.rglob("*.md")):
                rel = p.relative_to(vault_root).as_posix()
                if rel.startswith(".obsidian/") or "/.obsidian/" in rel:
                    continue
                files.append({"filename": rel, "score": 1.0, "matches": []})
            payload = json.dumps(files).encode("utf-8")
            self.send_response(200)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(payload)))
            self.end_headers()
            self.wfile.write(payload)

        def do_GET(self) -> None:
            if not self._authorized():
                return
            parsed = urllib.parse.urlparse(self.path)
            if not parsed.path.startswith("/vault/"):
                self.send_response(404)
                self.end_headers()
                return
            target = self._resolve_vault_file(parsed.path[len("/vault/"):])
            if target is None or not target.is_file():
                self.send_response(404)
                self.end_headers()
                return
            data = target.read_bytes()
            self.send_response(200)
            self.send_header("Content-Type", "text/markdown; charset=utf-8")
            self.send_header("Content-Length", str(len(data)))
            self.end_headers()
            self.wfile.write(data)

        def do_PUT(self) -> None:
            if not self._authorized():
                return
            parsed = urllib.parse.urlparse(self.path)
            if not parsed.path.startswith("/vault/"):
                self.send_response(404)
                self.end_headers()
                return
            target = self._resolve_vault_file(parsed.path[len("/vault/"):])
            if target is None:
                self.send_response(400)
                self.end_headers()
                return
            length = int(self.headers.get("Content-Length", "0"))
            body = self.rfile.read(length) if length > 0 else b""
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(body)
            self.send_response(204)
            self.end_headers()

        def do_DELETE(self) -> None:
            if not self._authorized():
                return
            parsed = urllib.parse.urlparse(self.path)
            if not parsed.path.startswith("/vault/"):
                self.send_response(404)
                self.end_headers()
                return
            target = self._resolve_vault_file(parsed.path[len("/vault/"):])
            if target is None or not target.is_file():
                self.send_response(404)
                self.end_headers()
                return
            target.unlink()
            self.send_response(204)
            self.end_headers()

    return ObsidianLocalRestHandler


def run_cmd(args: list[str], env: dict[str, str], expect_ok: bool = True) -> subprocess.CompletedProcess[str]:
    proc = subprocess.run(args, env=env, text=True, capture_output=True, timeout=180)
    if expect_ok and proc.returncode != 0:
        raise AssertionError(
            f"Command failed (exit {proc.returncode}): {' '.join(args)}\n"
            f"STDOUT:\n{proc.stdout}\nSTDERR:\n{proc.stderr}"
        )
    return proc


def http_json(method: str, url: str, body: dict | None = None, timeout: float = 90.0) -> tuple[int, dict]:
    data = json.dumps(body).encode("utf-8") if body is not None else None
    headers = {"Accept": "application/json"}
    if data is not None:
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            raw = resp.read().decode("utf-8")
            return resp.status, json.loads(raw) if raw.strip() else {}
    except urllib.error.HTTPError as err:
        raw = err.read().decode("utf-8", errors="replace")
        try:
            parsed = json.loads(raw) if raw.strip() else {}
        except json.JSONDecodeError:
            parsed = {"raw": raw}
        return err.code, parsed


class ObsidianRestAndWebHarnessE2ETest(unittest.TestCase):
    def test_obsidian_local_rest_api_ingest_and_web_harness_profile_lifecycle(self) -> None:
        kompile_install = Path(os.environ.get("KOMPILE_INSTALL_DIR", str(Path.home() / ".kompile"))).resolve()
        kompile_bin = kompile_install / "bin" / "kompile"
        if not kompile_bin.is_file():
            self.skipTest(f"kompile binary not installed at {kompile_bin}")

        scratch_parent = Path(os.environ.get("TMPDIR", str(kompile_install / "tmp")))
        scratch_parent.mkdir(parents=True, exist_ok=True)
        tmp_root = Path(tempfile.mkdtemp(prefix="elthoria-obsidian-e2e-", dir=str(scratch_parent)))
        web_pid: int | None = None
        stub_server: http.server.ThreadingHTTPServer | None = None
        try:
            isolated_home = tmp_root / "home"
            elthoria_home = tmp_root / "elthoria-home"
            vault_root = tmp_root / "MyCampaignVault"
            (isolated_home / ".kompile").mkdir(parents=True)
            (vault_root / ".obsidian").mkdir(parents=True)
            (vault_root / ".obsidian" / "app.json").write_text('{"livePreview": true}\n', encoding="utf-8")
            (vault_root / "Player-Safe" / "NPCs").mkdir(parents=True)
            (vault_root / "Player-Safe" / "Locations").mkdir(parents=True)
            (vault_root / "Player-Safe" / "Tables").mkdir(parents=True)
            (vault_root / "Player-Safe" / "Boards").mkdir(parents=True)
            (vault_root / "Player-Safe" / "Maps").mkdir(parents=True)
            (vault_root / "GM-Secrets").mkdir(parents=True)

            (vault_root / "Player-Safe" / "NPCs" / "Tobin Vance.md").write_text(
                "---\n"
                "type: npc\n"
                'faction: "[[Dockmasters Guild]]"\n'
                "allies:\n"
                '  - "[[Captain Mara]]"\n'
                "aliases: [Old Tobin]\n"
                "tags: [npc, greywater, player-safe]\n"
                "---\n\n"
                "# Tobin Vance\n\n"
                "[located_in:: [[Greywater Archive]]]\n"
                "reputation:: Nervous\n\n"
                "Night clerk at [[Greywater Archive]].\n\n"
                "```statblock\n"
                "name: Tobin Vance\n"
                "size: Medium\n"
                "type: humanoid\n"
                "ac: 12\n"
                "hp: 18\n"
                "cr: 1/4\n"
                "stats: [9, 13, 10, 14, 12, 11]\n"
                "desc: Nervous archive clerk who knows every ship manifest.\n"
                "```\n",
                encoding="utf-8",
            )
            (vault_root / "Player-Safe" / "Locations" / "Greywater Archive.md").write_text(
                "---\ntype: location\ntags: [location, greywater, player-safe]\n---\n\n"
                "# Greywater Archive\n\n"
                "```dataview\n"
                "LIST FROM #npc WHERE located_in = this.file.link\n"
                "```\n\n"
                "Records hall watched by [[Old Tobin]].\n",
                encoding="utf-8",
            )
            (vault_root / "Player-Safe" / "Tables" / "Harbor Encounters.md").write_text(
                "# Harbor Night Encounters\n\n"
                "| 1d6 | Encounter |\n"
                "| --- | --- |\n"
                "| 1-3 | Fog rolls off the channel |\n"
                "| 4-5 | Dockmasters patrol checks manifests |\n"
                "| 6 | Unmarked skiff slips under Pier 4 |\n",
                encoding="utf-8",
            )
            (vault_root / "Player-Safe" / "Boards" / "Harbor Conspiracy.canvas").write_text(
                json.dumps(
                    {
                        "nodes": [
                            {"id": "n1", "type": "file", "file": "Player-Safe/NPCs/Tobin Vance.md"},
                            {"id": "n2", "type": "text", "text": "Forged customs seal"},
                        ],
                        "edges": [
                            {"id": "e1", "fromNode": "n1", "toNode": "n2", "label": "discovered"}
                        ],
                    }
                ),
                encoding="utf-8",
            )
            (vault_root / "Player-Safe" / "Maps" / "Dock Map.excalidraw.md").write_text(
                "---\nexcalidraw-plugin: parsed\n---\n\n"
                "# Text Elements\n"
                "Pier 4 Smuggler Hatch ^ab12CD34\n\n"
                "%%\n# Drawing\n```compressed-json\nN4IgLgngDgpiBcIYA8DGBzA==\n```\n%%\n",
                encoding="utf-8",
            )
            (vault_root / "GM-Secrets" / "Villain Plot.md").write_text(
                "---\ntype: secret\ntags: [gm-only]\n---\n\n# Secret Plot\n\nKeep hidden.\n",
                encoding="utf-8",
            )

            # 1. Local Obsidian Local REST API stub
            stub_port = free_port()
            stub_url = f"http://127.0.0.1:{stub_port}"
            stub_server = http.server.ThreadingHTTPServer(
                ("127.0.0.1", stub_port),
                make_obsidian_stub_handler(vault_root, STUB_TOKEN),
            )
            threading.Thread(target=stub_server.serve_forever, daemon=True).start()

            env = os.environ.copy()
            env["HOME"] = str(isolated_home)
            env["ELTHORIA_HOME"] = str(elthoria_home)
            env["ELTHORIA_KOMPILE"] = str(kompile_bin)
            env["KOMPILE_INSTALL_DIR"] = str(kompile_install)
            env["JAVA_TOOL_OPTIONS"] = f"-Duser.home={isolated_home}"

            # 2. Obsidian Local REST API auth + CRUD via elthoria knowledge markdown
            bad_auth = run_cmd(
                [
                    "bash", str(ELTHORIA_BIN), "knowledge", "markdown",
                    "--store=obsidian", "--path=Player-Safe",
                    f"--obsidian-api-url={stub_url}", "--obsidian-token=wrong-token",
                    "test",
                ],
                env=env,
                expect_ok=False,
            )
            self.assertNotEqual(0, bad_auth.returncode, "Wrong Bearer token must be rejected")

            ok_test = run_cmd(
                [
                    "bash", str(ELTHORIA_BIN), "knowledge", "markdown",
                    "--store=obsidian", "--path=Player-Safe",
                    f"--obsidian-api-url={stub_url}", f"--obsidian-token={STUB_TOKEN}",
                    "test",
                ],
                env=env,
            )
            self.assertIn("reachable", ok_test.stdout.lower())

            listed = run_cmd(
                [
                    "bash", str(ELTHORIA_BIN), "knowledge", "markdown",
                    "--store=obsidian", "--path=Player-Safe",
                    f"--obsidian-api-url={stub_url}", f"--obsidian-token={STUB_TOKEN}",
                    "list",
                ],
                env=env,
            )
            self.assertIn("Tobin Vance.md", listed.stdout)
            self.assertIn("Greywater Archive.md", listed.stdout)
            self.assertNotIn("Villain Plot.md", listed.stdout)

            run_cmd(
                [
                    "bash", str(ELTHORIA_BIN), "knowledge", "markdown",
                    "--store=obsidian", "--path=Player-Safe",
                    f"--obsidian-api-url={stub_url}", f"--obsidian-token={STUB_TOKEN}",
                    "create", "--file=Sessions/Session 04.md",
                    "--title=Session 04", "--content=Sera met [[Tobin Vance]].", "--tags=session,greywater",
                ],
                env=env,
            )
            created_file = vault_root / "Player-Safe" / "Sessions" / "Session 04.md"
            self.assertTrue(created_file.is_file())
            read_back = run_cmd(
                [
                    "bash", str(ELTHORIA_BIN), "knowledge", "markdown",
                    "--store=obsidian", "--path=Player-Safe",
                    f"--obsidian-api-url={stub_url}", f"--obsidian-token={STUB_TOKEN}",
                    "read", "Sessions/Session 04.md",
                ],
                env=env,
            )
            self.assertIn("Sera met [[Tobin Vance]].", read_back.stdout)

            run_cmd(
                [
                    "bash", str(ELTHORIA_BIN), "knowledge", "markdown",
                    "--store=obsidian", "--path=Player-Safe",
                    f"--obsidian-api-url={stub_url}", f"--obsidian-token={STUB_TOKEN}",
                    "update", "Sessions/Session 04.md",
                    "--content=Sera met [[Tobin Vance]] and recovered the wax seal.",
                ],
                env=env,
            )
            self.assertIn("wax seal", created_file.read_text(encoding="utf-8"))

            run_cmd(
                [
                    "bash", str(ELTHORIA_BIN), "knowledge", "markdown",
                    "--store=obsidian", "--path=Player-Safe",
                    f"--obsidian-api-url={stub_url}", f"--obsidian-token={STUB_TOKEN}",
                    "delete", "Sessions/Session 04.md",
                ],
                env=env,
            )
            self.assertFalse(created_file.exists())

            # 3. Local Obsidian ingest + graph.kgraph preservation
            ingest = run_cmd(
                [
                    "bash", str(ELTHORIA_BIN), "source", "ingest", "obsidian",
                    "--local", "--skip-reasoning-learning",
                    "--path", str(vault_root / "Player-Safe"),
                ],
                env=env,
            )
            self.assertIn('"status" : "COMPLETED"', ingest.stdout)
            graph_path = (
                elthoria_home / "kompile-harness" / "data" / "crawls"
                / "kompile-harness-knowledge" / "graph.kgraph"
            )
            self.assertTrue(graph_path.is_file())
            paths_check = run_cmd(["bash", str(ELTHORIA_BIN), "knowledge", "paths"], env=env)
            self.assertNotIn("quarantined", (paths_check.stdout + paths_check.stderr).lower())
            self.assertTrue(graph_path.is_file())

            # 4. Boot elthoria harness Web UI and exercise Obsidian profile API
            web_port = free_port()
            web_base = f"http://127.0.0.1:{web_port}"
            web_launch = run_cmd(
                ["bash", str(ELTHORIA_BIN), "harness", "--web-port", str(web_port)],
                env=env,
            )
            for line in web_launch.stdout.splitlines():
                if "Chat subprocess ready (PID:" in line:
                    web_pid = int(line.split("PID:", 1)[1].split(")", 1)[0].strip())
            self.assertIsNotNone(web_pid, f"Missing chat subprocess PID in:\n{web_launch.stdout}")

            status_code, health = http_json("GET", f"{web_base}/api/agents/chat/health")
            self.assertEqual(200, status_code)
            self.assertEqual("ok", health.get("status"))

            save_code, save_resp = http_json(
                "POST",
                f"{web_base}/api/agents/chat/auth/obsidian",
                {
                    "name": "campaign",
                    "vaultPath": str(vault_root),
                    "restApiUrl": stub_url,
                    "restApiToken": STUB_TOKEN,
                    "enabled": True,
                    "autoWatch": True,
                    "syncIntervalMinutes": 15,
                },
            )
            self.assertEqual(200, save_code, save_resp)
            self.assertNotIn(STUB_TOKEN, json.dumps(save_resp))

            st_code, st_resp = http_json("GET", f"{web_base}/api/agents/chat/auth/status")
            self.assertEqual(200, st_code, st_resp)
            self.assertNotIn(STUB_TOKEN, json.dumps(st_resp))
            vaults = st_resp.get("obsidianVaults") or []
            matching = [v for v in vaults if v.get("name") == "campaign"]
            self.assertEqual(1, len(matching), vaults)
            vault_entry = matching[0]
            self.assertTrue(vault_entry.get("vaultPathExists"), vault_entry)
            self.assertTrue(vault_entry.get("hasRestApiToken"), vault_entry)
            self.assertTrue(vault_entry.get("enabled"), vault_entry)
            self.assertTrue(vault_entry.get("autoWatch"), vault_entry)
            self.assertEqual(15, vault_entry.get("syncIntervalMinutes"), vault_entry)

            cfg_file = isolated_home / ".kompile" / "config" / "obsidian-vaults.json"
            self.assertTrue(cfg_file.is_file(), f"Missing {cfg_file}")
            self.assertNotIn(STUB_TOKEN, cfg_file.read_text(encoding="utf-8"))

            rm_code, rm_resp = http_json(
                "POST",
                f"{web_base}/api/agents/chat/auth/obsidian/remove",
                {"name": "campaign"},
            )
            self.assertEqual(200, rm_code, rm_resp)
            st2_code, st2_resp = http_json("GET", f"{web_base}/api/agents/chat/auth/status")
            self.assertEqual(200, st2_code, st2_resp)
            remaining = [v for v in (st2_resp.get("obsidianVaults") or []) if v.get("name") == "campaign"]
            self.assertEqual([], remaining)
        finally:
            if web_pid is not None:
                try:
                    os.kill(web_pid, signal.SIGTERM)
                except ProcessLookupError:
                    pass
            if stub_server is not None:
                stub_server.shutdown()
                stub_server.server_close()
            shutil.rmtree(tmp_root, ignore_errors=True)


if __name__ == "__main__":
    unittest.main()

#!/usr/bin/env python3
"""Static artifact-boundary contracts and opt-in installed board/browser qualification.

Source-only contracts (no game checkout, installed distribution, or subprocesses):
python3 -m unittest tools.release.test_harness_board_acceptance.HarnessArtifactBoundarySourceTests -v

Real board/browser qualification, without models (not a harness build dependency):
ELTHORIA_RUN_HARNESS_BOARD_ACCEPTANCE=1 python3 -m unittest tools.release.test_harness_board_acceptance.InstalledBoardHarnessAcceptance -v
Only this opt-in qualification reads game fixtures from the sibling elthoria-game
checkout, or the explicit ELTHORIA_GAME_DIR override. It does not build the game.
Evidence/disposable install: ~/.elthoria/qualification/. No active installation promotion.
"""
from __future__ import annotations
import hashlib
import json
import os
from pathlib import Path
import re
import select
import secrets
import shutil
import socket
import subprocess
import tempfile
import time
import unittest
import xml.etree.ElementTree as ET
from urllib.parse import unquote, urlsplit
from urllib.request import ProxyHandler, Request, build_opener
from urllib.error import HTTPError
from tools.release.test_external_harness import (
    McpClient, REPO_ROOT, _bounded_file, _installed_kompile, _isolated_env, _java, _json, _run, _text,
)
from tools.release.test_installed_distribution import _terminate_process_group

OPT_IN = "ELTHORIA_RUN_HARNESS_BOARD_ACCEPTANCE"
HERE = Path(__file__).resolve().parent
# Fixture lookup is only used by InstalledBoardHarnessAcceptance, never Maven.
GAME_ROOT = Path(os.environ.get("ELTHORIA_GAME_DIR", REPO_ROOT.parent / "elthoria-game")).resolve()
FRONTEND = GAME_ROOT / "elthoria-app/src/main/frontend"
DIST = REPO_ROOT / "elthoria-mcp-server/target/elthoria"
TIMEOUT = 180


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as source:
        for chunk in iter(lambda: source.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def comparable(snapshot: dict) -> dict:
    return {**snapshot, "cells": snapshot["cells"].rstrip("\n")}


def api_closed(api: str) -> bool:
    """Poll the captured child's endpoint, never a mutable/reconnected API variable."""
    endpoint = urlsplit(api)
    deadline = time.monotonic() + 10
    while True:
        try:
            with socket.create_connection((endpoint.hostname, endpoint.port), timeout=.5):
                pass
        except OSError:
            return True
        if time.monotonic() >= deadline:
            return False
        time.sleep(.1)


class BrowserProbe:
    """Bounded JSON-line protocol, not a log-success-string check."""
    def __init__(self, command: list[str], env: dict, root: Path):
        self.log = root / "browser.log"
        self.sink = self.log.open("wb")
        self.process = subprocess.Popen(command, env=env, cwd=REPO_ROOT, stdin=subprocess.PIPE,
            stdout=subprocess.PIPE, stderr=self.sink, bufsize=0, start_new_session=True)
        self.buffer = bytearray()
        self.counter = 0
        self.tool_handler = None
        try:
            self.ready = self.receive()
            if self.ready.get("ready") is not True or self.ready.get("fakeApi") is not False:
                raise AssertionError(f"Browser fixture not ready: {self.ready}")
        except Exception:
            _terminate_process_group(self.process)
            self.process.stdin.close()
            self.process.stdout.close()
            self.sink.close()
            raise

    def receive(self) -> dict:
        deadline = time.monotonic() + TIMEOUT
        while time.monotonic() < deadline:
            end = self.buffer.find(b"\n")
            if end >= 0:
                line = bytes(self.buffer[:end]); del self.buffer[:end + 1]
                if line.strip():
                    message = json.loads(line)
                    if message.get("kind") == "reasoning_tool_request":
                        if self.tool_handler is None:
                            raise AssertionError("No installed reasoning tool handler")
                        result = self.tool_handler(message["name"], message["args"])
                        reply = {"bridgeReply": message["requestId"], "result": result}
                        self.process.stdin.write((json.dumps(reply) + "\n").encode()); self.process.stdin.flush()
                        continue
                    return message
                continue
            ready, _, _ = select.select([self.process.stdout], [], [], 1)
            if ready:
                chunk = os.read(self.process.stdout.fileno(), 65536)
                if not chunk:
                    raise RuntimeError(f"Browser closed stdout: {_bounded_file(self.log)}")
                self.buffer.extend(chunk)
                if len(self.buffer) > 2_000_000:
                    raise RuntimeError("Oversized browser protocol frame")
            elif self.process.poll() is not None:
                raise RuntimeError(f"Browser exited: {_bounded_file(self.log)}")
        raise TimeoutError(f"Browser timed out: {_bounded_file(self.log)}")

    def call(self, op: str, *, allow_error: bool = False, **args) -> dict:
        self.counter += 1
        self.process.stdin.write((json.dumps({"id": self.counter, "op": op, **args}) + "\n").encode())
        self.process.stdin.flush()
        response = self.receive()
        if response.get("id") != self.counter:
            raise AssertionError(f"Out-of-order browser response: {response}")
        if not response.get("ok") and not allow_error:
            raise AssertionError(f"Browser {op}: {response.get('error')}")
        return response if allow_error else response["result"]

    def close(self) -> None:
        try:
            if self.process.poll() is None:
                self.call("close")
            self.process.stdin.close()
            self.process.wait(timeout=10)
        except (OSError, RuntimeError, AssertionError, TimeoutError, subprocess.TimeoutExpired):
            _terminate_process_group(self.process)
        finally:
            self.process.stdout.close()
            self.sink.close()


class HarnessArtifactBoundarySourceTests(unittest.TestCase):
    """Bounded source assertions; never resolve a game artifact or read game fixtures."""

    NS = {"m": "http://maven.apache.org/POM/4.0.0"}

    @classmethod
    def setUpClass(cls):
        module = REPO_ROOT / "elthoria-mcp-server"
        cls.launcher = (module / "start-mcp-server.sh").read_text(encoding="utf-8")
        cls.pom = ET.parse(module / "pom.xml").getroot()
        cls.profiles = {
            profile.findtext("m:id", namespaces=cls.NS): profile
            for profile in cls.pom.findall("m:profiles/m:profile", cls.NS)
        }

    def test_source_launcher_uses_explicit_or_installed_game_artifact(self):
        self.assertIn('GAME_VERSION="${ELTHORIA_GAME_VERSION:-1.0-SNAPSHOT}"', self.launcher)
        self.assertIn('MAVEN_REPO="${MAVEN_REPO_LOCAL:-$HOME/.m2/repository}"', self.launcher)
        self.assertIn(
            'APP_JAR="${ELTHORIA_APP_JAR:-$MAVEN_REPO/org/example/campaign-builder/'
            '$GAME_VERSION/campaign-builder-$GAME_VERSION.jar}"', self.launcher)
        self.assertNotIn("ELTHORIA_GAME_DIR", self.launcher)
        self.assertNotIn("app_candidates", self.launcher)
        self.assertNotIn("elthoria-app/target", self.launcher)
        self.assertIn('if [ ! -f "$APP_JAR" ]; then', self.launcher)
        self.assertIn("no game checkout is searched", self.launcher)

    def test_packaged_launcher_keeps_bundled_app_and_classpath_order(self):
        self.assertIn('APP_JAR="${ELTHORIA_APP_JAR:-$DIST_HOME/lib/elthoria-app.jar}"', self.launcher)
        self.assertIn('LIBS_DIR="${ELTHORIA_LIBS:-$DIST_HOME/lib/deps}"', self.launcher)
        self.assertLess(self.launcher.index('classpath="$LAUNCHER_JAR"'),
                        self.launcher.index('classpath="$classpath:$LIBS_DIR/*"'))
        self.assertLess(self.launcher.index('classpath="$classpath:$LIBS_DIR/*"'),
                        self.launcher.index('classpath="$classpath:$APP_JAR"'))

    def test_game_artifact_resolution_is_only_in_opt_in_distribution(self):
        self.assertNotIn("campaign-builder", [
            item.text for item in self.pom.findall("m:dependencies/m:dependency/m:artifactId", self.NS)
        ])
        self.assertEqual([], self.pom.findall("m:build//m:artifactItem", self.NS))
        profile = self.profiles["elthoria-dist"]
        self.assertEqual("elthoria.dist", profile.findtext("m:activation/m:property/m:name", namespaces=self.NS))
        artifacts = profile.findall(".//m:artifactItem", self.NS)
        self.assertEqual(1, len(artifacts))
        self.assertEqual(artifacts, self.pom.findall(".//m:artifactItem", self.NS))
        for key, expected in {"groupId": "org.example", "artifactId": "campaign-builder",
                              "version": "${elthoria.game.version}", "destFileName": "elthoria-app.jar"}.items():
            self.assertEqual(expected, artifacts[0].findtext("m:" + key, namespaces=self.NS))

    def test_web_profile_requires_nonblank_explicit_directory_during_validate(self):
        self.assertIsNone(self.pom.find("m:properties/m:elthoria.game.web.dir", self.NS))
        profile = self.profiles["elthoria-web-dist"]
        self.assertEqual("elthoria.web", profile.findtext("m:activation/m:property/m:name", namespaces=self.NS))
        executions = {
            execution.findtext("m:id", namespaces=self.NS): execution
            for execution in profile.findall("m:build/m:plugins/m:plugin/m:executions/m:execution", self.NS)
        }
        required = executions["require-elthoria-game-web-dir"]
        self.assertEqual("validate", required.findtext("m:phase", namespaces=self.NS))
        fail = required.find("m:configuration/m:target/m:fail", self.NS)
        self.assertIsNotNone(fail)
        self.assertIn("-Delthoria.game.web.dir=", fail.attrib["message"])
        missing = fail.find("m:condition/m:or/m:not/m:isset", self.NS)
        self.assertIsNotNone(missing)
        self.assertEqual("elthoria.game.web.dir", missing.attrib["property"])
        blank = fail.find("m:condition/m:or/m:equals", self.NS)
        self.assertIsNotNone(blank)
        self.assertEqual({"arg1": "${elthoria.game.web.dir}", "arg2": "", "trim": "true"}, blank.attrib)
        stage = executions["stage-elthoria-web-panels"]
        self.assertEqual("package", stage.findtext("m:phase", namespaces=self.NS))
        self.assertEqual("${elthoria.game.web.dir}", stage.find(".//m:fileset", self.NS).attrib["dir"])

    def test_board_fixture_default_and_override_remain_opt_in(self):
        self.assertEqual("ELTHORIA_RUN_HARNESS_BOARD_ACCEPTANCE", OPT_IN)
        self.assertEqual(
            Path(os.environ.get("ELTHORIA_GAME_DIR", REPO_ROOT.parent / "elthoria-game")).resolve(), GAME_ROOT)
        self.assertEqual(os.environ.get(OPT_IN) != "1",
                         getattr(InstalledBoardHarnessAcceptance, "__unittest_skip__", False))


@unittest.skipUnless(os.environ.get(OPT_IN) == "1", f"set {OPT_IN}=1 for real installed qualification")
class InstalledBoardHarnessAcceptance(unittest.TestCase):
    def test_same_child_agent_browser_board_round_trip(self):
        original = dict(os.environ)
        home = Path(original.get("HOME", str(Path.home()))).resolve()
        qualification = home / ".elthoria/qualification"
        qualification.mkdir(parents=True, exist_ok=True)
        root = Path(tempfile.mkdtemp(prefix="harness-board-", dir=qualification)).resolve()
        print(f"\nQualification evidence: {root}", flush=True)
        receipt = {"schemaVersion": "elthoria.harness-board-qualification.v1", "passed": False,
            "llmInvoked": False, "tuiRenderingTested": False, "activeInstallationPromoted": False,
            "fixture": "aot-package-custom-element", "steps": []}
        bridge = browser = browser_temp = None
        api = setup_api = None
        try:
            _, kompile_root = _installed_kompile(original)
            java = _java(original)
            javac = java.with_name("javac")
            self.assertTrue(javac.is_file(), f"JDK compiler required at {javac}")
            node = shutil.which("node", path=original.get("PATH"))
            self.assertIsNotNone(node, "Existing Node executable required")
            fixture = FRONTEND / "dist/tactical-board-host"
            self.assertTrue((fixture / "main.js").is_file(),
                f"Opt-in board qualification needs prebuilt AOT tactical package/standalone host fixtures at {fixture}; "
                "build them in elthoria-game or set ELTHORIA_GAME_DIR to that checkout")
            kompile_jar = kompile_root / "lib/kompile-cli.jar"
            sources = {"kompile": kompile_jar, "app": DIST / "lib/elthoria-app.jar",
                "mcpServer": DIST / "lib/elthoria-mcp-server.jar", "fixture": fixture / "main.js"}
            before = {key: sha256(path) for key, path in sources.items()}
            active = home / ".elthoria/components/elthoria/current"
            active_before = os.readlink(active) if active.is_symlink() else None
            install = root / "installation"
            workspace = install / "kompile-harness"
            # Allowlist harmless locale settings instead of guessing every
            # possible inherited provider/agent credential or preload variable.
            locale = {key: original[key] for key in ("LANG", "LC_ALL", "TZ") if key in original}
            env = _isolated_env(locale, root, root / "home", kompile_root, java, workspace)
            # MCP correctly scrubs ambient secrets. Give this component its own private
            # runtime config instead; Spring discovers it after the launcher cds there.
            database_config = install / "runtime/application.properties"
            database_config.parent.mkdir(parents=True, exist_ok=True)
            fixture_database = {"spring.datasource.username": "qualification",
                                "spring.datasource.password": secrets.token_urlsafe(32)}
            descriptor = os.open(database_config, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
            with os.fdopen(descriptor, "w") as sink:
                sink.write("".join(key + "=" + value + "\n" for key, value in fixture_database.items()))
            env.update({"ELTHORIA_HOME": str(install), "ELTHORIA_INSTALL_DIR": str(install),
                "ELTHORIA_DATA_DIR": str(install / "data"), "ELTHORIA_RUNTIME_DIR": str(install / "runtime"),
                "ELTHORIA_JAVA": str(java), "ELTHORIA_WORKSPACE": str(workspace),
                "KOMPILE_PROJECT_ROOT": str(workspace), "PATH": str(install / "bin") + ":/usr/bin:/bin"})

            def run(command, name):
                code, output, timed_out = _run([str(value) for value in command], env, root, TIMEOUT, root / (name + ".log"))
                self.assertFalse(timed_out, f"{name} timed out: {output}")
                self.assertEqual(code, 0, f"{name} exited {code}: {output}")
                receipt["steps"].append(name)
                return output

            run(["bash", REPO_ROOT / "elthoria-mcp-server/install.sh", DIST], "install-and-doctor")
            release = (install / "components/elthoria/current").resolve()
            for name, filename in (("app", "elthoria-app.jar"), ("mcpServer", "elthoria-mcp-server.jar")):
                self.assertEqual(before[name], sha256(release / "lib" / filename), "Installed candidate differs from staged artifact")
            launcher = install / "bin/elthoria"
            run([launcher, "knowledge", "paths"], "generate-real-harness")
            config = json.loads((workspace / ".mcp.json").read_text())
            self.assertEqual(set(config["mcpServers"]), {"elthoria"})
            self.assertEqual(config["mcpServers"]["elthoria"]["args"], ["server", "--transport", "stdio", "--port", "0"])
            classes = root / "probe-classes"; classes.mkdir()
            run([javac, "-cp", kompile_jar, "-d", classes, HERE / "ElthoriaHarnessBridgeProbe.java"], "compile-installed-bridge-driver")
            if original.get("ELTHORIA_BROWSER_EXECUTABLE"):
                env["ELTHORIA_BROWSER_EXECUTABLE"] = str(Path(original["ELTHORIA_BROWSER_EXECUTABLE"]).resolve())
            elif (home / ".cache/ms-playwright").is_dir():
                env["PLAYWRIGHT_BROWSERS_PATH"] = str(home / ".cache/ms-playwright")
            # Chromium creates Unix-domain sockets under TMPDIR. Deep evidence
            # paths exceed sun_path, so use a short, run-owned Elthoria scratch
            # directory (still no user profile), removed after browser shutdown.
            scratch = home / ".elthoria/tmp"; scratch.mkdir(parents=True, exist_ok=True)
            browser_temp = tempfile.TemporaryDirectory(prefix="b-", dir=scratch)
            browser_env = {**env, "TMPDIR": browser_temp.name}
            browser = BrowserProbe([node, str(HERE / "live_board_ui_probe.cjs"), str(fixture), str(root)], browser_env, root)
            self.assertEqual(browser.ready.get("fixture"), "aot-package-custom-element", "A reconstructed app fixture cannot qualify a standalone view")
            ui_origin = browser.ready["origin"]
            env.update({"ELTHORIA_TACTICAL_BOARD_LOOPBACK_ORIGIN": ui_origin,
                "ELTHORIA_HEX_BOARD_LOOPBACK_ORIGIN": ui_origin,
                "ELTHORIA_WORLD_SIM_LOOPBACK_ORIGIN": ui_origin,
                "KOMPILE_MCP_TRUSTED_WORKSPACE": str(workspace), "KOMPILE_MCP_AUTH_DISABLED": "true"})
            def make_bridge(log_name):
                return McpClient([str(java), "-Duser.dir=" + str(workspace), "-cp", str(classes) + os.pathsep + str(kompile_jar),
                    "ElthoriaHarnessBridgeProbe", str(workspace)], env, workspace, root / log_name, TIMEOUT)

            def verify_bridge():
                bridge.initialize()
                status = _json(bridge.call("probe_status", {}))
                self.assertEqual(status["bridge"], "loadInteractive")
                loaded_from = urlsplit(status["bridgeCodeSource"])
                self.assertEqual(loaded_from.scheme, "file")
                self.assertEqual(Path(unquote(loaded_from.path)).resolve(), kompile_jar.resolve())
                self.assertFalse(status["llmInvoked"]); self.assertFalse(status["tuiRenderingTested"])
                self.assertTrue(status["headlessDashboardController"]); self.assertTrue(status["dashboardConfigured"])
                for tool in ("apply_hex_board_command", "apply_tactical_board_command"):
                    self.assertIn("mcp__elthoria__" + tool, status["refreshAfterTools"])
                for tool in ("get_play_connection", "get_tactical_board", "get_hex_board", "get_world_story_candidates", "get_world_decisions"):
                    self.assertNotIn("mcp__elthoria__" + tool, status["refreshAfterTools"])

            bridge = make_bridge("setup-bridge.log")
            verify_bridge()
            discovered = {}

            def target(name):
                if name not in discovered:
                    found = _text(bridge.call("mcp_tool_search", {"query": name}))
                    ids = re.findall(r"mcp__elthoria__[A-Za-z0-9_]+", found)
                    exact = "mcp__elthoria__" + name
                    self.assertIn(exact, ids, f"Exact target was not discovered: {found}")
                    discovered[name] = exact
                return discovered[name]

            def raw(name, args, allow_error=False):
                return bridge.call("mcp_tool_call", {"tool": target(name), "arguments": args}, allow_error=allow_error)

            def call(name, args):
                return json.loads(_text(raw(name, args)))

            def play_connection():
                self.assertTrue(_json(bridge.call("probe_permission", {"tool": target("get_play_connection")}))["permissionDenied"])
                value = call("get_play_connection", {})
                deadline = time.monotonic() + 30
                while value["status"] == "NOT_READY" and time.monotonic() < deadline:
                    time.sleep(.2); value = call("get_play_connection", {})
                self.assertEqual(value["status"], "READY", value)
                self.assertEqual(value["lifecycle"], "HARNESS_CHILD")
                self.assertEqual(value["transport"], "stdio")
                self.assertEqual(value["tacticalAudience"], "GM")
                self.assertFalse(value["tacticalPlayerSafe"]); self.assertFalse(value["uiStarted"])
                parsed = urlsplit(value["apiBaseUrl"])
                self.assertEqual(parsed.scheme, "http")
                self.assertIn(parsed.hostname, ("127.0.0.1", "::1", "localhost")); self.assertGreater(parsed.port, 0)
                return value

            setup_connection = play_connection()
            setup_api = setup_connection["apiBaseUrl"]
            receipt["setupChild"] = {"runtimeId": setup_connection["runtimeId"], "apiBaseUrl": setup_api}
            campaign = call("create_game", {"name": "Disposable harness board qualification"})["id"]
            # Setup through real installed tools, BEFORE any board qualification. No advance/LLM.
            simulation_id = call("create_world_sim", {"campaign_id": campaign,
                "name": "Disposable reasoning qualification", "blank_canvas": True, "generate_world_map": False,
                "include_story_npcs": False, "max_agents": 8, "world_theme": "FRONTIER"})["simulationId"]
            scope = {"campaignId": campaign, "simulationId": simulation_id}
            call("inject_world_sim_table", {"campaign_id": campaign, "simulation_id": simulation_id,
                "source": "inline", "name": "Qualification public leads", "concept": "Bridge repair",
                "apply_to": "world", "domains": ["deadline"], "magnitude": 0.5,
                "entries": [{"value": "Repair the public market footbridge before the fair.", "weight": 1}]})
            # A real second fixture campaign proves foreign ownership rejection, not
            # merely the indistinguishable not-found behavior of an invented ID.
            foreign_campaign = call("create_game", {"name": "Disposable foreign reasoning qualification"})["id"]
            self.assertNotEqual(foreign_campaign, campaign)
            # McpClient.close retains its strict eight-second graceful exit gate. A killed,
            # unreaped or still-listening setup child MUST fail before any offline DB access.
            try:
                bridge.close()
            except Exception as failure:
                receipt["setupChild"]["closeError"] = str(failure)
                raise
            finally:
                receipt["setupChild"]["bridgeExitCode"] = bridge.process.poll()
                receipt["setupChild"]["apiClosedAfterBridgeExit"] = api_closed(setup_api)
            self.assertEqual(receipt["setupChild"]["bridgeExitCode"], 0, "Setup bridge did not exit cleanly within its strict close gate")
            self.assertTrue(receipt["setupChild"]["apiClosedAfterBridgeExit"], "Setup child API still owns the fixture")
            bridge = None
            installed_app = release / "lib/elthoria-app.jar"
            run([javac, "-cp", installed_app, "-d", classes, HERE / "ElthoriaDecisionFixtureSeeder.java"], "compile-installed-decision-fixture-seeder")
            # Linux flock and Java FileChannel locks are distinct: take the launcher's
            # exact flock too. The seeder ALSO requires FileChannel.tryLock and H2's DB lock.
            flock = shutil.which("flock", path=env["PATH"])
            self.assertIsNotNone(flock, "Exact launcher lock utility required for offline qualification")
            seeded_output = run([flock, "--nonblock", install / "data/.elthoria-server.lock", java,
                "-cp", str(classes) + os.pathsep + str(installed_app), "ElthoriaDecisionFixtureSeeder",
                home, root, campaign, simulation_id], "seed-offline-synthetic-decision-week")
            seed = json.loads(seeded_output.strip().splitlines()[-1])
            self.assertEqual(seed["marker"], "synthetic-offline-decision-fixture-v1")
            self.assertTrue(seed["synthetic"]); self.assertTrue(seed["offline"])
            self.assertFalse(seed["engineAdvanced"]); self.assertFalse(seed["llmInvoked"])
            self.assertEqual((seed["campaignId"], seed["simulationId"], seed["currentWeek"], seed["latestWeek"]),
                (campaign, simulation_id, 1, 0))
            receipt["syntheticDecisionSetup"] = seed
            # Restart the SAME generated harness/workspace/data dir, not another owner.
            discovered.clear()
            bridge = make_bridge("qualification-bridge.log")
            verify_bridge()
            connection = play_connection()
            api = connection["apiBaseUrl"]
            self.assertNotEqual(connection["runtimeId"], setup_connection["runtimeId"])
            # Port zero may legitimately reuse a number after the old listener closes.
            # Runtime identity must change; the old API was verified closed before seeding.
            self.assertEqual(connection["status"], "READY")
            receipt["qualificationChild"] = {"runtimeId": connection["runtimeId"], "apiBaseUrl": api}
            receipt["steps"].extend(["offline-canonical-synthetic-week-with-exclusive-db-lock",
                "setup-child-cleanly-reaped-before-same-harness-restart", "installed-interactive-discovery-permission-and-same-child-origin"])
            grid = call("generate_grid", {"width": 5, "height": 5, "terrain_type": "DUNGEON"})["grid_id"]
            for entity in call("list_grid_entities", {"grid_id": grid})["entities"]:
                call("remove_entity_from_grid", {"grid_id": grid, **entity["position"]})
            call("update_grid_cells_batch", {"grid_id": grid, "region": {"x": 0, "y": 0, "width": 5, "height": 5, "cell_type": "."}})
            actor = call("add_entity_to_grid", {"grid_id": grid, "x": 0, "y": 0, "entity_name": "Harness Scout", "entity_type": "player"})["entity_id"]
            saved = call("save_grid", {"grid_id": grid, "name": "Disposable board"})
            saved_id = saved["saved_grid_id"]
            basis = {"campaign_id": campaign, "saved_grid_id": saved_id}
            call("set_session_context", {"campaign_id": campaign, "grid_id": grid})
            activated = call("apply_tactical_board_command", {**basis, "expected_revision": saved["boardRevision"],
                "command_id": "qualification-activate", "type": "activate", "layout": {"gridType": "square"},
                "base_cells": "\n".join(["....."] * 5)})["snapshot"]
            self.assertEqual(activated, call("get_tactical_board", basis))
            with build_opener(ProxyHandler({})).open(api + f"/api/tactical-boards/{saved_id}?campaignId={campaign}", timeout=10) as response:
                self.assertEqual(activated, json.load(response))
            ui = browser.call("connect", apiBaseUrl=api, savedGridId=saved_id, campaignId=campaign)
            self.assertEqual(comparable(activated), ui["snapshot"])
            self.assertEqual(ui["entityCells"], [{"x": 0, "y": 0}]); self.assertEqual(ui["pageErrors"], [])
            stale = browser.call("prepare_move", **{"from": {"x": 0, "y": 0}, "to": {"x": 2, "y": 0}})["intent"]
            bridge.call("probe_refresh", {})
            moved = call("apply_tactical_board_command", {**basis, "expected_revision": activated["revision"],
                "command_id": "qualification-agent-move", "type": "move", "subject_id": actor,
                "from": {"x": 0, "y": 0}, "to": {"x": 1, "y": 0}})["snapshot"]
            self.assertIn("refresh pending", _json(bridge.call("probe_status", {}))["dashboardStatus"])
            bridge.call("probe_refresh", {})
            self.assertNotIn("refresh pending", _json(bridge.call("probe_status", {}))["dashboardStatus"])
            rejected = browser.call("submit_move", allow_error=True, intent=stale, commandId="qualification-stale-ui")
            self.assertFalse(rejected["ok"]); self.assertIn("409", rejected["error"])
            self.assertEqual(comparable(activated), browser.call("snapshot")["snapshot"])
            refreshed = browser.call("refresh")
            self.assertEqual(comparable(moved), refreshed["snapshot"])
            self.assertEqual(refreshed["entityCells"], [{"x": 1, "y": 0}])
            intent = browser.call("prepare_move", **{"from": {"x": 1, "y": 0}, "to": {"x": 2, "y": 0}})["intent"]
            committed = browser.call("submit_move", intent=intent, commandId="qualification-ui-move")
            observed = call("get_tactical_board", basis)
            self.assertEqual(comparable(observed), committed["snapshot"])
            self.assertEqual(observed["subjects"][0]["position"], {"x": 2, "y": 0})
            self.assertNotIn("refresh pending", _json(bridge.call("probe_status", {}))["dashboardStatus"])
            failed = raw("apply_tactical_board_command", {**basis, "expected_revision": activated["revision"],
                "command_id": "qualification-stale-agent", "type": "move", "subject_id": actor,
                "from": {"x": 2, "y": 0}, "to": {"x": 3, "y": 0}}, allow_error=True)
            self.assertTrue(failed.get("isError"), failed)
            self.assertEqual(json.loads(_text(failed))["code"], "stale_revision")
            http_conflict = browser.call("revision_probe", apiBaseUrl=api, expectedRevision=activated["revision"],
                commandId="qualification-isolated-http-revision", to={"x": 3, "y": 0})
            self.assertEqual(http_conflict, {"status": 409, "code": "stale_revision"})
            self.assertNotIn("refresh pending", _json(bridge.call("probe_status", {}))["dashboardStatus"])
            self.assertEqual(observed, call("get_tactical_board", basis))
            self.assertEqual(connection, call("get_play_connection", {}))
            # Both reasoning facets now use only the restarted qualification child.
            bridge.call("probe_refresh", {})
            session_before = call("get_session_context", {})
            def world_read(suffix):
                with build_opener(ProxyHandler({})).open(api + f"/api/world-sim/{simulation_id}/" + suffix, timeout=10) as response:
                    return json.load(response)
            def digest(value):
                return hashlib.sha256(json.dumps(value, sort_keys=True, separators=(",", ":")).encode()).hexdigest()
            def world_digest():
                return digest(world_read("state"))
            self.assertEqual(world_read("state")["week"], 1)
            latest_before = world_read("latest-week")
            weeks_before = world_read("weeks")
            self.assertEqual(latest_before["week"], 0)
            self.assertEqual([week["week"] for week in weeks_before], [0])
            self.assertEqual(len(weeks_before[0]["gameplayChoices"]), 16)
            world_before = world_digest()
            latest_hash = digest(latest_before)
            weeks_hash = digest(weeks_before)
            tool_requests = []
            def reasoning_tool(name, args):
                self.assertIn(name, ("get_world_story_candidates", "get_world_decisions"))
                self.assertEqual(set(args), {"campaign_id", "simulation_id", "limit"} if name == "get_world_story_candidates"
                    else {"campaign_id", "simulation_id"})
                tool_requests.append({"name": name, "arguments": args})
                return raw(name, args, allow_error=True)
            browser.tool_handler = reasoning_tool
            inspected = {}
            for limit in (1, 12, 24):
                via_mcp = browser.call("inspect_candidates_mcp", scope=scope, limit=limit)["candidateSet"]
                via_http = browser.call("inspect_candidates_http", scope=scope, limit=limit, apiBaseUrl=api)
                self.assertEqual(via_mcp, via_http["candidateSet"])
                self.assertEqual(via_http["renderedCount"], len(via_mcp["candidates"]))
                inspected[limit] = via_mcp
            self.assertGreater(len(inspected[24]["candidates"]), 0, "A live inspection must display real candidates")
            for limit in (1, 12):
                self.assertEqual(inspected[limit]["basisToken"], inspected[24]["basisToken"])
                self.assertEqual(inspected[limit]["candidateSetId"], inspected[24]["candidateSetId"])
                self.assertEqual(inspected[limit]["candidates"], inspected[24]["candidates"][:limit])
            bad_scope = {"campaignId": campaign + 10000, "simulationId": simulation_id}
            denied = browser.call("inspect_candidates_mcp", scope=bad_scope, limit=12, allow_error=True)
            self.assertFalse(denied["ok"]); self.assertIn("MCP_TOOL_ERROR", denied["error"])
            for game, limit, status in ((bad_scope["campaignId"],12,404), (campaign,"1.5",400), (campaign,25,400)):
                actual = browser.call("candidate_http_status", apiBaseUrl=api, simulationId=simulation_id,
                    campaignId=game, limit=limit)
                self.assertEqual(actual["status"], status)
            hostile = Request(api + f"/api/world-sim/{simulation_id}/story-candidates?campaignId={campaign}",
                headers={"Origin": "https://evil.example"})
            try:
                with build_opener(ProxyHandler({})).open(hostile, timeout=10):
                    self.fail("Packaged server allowed an unapproved world UI origin")
            except HTTPError as error:
                self.assertEqual(error.code, 403)
                self.assertIsNone(error.headers.get("Access-Control-Allow-Origin"))
            self.assertEqual(world_before, world_digest())
            self.assertEqual(session_before, call("get_session_context", {}))
            self.assertNotIn("refresh pending", _json(bridge.call("probe_status", {}))["dashboardStatus"])
            receipt.update({"candidateInspection": {"simulationId": simulation_id, "campaignId": campaign,
                "candidateCount": len(inspected[24]["candidates"]), "limits": [1,12,24],
                "candidateSetId": inspected[24]["candidateSetId"], "worldStateSha256": world_before,
                "nativeSdkToolRequests": [request for request in tool_requests if request["name"] == "get_world_story_candidates"],
                "worldAndSessionUnchanged": True}})
            receipt["steps"].append("actual-scoped-candidate-http-mcp-sdk-parity-and-read-only-state")

            # Both paths use the actual packaged SDK and the SAME restarted installed child.
            decisions_mcp = browser.call("inspect_decisions_mcp", scope=scope)["workbench"]
            decisions_http = browser.call("inspect_decisions_http", scope=scope, apiBaseUrl=api)
            self.assertEqual(decisions_mcp, decisions_http["workbench"])
            workbench = decisions_mcp
            self.assertEqual(workbench["schemaVersion"], "elthoria.world-simulation-decision-workbench.v1")
            self.assertEqual((workbench["simulationId"], workbench["week"]), (simulation_id, 0))
            self.assertIn("Synthetic", workbench["title"])
            self.assertEqual((workbench["summary"]["choiceCount"], workbench["summary"]["includedChoiceCount"]), (16, 12))
            self.assertEqual(len(workbench["choices"]), 12)
            self.assertEqual(len(workbench["consequences"]), 1)
            self.assertEqual(len(workbench["terminalRisks"]), 1)
            for choice in workbench["choices"]:
                self.assertIn("Synthetic public bridge option", choice["label"])
                self.assertEqual(choice["visibility"]["playerKnowledge"], "Known")
                self.assertEqual(choice["visibility"]["revealLevel"], "Direct")
                self.assertEqual(choice["visibility"]["presentationMode"], "Direct")
                self.assertIn("Synthetic public bridge notice (fixture, not inferred fact)", choice["visibility"]["evidenceLabels"])
                self.assertIn(seed["marker"], choice["continuity"]["sourceTags"])
                self.assertIn("SyntheticFixture", choice["continuity"]["reasonTags"])
                self.assertEqual(choice["sources"]["eventIds"], ["fixture.public-notice"])
                self.assertEqual(choice["sources"]["pressurePacketIds"], ["fixture.repair-deadline"])
                self.assertEqual(choice["sources"]["situationIds"], ["fixture.market-access"])
                self.assertTrue(choice["risks"]); self.assertTrue(choice["opportunities"]); self.assertTrue(choice["rewards"])
            self.assertIn(seed["marker"], workbench["consequences"][0]["sourceTags"])
            self.assertEqual(workbench["consequences"][0]["status"], "Forecast")
            self.assertEqual(workbench["consequences"][0]["weekDue"], 2)
            self.assertIn(seed["marker"], workbench["terminalRisks"][0]["drivers"])
            self.assertEqual(workbench["terminalRisks"][0]["probability"], 0.2)
            def tree_count(node, depth=0):
                self.assertIsNotNone(node, "Decision workbench must contain a meaningful tree")
                self.assertLessEqual(depth, 4); self.assertLessEqual(len(node["children"]), 12)
                return 1 + sum(tree_count(child, depth + 1) for child in node["children"])
            node_count = tree_count(workbench["decisionTree"])
            self.assertEqual(node_count, 4); self.assertLessEqual(node_count, 1024)
            self.assertEqual(decisions_http["renderedCounts"], {"choices": 12, "consequences": 1, "treeNodes": 4, "terminalRisks": 1})
            self.assertEqual(decisions_http["renderedProvenance"], {"knowledge": True, "revealLevel": True, "evidenceLabels": True})
            self.assertEqual(decisions_http["nonGetWorldRequests"], [], "Decision cards must never dispatch world mutations")
            foreign_scope = {"campaignId": foreign_campaign, "simulationId": simulation_id}
            for rejected_scope in (foreign_scope, bad_scope):
                denied = browser.call("inspect_decisions_mcp", scope=rejected_scope, allow_error=True)
                self.assertFalse(denied["ok"]); self.assertIn("MCP_TOOL_ERROR", denied["error"])
            malformed = raw("get_world_decisions", {"campaign_id": "not-an-id", "simulation_id": simulation_id}, allow_error=True)
            self.assertTrue(malformed.get("isError"), "Explicit malformed MCP scope must not fall back to the session")
            for game, sim, status in ((foreign_campaign, simulation_id, 404), (bad_scope["campaignId"], simulation_id, 404),
                    (campaign, simulation_id + 10000, 404), ("not-an-id", simulation_id, 400),
                    (campaign, "1.5", 400), (0, simulation_id, 400)):
                actual = browser.call("decision_http_status", apiBaseUrl=api, simulationId=sim, campaignId=game)
                self.assertEqual(actual["status"], status)
            decision_url = api + f"/api/world-sim/{simulation_id}/decision-workbench?campaignId={campaign}"
            with build_opener(ProxyHandler({})).open(Request(decision_url, headers={"Origin": ui_origin}), timeout=10) as response:
                self.assertEqual(response.headers.get("Access-Control-Allow-Origin"), ui_origin)
                self.assertEqual(json.load(response), workbench)
            try:
                with build_opener(ProxyHandler({})).open(Request(decision_url, headers={"Origin": "https://evil.example"}), timeout=10):
                    self.fail("Packaged server allowed an unapproved decision UI origin")
            except HTTPError as error:
                self.assertEqual(error.code, 403)
                self.assertIsNone(error.headers.get("Access-Control-Allow-Origin"))
            self.assertEqual(world_before, world_digest())
            self.assertEqual(latest_hash, digest(world_read("latest-week")))
            self.assertEqual(weeks_hash, digest(world_read("weeks")))
            self.assertEqual(session_before, call("get_session_context", {}))
            self.assertNotIn("refresh pending", _json(bridge.call("probe_status", {}))["dashboardStatus"])
            self.assertEqual(connection, call("get_play_connection", {}))
            receipt["decisionInspection"] = {"campaignId": campaign, "simulationId": simulation_id, "week": 0,
                "syntheticFixtureMarker": seed["marker"], "sourceChoiceCount": 16, "includedChoiceCount": 12,
                "consequenceCount": 1, "treeNodeCount": node_count, "terminalRiskCount": 1,
                "domCounts": decisions_http["renderedCounts"], "normalizedHttpMcpEqual": True,
                "provenanceAndVisibilityLabelsPreserved": True, "renderedProvenance": decisions_http["renderedProvenance"],
                "browserWorldMutationRequests": len(decisions_http["nonGetWorldRequests"]), "worldAndSessionUnchanged": True,
                "foreignCampaignScopeRejected404": True, "malformedScopeRejected400": True, "hostileOriginRejected403": True,
                "latestWeekUnchanged": True, "worldStateSha256": world_before,
                "latestWeekSha256": latest_hash, "persistedWeeksSha256": weeks_hash,
                "sessionSha256": digest(session_before), "readToolsLeaveDashboardClean": True,
                "nativeSdkToolRequests": [request for request in tool_requests if request["name"] == "get_world_decisions"]}
            receipt["steps"].append("actual-nonempty-synthetic-decision-http-mcp-sdk-dom-scope-cors-and-read-only-state")
            capture = browser.call("capture"); self.assertEqual(capture["pageErrors"], [])
            self.assertEqual(capture["entityCells"], [{"x": 2, "y": 0}])
            receipt["steps"].extend(["gm-board-activation-and-real-rest-mcp-parity", "actual-aot-package-renderer-and-live-cors",
                "agent-mutation-dashboard-hook-source-refresh", "browser-stale-write-409-no-optimistic-mutation",
                "browser-http-mutation-observed-via-installed-agent-gateway", "failed-write-and-read-tools-no-dashboard-refresh"])
            self.assertEqual(before, {key: sha256(path) for key, path in sources.items()})
            self.assertEqual(active_before, os.readlink(active) if active.is_symlink() else None)
            receipt.update({"passed": True, "artifactSha256": before, "kompileRuntime": str(kompile_jar),
                "candidateRelease": str((install / "components/elthoria/current").resolve()), "workspace": str(workspace),
                "runtimeId": connection["runtimeId"], "apiBaseUrl": api, "uiOrigin": ui_origin,
                "browser": browser.ready["browser"], "headlessDashboardControllerTested": True,
                "permissionDeniedTested": True, "savedGridId": saved_id, "campaignId": campaign,
                "finalSnapshot": observed, "screenshot": capture["screenshot"]})
        except Exception as failure:
            receipt["failure"] = str(failure)
            print(bridge.diagnostics() if bridge else _bounded_file(root / "browser.log"), flush=True)
            raise
        finally:
            # Never let teardown mask the primary result or prevent its durable receipt.
            cleanup_errors = []
            if browser:
                try:
                    browser.close()
                except Exception as failure:
                    cleanup_errors.append("browser: " + str(failure))
                receipt["browserExitCode"] = browser.process.poll()
            if bridge:
                try:
                    bridge.close()
                except Exception as failure:
                    cleanup_errors.append("bridge: " + str(failure))
                finally:
                    for stream in (bridge.process.stdin, bridge.process.stdout, bridge.stderr_file):
                        try:
                            if stream and not stream.closed: stream.close()
                        except OSError:
                            pass
                receipt["bridgeExitCode"] = bridge.process.poll()
                if receipt["bridgeExitCode"] is None:
                    receipt["unreapedTestBridgePid"] = bridge.process.pid
            if browser_temp:
                try:
                    browser_temp.cleanup()
                except Exception as failure:
                    cleanup_errors.append("browser scratch: " + str(failure))
            if cleanup_errors:
                receipt["cleanupErrors"] = cleanup_errors
            if api:
                receipt["apiClosedAfterBridgeExit"] = api_closed(api)
                if "qualificationChild" in receipt:
                    receipt["qualificationChild"].update({"bridgeExitCode": receipt.get("bridgeExitCode"),
                        "apiClosedAfterBridgeExit": receipt["apiClosedAfterBridgeExit"]})
            elif setup_api:
                receipt["setupChild"]["apiClosedAfterBridgeExit"] = api_closed(setup_api)
            shutdown_ok = (not receipt["passed"] or
                receipt.get("apiClosedAfterBridgeExit") is True and receipt.get("bridgeExitCode") == 0
                and receipt.get("browserExitCode") == 0 and not cleanup_errors)
            if not shutdown_ok:
                receipt["passed"] = False
                receipt["failure"] = "Bridge/child did not shut down cleanly"
            (root / "receipt.json").write_text(json.dumps(receipt, indent=2) + "\n")
            self.assertTrue(shutdown_ok, receipt.get("failure"))


if __name__ == "__main__":
    unittest.main()

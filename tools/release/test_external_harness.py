#!/usr/bin/env python3
"""Opt-in external Kompile MCP acceptance test for a disposable Elthoria workspace.

Run explicitly (one tiny lexical crawl; no build, install, model, network, GPU, or provider auth):

    ELTHORIA_RUN_EXTERNAL_HARNESS_TEST=1 \
      python3 -m unittest tools.release.test_external_harness -v

The test uses the existing ``elthoria-mcp-server/target/elthoria`` launcher and
an existing absolute Kompile launcher.  HOME and Java ``user.home`` are both
made disposable; the MCP process runs from a directory outside this repository.
"""
from __future__ import annotations

import json
import math
import os
import select
import shlex
import shutil
import subprocess
import tempfile
import time
import unittest
from pathlib import Path
from typing import Any, Mapping, Sequence

try:
    from tools.release.test_installed_distribution import _diagnostic, _terminate_process_group
except ModuleNotFoundError:  # Direct invocation from tools/release.
    from test_installed_distribution import _diagnostic, _terminate_process_group


HERE = Path(__file__).resolve().parent
REPO_ROOT = HERE.parents[1]
ELTHORIA = REPO_ROOT / "elthoria-mcp-server" / "target" / "elthoria" / "bin" / "elthoria"
OPT_IN = "ELTHORIA_RUN_EXTERNAL_HARNESS_TEST"
KOMPILE_ENV = "ELTHORIA_EXTERNAL_HARNESS_KOMPILE"
TIMEOUT_ENV = "ELTHORIA_EXTERNAL_HARNESS_TIMEOUT_SECONDS"
DEFAULT_TIMEOUT = 180.0
MAX_TIMEOUT = 300.0
MAX_PROTOCOL_BYTES = 8 * 1024 * 1024


class HarnessBlocker(RuntimeError):
    """A concrete local capability blocker, never a passing assertion."""


def _timeout() -> float:
    raw = os.environ.get(TIMEOUT_ENV)
    if not raw:
        return DEFAULT_TIMEOUT
    try:
        value = float(raw)
    except ValueError as error:
        raise AssertionError(f"{TIMEOUT_ENV} must be numeric") from error
    if not math.isfinite(value) or value <= 0 or value > MAX_TIMEOUT:
        raise AssertionError(f"{TIMEOUT_ENV} must be in (0, {MAX_TIMEOUT:g}]")
    return value


def _executable(value: str | Path | None, name: str) -> Path | None:
    if not value:
        return None
    path = Path(value).expanduser()
    if not path.is_absolute():
        found = shutil.which(str(path))
        if not found:
            return None
        path = Path(found)
    try:
        path = path.resolve()
    except OSError:
        return None
    return path if path.name == name and path.is_file() and os.access(path, os.X_OK) else None


def _installed_kompile(original: Mapping[str, str]) -> tuple[Path, Path]:
    candidates: list[Path] = []
    for key in (KOMPILE_ENV, "ELTHORIA_KOMPILE"):
        if original.get(key):
            candidates.append(Path(original[key]))
    for key in ("ELTHORIA_EXTERNAL_HARNESS_KOMPILE_DIR", "ELTHORIA_INSTALL_TEST_KOMPILE_DIR", "KOMPILE_INSTALL_DIR"):
        if original.get(key):
            candidates.append(Path(original[key]) / "bin" / "kompile")
    candidates.append(Path(original.get("HOME", os.path.expanduser("~"))) / ".kompile" / "bin" / "kompile")
    if found := shutil.which("kompile", path=original.get("PATH")):
        candidates.append(Path(found))
    for candidate in candidates:
        launcher = _executable(candidate, "kompile")
        if launcher and (launcher.parent.parent / "lib" / "kompile-cli.jar").is_file():
            return launcher, launcher.parent.parent.resolve()
    raise AssertionError(
        f"no installed Kompile launcher found; set {KOMPILE_ENV} to an absolute executable"
    )


def _java(original: Mapping[str, str]) -> Path:
    candidates = [Path(original[key]) for key in ("KOMPILE_JAVA", "ELTHORIA_JAVA") if original.get(key)]
    if original.get("JAVA_HOME"):
        candidates.append(Path(original["JAVA_HOME"]) / "bin" / "java")
    if found := shutil.which("java", path=original.get("PATH")):
        candidates.append(Path(found))
    for candidate in candidates:
        if result := _executable(candidate, "java"):
            return result
    raise AssertionError("no existing Java executable found for the Kompile launcher")


def _isolated_env(
    original: Mapping[str, str], root: Path, home: Path, kompile_root: Path, java: Path, workspace: Path | None
) -> dict[str, str]:
    def inherited_allowed(key: str) -> bool:
        upper = key.upper()
        if upper.startswith(("KOMPILE_", "ELTHORIA_", "SPRING_")):
            return False
        if upper in {"JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS", "JAVA_OPTS", "MAVEN_OPTS", "GRADLE_OPTS", "JAVA_HOME", "KOMPILE_JAVA"}:
            return False
        if any(token in upper for token in ("API_KEY", "ACCESS_TOKEN", "SECRET", "PASSWORD", "CREDENTIAL")):
            return False
        return not upper.startswith(("AWS_", "AZURE_", "GOOGLE_", "OPENAI_", "ANTHROPIC_", "GEMINI_", "BRAVE_", "HF_", "HUGGINGFACE_"))

    env = {key: value for key, value in original.items() if inherited_allowed(key)}
    tmp = root / "tmp"
    xdg = root / "xdg"
    for path in (tmp, xdg / "config", xdg / "data", xdg / "cache", home):
        path.mkdir(parents=True, exist_ok=True)
    env.update(
        {
            "HOME": str(home),
            "USERPROFILE": str(home),
            "TMPDIR": str(tmp),
            "XDG_CONFIG_HOME": str(xdg / "config"),
            "XDG_DATA_HOME": str(xdg / "data"),
            "XDG_CACHE_HOME": str(xdg / "cache"),
            "PATH": "/usr/bin:/bin",
            "KOMPILE_INSTALL_DIR": str(kompile_root),
            "KOMPILE_JAVA": str(java),
            # Fresh option, not an inherited provider/JVM configuration.
            "JAVA_TOOL_OPTIONS": f"-Xms128m -Xmx1g -Duser.home={home}",
            "PYTHONNOUSERSITE": "1",
        }
    )
    if workspace is not None:
        env.update(
            {
                "ELTHORIA_KOMPILE": str(kompile_root / "bin" / "kompile"),
                "ELTHORIA_HOME": str(home / "elthoria"),
                "ELTHORIA_WORKSPACE": str(workspace),
                "ELTHORIA_DATA_DIR": str(home / "elthoria-data"),
                "ELTHORIA_RUNTIME_DIR": str(home / "elthoria-runtime"),
            }
        )
    return env


def _bounded_file(path: Path, limit: int = 64 * 1024) -> str:
    try:
        size = path.stat().st_size
        with path.open("rb") as source:
            if size > limit:
                source.seek(-limit, os.SEEK_END)
            data = source.read(limit + 1)
        return data.decode("utf-8", errors="replace")[-limit:]
    except OSError:
        return ""


def _run(command: Sequence[str], env: Mapping[str, str], cwd: Path, timeout: float, output: Path) -> tuple[int, str, bool]:
    output.parent.mkdir(parents=True, exist_ok=True)
    with output.open("wb") as sink:
        process = subprocess.Popen(
            list(command), env=dict(env), cwd=str(cwd), stdout=sink, stderr=subprocess.STDOUT,
            start_new_session=(os.name == "posix"),
        )
        timed_out = False
        try:
            process.wait(timeout=timeout)
        except subprocess.TimeoutExpired:
            timed_out = True
            _terminate_process_group(process)
        returncode = process.returncode if process.returncode is not None else -1
    return returncode, _bounded_file(output), timed_out


class McpClient:
    def __init__(self, command: Sequence[str], env: Mapping[str, str], cwd: Path, stderr: Path, timeout: float):
        self.command = tuple(command)
        self.env = dict(env)
        self.stderr_path = stderr
        self.timeout = timeout
        self.buffer = bytearray()
        self.next_id = 1
        self.stderr_file = stderr.open("wb")
        self.process = subprocess.Popen(
            list(command), env=self.env, cwd=str(cwd), stdin=subprocess.PIPE, stdout=subprocess.PIPE,
            stderr=self.stderr_file, bufsize=0, start_new_session=(os.name == "posix"),
        )

    def send(self, payload: Mapping[str, Any]) -> None:
        if self.process.stdin is None:
            raise RuntimeError("MCP stdin is unavailable")
        self.process.stdin.write((json.dumps(payload, separators=(",", ":")) + "\n").encode())
        self.process.stdin.flush()

    def request(self, method: str, params: Mapping[str, Any] | None = None) -> dict[str, Any]:
        request_id = self.next_id
        self.next_id += 1
        self.send({"jsonrpc": "2.0", "id": request_id, "method": method, "params": dict(params or {})})
        if self.process.stdout is None:
            raise RuntimeError("MCP stdout is unavailable")
        deadline = time.monotonic() + self.timeout
        while time.monotonic() < deadline:
            newline = self.buffer.find(b"\n")
            if newline < 0:
                ready, _, _ = select.select(
                    [self.process.stdout], [], [], max(0.0, min(1.0, deadline - time.monotonic()))
                )
                if not ready:
                    if self.process.poll() is not None:
                        raise RuntimeError(f"MCP exited with code {self.process.returncode}")
                    continue
                chunk = os.read(self.process.stdout.fileno(), 65536)
                if not chunk:
                    raise RuntimeError("MCP closed stdout before responding")
                self.buffer.extend(chunk)
                if len(self.buffer) > MAX_PROTOCOL_BYTES:
                    raise RuntimeError("MCP protocol buffer exceeded its bound")
                continue
            line = bytes(self.buffer[:newline])
            del self.buffer[: newline + 1]
            if not line.strip():
                continue
            message = json.loads(line)
            if message.get("id") == request_id:
                return message
        raise TimeoutError(f"timed out waiting for MCP response id={request_id}")

    def notify(self, method: str, params: Mapping[str, Any] | None = None) -> None:
        self.send({"jsonrpc": "2.0", "method": method, "params": dict(params or {})})

    def initialize(self) -> None:
        response = self.request(
            "initialize",
            {"protocolVersion": "2024-11-05", "capabilities": {}, "clientInfo": {"name": "elthoria-external-harness-test", "version": "1"}},
        )
        if "error" in response:
            raise RuntimeError(f"MCP initialize failed: {response['error']}")
        self.notify("notifications/initialized")

    def tools(self) -> set[str]:
        names: set[str] = set()
        cursor = None
        seen = set()
        for _ in range(100):
            response = self.request("tools/list", {"cursor": cursor} if cursor else {})
            if "error" in response:
                raise RuntimeError(f"MCP tools/list failed: {response['error']}")
            result = response.get("result", {})
            names.update(str(tool["name"]) for tool in result.get("tools", []) if tool.get("name"))
            cursor = result.get("nextCursor")
            if not cursor:
                return names
            if cursor in seen:
                raise RuntimeError("MCP tools/list repeated a cursor")
            seen.add(cursor)
        raise RuntimeError("MCP tools/list exceeded 100 pages")

    def call(self, name: str, arguments: Mapping[str, Any], allow_error: bool = False) -> dict[str, Any]:
        response = self.request("tools/call", {"name": name, "arguments": dict(arguments)})
        if "error" in response:
            if allow_error:
                return {"isError": True, "error": response["error"]}
            raise RuntimeError(f"MCP {name} failed: {response['error']}")
        result = response.get("result", {})
        if result.get("isError") and not allow_error:
            raise RuntimeError(f"MCP {name} failed: {_text(result)}")
        return result

    def diagnostics(self) -> str:
        paths = [self.stderr_path]
        try:
            home = Path(self.env["HOME"])
            paths.extend(sorted(home.rglob("mcp-stderr.log"))[:2])
            paths.extend(sorted(home.rglob("jvm-stderr.log"))[:2])
        except OSError:
            pass
        chunks = []
        for path in dict.fromkeys(paths):
            text = _bounded_file(path)
            if text:
                chunks.append(f"[{path}]\n{text}")
        return _diagnostic("\n".join(chunks))

    def close(self) -> None:
        try:
            if self.process.stdin and not self.process.stdin.closed:
                self.process.stdin.close()
        except OSError:
            pass
        try:
            self.process.wait(timeout=8)
        except subprocess.TimeoutExpired:
            _terminate_process_group(self.process)
        try:
            if self.process.stdout and not self.process.stdout.closed:
                self.process.stdout.close()
        except OSError:
            pass
        try:
            self.stderr_file.close()
        except OSError:
            pass


def _text(result: Mapping[str, Any]) -> str:
    for item in result.get("content", []):
        if isinstance(item, dict) and item.get("type") == "text":
            return str(item.get("text", ""))
    return str(result.get("error", result))


def _metadata(result: Mapping[str, Any]) -> dict[str, Any]:
    structured = result.get("structuredContent", {})
    return dict(structured.get("metadata", {})) if isinstance(structured, dict) else {}


def _json(result: Mapping[str, Any]) -> dict[str, Any]:
    structured = result.get("structuredContent", {})
    candidates = [structured.get("output")] if isinstance(structured, dict) else []
    candidates.append(_text(result))
    for candidate in candidates:
        if not isinstance(candidate, str):
            continue
        try:
            value = json.loads(candidate)
            if isinstance(value, dict):
                return value
        except json.JSONDecodeError:
            pass
        lines = candidate.splitlines()
        for index, line in enumerate(lines):
            if line.lstrip().startswith("{"):
                try:
                    value = json.loads("\n".join(lines[index:]))
                    if isinstance(value, dict):
                        return value
                except json.JSONDecodeError:
                    pass
    raise RuntimeError(f"MCP tool returned no JSON payload: {_text(result)[:1000]!r}")


def _path_value(workspace: Path, value: str) -> Path:
    path = Path(value)
    return (workspace / path if not path.is_absolute() else path).resolve()


def _verify_generated_workspace(test: unittest.TestCase, workspace: Path, values: dict[str, str]) -> str:
    expected = {"workspace", "sources", "knowledge_base", "crawl_directory", "graph"}
    test.assertFalse(expected - values.keys(), f"knowledge paths omitted: {sorted(expected - values.keys())}")
    test.assertEqual(workspace, Path(values["workspace"]).resolve())
    sources = Path(values["sources"]).resolve()
    kb = values["knowledge_base"]
    test.assertEqual(workspace / "data/input_documents/elthoria", sources)
    test.assertEqual(workspace / "data/crawls" / kb, Path(values["crawl_directory"]).resolve())
    test.assertEqual(Path(values["crawl_directory"]).resolve() / "graph.kgraph", Path(values["graph"]).resolve())
    test.assertTrue((workspace / ".mcp.json").is_file())
    manifest = json.loads((workspace / "kompile.project.json").read_text(encoding="utf-8"))
    test.assertTrue(manifest.get("projectId"))
    profile = next((item for item in manifest.get("crawlProfiles", []) if item.get("id") == kb), None)
    test.assertIsNotNone(profile, "generated folder knowledge profile is missing")
    assert profile is not None
    test.assertEqual([sources], [_path_value(workspace, str(item)) for item in profile.get("sources", [])])
    test.assertEqual(kb, profile.get("collection"))
    test.assertEqual(kb, profile.get("factSheetName"))
    config = json.loads((workspace / ".mcp.json").read_text(encoding="utf-8"))
    server = config.get("mcpServers", {}).get("elthoria", {})
    test.assertEqual("elthoria", server.get("command"))
    test.assertEqual(["server", "--transport", "stdio", "--port", "0"], server.get("args"))
    return kb


@unittest.skipUnless(os.environ.get(OPT_IN) == "1", f"set {OPT_IN}=1 to run the external harness")
class ExternalHarnessAcceptanceTest(unittest.TestCase):
    def test_local_memory_and_graph_round_trip_across_mcp_restart(self) -> None:
        if os.name != "posix":
            self.skipTest("the installed Elthoria launcher is POSIX-only")
        original = dict(os.environ)
        timeout = _timeout()
        self.assertTrue(ELTHORIA.is_file() and os.access(ELTHORIA, os.X_OK), f"missing executable: {ELTHORIA}")
        kompile, kompile_root = _installed_kompile(original)
        java = _java(original)

        with tempfile.TemporaryDirectory(prefix="elthoria-external-harness-") as temporary:
            root = Path(temporary)
            outside = root / "outside-repository"
            workspace = root / "elthoria-workspace"
            outside.mkdir()
            workspace.mkdir()
            setup_env = _isolated_env(original, root, root / "home", kompile_root, java, workspace)
            code, output, timed_out = _run(
                [str(ELTHORIA), "knowledge", "paths"], setup_env, outside, timeout, root / "knowledge-paths.out"
            )
            self.assertFalse(timed_out, "knowledge paths timed out")
            self.assertEqual(0, code, _diagnostic(output))
            values = {
                key: value
                for key, value in (line.split("=", 1) for line in output.splitlines() if "=" in line)
                if key in {"workspace", "sources", "knowledge_base", "crawl_directory", "graph"}
            }
            kb = _verify_generated_workspace(self, workspace, values)
            graph_path = Path(values["graph"]).resolve()
            fixture = Path(values["sources"]) / "acceptance.md"
            fixture.parent.mkdir(parents=True, exist_ok=True)
            fixture.write_text("The original test village is called Lantern Crossing.\n", encoding="utf-8")

            # Match prepare_harness's child launch environment, not the caller's PATH.
            env = dict(setup_env)
            env["PATH"] = str(ELTHORIA.parent) + os.pathsep + env["PATH"]
            env["KOMPILE_MCP_TRUSTED_WORKSPACE"] = str(workspace)
            command = [str(kompile), "mcp-stdio", "--work-dir", str(workspace), "--profile", "full", "--schema-level", "compact"]
            print("External harness MCP command: " + shlex.join(command), flush=True)
            print("External harness workspace: " + str(workspace), flush=True)
            sentinel = "external-harness-sentinel-v1"
            memory_file = "external-harness-memory-sentinel.md"
            atom = "externalHarnessFact(Elthoria, DisposableWorkspace)"
            blocker: str | None = None
            failure: Exception | None = None

            first = McpClient(command, env, outside, root / "mcp-1.stderr.log", timeout)
            try:
                try:
                    first.initialize()
                    required = {"crawl_documents", "knowledge_status", "memory", "graph_reasoning_query", "ask_graph_assert", "ask_graph_verify", "ask_graph_explain"}
                    missing = sorted(required - first.tools())
                    if missing:
                        raise HarnessBlocker("installed MCP is missing required tools: " + ", ".join(missing))
                    # Explicit lexical-only input avoids an implicit whole-workspace/model crawl.
                    crawled = first.call("crawl_documents", {
                        "async": False,
                        "knowledgeBase": {"name": kb},
                        "documents": [{"path": str(fixture), "pipelineId": "keyword-only"}],
                        "defaultPipelineId": "keyword-only",
                        # This plain-text fixture needs no conversion. Keep a strict minimal
                        # plan compatible with installed CLIs predating local step-alias mapping.
                        # This does not qualify MARKDOWN_EXTRACTION/LEXICAL_INDEX support.
                        "steps": ["LOADING", "CHUNKING"],
                        "strictSteps": True, "deriveOntology": False,
                        "embeddingTraining": {"enabled": False},
                        "reasoningLearning": {"enabled": False},
                        "runtimeConfig": {"runReasoningLearning": False},
                    })
                    print("Lexical fixture crawl: " + _text(crawled)[:2000], flush=True)
                    status_result = first.call("knowledge_status", {"knowledgeBase": kb})
                    status = _json(status_result)
                    if not any("project-local" in str(item) for item in status.get("backends", [])):
                        raise HarnessBlocker("knowledge_status did not report project-local fallback: " + _text(status_result))
                    self.assertEqual(str(workspace), status.get("projectRoot"))

                    saved = first.call("memory", {"action": "save", "scope": "project", "memoryType": "project", "name": memory_file[:-3], "description": "external MCP restart sentinel", "content": sentinel})
                    memory_file = str(_metadata(saved).get("file") or memory_file)
                    self.assertIn(sentinel, _text(first.call("memory", {"action": "read", "scope": "project", "file": memory_file})))

                    base = next((item for item in status.get("knowledgeBases", []) if item.get("id") == kb), None)
                    if not base or not base.get("graphPath"):
                        raise HarnessBlocker("explicit lexical fixture crawl did not produce a local graph")
                    if Path(base["graphPath"]).resolve() != graph_path or not graph_path.is_file():
                        raise HarnessBlocker("knowledge_status graph path does not match Elthoria's generated graph path")

                    capabilities = first.call("graph_reasoning_query", {"operation": "CAPABILITIES", "knowledgeBase": kb}, allow_error=True)
                    # This tool formats human-readable content, with status/intent metadata;
                    # unlike knowledge_status it does not expose its backend JSON as output.
                    capability_meta = _metadata(capabilities)
                    if (capabilities.get("isError")
                            or capability_meta.get("status") != "OK"
                            or capability_meta.get("intent") != "CAPABILITIES"
                            or "project-local read-only graph query contract" not in _text(capabilities)):
                        raise HarnessBlocker("local graph capability probe failed; assertion was not attempted: " + _text(capabilities))
                    asserted = first.call("ask_graph_assert", {"knowledgeBase": kb, "atom": atom, "value": 1.0, "source": "elthoria-external-harness-test"}, allow_error=True)
                    if asserted.get("isError") or _json(asserted).get("status") != "ASSERTED":
                        raise HarnessBlocker("local ask_graph_assert is unsupported; no fabricated pass: " + _text(asserted))
                    verified = first.call("ask_graph_verify", {"knowledgeBase": kb, "atom": atom}, allow_error=True)
                    if verified.get("isError") or _json(verified).get("verdict") != "SUPPORTED":
                        raise HarnessBlocker("local verification was not SUPPORTED; retrieval-only output was not promoted: " + _text(verified))
                    explanation = first.call("ask_graph_explain", {"knowledgeBase": kb, "atom": atom}, allow_error=True)
                    if explanation.get("isError"):
                        raise HarnessBlocker("local ask_graph_explain is unavailable: " + _text(explanation))
                    self.assertIn(atom, _text(explanation))
                except HarnessBlocker as error:
                    blocker = str(error)
                except Exception as error:
                    failure = error
            finally:
                first.close()

            restart_failure: Exception | None = None
            second = McpClient(command, env, outside, root / "mcp-2.stderr.log", timeout)
            try:
                try:
                    second.initialize()
                    self.assertIn(sentinel, _text(second.call("memory", {"action": "read", "scope": "project", "file": memory_file})))
                    if blocker is None and failure is None:
                        restarted = second.call("ask_graph_verify", {"knowledgeBase": kb, "atom": atom}, allow_error=True)
                        if restarted.get("isError") or _json(restarted).get("verdict") != "SUPPORTED":
                            raise HarnessBlocker("graph fact did not survive MCP restart: " + _text(restarted))
                except Exception as error:
                    restart_failure = error
            finally:
                second.close()

            diagnostics = "\n".join(filter(None, (first.diagnostics(), second.diagnostics())))
            if failure:
                self.fail("external harness MCP failed: " + str(failure) + "\n" + diagnostics)
            if restart_failure:
                self.fail("external harness restart verification failed: " + str(restart_failure) + "\n" + diagnostics)
            if blocker:
                self.fail("external harness blocker (not a passing assertion): " + blocker + "\n" + diagnostics)
            print("External harness acceptance: memory and graph state survived MCP restart; only the explicit lexical fixture crawl was used, without model/provider/network calls.", flush=True)


if __name__ == "__main__":
    unittest.main()

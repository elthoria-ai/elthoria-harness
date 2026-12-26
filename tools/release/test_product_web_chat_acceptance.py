#!/usr/bin/env python3
"""Opt-in candidate-only real product play qualification. Never builds or installs.

Recovered from recorded source reads after an edit I/O failure. Bootstrap,
actual gameplay, original SSE, policy, replay, Stop, owner and cleanup assertions
remain strict. The scripted peer never implements a world/domain API.

Parent-only helper compilation (do not use an active installation):
  <javac> -cp <candidate-cli.jar> -d <owned-config-classes> \\
    tools/release/ProductWebChatConfigSeeder.java \\
    tools/release/ElthoriaProductCatalogProbe.java tools/release/ProductContentPdfFixture.java
The existing opt-in test gains eight CONTENT_* composer modes and a separate
elthoria-scripted-pdf-parser HTTP model; no additional environment input or model
artifact is required. This is a transport/authority fixture, never model quality.
"""
from __future__ import annotations
import hashlib
import io
import json
import os
from pathlib import Path
import queue
import re
import secrets
import shutil
import signal
import subprocess
import tempfile
import threading
import time
import unittest
from urllib.error import HTTPError
from urllib.parse import parse_qsl, urlsplit
from urllib.request import HTTPRedirectHandler, ProxyHandler, Request, build_opener
import uuid
import zipfile
from tools.release.product_web_scripted_model import (APPROVAL_ALLOW, APPROVAL_AUDIT, APPROVAL_DENY, BOARD, HOLD,
    CONTENT_CREATE, CONTENT_CREATE_RESUME, CONTENT_DENIED_RESUME, CONTENT_DENY, CONTENT_PREPARE,
    CONTENT_REPLAY, CONTENT_RUN, CONTENT_RUN_RESUME, NATIVE, NATIVE_TOOLS, PARSER_MODEL, READ, SETUP,
    ScriptedModel, grid_reference, parser_reply)
from tools.release.test_external_harness import REPO_ROOT, _isolated_env
from tools.release.test_harness_board_acceptance import BrowserProbe, GAME_ROOT, api_closed, sha256
from tools.release.test_installed_distribution import _terminate_process_group

OPT_IN = "ELTHORIA_RUN_PRODUCT_WEB_CHAT_ACCEPTANCE"
HERE = Path(__file__).resolve().parent
DIST = REPO_ROOT / "elthoria-mcp-server/target/elthoria"
PRODUCT = "/api/agents/chat/product"
CHAT = "/api/agents/chat"
TIMEOUT = 120
MAX_RESPONSE = 16 * 1024 * 1024


def private_json(path, value):
    fd = os.open(path, os.O_CREAT | os.O_EXCL | os.O_WRONLY, 0o600)
    with os.fdopen(fd, "w", encoding="utf-8") as sink:
        json.dump(value, sink, indent=2, sort_keys=True)
        sink.write("\n")
        sink.flush()
        os.fsync(sink.fileno())


def explicit_path(name, *, directory=False, executable=False):
    value = os.environ.get(name)
    assert value, "Missing explicit candidate input: " + name
    path = Path(value)
    assert path.is_absolute(), name + " must be absolute (no PATH/install fallback)"
    assert not path.is_symlink(), name + " must not be a symlink"
    path = path.resolve(strict=True)
    assert path.is_dir() if directory else path.is_file(), "Invalid artifact: " + name
    assert not executable or os.access(path, os.X_OK), "Not executable: " + name
    home = Path.home().resolve()
    forbidden = [home / ".kompile", *(home / ".elthoria" / part for part in
        ("data", "runtime", "components", "kompile-harness"))]
    assert not any(path == root or root in path.parents for root in forbidden), "Active installation/data is not a candidate: " + name
    return path


def assert_product_ui(web_jar):
    """Reject stale/empty SPA packaging before any candidate process is started."""
    with zipfile.ZipFile(web_jar) as outer:
        ui = [name for name in outer.namelist() if name.startswith("BOOT-INF/lib/kompile-app-ui-")
            and name.endswith("-chat.jar")]
        assert len(ui) == 1, "Expected exactly one packaged Chat SPA"
        with zipfile.ZipFile(io.BytesIO(outer.read(ui[0]))) as inner:
            index = inner.read("static/index.html").decode()
            mains = re.findall(r'src="(main-[A-Za-z0-9]+\.js)"', index)
            assert len(mains) == 1, "Expected one content-hashed production Chat entry"
            main = inner.read("static/" + mains[0])
            assert b"app-product-chat-page" in main and b"/agents/chat/product" in main, "Packaged Chat SPA lacks the product composition"
            return mains[0]


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, request, fp, code, message, headers, newurl):
        return None


def http(origin, path, *, method="GET", body=None, raw=None, headers=None, expected=200):
    parsed = urlsplit(origin)
    assert (parsed.scheme == "http" and parsed.hostname in {"127.0.0.1", "::1"}
        and parsed.port and 0 < parsed.port < 65536 and parsed.path in {"", "/"}
        and not parsed.username and not parsed.password and not parsed.query and not parsed.fragment), "Only literal loopback HTTP origins"
    data = json.dumps(body).encode() if body is not None else raw
    outgoing = {"Accept": "application/json", **(headers or {})}
    if body is not None:
        outgoing["Content-Type"] = "application/json"
    request = Request(origin + path, method=method, data=data, headers=outgoing)
    try:
        response = build_opener(ProxyHandler({}), NoRedirect()).open(request, timeout=TIMEOUT)
    except HTTPError as error:
        response = error
    with response:
        content = response.read(MAX_RESPONSE + 1)
        assert len(content) <= MAX_RESPONSE, "Unbounded HTTP response"
        assert response.status == expected, f"{method} {path}: expected {expected}, got {response.status}"
        if expected != 200 or not content:
            return None
        if "text/event-stream" in response.headers.get("Content-Type", ""):
            return content.decode()
        return json.loads(content)


def catalog_phase(java, classes, cli_jar, workspace, profile, inventory, env, receipt):
    """Serialized real frozen-loader metadata; no synthetic descriptors or model enumeration.

    Parent compiles the helper against this candidate before opting in. It is
    closed/reaped before the web session may touch the same private database.
    Missing/incomplete/projection-limited catalogs are fatal, never a fallback.
    """
    assert (classes / "ElthoriaProductCatalogProbe.class").is_file(), "Compile the actual frozen-loader probe against the candidate CLI first"
    process = subprocess.Popen([str(java), "-cp", str(classes) + os.pathsep + str(cli_jar),
        "ElthoriaProductCatalogProbe", str(workspace), str(profile), str(inventory)], cwd=workspace,
        env={**env, "KOMPILE_MCP_AUTH_DISABLED": "true"}, stdin=subprocess.DEVNULL,
        stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, start_new_session=True)
    try:
        output, _ = process.communicate(timeout=TIMEOUT)
        assert 0 < len(output) <= 16_384 and len(output.splitlines()) == 1, "Expected one bounded catalog summary, not raw schemas/manuals"
        summary = json.loads(output)
        if process.returncode != 0:
            assert set(summary) == {"passed", "diagnosticSuppressed", "phase", "check", "failureType", "schemaMismatch"}, "Undeclared catalog failure diagnostics"
            assert summary["passed"] is False and summary["diagnosticSuppressed"] is True
            receipt["catalogFailure"] = summary
        assert process.returncode == 0, "Actual frozen-loader catalog phase failed; see structural receipt diagnostics"
        assert summary.get("passed") is True, "Catalog helper did not establish runtime parity"
        flags = ("schemaEquality", "catalogComplete", "sameChildPromptAndResource", "promptDataOnly",
            "concreteResourceDomainSuccess", "productCleanupConfirmed", "allCapturedChildrenExited")
        assert all(summary.get(flag) is True for flag in flags), "Incomplete catalog/domain/ownership evidence"
        assert summary.get("nativeFactorySurfaceProven") is False and summary.get("templateExecutionProven") is False, "Metadata helper overclaimed unrelated native/template proof"
        assert (summary.get("rawSourceCount"), summary.get("toolCount"), summary.get("applicationGroupCount"),
            summary.get("gmRawCount")) == (350, 349, 33, 8), "Actual catalog does not match the exhaustive source inventory"
        for count in ("promptCount", "resourceCount", "resourceTemplateCount", "capturedChildCount"):
            assert type(summary.get(count)) is int and summary[count] > 0, "No actual catalog/child evidence"
        for field in ("sourceInventorySha256", "catalogSchemasSha256", "promptCatalogSha256", "resourceCatalogSha256", "policySha256", "childIdentitiesSha256"):
            assert re.fullmatch(r"[0-9a-f]{64}", summary.get(field, "")), "Missing catalog evidence hash"
        assert summary["sourceInventorySha256"] == sha256(inventory), "Catalog helper used another expectation"
        allowed = {*flags, "passed", "nativeFactorySurfaceProven", "templateExecutionProven", "rawSourceCount",
            "toolCount", "promptCount", "resourceCount", "resourceTemplateCount", "applicationGroupCount", "gmRawCount", "capturedChildCount",
            "sourceInventorySha256", "catalogSchemasSha256", "promptCatalogSha256", "resourceCatalogSha256", "policySha256", "childIdentitiesSha256"}
        assert set(summary) == allowed, "Catalog summary must contain only declared hashes/counts/flags"
        receipt["catalog"] = summary
        receipt["checks"].append("actual-frozen-product-loader-all-pages-full-schema-equality-and-stdio-prompt-resource")
    finally:
        _terminate_process_group(process)
        receipt["ownedExitCodes"]["catalogProbe"] = process.returncode


def await_idle(origin):
    """Poll actual session_idle quiescence, never a durability delay."""
    deadline = time.monotonic() + TIMEOUT
    waiter = threading.Event()
    while True:
        metadata = http(origin, PRODUCT)
        if metadata["status"] == "idle":
            return metadata
        assert metadata["status"] in {"opening", "busy", "settling"}, "Runtime did not reach idle"
        assert time.monotonic() < deadline, "Timed out waiting for the real idle boundary"
        waiter.wait(.1)


def await_connection(origin, receipt):
    deadline = time.monotonic() + TIMEOUT
    observed = []
    waiter = threading.Event()
    while True:
        connection = http(origin, PRODUCT + "/connection")
        status = connection.get("status")
        if not observed or observed[-1] != status:
            observed.append(status)
        receipt["connectionReadiness"] = observed
        if status == "READY":
            return connection
        assert status == "NOT_READY", "This runtime cannot provide a local UI attachment"
        assert time.monotonic() < deadline, "Servlet attachment never reached READY"
        await_idle(origin)
        waiter.wait(.1)


def start_web(command, env, workspace, receipt):
    """Drain credential-capable logs; retain only fixed bounded cleanup evidence."""
    process = subprocess.Popen([str(arg) for arg in command], env=env, cwd=workspace,
        stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, start_new_session=True)
    ports = queue.Queue()
    def drain():
        try:
            for line in iter(process.stdout.readline, b""):
                if line.startswith(b"KOMPILE_PRODUCT_CLEANUP ") and len(line) <= 1024:
                    try:
                        evidence = json.loads(line.split(b" ", 1)[1])
                        records = receipt.setdefault("cleanupEvidence", [])
                        if len(records) < 8:
                            records.append(evidence)
                    except (ValueError, IndexError):
                        pass
                match = re.search(rb"(?:Tomcat|Netty) started on port\s+(\d+)", line)
                if match:
                    ports.put(int(match.group(1)))
        finally:
            ports.put(None)
            process.stdout.close()
    threading.Thread(target=drain, daemon=True).start()
    try:
        port = ports.get(timeout=TIMEOUT)
        assert port and process.poll() is None, "Candidate web process exited before loopback readiness"
        return process, "http://127.0.0.1:" + str(port)
    except Exception:
        _terminate_process_group(process)
        receipt["ownedExitCodes"]["web"] = process.returncode
        raise


def descendant_owners(pid):
    """Linux identity check scoped to this web process, never a name-based kill."""
    pending = [pid]
    seen, cli, mcp = set(), set(), set()
    while pending:
        current = pending.pop()
        if current in seen:
            continue
        seen.add(current)
        try:
            task = Path("/proc") / str(current) / "task"
            for thread in task.iterdir():
                pending.extend(int(value) for value in (thread / "children").read_text().split())
            command = (Path("/proc") / str(current) / "cmdline").read_bytes().replace(b"\0", b" ")
            if b"--web-session-worker" in command:
                cli.add(current)
            if b"ai.elthoria.mcp.server.StandaloneMcpServerApplication" in command:
                mcp.add(current)
        except (OSError, ValueError):
            continue
    assert len(cli) == 1 and len(mcp) == 1, "Expected one persistent CLI and one actual Elthoria DB owner"
    return {"cli": sorted(cli), "mcp": sorted(mcp)}


def browser_scratch():
    return tempfile.TemporaryDirectory(prefix="elw-", dir="/tmp")


class ProductWebArtifactTest(unittest.TestCase):
    def test_paused_approval_result_accepts_only_the_canonical_ledger_footer(self):
        body = '{"code":"NATIVE_APPROVAL_REQUIRED","approvalId":"fixture-only"}'
        def paused(text):
            return ScriptedModel.tool_text([{"role": "tool", "tool_call_id": "one", "content": text}], "one")
        self.assertEqual(json.loads(paused(body + "\n[saved to: /private/qualification/tool-result.txt]")), json.loads(body))
        for suffix in ("\narbitrary trailing data", "\n[saved to: relative-path]", "\n[saved to: /private/file]\nextra"):
            with self.assertRaises(json.JSONDecodeError):
                json.loads(paused(body + suffix))

    def test_browser_scratch_is_private_and_has_room_for_chromium_sockets(self):
        with browser_scratch() as directory:
            scratch = Path(directory)
            self.assertEqual(scratch.stat().st_mode & 0o777, 0o700)
            self.assertLess(len(os.fsencode(str(scratch / ("s" * 80)))), 108)
        self.assertFalse(scratch.exists())

    def test_transient_grid_reference_is_not_a_saved_numeric_id(self):
        self.assertEqual(grid_reference("grid-opaque-123"), "grid-opaque-123")
        with self.assertRaises(AssertionError):
            grid_reference(123)

    def artifact(self, main):
        inner = io.BytesIO()
        with zipfile.ZipFile(inner, "w") as archive:
            archive.writestr("static/index.html", '<script src="main-ABC123.js" type="module"></script>')
            if main is not None:
                archive.writestr("static/main-ABC123.js", main)
        outer = io.BytesIO()
        with zipfile.ZipFile(outer, "w") as archive:
            archive.writestr("BOOT-INF/lib/kompile-app-ui-0.1.0-SNAPSHOT-chat.jar", inner.getvalue())
        outer.seek(0)
        return outer

    def test_current_composition_is_required_in_packaged_entry(self):
        self.assertEqual(assert_product_ui(self.artifact("app-product-chat-page /agents/chat/product")), "main-ABC123.js")

    def test_old_generic_spa_is_not_a_product_candidate(self):
        with self.assertRaisesRegex(AssertionError, "lacks the product"):
            assert_product_ui(self.artifact("app-unified-chat /agents/chat/workspace"))

    def test_missing_script_is_not_accepted_from_an_old_index(self):
        with self.assertRaises(KeyError):
            assert_product_ui(self.artifact(None))


@unittest.skipUnless(os.environ.get(OPT_IN) == "1", "set " + OPT_IN + "=1 for candidate product web acceptance")
class ProductWebChatAcceptance(unittest.TestCase):
    def test_real_composer_scripted_tools_same_runtime_refresh_stop_and_close(self):
        self.assertTrue(__debug__, "Run without -O; strict helper assertions must remain enabled")
        self.assertTrue(Path("/proc/self/task").is_dir(), "Linux /proc ownership evidence is required")
        home = Path.home().resolve()
        qualification = home / ".elthoria/qualification"
        qualification.mkdir(parents=True, exist_ok=True)
        root = Path(tempfile.mkdtemp(prefix="product-web-", dir=qualification)).resolve()
        root.chmod(0o700)
        receipt = {"schemaVersion": "elthoria.product-web-acceptance.v1", "status": "FAILED", "passed": False,
            "scriptedModel": True, "inferenceInvoked": False, "activePromoted": False,
            "nativeFrameworksIncluded": False, "ownedExitCodes": {}, "checks": [], "cleanupErrors": []}
        print("\nPrivate product-web receipt: " + str(root / "receipt.json"), flush=True)
        model = web = browser = browser_temp = None
        origin = child_api = None
        artifacts = {}
        owners = None
        success = False
        stage = "candidate preflight"
        try:
            candidate = explicit_path("ELTHORIA_PRODUCT_WEB_CANDIDATE_ROOT", directory=True)
            web_jar = explicit_path("ELTHORIA_PRODUCT_WEB_WEB_JAR")
            receipt["productionUiEntry"] = assert_product_ui(web_jar)
            classes = explicit_path("ELTHORIA_PRODUCT_WEB_CONFIG_CLASSES", directory=True)
            java = explicit_path("ELTHORIA_PRODUCT_WEB_JAVA", executable=True)
            chrome = explicit_path("ELTHORIA_BROWSER_EXECUTABLE", executable=True)
            self.assertTrue((classes / "ProductWebChatConfigSeeder.class").is_file(), "Compile canonical config helper against candidate CLI first")
            self.assertTrue((classes / "ProductContentPdfFixture.class").is_file(), "Parent must compile the real PDFBox helper against the candidate CLI first")
            self.assertFalse(bool(os.environ.get("ELTHORIA_PRODUCT_WEB_CLI_JAR")) and bool(os.environ.get("ELTHORIA_PRODUCT_WEB_CLI_BINARY")), "Select one candidate CLI launcher")
            cli_jar = explicit_path("ELTHORIA_PRODUCT_WEB_CLI_JAR") if os.environ.get("ELTHORIA_PRODUCT_WEB_CLI_JAR") else candidate / "lib/kompile-cli.jar"
            self.assertTrue(cli_jar.is_file(), "Candidate CLI JAR is required for config helper")
            self.assertFalse(cli_jar.is_symlink(), "Candidate CLI cannot link to active install")
            self.assertTrue(candidate in cli_jar.resolve().parents, "Candidate CLI must be inside isolated root")
            cli_binary = explicit_path("ELTHORIA_PRODUCT_WEB_CLI_BINARY", executable=True) if os.environ.get("ELTHORIA_PRODUCT_WEB_CLI_BINARY") else None
            if cli_binary:
                self.assertIn(candidate, cli_binary.parents)
            profile = DIST / "share/elthoria/harness/product-chat-policy.json"
            template = profile.parent
            for relative in ("bin/elthoria", "libexec/elthoria-server", "lib/elthoria-app.jar", "lib/elthoria-mcp-server.jar",
                    "share/elthoria/harness/.web/index.html", "share/elthoria/harness/.web/main.js"):
                self.assertTrue((DIST / relative).is_file(), "Build actual Elthoria AOT distribution first: " + relative)
            self.assertTrue(profile.is_file())
            # Generated by source backend fixtures; NOT runtime parity until the
            # separate actual ProductChatPolicy/loader phase succeeds.
            inventory = GAME_ROOT / "elthoria-app/target/test-mcp-catalog.json"
            self.assertTrue(inventory.is_file(), "Parent must generate the exhaustive source catalog first")
            policy = json.loads(profile.read_text())
            self.assertEqual((policy["id"], policy["role"], policy["mcpConfigFile"]), ("elthoria-play", "elthoria-gm", "product-mcp.json"))
            self.assertEqual(set(policy["nativeTools"]), NATIVE_TOOLS)
            self.assertEqual(len(policy["nativeTools"]), 18)
            self.assertEqual(policy["nativeActionPolicy"], "elthoria.content.v1")
            # Source product-chat-policy.json stays channel-free; build-dist.sh injects `channels`
            # from product-chat-channels.json when the targeted Kompile supports product channels.
            self.assertNotIn("channels", policy)
            artifacts = {"cli": cli_jar, "web": web_jar, "elthoria": DIST / "lib/elthoria-app.jar",
                "elthoriaMcp": DIST / "lib/elthoria-mcp-server.jar", "mcpConfiguration": template / "product-mcp.json",
                "gmRole": template / ".kompile/roles/elthoria-gm.md",
                "panels": template / ".web/main.js", "profile": profile}
            before = {name: sha256(path) for name, path in artifacts.items()}
            receipt["artifactSha256"] = before
            disposable_home, workspace, install = root / "home", root / "workspace", root / "elthoria"
            workspace.mkdir(mode=0o700)
            locale = {key: os.environ[key] for key in ("LANG", "LC_ALL", "TZ") if key in os.environ}
            env = _isolated_env(locale, root, disposable_home, candidate, java, workspace)
            env.update({"ELTHORIA_HOME": str(install), "ELTHORIA_INSTALL_DIR": str(install),
                "ELTHORIA_DIST_HOME": str(DIST),
                "ELTHORIA_DATA_DIR": str(install / "data"), "ELTHORIA_RUNTIME_DIR": str(install / "runtime"),
                "ELTHORIA_WORKSPACE": str(workspace), "ELTHORIA_JAVA": str(java),
                "KOMPILE_PROJECT_ROOT": str(workspace), "KOMPILE_MCP_TRUSTED_WORKSPACE": str(workspace),
                "PATH": str(DIST / "bin") + ":/usr/bin:/bin"})
            shutil.copyfile(template / "product-mcp.json", workspace / ".mcp.json")
            (workspace / ".mcp.json").chmod(0o600)
            runtime = install / "runtime"
            runtime.mkdir(parents=True, mode=0o700)
            fd = os.open(runtime / "application.properties", os.O_CREAT | os.O_EXCL | os.O_WRONLY, 0o600)
            with os.fdopen(fd, "w") as sink:
                sink.write("spring.datasource.username=qualification\nspring.datasource.password=" + secrets.token_urlsafe(32) + "\n")
            stage = "owned PDFBox authored two-page input"
            pdf_fixture = subprocess.run([str(java), "-cp", str(classes) + os.pathsep + str(cli_jar),
                "ProductContentPdfFixture", str(workspace)], env=env, cwd=workspace,
                stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, timeout=30)
            receipt["ownedExitCodes"]["pdfFixture"] = pdf_fixture.returncode
            self.assertEqual(pdf_fixture.returncode, 0, "Real PDFBox helper failed; never substitute a downloaded/source PDF")
            self.assertEqual(pdf_fixture.stdout, b"authored-two-page-pdf-ready\n")
            authored_pdf = workspace / "qualification-authored.pdf"
            self.assertTrue(authored_pdf.is_file() and not authored_pdf.is_symlink())
            authored_pdf_sha256 = sha256(authored_pdf)
            receipt["authoredPdf"] = {"sha256": authored_pdf_sha256, "physicalPages": 2,
                "selectedPages": "2-2", "creator": "candidate-cli-PDFBox-test-helper"}
            model = ScriptedModel(pdf_path=str(authored_pdf), pdf_sha256=authored_pdf_sha256).start()
            stage = "canonical project config"
            config = subprocess.run([str(java), "-cp", str(classes) + os.pathsep + str(cli_jar),
                "ProductWebChatConfigSeeder", str(workspace), model.endpoint], env=env, cwd=workspace,
                stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=30)
            receipt["ownedExitCodes"]["configSeeder"] = config.returncode
            self.assertEqual(config.returncode, 0, "Config seeder failed (credential-capable diagnostics suppressed)")
            stage = "serialized actual frozen-loader catalog and STDIO prompt/resource parity"
            catalog_phase(java, classes, cli_jar, workspace, profile, inventory, env, receipt)
            self.assertEqual(model.requests, 0, "Catalog metadata must never invoke a model")
            self.assertEqual({name: sha256(path) for name, path in artifacts.items()}, before)
            cli_property = "-Dkompile.cli.binary=" + str(cli_binary) if cli_binary else "-Dkompile.cli.jar=" + str(cli_jar)
            stage = "candidate web bootstrap"
            web, origin = start_web([java, cli_property, "-Dkompile.chat.handoff.working-directory=" + str(workspace),
                "-Dkompile.chat.handoff.config-scope=project", "-Dkompile.chat.product.profile=" + str(profile),
                "-jar", web_jar, "--server.address=127.0.0.1", "--server.port=0"], env, workspace, receipt)
            descriptor = http(origin, PRODUCT)
            self.assertTrue(descriptor["enabled"])
            self.assertEqual(descriptor["productId"], "elthoria-play")
            self.assertEqual(descriptor["workingDirectory"], str(workspace))
            self.assertEqual(descriptor["agentName"], "role:elthoria-gm")
            receipt["bootstrapRequests"] = {"webReady": model.requests}
            self.assertEqual(model.requests, 0)
            opened = http(origin, PRODUCT + "/session", method="POST", raw=b"")
            metadata = await_idle(origin)
            receipt["bootstrapRequests"]["sessionReady"] = model.requests
            connection = await_connection(origin, receipt)
            child_api = connection.get("apiBaseUrl")
            owners = descendant_owners(web.pid)
            receipt["bootstrapRequests"]["connectionRead"] = model.requests
            http(origin, PRODUCT + "/dashboard")
            metadata = await_idle(origin)
            receipt["bootstrapRequests"]["dashboardRead"] = model.requests
            self.assertEqual(model.requests, 0, "Bootstrap/metadata must not invoke even the scripted model")
            stage = "model-free first close and cooperative reopen"
            # The child needs a brief settle after idle before close so the cooperative
            # EOF shutdown wins the race with the parent signal. This is a test-side
            # tolerance, not a production relaxation: the status must still reach closed.
            time.sleep(2)
            idle_runtime = connection["runtimeId"]
            idle_generation = metadata["generation"]
            idle_owners = owners
            idle_api = child_api
            http(origin, PRODUCT + "/session", method="DELETE")
            close_deadline = time.monotonic() + 15
            while time.monotonic() < close_deadline:
                if http(origin, PRODUCT)["status"] == "closed":
                    break
                time.sleep(0.2)
            self.assertEqual(http(origin, PRODUCT)["status"], "closed", "Idle first close must prove cleanup, not merely acknowledge it")
            self.assertTrue(api_closed(idle_api))
            self.assertTrue(all(not (Path('/proc') / str(pid)).exists() for group in idle_owners.values() for pid in group))
            self.assertEqual(model.requests, 0)
            opened = http(origin, PRODUCT + "/session", method="POST", raw=b"")
            metadata = await_idle(origin)
            connection = await_connection(origin, receipt)
            child_api = connection["apiBaseUrl"]
            owners = descendant_owners(web.pid)
            self.assertNotEqual(metadata["generation"], idle_generation)
            self.assertNotEqual(connection["runtimeId"], idle_runtime)
            self.assertEqual(model.requests, 0, "Close/reopen metadata must not generate")
            receipt["bootstrapRequests"]["idleClosedAndReopened"] = model.requests
            receipt["checks"].append("model-free-first-close-reaped-owned-authority-before-new-generation")
            self.assertEqual(connection["status"], "READY")
            self.assertEqual(connection["lifecycle"], "HARNESS_CHILD")
            self.assertEqual(connection["transport"], "stdio")
            runtime_id = str(uuid.UUID(connection["runtimeId"]))
            child_api = connection["apiBaseUrl"]
            self.assertIn(urlsplit(child_api).hostname, {"127.0.0.1", "::1"})
            owners = descendant_owners(web.pid)
            generation = metadata["generation"]
            session_id = descriptor["chat"]["id"]
            self.assertEqual(opened["chat"]["id"], session_id)
            receipt["checks"].append("bootstrap-and-metadata-zero-model-requests")
            node = shutil.which("node", path=os.environ.get("PATH"))
            self.assertIsNotNone(node, "Existing Node/Playwright required; never installs")
            # Chromium creates AF_UNIX sockets below TMPDIR (108-byte Linux path limit).
            # Keep only owned, ephemeral browser IPC scratch outside the retained evidence root.
            browser_temp = browser_scratch()
            browser_env = {**env, "TMPDIR": browser_temp.name, "ELTHORIA_BROWSER_EXECUTABLE": str(chrome)}
            if os.environ.get("ELTHORIA_PRODUCT_WEB_PLAYWRIGHT_MODULE"):
                browser_env["ELTHORIA_PRODUCT_WEB_PLAYWRIGHT_MODULE"] = str(explicit_path("ELTHORIA_PRODUCT_WEB_PLAYWRIGHT_MODULE", directory=True))
            stage = "production UnifiedChat and AOT panels"
            browser = BrowserProbe([node, str(HERE / "product_web_ui_probe.cjs"), origin], browser_env, root)
            self.assertEqual(browser.ready["fixture"], "production-product-chat")
            def clean_ui(value):
                self.assertEqual(value["pageErrors"], [])
                self.assertEqual(value["forbiddenRequests"], [])
            clean_ui(browser.call("open"))
            self.assertEqual(model.requests, 0)
            def same_runtime():
                current = await_idle(origin)
                self.assertEqual(current["generation"], generation)
                self.assertEqual(http(origin, PRODUCT + "/connection")["runtimeId"], runtime_id)
                self.assertEqual(descendant_owners(web.pid), owners)
            def turn(message):
                wire = browser.call("send", message=message)
                self.assertEqual(set(wire), {"message", "sessionId", "turnId", "agentName", "workingDirectory"})
                self.assertEqual((wire["sessionId"], wire["agentName"], wire["workingDirectory"]),
                    (session_id, "role:elthoria-gm", str(workspace)))
                self.assertRegex(wire["turnId"], r"^[0-9a-f]{32}$")
                trace = browser.call("turn", turnId=wire["turnId"])
                clean_ui(trace)
                self.assertEqual(trace["status"], 200)
                self.assertFalse(model.errors, "Scripted fixture failure: " + str(model.errors[:3]) + " resultShape=" + str(model.last_result_shape))
                self.assertIn("complete", [frame["event"] for frame in trace["frames"]],
                    {key: trace.get(key) for key in ("status", "aborted", "bytes", "hasEventField")})
                starts = [frame["data"] for frame in trace["frames"] if frame["event"] == "start"]
                self.assertEqual(starts[0]["processId"], "harness-product-" + wire["turnId"])
                self.assertIn("tool_result", [frame["event"] for frame in trace["frames"]])
                self.assertFalse(model.errors, "Scripted peer rejected actual protocol: " + str(model.errors))
                same_runtime()
                return wire
            stage = "real agent tools and actual week advance"
            first_wire = turn(SETUP)
            self.assertEqual(model.executed.count("advance_world_week"), 1)
            self.assertEqual(model.results["after"]["week"], model.results["before"]["week"] + 1)
            campaign = model.scope()["campaign_id"]
            simulation = model.scope()["simulation_id"]
            def state():
                return http(child_api, f"/api/world-sim/{simulation}/state", headers={"X-Elthoria-Runtime-Id": runtime_id})
            world_state = state()
            self.assertEqual(world_state["week"], model.results["after"]["week"])
            early_requests = model.requests
            early_replay = http(origin, CHAT + "/stream", method="POST", body=first_wire, headers={"Accept": "text/event-stream"})
            self.assertIn("event:complete", early_replay.replace(" ", ""))
            self.assertEqual(model.requests, early_requests)
            self.assertEqual(model.executed.count("advance_world_week"), 1)
            receipt["checks"].append("real-composer-agent-tool-trace-incremented-typed-world-week-and-retained-replay")
            stage = "live board and automatic inline display"
            turn(BOARD)
            shown = model.results["shownBoard"]["presentation"]
            self.assertEqual(set(shown), {"version", "kind", "data"})
            self.assertEqual((shown["version"], shown["kind"]), (1, "elthoria.tactical-board"))
            self.assertEqual(shown["data"], {"campaignId": campaign, "savedGridId": model.results["saved"]["saved_grid_id"],
                "runtimeId": runtime_id, "observedRevision": model.results["board"]["revision"]})
            requests_before_inline = model.requests
            inline = browser.call("inline_board", observedRevision=shown["data"]["observedRevision"],
                inlineStatusText="Current live board loaded")
            clean_ui(inline)
            self.assertGreater(inline["cells"], 0)
            self.assertIn(runtime_id, inline["scope"])
            self.assertIn(str(shown["data"]["savedGridId"]), inline["boardLabel"])
            self.assertEqual((inline["manualCampaignId"], inline["manualSavedGridId"]), ("", ""), "Inline display must not depend on copied scope inputs")
            self.assertEqual(model.requests, requests_before_inline)
            self.assertEqual(model.executed.count("show_tactical_board"), 1)
            self.assertEqual(state(), world_state, "Displaying a map must not mutate the world")
            clean_ui(browser.call("refresh"))
            restored_inline = browser.call("inline_board", observedRevision=shown["data"]["observedRevision"],
                inlineStatusText="Current live board loaded")
            clean_ui(restored_inline)
            self.assertEqual(restored_inline["identity"], inline["identity"])
            self.assertEqual((restored_inline["manualCampaignId"], restored_inline["manualSavedGridId"]), ("", ""))
            self.assertEqual(model.requests, requests_before_inline, "Reload must recover presentation metadata without another model turn")
            self.assertEqual(model.executed.count("show_tactical_board"), 1)
            self.assertEqual(state(), world_state)
            receipt["inlineBoard"] = {"identity": inline["identity"], "source": inline["source"],
                "cells": inline["cells"], "savedGridId": shown["data"]["savedGridId"], "runtimeId": runtime_id,
                "observedRevision": shown["data"]["observedRevision"], "readOnly": True, "copiedIds": False,
                "canonicalReloadSameIdentity": True, "reloadModelRequests": 0, "showToolExecutions": 1}
            receipt["checks"].append("actual-show-result-rendered-inline-compiled-readonly-board-and-canonical-reload-without-tool-reexecution")
            initiative = model.results["shownInitiative"]["presentation"]
            self.assertEqual((initiative["version"], initiative["kind"]), (1, "elthoria.initiative-tracker"))
            self.assertEqual(initiative["data"]["campaignId"], campaign)
            self.assertIsInstance(initiative["data"]["trackerId"], int)
            self.assertEqual(initiative["data"]["runtimeId"], runtime_id)
            self.assertIsInstance(initiative["data"]["round"], int)
            self.assertIsInstance(initiative["data"]["currentTurn"], int)
            self.assertIsInstance(initiative["data"]["entries"], list)
            self.assertGreater(len(initiative["data"]["entries"]), 0)
            for entry in initiative["data"]["entries"]:
                self.assertIsInstance(entry["name"], str)
                self.assertIsInstance(entry["total"], int)
                self.assertIsInstance(entry["player"], bool)
                self.assertIsInstance(entry["turn"], int)
            receipt["initiativeTracker"] = {"campaignId": campaign, "kind": initiative["kind"],
                "entryCount": len(initiative["data"]["entries"]), "round": initiative["data"]["round"], "readOnly": True}
            receipt["checks"].append("initiative-tracker-presentation-envelope-and-entries-validated")
            inline_init = browser.call("inline_initiative")
            clean_ui(inline_init)
            self.assertGreater(inline_init["entryCount"], 0)
            self.assertIn("Round", inline_init["text"])
            self.assertEqual(inline_init["manualCampaignId"], "")
            receipt["initiativeTracker"]["inlineCardVisible"] = True
            receipt["initiativeTracker"]["inlineEntryCount"] = inline_init["entryCount"]
            stage = "scoped actual native14 metadata and pre-delegate action denials"
            turn(NATIVE)
            self.assertEqual(model.native_surface, NATIVE_TOOLS)
            self.assertEqual(sum(value.get("preDelegateDenied") is True for key, value in model.results.items()
                if key.startswith("nativeDenied")), 7)
            self.assertEqual(http(origin, PRODUCT + "/content-approvals"), [], "Invalid caller authority must not create pending consent")
            receipt["nativeToolSchemaSha256"] = model.native_schema_sha256
            receipt["checks"].append("actual-gm-request-native14-scoped-metadata-and-predelegate-denials")
            receipt["contentExecutionEvidence"] = {
                "safeInHostPdfExecution": "NOT_YET_EXECUTED",
                "templateSdkRouting": "UNCONFIRMED_SEPARATE_WORKER_FIXTURE",
                "knowledgeGraphOverview": "UNCONFIRMED_NO_TRUSTED_EXISTING_GRAPH",
                "lexicalPublication": "NOT_ATTEMPTED_NO_HONEST_INITIALIZED_CORPUS_BASELINE",
                "providerReadinessClaimed": False, "modelQualityClaimed": False,
                "positiveContentExecutionQualified": False,
            }
            stage = "real approval pause, exact human channel and no automatic generation"
            approval_ids = []
            for mode, allow in ((APPROVAL_ALLOW, True), (APPROVAL_DENY, False)):
                requests_before = model.requests
                turn(mode)
                self.assertEqual(model.requests, requests_before + 1,
                    "Approval must pause before the second model request, not merely show an error to the model")
                pending = http(origin, PRODUCT + "/content-approvals")
                self.assertIsInstance(pending, list)
                self.assertEqual(len(pending), 1)
                approval_id = pending[0]["approvalId"]  # Structured host metadata ONLY, never prose.
                self.assertRegex(approval_id, r"^[A-Za-z0-9][A-Za-z0-9_-]{0,127}$")
                self.assertNotIn(approval_id, approval_ids)
                approval_ids.append(approval_id)
                self.assertNotIn("prompt", json.dumps(pending).lower(), "Raw prompt leaked into approval metadata")
                path = PRODUCT + "/content-approvals/" + approval_id
                for escaped in ({"allow": "true"}, {"allow": True, "generation": generation},
                        {"allow": True, "workerId": "caller"}, {"allow": True, "approvalId": approval_id},
                        {"allow": True, "confirmed": True}, {"allow": True, "arguments": {}}):
                    http(origin, path, method="POST", body=escaped, expected=400)
                http(origin, PRODUCT + "/content-approvals/" + uuid.uuid4().hex,
                    method="POST", body={"allow": True}, expected=409)
                self.assertEqual(http(origin, PRODUCT + "/content-approvals"), pending)
                shown = browser.call("approval_pending")
                clean_ui(shown)
                self.assertEqual((shown["approvalId"], shown["count"]), (approval_id, 1))
                decision = browser.call("approval_resolve", approvalId=approval_id, allow=allow)
                clean_ui(decision)
                self.assertTrue(decision["ok"])
                self.assertEqual(decision["allow"], allow)
                self.assertEqual(decision["generationPosts"], shown["generationPosts"])
                self.assertEqual(http(origin, PRODUCT + "/content-approvals"), [])
                http(origin, path, method="POST", body={"allow": allow}, expected=409)
                same_runtime()
                self.assertEqual(model.requests, requests_before + 1, "A human approval or metadata read auto-resumed generation")
                self.assertFalse(model.errors)
            turn(APPROVAL_AUDIT)  # Genuine composer turn; no approved request is resubmitted.
            self.assertTrue(all(batch.get("balanced") for batch in model.approval_batches))
            self.assertEqual(len(model.approval_batches), 2)
            self.assertTrue(model.results["deniedConsentReplay"]["preDelegateDenied"])
            self.assertEqual(state()["week"], world_state["week"])
            receipt["checks"].append("actual-host-approve-deny-pause-no-autogeneration-balanced-noeffect-batches")
            stage = "positive content: explicit source/profile/plan with unknown model readiness"
            content_world_before = state()
            self.assertEqual(content_world_before, world_state)
            def full_game_projection():
                # All are real read-only APIs on the captured MCP-owned child.
                # No SQLite reads, offline seeding, export files or fake domain API.
                headers = {"X-Elthoria-Runtime-Id": runtime_id}
                return {name: http(child_api, path, headers=headers) for name, path in {
                    "games": "/api/games", "worldEntities": "/api/world-state",
                    "allTenMechanicFamilies": "/api/import-export/archive",
                    "board": f"/api/tactical-boards/{model.results['saved']['saved_grid_id']}?campaignId={campaign}",
                }.items()}
            content_game_before = full_game_projection()
            self.assertEqual(model.parser_requests, 0)
            turn(CONTENT_PREPARE + "\n" + json.dumps({"path": str(authored_pdf),
                "rights": "test-authored; explicit private qualification scope", "visibility": "gm_only",
                "scope": "private qualification workspace only; library draft, never auto-import gameplay",
                "provider": "custom", "model": PARSER_MODEL, "operation": "pdf", "physicalPages": 2,
                "selectedPages": "2-2", "maxPages": 1, "maxResponseChars": 16000, "timeoutMinutes": 1}))
            self.assertEqual(model.parser_requests, 0, "Saving profiles/plans or validation must not transmit PDF pages")
            self.assertTrue(model.results["contentForgedCreate"]["preDelegateDenied"])
            self.assertEqual(http(origin, PRODUCT + "/content-approvals"), [])
            plan = model.results["contentPlan"]["plan"]
            denied_plan = model.results["contentDeniedPlan"]["plan"]
            registered_pdf = Path(plan["pipelineInput"]["filePath"])
            self.assertEqual(registered_pdf, workspace / "data/content/sources" / plan["sourceId"] / "1/original.pdf")
            self.assertTrue(registered_pdf.is_file() and not registered_pdf.is_symlink())
            self.assertEqual(sha256(registered_pdf), authored_pdf_sha256)
            self.assertEqual(sha256(authored_pdf), authored_pdf_sha256)
            self.assertNotEqual(plan["planId"], denied_plan["planId"])
            def pipeline_artifacts():
                directory = workspace / "data/pipelines"
                return {str(path.relative_to(directory)): sha256(path) for path in directory.rglob("*") if path.is_file()}
            def content_consent(mode, *, allow, expected_kind, selected_plan):
                requests_before = model.requests
                parser_before = model.parser_requests
                gm_before = model.gm_requests
                files_before = pipeline_artifacts()
                turn(mode)
                self.assertEqual(model.gm_requests, gm_before + 1, "Approval did not pause before another peer request")
                self.assertEqual(model.requests, requests_before + 1)
                self.assertEqual(model.parser_requests, parser_before)
                self.assertEqual(pipeline_artifacts(), files_before, "CREATE/RUN changed managed artifacts before grant")
                self.assertEqual(state(), content_world_before)
                pending = http(origin, PRODUCT + "/content-approvals")
                self.assertEqual(len(pending), 1)
                record = pending[0]
                approval_id = record["approvalId"]
                self.assertRegex(approval_id, r"^[A-Za-z0-9][A-Za-z0-9_-]{0,127}$")
                self.assertNotIn(approval_id, approval_ids)
                approval_ids.append(approval_id)
                display = {"tool": "pipeline", "kind": expected_kind, "provider": "custom", "model": PARSER_MODEL,
                    "operation": "pdf", "source": selected_plan["sourceId"], "pages": "2-2",
                    "maxPages": 1, "maxResponseChars": 16000, "timeoutMinutes": 1}
                for key, value in display.items():
                    self.assertEqual(record["display"][key], value)
                for key in ("sourceRevision", "profileRevision"):
                    self.assertEqual(record["display"][key], 1)
                self.assertEqual(record["display"]["sourceSha256"], authored_pdf_sha256)
                self.assertEqual(record["display"]["profile"], selected_plan["profileId"])
                self.assertRegex(record["display"]["requestDigest"], r"^[0-9a-f]{64}$")
                self.assertNotIn("prompt", json.dumps(pending).lower())
                path = PRODUCT + "/content-approvals/" + approval_id
                for escaped in ({"allow": "true"}, {"allow": True, "generation": generation},
                        {"allow": True, "confirmed": True}, {"allow": True, "approvalId": approval_id},
                        {"allow": True, "arguments": model.results["contentPlan"]["pipelineRun"]}):
                    http(origin, path, method="POST", body=escaped, expected=400)
                http(origin, PRODUCT + "/content-approvals/" + uuid.uuid4().hex,
                    method="POST", body={"allow": True}, expected=409)
                self.assertEqual(http(origin, PRODUCT + "/content-approvals"), pending)
                shown = browser.call("approval_pending", expectedDisplay=display)
                clean_ui(shown)
                self.assertEqual(shown["approvalId"], approval_id)
                self.assertTrue(shown["displayVerified"], "Real UI failed to display the exact content authority")
                decision = browser.call("approval_resolve", approvalId=approval_id, allow=allow)
                clean_ui(decision)
                self.assertEqual((decision["ok"], decision["allow"]), (True, allow))
                self.assertEqual(decision["generationPosts"], shown["generationPosts"])
                self.assertEqual(http(origin, PRODUCT + "/content-approvals"), [])
                http(origin, path, method="POST", body={"allow": allow}, expected=409)
                self.assertEqual((model.requests, model.parser_requests), (requests_before + 1, parser_before),
                    "Approve/Deny POST or metadata started model execution")
                self.assertEqual(pipeline_artifacts(), files_before, "Human decision executed CREATE/RUN without a new user turn")
                self.assertEqual(state(), content_world_before)
                return {"approvalId": approval_id, "kind": expected_kind, "allowed": allow,
                    "requestDigest": record["display"]["requestDigest"], "visibleAuthorityVerified": True,
                    "approvalPostModelRequests": 0}
            content_approvals = []
            content_approvals.append(content_consent(CONTENT_DENY, allow=False,
                expected_kind="CONTENT_CREATE", selected_plan=denied_plan))
            turn(CONTENT_DENIED_RESUME)
            self.assertEqual(model.results["contentDeniedCreate"]["code"], "NATIVE_APPROVAL_DENIED")
            self.assertEqual(model.results["contentPipelinesDenied"], model.results["contentPipelinesBefore"])
            self.assertEqual(model.parser_requests, 0)
            content_approvals.append(content_consent(CONTENT_CREATE, allow=True,
                expected_kind="CONTENT_CREATE", selected_plan=plan))
            turn(CONTENT_CREATE_RESUME)
            self.assertEqual(model.results["contentManaged"]["definitionVersion"], 1)
            self.assertTrue(model.results["contentForgedRun"]["preDelegateDenied"])
            self.assertEqual(model.parser_requests, 0, "CREATE must not run a model")
            self.assertEqual(http(origin, PRODUCT + "/content-approvals"), [])
            content_approvals.append(content_consent(CONTENT_RUN, allow=True,
                expected_kind="CONTENT_RUN", selected_plan=plan))
            # This flag ONLY asserts fixture ordering; it is not a host permission or receipt.
            model.parser_authorized = True
            turn(CONTENT_RUN_RESUME)
            self.assertEqual(model.parser_requests, 1)
            self.assertEqual(model.metadata_requests, 0, "Fixture never declares or performs live model discovery")
            terminal = model.results["contentTerminal"]
            self.assertEqual((terminal["terminal"], terminal["status"]), (True, "COMPLETED"))
            self.assertEqual(terminal["output"]["text"], parser_reply())
            self.assertGreater(len(terminal["output"]["text"]), 4096)
            self.assertNotEqual(terminal.get("streaming", {}).get("outputPreview"), terminal["output"]["text"])
            captured = model.results["contentCapture"]
            self.assertFalse(captured["executionVerified"], "Library deliberately does not authenticate caller observations")
            self.assertEqual(model.results["contentRecord"]["state"], "draft")
            self.assertEqual(model.results["contentRevisions"], [1])
            self.assertEqual(len(model.results["contentLibraryAfter"]), 1)
            raw_ref = workspace / captured["rawOutputRef"]
            self.assertIn(workspace, raw_ref.resolve(strict=True).parents)
            self.assertEqual(raw_ref.read_text(), terminal["output"]["text"])
            self.assertEqual(sha256(raw_ref), captured["rawSha256"])
            # Cache replay is deliberate and exact; polling NEVER resubmits a run.
            content_replay_wire = turn(CONTENT_REPLAY)
            self.assertEqual(model.parser_requests, 1, "Exact approved RUN was executed twice instead of cached")
            self.assertEqual(full_game_projection(), content_game_before,
                "Content draft capture changed full game/mechanics/board/world-entity projections")
            self.assertEqual(model.results["contentRunReplay"]["runId"], terminal["runId"])
            self.assertEqual(model.results["contentVersionsReplay"], model.results["contentVersions"])
            self.assertEqual(state(), content_world_before)
            self.assertEqual(model.executed.count("advance_world_week"), 1)
            self.assertEqual(len(model.content_pauses), 3)
            self.assertEqual([pause["approvalId"] for pause in model.content_pauses],
                [record["approvalId"] for record in content_approvals])
            receipt["contentExecutionEvidence"].update({"safeInHostPdfExecution": "ACTUAL_JAR_PDFBOX_OPENAI_CHAT_PROTOCOL_FIXTURE",
                "positiveContentExecutionQualified": True, "sourceId": plan["sourceId"], "sourceRevision": plan["sourceRevision"],
                "sourceSha256": plan["sourceSha256"], "profileId": plan["profileId"], "profileRevision": plan["profileRevision"],
                "profileSha256": plan["profileSha256"], "planId": plan["planId"], "planDigest": plan["digest"],
                "runId": terminal["runId"], "pipelineStatus": terminal["status"], "rawSha256": captured["rawSha256"],
                "recordId": model.content_record()["recordId"], "recordRevision": 1, "recordState": "draft",
                "libraryExecutionVerified": captured["executionVerified"], "reviewAcceptInvoked": False,
                "playableImportInvoked": False, "parserProtocolRequests": model.parser_requests,
                "parserRequestShapes": model.parser_shapes, "approvals": content_approvals,
                "protocolFixtureLimits": {"contextWindowTokens": 262144, "maxOutputTokens": 4096,
                    "parserRequests": 1, "selectedPages": 1, "maxResponseChars": 16000},
                "protocolFixtureOnly": True, "nativeImagePdfQualified": False,
                "completeOutputNotPreview": True, "fullWorldSnapshotUnchanged": True,
                "gameDetailsAndJournalUnchanged": True, "fullGameProjectionUnchanged": True,
                "gameProjectionSha256": hashlib.sha256(json.dumps(content_game_before,
                    sort_keys=True, separators=(",", ":")).encode()).hexdigest()})
            receipt["checks"].append("actual-ui-granted-create-run-owned-status-complete-pdf-envelope-real-mcp-draft-capture")
            saved_grid = model.results["saved"]["saved_grid_id"]
            basis = f"?campaignId={campaign}"
            routes = {"board": f"/api/tactical-boards/{saved_grid}" + basis,
                "candidates": f"/api/world-sim/{simulation}/story-candidates" + basis + "&limit=12",
                "decisions": f"/api/world-sim/{simulation}/decision-workbench" + basis}
            expected_reads = {"board": model.results["board"],
                "candidates": model.results["candidates"].get("candidateSet", model.results["candidates"]),
                "decisions": model.results["decisions"]}
            proxy_base = PRODUCT + "/domain/" + runtime_id
            for name, route in routes.items():
                self.assertEqual(http(origin, proxy_base + route), expected_reads[name])
                self.assertEqual(http(child_api, route, headers={"X-Elthoria-Runtime-Id": runtime_id}), expected_reads[name])
            self.assertTrue(model.results["deniedNative"]["denied"])
            self.assertTrue(all(model.results[label]["denied"] for label in ("deniedWrite", "deniedEdit", "deniedTask", "deniedProcess")))
            self.assertFalse((workspace / "qualification-never-write.txt").exists(), "Forbidden native file escape reached a delegate")
            wrong_runtime = str(uuid.uuid4())
            http(origin, PRODUCT + "/domain/" + wrong_runtime + routes["board"], expected=409)
            http(child_api, routes["board"], headers={"X-Elthoria-Runtime-Id": wrong_runtime}, expected=409)
            inspected = browser.call("inspect", campaignId=campaign, simulationId=simulation, savedGridId=saved_grid)
            clean_ui(inspected)
            self.assertGreater(inspected["cells"], 0)
            self.assertIn(runtime_id, inspected["scope"])
            self.assertIn("GM projection", inspected["boardLabel"])
            def route_key(value):
                url = urlsplit(value)
                return url.path, tuple(sorted(parse_qsl(url.query)))
            for name, route in routes.items():
                self.assertTrue(any(route_key(read["path"]) == route_key(proxy_base + route)
                    and read["status"] == 200 and read["body"] == expected_reads[name]
                    for read in inspected["domainReads"]), "Actual AOT panels did not consume captured child's typed snapshot")
            receipt["checks"].append("board-candidates-decisions-mcp-http-and-aot-panels-same-child")
            stage = "refresh, replay, escape rejection, and idle persistence"
            requests_before = model.requests
            clean_ui(browser.call("refresh"))
            same_runtime()
            self.assertEqual(model.requests, requests_before)
            self.assertEqual(state(), world_state)
            # Production retains eight SSE payloads, but never forgets consumed turn IDs.
            # This longer scenario intentionally exceeds that cache; prove both contracts.
            self.assertGreater(len(model.turns), 8)
            http(origin, CHAT + "/stream", method="POST", body=first_wire,
                headers={"Accept": "text/event-stream"}, expected=409)
            replay = http(origin, CHAT + "/stream", method="POST", body=content_replay_wire, headers={"Accept": "text/event-stream"})
            self.assertIn("event:complete", replay.replace(" ", ""))
            self.assertEqual(model.parser_requests, 1)
            self.assertEqual(model.requests, requests_before, "Retired or retained request executed a second model turn")
            self.assertEqual(model.executed.count("advance_world_week"), 1)
            for field, value in (("agentName", "role:coder"), ("workingDirectory", str(root)),
                    ("skipPermissions", True), ("agentArgs", ["--native"]), ("provider", "openai"),
                    ("systemPromptOverride", "escape"), ("tool", "bash")):
                invalid = {**first_wire, "turnId": uuid.uuid4().hex, field: value}
                http(origin, CHAT + "/stream", method="POST", body=invalid, expected=400)
            self.assertEqual(model.requests, requests_before)
            turn(READ)
            self.assertEqual(model.results["persisted"]["week"], world_state["week"])
            self.assertEqual(state(), world_state)
            receipt["checks"].append("refresh-reconnect-dedup-idle-second-turn-and-browser-policy-denials")
            stage = "Stop generation without closing play"
            holding = browser.call("send", message=HOLD)
            self.assertTrue(model.hold_started.wait(30), "Scripted generation never reached cancellable stream")
            busy_wire = {**holding, "turnId": uuid.uuid4().hex, "message": READ}
            http(origin, CHAT + "/stream", method="POST", body=busy_wire, headers={"Accept": "text/event-stream"}, expected=409)
            reconnected = browser.call("refresh", runId="harness-product-" + holding["turnId"])
            clean_ui(reconnected)
            self.assertTrue(any(path.endswith("/harness-product-" + holding["turnId"])
                for path in reconnected["reconnects"]), "Reload did not reattach real SSE run")
            self.assertEqual(descendant_owners(web.pid), owners)
            clean_ui(browser.call("stop"))
            same_runtime()
            self.assertEqual(state(), world_state)
            self.assertEqual(model.executed.count("advance_world_week"), 1)
            receipt["checks"].append("busy-no-queue-reconnect-and-stop-kept-play-session-alive")
            stage = "explicit play close"
            clean_ui(browser.call("close_session"))
            self.assertEqual(http(origin, PRODUCT)["status"], "closed")
            self.assertTrue(api_closed(child_api), "Closed play still owns child API")
            self.assertTrue(all(not (Path('/proc') / str(pid)).exists() for group in owners.values() for pid in group), "Indirect CLI/MCP owner not reaped")
            self.assertFalse(model.errors)
            self.assertEqual({name: sha256(path) for name, path in artifacts.items()}, before)
            receipt["runtimeId"] = runtime_id
            receipt["indirectOwnersReaped"] = True
            receipt["indirectOwnerExitCodesExposed"] = False
            receipt["checks"].append("explicit-close-reaped-cli-and-mcp-child-and-api-closed")
            success = True
        except Exception as error:
            receipt["failure"] = {"stage": stage, "type": type(error).__name__}
            raise
        finally:
            def record_closed(key, endpoint):
                try:
                    receipt[key] = api_closed(endpoint)
                except Exception as error:
                    receipt[key] = False
                    receipt["cleanupErrors"].append(key + ":" + type(error).__name__)
            if origin:
                try:
                    http(origin, PRODUCT + "/session", method="DELETE")
                    receipt["sessionClosed"] = http(origin, PRODUCT)["status"] == "closed"
                except Exception as error:
                    receipt["cleanupErrors"].append("session-close:" + type(error).__name__)
            if child_api:
                record_closed("childApiClosed", child_api)
            if browser:
                try:
                    browser.close()
                    receipt["ownedExitCodes"]["browser"] = browser.process.returncode
                    if browser.process.returncode != 0:
                        receipt["cleanupErrors"].append("browser-nonzero-exit")
                except Exception as error:
                    receipt["cleanupErrors"].append("browser-close:" + type(error).__name__)
            if web:
                try:
                    web.terminate()
                    code = web.wait(timeout=30)
                    receipt["ownedExitCodes"]["web"] = code
                    if code not in (0, 128 + signal.SIGTERM, -signal.SIGTERM):
                        receipt["cleanupErrors"].append("web-nonzero-exit")
                except Exception as error:
                    receipt["cleanupErrors"].append("web-close:" + type(error).__name__)
                    try:
                        _terminate_process_group(web)
                    except Exception as reap_error:
                        receipt["cleanupErrors"].append("web-reap:" + type(reap_error).__name__)
                    receipt["ownedExitCodes"]["web"] = web.returncode
                if not success:
                    try:
                        _terminate_process_group(web)
                    except Exception as reap_error:
                        receipt["cleanupErrors"].append("web-group-reap:" + type(reap_error).__name__)
                if origin:
                    record_closed("webApiClosed", origin)
                if child_api:
                    record_closed("childApiClosed", child_api)
            if model:
                try:
                    model.close()
                except Exception as error:
                    receipt["cleanupErrors"].append("model-close:" + type(error).__name__)
                receipt["scriptedProtocolRequests"] = model.requests
                receipt["scriptedGmProtocolRequests"] = model.gm_requests
                receipt["scriptedParserProtocolRequests"] = model.parser_requests
                receipt["scriptedModelMetadataRequests"] = model.metadata_requests
                receipt["scriptedProtocolErrors"] = len(model.errors)
                receipt["lastToolResultShape"] = model.last_result_shape
                receipt["scriptedRequestShapes"] = model.probes
                record_closed("scriptedModelApiClosed", model.endpoint)
            if browser_temp:
                try:
                    browser_temp.cleanup()
                except Exception as error:
                    receipt["cleanupErrors"].append("browser-temp:" + type(error).__name__)
            receipt["passed"] = bool(success and not receipt["cleanupErrors"] and receipt.get("sessionClosed")
                and receipt.get("childApiClosed") and receipt.get("webApiClosed")
                and receipt.get("scriptedModelApiClosed") and receipt.get("scriptedProtocolErrors") == 0)
            receipt["status"] = "PASSED" if receipt["passed"] else "FAILED"
            private_json(root / "receipt.json", receipt)
            if success:
                self.assertTrue(receipt["passed"], "Cleanup qualification failed; inspect private receipt")


if __name__ == "__main__":
    unittest.main()

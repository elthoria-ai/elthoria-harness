#!/usr/bin/env python3
"""Opt-in smoke test for the installed CLI's offline CHAT_MODEL MCP contract.

Run explicitly after deploying a fresh installed CLI (no build/install/network/auth/model
invocation):

    ELTHORIA_RUN_INSTALLED_CHAT_CONTRACT_TEST=1 \
      python3 -m unittest tools.release.test_installed_chat_contract -v

The test uses a disposable HOME and workspace, then starts the installed ``kompile``
launcher through its MCP stdio transport.  The explicit ``chat:codex`` capability probe
is metadata-only (``live=false``); it must not contact a provider or run inference.
"""
from __future__ import annotations

import os
import tempfile
import unittest
from pathlib import Path

try:
    from tools.release.test_external_harness import (
        McpClient,
        _installed_kompile,
        _isolated_env,
        _java,
        _json,
        _text,
    )
except ModuleNotFoundError:  # Direct invocation from tools/release.
    from test_external_harness import McpClient, _installed_kompile, _isolated_env, _java, _json, _text


OPT_IN = "ELTHORIA_RUN_INSTALLED_CHAT_CONTRACT_TEST"
MCP_TIMEOUT_SECONDS = 60.0
CHAT_MODEL = "offline-contract-model"


@unittest.skipUnless(os.environ.get(OPT_IN) == "1", f"set {OPT_IN}=1 to run the installed chat contract")
class InstalledChatContractTest(unittest.TestCase):
    def test_installed_cli_accepts_standalone_chat_and_offline_probe(self) -> None:
        if os.name != "posix":
            self.skipTest("the installed Kompile launcher is POSIX-only")

        original = dict(os.environ)
        kompile, kompile_root = _installed_kompile(original)
        java = _java(original)

        with tempfile.TemporaryDirectory(prefix="elthoria-installed-chat-contract-") as temporary:
            root = Path(temporary)
            outside = root / "outside-repository"
            workspace = root / "workspace"
            outside.mkdir()
            workspace.mkdir()
            env = _isolated_env(original, root, root / "home", kompile_root, java, workspace)
            env["KOMPILE_MCP_TRUSTED_WORKSPACE"] = str(workspace)
            command = [
                str(kompile),
                "mcp-stdio",
                "--work-dir",
                str(workspace),
                "--profile",
                "full",
                "--schema-level",
                "compact",
            ]
            client: McpClient | None = None
            failure: Exception | None = None
            try:
                client = McpClient(
                    command,
                    env,
                    outside,
                    root / "mcp-stderr.log",
                    MCP_TIMEOUT_SECONDS,
                )
                try:
                    client.initialize()
                    missing = sorted({"pipeline", "knowledge_graph"} - client.tools())
                    if missing:
                        raise AssertionError("installed MCP is missing required tools: " + ", ".join(missing))

                    validated_result = client.call(
                        "pipeline",
                        {
                            "action": "validate",
                            "definition": {
                                "pipelineId": "offline-chat-contract",
                                "kind": "LLM",
                                "topology": "SEQUENCE",
                                "processor": {
                                    "type": "CHAT_MODEL",
                                    "provider": "codex",
                                    "modelId": CHAT_MODEL,
                                },
                            },
                        },
                    )
                    validated = _json(validated_result)
                    self.assertTrue(validated.get("valid"), _text(validated_result))

                    probe_result = client.call(
                        "knowledge_graph",
                        {
                            "action": "capability_probe",
                            "model_provider": "chat:codex",
                            "model_name": CHAT_MODEL,
                            "live": False,
                        },
                    )
                    probe = _json(probe_result)
                    # These are the metadata-only NativeChatModels.preview() contract.
                    # Readiness is deliberately not treated as a smoke-test success signal.
                    self.assertEqual("openai-codex", probe.get("provider"), probe)
                    self.assertEqual(CHAT_MODEL, probe.get("model"), probe)
                    self.assertFalse(probe.get("live"), probe)
                    self.assertEqual("NOT_PROBED", probe.get("probeStatus"), probe)
                    self.assertEqual("NOT_CHECKED", probe.get("authentication"), probe)
                    self.assertEqual("UNKNOWN", probe.get("readiness"), probe)
                except Exception as error:
                    failure = error
            finally:
                if client is not None:
                    client.close()

            if failure is not None:
                diagnostics = client.diagnostics() if client is not None else ""
                self.fail(f"installed chat contract failed: {failure}\n{diagnostics}")


if __name__ == "__main__":
    unittest.main()

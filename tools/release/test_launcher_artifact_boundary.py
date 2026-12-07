"""Run the real launcher with isolated artifact fixtures and a non-JVM Java stub."""
import json
import os
from pathlib import Path
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[2]
LAUNCHER = ROOT / "elthoria-mcp-server/start-mcp-server.sh"


class LauncherArtifactBoundaryTest(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory(prefix="elthoria-artifact-boundary-")
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)
        self.capture = self.root / "java-arguments.json"
        self.java = self.root / "java-stub"
        self.java.write_text(
            '#!/usr/bin/env python3\n'
            'import json, os, pathlib, sys\n'
            'pathlib.Path(os.environ["JAVA_CAPTURE"]).write_text(json.dumps('
            '{"argv": sys.argv[1:], "cwd": os.getcwd()}))\n')
        self.java.chmod(0o755)
        self.server = self.root / "launcher.jar"
        self.server.touch()
        self.libs = self.root / "fresh libraries"
        self.libs.mkdir()
        self.env = {key: value for key, value in os.environ.items() if not key.startswith("ELTHORIA_")}
        self.env.update({
            "ELTHORIA_JAVA": str(self.java), "JAVA_CAPTURE": str(self.capture),
            "ELTHORIA_HOME": str(self.root / "home"),
            "ELTHORIA_SERVER_JAR": str(self.server), "ELTHORIA_LIBS": str(self.libs),
            "MAVEN_REPO_LOCAL": str(self.root / "maven repository"), "ELTHORIA_GAME_VERSION": "9.9-SNAPSHOT",
        })

    def run_launcher(self, path=LAUNCHER):
        return subprocess.run(["bash", str(path), "--transport", "stdio"],
                              cwd=self.root, env=self.env, text=True, capture_output=True, timeout=10)

    def arguments(self):
        captured = json.loads(self.capture.read_text())
        self.assertEqual(str((self.root / "home/runtime").resolve()), captured["cwd"])
        arguments = captured["argv"]
        self.assertIn("ai.elthoria.mcp.server.StandaloneMcpServerApplication", arguments)
        self.assertIn("--server.port=0", arguments)
        return arguments

    def test_selects_requested_installed_artifact_without_game_checkout(self):
        repository = Path(self.env["MAVEN_REPO_LOCAL"])
        game = repository / "org/example/campaign-builder/9.9-SNAPSHOT/campaign-builder-9.9-SNAPSHOT.jar"
        game.parent.mkdir(parents=True)
        game.touch()
        result = self.run_launcher()
        self.assertEqual(0, result.returncode, result.stderr)
        arguments = self.arguments()
        self.assertEqual(f"{self.server}:{self.libs}/*:{game}", arguments[arguments.index("-cp") + 1])
        self.assertNotIn("elthoria-game/", arguments[arguments.index("-cp") + 1])

    def test_explicit_app_override_precedes_missing_installed_artifact(self):
        game = self.root / "explicit game artifact.jar"
        game.touch()
        self.env["ELTHORIA_APP_JAR"] = str(game)
        result = self.run_launcher()
        self.assertEqual(0, result.returncode, result.stderr)
        arguments = self.arguments()
        self.assertEqual(f"{self.server}:{self.libs}/*:{game}", arguments[arguments.index("-cp") + 1])

    def test_missing_artifact_fails_before_java_without_source_fallback(self):
        result = self.run_launcher()
        self.assertEqual(1, result.returncode)
        self.assertIn("no game checkout is searched", result.stderr)
        self.assertIn("campaign-builder-9.9-SNAPSHOT.jar", result.stderr)
        self.assertFalse(self.capture.exists())
        self.assertFalse((self.root / "home/runtime").exists())

    def test_packaged_layout_keeps_bundled_game_and_dependency_precedence(self):
        distribution = self.root / "packaged distribution"
        script = distribution / "libexec/elthoria-server"
        script.parent.mkdir(parents=True)
        script.write_bytes(LAUNCHER.read_bytes())
        bundled = distribution / "lib"
        bundled.mkdir()
        (bundled / "elthoria-mcp-server.jar").touch()
        (bundled / "elthoria-app.jar").touch()
        (bundled / "deps").mkdir()
        self.env.pop("ELTHORIA_SERVER_JAR")
        self.env.pop("ELTHORIA_LIBS")
        result = self.run_launcher(script)
        self.assertEqual(0, result.returncode, result.stderr)
        arguments = self.arguments()
        self.assertEqual(f"{bundled}/elthoria-mcp-server.jar:{bundled}/deps/*:{bundled}/elthoria-app.jar",
                         arguments[arguments.index("-cp") + 1])

    def test_self_contained_tabletop_runtime_launches_without_game_jar(self):
        (self.libs / "elthoria-tabletop-runtime-1.0-SNAPSHOT.jar").touch()
        result = self.run_launcher()
        self.assertEqual(0, result.returncode, result.stderr)
        arguments = self.arguments()
        self.assertEqual(f"{self.server}:{self.libs}/*", arguments[arguments.index("-cp") + 1])


if __name__ == "__main__":
    unittest.main()

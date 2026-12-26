#!/usr/bin/env python3
"""Opt-in acceptance checks for installing and running the real Elthoria distribution.

The ordinary release-tool suite intentionally does not start a packaged server or
copy a distribution.  Enable this check only after a parent-owned build has
produced ``elthoria-mcp-server/target/elthoria`` and an existing Kompile install is
available::

    ELTHORIA_RUN_INSTALLED_DISTRIBUTION_TEST=1 \
      python3 -m unittest tools.release.test_installed_distribution

``ELTHORIA_INSTALL_TEST_DIST`` selects another existing distribution.  The
Kompile root is read-only from this test's perspective and is selected with
``ELTHORIA_INSTALL_TEST_KOMPILE_DIR`` (or the pre-existing
``KOMPILE_INSTALL_DIR``); otherwise it is captured from the original
``$HOME/.kompile`` before the child environment is isolated.  All Elthoria
state, HOME, XDG directories, and temporary smoke-test data live below one
TemporaryDirectory.  This test never uses providers, credentials, or a real
user installation.
"""
from __future__ import annotations

import math
import os
import signal
import subprocess
import tempfile
import unittest
from dataclasses import dataclass
from pathlib import Path
from typing import Sequence


HERE = Path(__file__).resolve().parent
REPO_ROOT = HERE.parents[1]
ELTHORIA_ROOT = REPO_ROOT / "elthoria-mcp-server"
DEFAULT_DIST = ELTHORIA_ROOT / "target" / "elthoria"
INSTALL_SCRIPT = ELTHORIA_ROOT / "install.sh"
SMOKE_SCRIPT = ELTHORIA_ROOT / "stdio-smoke.sh"
OPT_IN = "ELTHORIA_RUN_INSTALLED_DISTRIBUTION_TEST"
DIST_ENV = "ELTHORIA_INSTALL_TEST_DIST"
KOMPILE_ENV = "ELTHORIA_INSTALL_TEST_KOMPILE_DIR"
TIMEOUT_ENV = "ELTHORIA_INSTALL_TEST_TIMEOUT_SECONDS"
DEFAULT_TIMEOUT_SECONDS = 600.0
MAX_TIMEOUT_SECONDS = 1800.0
MAX_DIAGNOSTIC_BYTES = 64 * 1024
MAX_SMALL_FILE_BYTES = 4096

REQUIRED_DISTRIBUTION_FILES = (
    "bin/elthoria",
    "lib/elthoria-mcp-server.jar",
    "lib/elthoria-app.jar",
    "libexec/elthoria-server",
    "share/elthoria/VERSION",
    "share/elthoria/harness/.mcp.json",
    "share/elthoria/harness/.kompile/roles/elthoria-gm.md",
    "share/elthoria/harness/.kompile/skills/elthoria-play.md",
    "share/elthoria/harness/.kompile/skills/elthoria-turn.md",
    "share/elthoria/harness/.kompile/skills/elthoria-recap.md",
    "share/elthoria/harness/.kompile/skills/elthoria-rules.md",
    "share/elthoria/harness/.kompile/skills/elthoria-board-watch.md",
    "share/elthoria/harness/.kompile/agents/elthoria-discord-gm.md",
    "share/elthoria/harness/AGENTS.md",
)

JAVA_CONFIGURATION_KEYS = frozenset(
    {
        "JAVA_TOOL_OPTIONS",
        "JDK_JAVA_OPTIONS",
        "_JAVA_OPTIONS",
        "JAVA_OPTS",
        "MAVEN_OPTS",
        "GRADLE_OPTS",
        "JAVA_HOME",
        "KOMPILE_JAVA",
    }
)
TRUST_OVERRIDE_KEYS = frozenset(
    {
        "KOMPILE_INSTALL_DIR",
        "KOMPILE_MCP_TRUSTED_WORKSPACE",
    }
)


@dataclass(frozen=True)
class CommandResult:
    returncode: int
    output: str
    timed_out: bool = False


def _configured_path(variable: str, default: Path) -> Path:
    value = os.environ.get(variable)
    return (Path(value).expanduser() if value else default).resolve()


def _read_small_text(path: Path, label: str) -> str:
    if path.is_symlink() or not path.is_file():
        raise AssertionError(f"{label} is missing or is not a regular file: {path}")
    if path.stat().st_size > MAX_SMALL_FILE_BYTES:
        raise AssertionError(f"{label} exceeds the bounded read limit: {path}")
    try:
        return path.read_text(encoding="utf-8")
    except (OSError, UnicodeError) as error:
        raise AssertionError(f"{label} cannot be read: {path}") from error


def _diagnostic(output: str) -> str:
    if len(output) <= MAX_DIAGNOSTIC_BYTES:
        return output
    return "[command output truncated; showing the tail]\n" + output[-MAX_DIAGNOSTIC_BYTES:]


def _terminate_process_group(process: subprocess.Popen[bytes]) -> None:
    """Terminate only the timed-out command and its own process group."""
    if os.name == "posix":
        try:
            os.killpg(process.pid, signal.SIGTERM)
        except ProcessLookupError:
            pass
        try:
            process.wait(timeout=5)
        except subprocess.TimeoutExpired:
            pass
        try:
            os.killpg(process.pid, signal.SIGKILL)
        except ProcessLookupError:
            pass
        try:
            process.wait(timeout=5)
        except subprocess.TimeoutExpired:
            process.kill()
            process.wait(timeout=5)
        return

    process.terminate()
    try:
        process.wait(timeout=5)
    except subprocess.TimeoutExpired:
        process.kill()
        process.wait(timeout=5)


def _run_bounded(command: Sequence[str], environment: dict[str, str], timeout: float) -> CommandResult:
    process = subprocess.Popen(
        list(command),
        env=environment,
        cwd=environment["HOME"],
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        start_new_session=(os.name == "posix"),
    )
    try:
        output, _ = process.communicate(timeout=timeout)
    except subprocess.TimeoutExpired:
        _terminate_process_group(process)
        output, _ = process.communicate(timeout=5)
        return CommandResult(
            process.returncode if process.returncode is not None else -signal.SIGKILL,
            output.decode("utf-8", errors="replace"),
            timed_out=True,
        )
    return CommandResult(
        process.returncode,
        output.decode("utf-8", errors="replace"),
    )


def _isolated_environment(
    original_environment: dict[str, str],
    disposable_home: Path,
    temporary_root: Path,
    kompile_root: Path,
    install_root: Path,
) -> dict[str, str]:
    environment = dict(original_environment)
    for key in list(environment):
        if key.startswith(("ELTHORIA_", "SPRING_")) or key in JAVA_CONFIGURATION_KEYS | TRUST_OVERRIDE_KEYS:
            environment.pop(key, None)

    tmp_root = temporary_root / "tmp"
    xdg_root = temporary_root / "xdg"
    tmp_root.mkdir()
    (xdg_root / "config").mkdir(parents=True)
    (xdg_root / "data").mkdir()
    (xdg_root / "cache").mkdir()
    disposable_home.mkdir()

    environment.update(
        {
            "HOME": str(disposable_home),
            "USERPROFILE": str(disposable_home),
            "TMPDIR": str(tmp_root),
            "XDG_CONFIG_HOME": str(xdg_root / "config"),
            "XDG_DATA_HOME": str(xdg_root / "data"),
            "XDG_CACHE_HOME": str(xdg_root / "cache"),
            "KOMPILE_INSTALL_DIR": str(kompile_root),
            "ELTHORIA_INSTALL_DIR": str(install_root),
            "ELTHORIA_HOME": str(install_root),
            "ELTHORIA_JAVA_OPTS": f"-Duser.home={disposable_home}",
        }
    )
    return environment


def _make_invalid_update_fixture(parent: Path) -> Path:
    """Make an incomplete input that fails before archive verification or copying."""
    invalid = parent / "invalid-update"
    (invalid / "share" / "elthoria").mkdir(parents=True)
    (invalid / "share" / "elthoria" / "VERSION").write_text(
        "invalid/version\n", encoding="utf-8"
    )
    return invalid


@unittest.skipUnless(
    os.environ.get(OPT_IN) == "1",
    f"set {OPT_IN}=1 to install and run the local Elthoria distribution",
)
class InstalledDistributionAcceptanceTest(unittest.TestCase):
    def test_installs_versioned_closure_smokes_and_rejects_invalid_update(self) -> None:
        if os.name != "posix":
            self.skipTest("the Elthoria distribution is a POSIX shell executable")

        original_environment = dict(os.environ)
        original_home = Path(original_environment.get("HOME", os.path.expanduser("~"))).expanduser()
        configured_kompile = (
            original_environment.get(KOMPILE_ENV)
            or original_environment.get("KOMPILE_INSTALL_DIR")
            or str(original_home / ".kompile")
        )
        kompile_root = Path(configured_kompile).expanduser().resolve()
        dist_root = _configured_path(DIST_ENV, DEFAULT_DIST)
        timeout = self._timeout_seconds()

        self._assert_existing_inputs(dist_root, kompile_root)
        version = _read_small_text(dist_root / "share/elthoria/VERSION", "distribution VERSION").strip()
        self.assertTrue(version and "/" not in version, f"distribution VERSION is invalid: {version!r}")

        with tempfile.TemporaryDirectory(prefix="elthoria-installed-acceptance-") as temporary:
            temporary_root = Path(temporary)
            install_root = temporary_root / "elthoria"
            environment = _isolated_environment(
                original_environment,
                temporary_root / "home",
                temporary_root,
                kompile_root,
                install_root,
            )

            install_result = _run_bounded(
                ["bash", str(INSTALL_SCRIPT), str(dist_root)], environment, timeout
            )
            self._assert_success("install.sh", install_result)

            current_link, installed_binary, release_root, release_dir = self._assert_installed_closure(
                install_root, version
            )
            release_entries_before_invalid_update = tuple(sorted(path.name for path in release_root.iterdir()))

            doctor_result = _run_bounded([str(installed_binary), "doctor"], environment, timeout)
            self._assert_success("installed elthoria doctor", doctor_result)
            self.assertIn("Status:                ready", doctor_result.output)
            self.assertIn("Artifact closure:       OK", doctor_result.output)
            self.assertIn("Harness templates:     OK", doctor_result.output)

            smoke_result = _run_bounded(
                ["bash", str(SMOKE_SCRIPT), str(installed_binary)], environment, timeout
            )
            self._assert_success("installed stdio-smoke.sh", smoke_result)
            self.assertIn("OK:", smoke_result.output)

            state_sentinel = install_root / "data" / "installer-acceptance.txt"
            state_sentinel.parent.mkdir(exist_ok=True)
            state_sentinel.write_text("keep campaign state\n", encoding="utf-8")
            invalid_dist = _make_invalid_update_fixture(temporary_root)
            invalid_result = _run_bounded(
                ["bash", str(INSTALL_SCRIPT), str(invalid_dist)], environment, timeout
            )
            self.assertFalse(invalid_result.timed_out, _diagnostic(invalid_result.output))
            self.assertEqual(1, invalid_result.returncode, _diagnostic(invalid_result.output))
            self.assertIn("missing bin/elthoria", invalid_result.output)

            self.assertEqual("keep campaign state\n", state_sentinel.read_text(encoding="utf-8"))
            self.assertTrue(current_link.is_symlink(), "invalid update removed current release link")
            self.assertEqual(release_dir, current_link.resolve())
            self.assertEqual(installed_binary.resolve(), (release_dir / "bin" / "elthoria").resolve())
            self.assertEqual(
                release_entries_before_invalid_update,
                tuple(sorted(path.name for path in release_root.iterdir())),
                "invalid update published or copied an additional release",
            )

    def _timeout_seconds(self) -> float:
        raw = os.environ.get(TIMEOUT_ENV)
        if not raw:
            return DEFAULT_TIMEOUT_SECONDS
        try:
            timeout = float(raw)
        except ValueError as error:
            raise AssertionError(f"{TIMEOUT_ENV} must be a number of seconds") from error
        if not math.isfinite(timeout) or timeout <= 0 or timeout > MAX_TIMEOUT_SECONDS:
            raise AssertionError(
                f"{TIMEOUT_ENV} must be greater than zero and at most {MAX_TIMEOUT_SECONDS:g}"
            )
        return timeout

    def _assert_existing_inputs(self, dist_root: Path, kompile_root: Path) -> None:
        self.assertTrue(dist_root.is_dir(), f"distribution root is missing: {dist_root}")
        self.assertTrue(
            (kompile_root / "bin" / "kompile").is_file()
            and (kompile_root / "bin" / "kompile").stat().st_mode & 0o111,
            f"existing Kompile root is missing an executable bin/kompile: {kompile_root}",
        )
        self.assertTrue(INSTALL_SCRIPT.is_file(), f"install script is missing: {INSTALL_SCRIPT}")
        self.assertTrue(SMOKE_SCRIPT.is_file(), f"stdio smoke script is missing: {SMOKE_SCRIPT}")
        for relative in REQUIRED_DISTRIBUTION_FILES:
            candidate = dist_root / relative
            self.assertTrue(candidate.exists(), f"distribution is missing {relative}: {candidate}")
        self.assertTrue(os.access(dist_root / "bin" / "elthoria", os.X_OK))
        self.assertTrue(os.access(dist_root / "libexec" / "elthoria-server", os.X_OK))

    def _assert_installed_closure(
        self, install_root: Path, version: str
    ) -> tuple[Path, Path, Path, Path]:
        current_link = install_root / "components" / "elthoria" / "current"
        installed_binary = install_root / "bin" / "elthoria"
        release_root = install_root / "components" / "elthoria" / "releases"

        self.assertTrue(current_link.is_symlink(), "installer did not publish components/elthoria/current")
        self.assertTrue(installed_binary.is_symlink(), "installer did not publish bin/elthoria")
        self.assertTrue(release_root.is_dir(), "installer did not create a versioned release directory")
        release_dir = current_link.resolve()
        self.assertTrue(release_dir.is_dir(), "current release symlink is broken")
        self.assertEqual(release_root.resolve(), release_dir.parent.resolve())
        self.assertTrue(release_dir.name.startswith(version + "-"), release_dir.name)
        self.assertEqual(installed_binary.resolve(), (release_dir / "bin" / "elthoria").resolve())

        release_entries = tuple(release_root.iterdir())
        self.assertEqual((release_dir,), release_entries, "unexpected release entries after first install")
        release_root_resolved = release_dir.resolve()
        for relative in REQUIRED_DISTRIBUTION_FILES:
            candidate = release_dir / relative
            self.assertTrue(candidate.is_file(), f"installed release is missing {relative}")
            resolved = candidate.resolve()
            try:
                resolved.relative_to(release_root_resolved)
            except ValueError as error:
                raise AssertionError(f"installed {relative} escapes the versioned release") from error
        self.assertTrue(os.access(release_dir / "bin" / "elthoria", os.X_OK))
        self.assertTrue(os.access(release_dir / "libexec" / "elthoria-server", os.X_OK))
        self.assertEqual(version, _read_small_text(release_dir / "share/elthoria/VERSION", "installed VERSION").strip())
        return current_link, installed_binary, release_root, release_dir

    def _assert_success(self, label: str, result: CommandResult) -> None:
        if result.timed_out:
            self.fail(f"{label} timed out after the bounded limit; output:\n{_diagnostic(result.output)}")
        self.assertEqual(result.returncode, 0, f"{label} failed; output:\n{_diagnostic(result.output)}")
        print(f"--- {label} ---\n{_diagnostic(result.output)}", flush=True)


if __name__ == "__main__":
    unittest.main()

#!/usr/bin/env python3
"""Verify a self-contained Elthoria Harness portable any-platform (JBang) archive."""
import argparse
import hashlib
import json
import os
import re
import subprocess
import tempfile
import zipfile
from pathlib import Path


REQUIRED_FILES = [
    ".dist-info.json",
    "JBANG.md",
    "jbang-catalog.json",
    "install.sh",
    "bin/elthoria",
    "bin/elthoria-server.cmd",
    "libexec/elthoria-server",
    "libexec/elthoria-spin-build.py",
    "jbang/Elthoria.java",
    "lib/elthoria-mcp-server.jar",
    "runtime/kompile/bin/kompile",
    "runtime/kompile/lib/kompile-cli.jar",
    "runtime/kompile/lib/kompile-chat-harness.jar",
    "share/elthoria/VERSION",
    "share/elthoria/harness/.mcp.json",
    "share/elthoria/harness/product-mcp.json",
    "share/elthoria/harness/product-chat-policy.json",
    "share/elthoria/harness/AGENTS.md",
    "share/elthoria/harness/.kompile/roles/elthoria-gm.md",
    "share/elthoria/harness/.kompile/skills/elthoria-play.md",
    "share/elthoria/harness/.kompile/skills/elthoria-turn.md",
    "share/elthoria/harness/.kompile/skills/elthoria-recap.md",
    "share/elthoria/harness/.kompile/skills/elthoria-rules.md",
    "share/elthoria/harness/.kompile/skills/elthoria-content.md",
    "share/elthoria/harness/.web/index.html",
    "share/elthoria/harness/.web/main.js",
    "share/elthoria/harness/.web/styles.css",
    "share/elthoria/harness/.hex-board-host/index.html",
    "share/elthoria/harness/.hex-board-host/main.js",
]


def verify_sha256(archive: Path) -> None:
    sha_file = archive.with_name(archive.name + ".sha256")
    if not sha_file.is_file():
        raise SystemExit(f"error: missing checksum file {sha_file}")
    expected = sha_file.read_text(encoding="utf-8").strip().split()[0].lower()
    digest = hashlib.sha256(archive.read_bytes()).hexdigest().lower()
    if expected != digest:
        raise SystemExit(f"error: SHA-256 mismatch for {archive.name}: expected {expected}, got {digest}")


def main() -> None:
    parser = argparse.ArgumentParser(description="Smoke-verify a self-contained Elthoria Harness any-platform archive")
    parser.add_argument("--archive", type=Path, required=True)
    parser.add_argument("--base", required=True)
    parser.add_argument("--version", required=True)
    args = parser.parse_args()

    archive = args.archive.resolve()
    verify_sha256(archive)

    with tempfile.TemporaryDirectory(prefix="elthoria-dist-smoke-") as tmp:
        dest = Path(tmp)
        with zipfile.ZipFile(archive) as zf:
            for info in zf.infolist():
                target = (dest / info.filename).resolve()
                if not str(target).startswith(str(dest.resolve())):
                    raise SystemExit(f"error: unsafe archive path {info.filename}")
                zf.extract(info, dest)
                if not info.is_dir():
                    unix_mode = info.external_attr >> 16
                    if unix_mode:
                        os.chmod(target, unix_mode & 0o777)

        root = dest / args.base
        if not root.is_dir():
            raise SystemExit(f"error: archive missing top-level directory {args.base}")

        for rel in REQUIRED_FILES:
            p = root / rel
            if not p.is_file():
                raise SystemExit(f"error: missing required distribution file: {rel}")

        deps = list((root / "lib/deps").glob("*.jar"))
        if not deps:
            raise SystemExit("error: lib/deps contains no runtime dependency JARs")

        for executable in (
            "bin/elthoria",
            "libexec/elthoria-server",
            "install.sh",
            "jbang/Elthoria.java",
            "runtime/kompile/bin/kompile",
        ):
            if not os.access(root / executable, os.X_OK):
                raise SystemExit(f"error: expected executable permission on {executable}")

        dist_info = json.loads((root / ".dist-info.json").read_text(encoding="utf-8"))
        assert dist_info["product"] == "elthoria-harness", dist_info
        assert dist_info["version"] == args.version, dist_info
        assert dist_info["platform"] == "any", dist_info
        assert dist_info["execution"] == "jbang-jvm", dist_info
        assert dist_info["components"]["kompile"]["bundled"] is True, dist_info
        assert dist_info["components"]["webPanels"]["zeroAngular"] is True, dist_info
        assert dist_info["components"]["webPanels"]["hexBoardTab"] is True, dist_info

        catalog = json.loads((root / "jbang-catalog.json").read_text(encoding="utf-8"))
        for alias in ("elthoria", "elthoria-web", "elthoria-chat", "elthoria-server"):
            assert alias in catalog["aliases"], f"missing JBang alias {alias}"
            assert catalog["aliases"][alias]["script-ref"] == "jbang/Elthoria.java"

        policy = json.loads((root / "share/elthoria/harness/product-chat-policy.json").read_text(encoding="utf-8"))
        assert policy["ui"]["panelProtocol"] == "elthoria.play-panels.v1"
        assert "mapId" in [f["key"] for f in policy["ui"]["scopeFields"]]
        route_paths = {r["path"] for r in policy["domainProxy"]["routes"]}
        assert "/api/hex-boards/{mapId}" in route_paths
        assert "/api/hex-boards/{mapId}/commands" in route_paths

        web_js = (root / "share/elthoria/harness/.web/main.js").read_text(encoding="utf-8")
        if re.search(r"ɵɵdefineComponent|@angular/core|@angular/compiler", web_js):
            raise SystemExit("error: forbidden Angular runtime symbols found in .web/main.js")

        # Verify the JBang Java entrypoint compiles and runs cleanly under plain Java 17+
        java_bin = os.environ.get("ELTHORIA_JAVA") or os.environ.get("JAVA_HOME", "")
        if java_bin and os.path.isdir(java_bin):
            java_bin = str(Path(java_bin) / "bin/java")
        java_cmd = java_bin if (java_bin and os.path.isfile(java_bin)) else "java"
        env = dict(os.environ)
        env["ELTHORIA_DIST_HOME"] = str(root)
        env["ELTHORIA_HOME"] = str(dest / "elthoria-home")
        env.pop("ELTHORIA_KOMPILE", None)
        env.pop("KOMPILE_INSTALL_DIR", None)
        proc = subprocess.run(
            [java_cmd, str(root / "jbang/Elthoria.java"), "version"],
            cwd=str(root),
            env=env,
            text=True,
            capture_output=True,
            timeout=30,
        )
        if proc.returncode != 0:
            raise SystemExit(f"error: jbang/Elthoria.java version failed ({proc.returncode}): {proc.stderr}")
        expected_line = f"elthoria-harness {args.version} (jbang/any)"
        if expected_line not in proc.stdout:
            raise SystemExit(f"error: unexpected version output: {proc.stdout!r} (expected {expected_line!r})")

        # Verify bundled Kompile CLI executes without any external Kompile installation
        kompile_proc = subprocess.run(
            [str(root / "runtime/kompile/bin/kompile"), "--version"],
            cwd=str(root),
            env=env,
            text=True,
            capture_output=True,
            timeout=30,
        )
        if kompile_proc.returncode != 0:
            raise SystemExit(
                f"error: bundled runtime/kompile/bin/kompile --version failed ({kompile_proc.returncode}): "
                f"{kompile_proc.stderr}"
            )

    print(f"Verified self-contained {archive.name} ({args.version}, bundled Kompile + JBang/any): OK")


if __name__ == "__main__":
    main()

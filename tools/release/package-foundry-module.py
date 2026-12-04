#!/usr/bin/env python3
"""
Validate and package the Foundry VTT `elthoria-acp-bridge` module into
deterministic install artifacts for GitHub Pages and release distribution:
  - docs/public/foundry/module.json
  - docs/public/foundry/elthoria-acp-bridge.zip
  - docs/public/foundry/elthoria-acp-bridge.zip.sha256
"""

import hashlib
import json
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
MODULE_SRC = ROOT / "integrations" / "foundry-vtt" / "elthoria-acp-bridge"
DEFAULT_OUT = ROOT / "docs" / "public" / "foundry"

INCLUDE_FILES = [
    "module.json",
    "README.md",
    "scripts/acp-client.mjs",
    "scripts/foundry-module.mjs",
    "styles/elthoria-acp-bridge.css",
]

# Fixed timestamp for reproducible archives (2026-01-01 00:00:00 UTC).
FIXED_ZIP_TIME = (2026, 1, 1, 0, 0, 0)


def validate_manifest(manifest_path: Path) -> dict:
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    for field in ("id", "title", "version", "manifest", "download", "esmodules", "styles"):
        if not manifest.get(field):
            raise SystemExit(f"error: module.json missing required field: {field}")
    if manifest["id"] != "elthoria-acp-bridge":
        raise SystemExit(f"error: unexpected module id: {manifest['id']}")
    for rel in list(manifest["esmodules"]) + list(manifest["styles"]):
        if not (MODULE_SRC / rel).is_file():
            raise SystemExit(f"error: module.json references missing file: {rel}")
    return manifest


def package_module(out_dir: Path) -> None:
    manifest = validate_manifest(MODULE_SRC / "module.json")
    out_dir.mkdir(parents=True, exist_ok=True)

    zip_path = out_dir / f"{manifest['id']}.zip"
    manifest_out = out_dir / "module.json"
    sha_out = out_dir / f"{manifest['id']}.zip.sha256"

    with zipfile.ZipFile(zip_path, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as zf:
        for rel in INCLUDE_FILES:
            src = MODULE_SRC / rel
            if not src.is_file():
                raise SystemExit(f"error: missing module file: {src}")
            arcname = f"{manifest['id']}/{rel}"
            info = zipfile.ZipInfo(arcname, date_time=FIXED_ZIP_TIME)
            info.compress_type = zipfile.ZIP_DEFLATED
            info.external_attr = (0o644 & 0xFFFF) << 16
            zf.writestr(info, src.read_bytes())

    manifest_out.write_bytes((MODULE_SRC / "module.json").read_bytes())

    digest = hashlib.sha256(zip_path.read_bytes()).hexdigest()
    sha_out.write_text(f"{digest}  {zip_path.name}\n", encoding="utf-8")

    print(f"Packaged Foundry VTT module {manifest['id']} v{manifest['version']}")
    print(f"  manifest: {manifest_out}")
    print(f"  zip:      {zip_path} ({zip_path.stat().st_size} bytes)")
    print(f"  sha256:   {digest}")


if __name__ == "__main__":
    target = Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else DEFAULT_OUT
    package_module(target)

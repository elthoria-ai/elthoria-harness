#!/usr/bin/env bash
# ──────────────────────────────────────────────────────────────────────────────
# Elthoria Harness Installer
#
# Downloads, SHA-256-verifies, and installs the self-contained Elthoria Harness
# distribution into ~/.elthoria (never modifying ~/.kompile) and adds
# ~/.elthoria/bin to your shell PATH.
#
# Usage:
#   curl -fsSL https://raw.githubusercontent.com/elthoria-ai/elthoria-harness/main/install.sh | bash
#   curl -fsSL https://raw.githubusercontent.com/elthoria-ai/elthoria-harness/main/install.sh | bash -s -- --version 0.1.1
#   curl -fsSL https://raw.githubusercontent.com/elthoria-ai/elthoria-harness/main/install.sh | bash -s -- --channel prerelease
#
# Environment variables:
#   ELTHORIA_INSTALL_DIR     Install directory (default: ~/.elthoria)
#   ELTHORIA_BASE_URL        Override download base URL (supports https:// and file://)
#   ELTHORIA_VERSION         Version to install (default: latest on channel)
#   ELTHORIA_CHANNEL         Release channel: stable (default) or prerelease
#   ELTHORIA_MODIFY_PATH     Set to 0 to skip editing shell PATH config (default: 1)
#   ELTHORIA_RUN_DOCTOR      Set to 1 to run 'elthoria doctor' after install (default: 0)
# ──────────────────────────────────────────────────────────────────────────────
set -euo pipefail

GITHUB_REPO="elthoria-ai/elthoria-harness"
INSTALL_DIR="${ELTHORIA_INSTALL_DIR:-${HOME}/.elthoria}"
BASE_URL="${ELTHORIA_BASE_URL:-}"
VERSION="${ELTHORIA_VERSION:-}"
CHANNEL="${ELTHORIA_CHANNEL:-stable}"
MODIFY_PATH="${ELTHORIA_MODIFY_PATH:-1}"
RUN_DOCTOR="${ELTHORIA_RUN_DOCTOR:-0}"
TEMP_DIR=""

info()  { printf '  %s\n' "$*"; }
step()  { printf '\n==> %s\n' "$*"; }
error() { printf 'error: %s\n' "$*" >&2; }

cleanup() {
    local status=$?
    trap - EXIT INT TERM
    if [ -n "${TEMP_DIR}" ] && [ -d "${TEMP_DIR}" ]; then
        rm -rf -- "${TEMP_DIR}" || true
    fi
    exit "${status}"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

usage() {
    cat <<'USAGE'
Usage: install.sh [OPTIONS]

Options:
  --version, -v VERSION    Install a specific version (e.g. 0.1.1)
  --channel CHANNEL        Release channel: stable (default) or prerelease
  --stable                 Shortcut for --channel stable
  --prerelease             Shortcut for --channel prerelease
  --dir, -d DIR            Install root (default: ~/.elthoria)
  --url, -u URL            Override download base URL (https:// or file://)
  --modify-path            Add ~/.elthoria/bin to shell PATH (default)
  --no-modify-path         Skip editing shell profile files
  --doctor                 Run 'elthoria doctor' after installation
  -h, --help               Show this help
USAGE
}

while [ "$#" -gt 0 ]; do
    case "$1" in
        --version|-v)     VERSION="${2:?--version requires a value}"; shift 2 ;;
        --version=*)      VERSION="${1#*=}"; shift ;;
        --channel)        CHANNEL="${2:?--channel requires a value}"; shift 2 ;;
        --channel=*)      CHANNEL="${1#*=}"; shift ;;
        --stable)         CHANNEL="stable"; shift ;;
        --prerelease)     CHANNEL="prerelease"; shift ;;
        --dir|-d)         INSTALL_DIR="${2:?--dir requires a value}"; shift 2 ;;
        --dir=*)          INSTALL_DIR="${1#*=}"; shift ;;
        --url|-u)         BASE_URL="${2:?--url requires a value}"; shift 2 ;;
        --url=*)          BASE_URL="${1#*=}"; shift ;;
        --modify-path)    MODIFY_PATH=1; shift ;;
        --no-modify-path) MODIFY_PATH=0; shift ;;
        --doctor)         RUN_DOCTOR=1; shift ;;
        -h|--help)        usage; exit 0 ;;
        *)                error "unsupported option: $1"; usage >&2; exit 2 ;;
    esac
done

case "${CHANNEL}" in
    stable|prerelease) ;;
    *) error "unsupported channel '${CHANNEL}' (expected stable or prerelease)"; exit 2 ;;
esac

if ! command -v curl >/dev/null 2>&1; then
    error "curl is required to install Elthoria"
    exit 1
fi
if ! command -v python3 >/dev/null 2>&1; then
    error "python3 is required to install Elthoria"
    exit 1
fi

download_file() {
    local url="$1"
    local dest="$2"
    case "${url}" in
        file://*)
            local local_path="${url#file://}"
            if [ ! -f "${local_path}" ]; then
                error "local artifact not found: ${local_path}"
                return 1
            fi
            cp "${local_path}" "${dest}"
            ;;
        *)
            curl -fsSL -H "User-Agent: elthoria-installer/1.0" -o "${dest}" "${url}"
            ;;
    esac
}

resolve_version() {
    if [ -n "${VERSION}" ]; then
        VERSION="${VERSION#v}"
        if [[ ! "${VERSION}" =~ ^[A-Za-z0-9][A-Za-z0-9._-]*$ ]]; then
            error "invalid version: ${VERSION}"
            exit 2
        fi
        printf '%s\n' "${VERSION}"
        return 0
    fi
    local api_url="https://api.github.com/repos/${GITHUB_REPO}/releases?per_page=50"
    local json
    local curl_args=(-fsSL -H "User-Agent: elthoria-installer/1.0" -H "Accept: application/vnd.github+json")
    if [ -n "${GITHUB_TOKEN:-}" ]; then
        curl_args+=(-H "Authorization: Bearer ${GITHUB_TOKEN}")
    elif [ -n "${GH_TOKEN:-}" ]; then
        curl_args+=(-H "Authorization: Bearer ${GH_TOKEN}")
    fi
    json="$(curl "${curl_args[@]}" "${api_url}")"
    python3 - "${CHANNEL}" "${json}" <<'PY'
import json
import re
import sys

channel = sys.argv[1]
releases = json.loads(sys.argv[2])
pattern = re.compile(r"^v?([0-9]+(?:\.[0-9]+)*(?:-[A-Za-z0-9][A-Za-z0-9._-]*)?)$")
for rel in releases:
    if not isinstance(rel, dict) or rel.get("draft"):
        continue
    tag = str(rel.get("tag_name") or "").strip()
    m = pattern.match(tag)
    if not m:
        continue
    ver = m.group(1)
    is_pre = bool(rel.get("prerelease")) or ("-" in ver)
    if channel == "stable" and is_pre:
        continue
    print(ver)
    sys.exit(0)
sys.exit(1)
PY
}

verify_sha256() {
    local archive="$1"
    local sha_file="$2"
    python3 - "${archive}" "${sha_file}" <<'PY'
import hashlib
import sys
from pathlib import Path

archive = Path(sys.argv[1])
sha_file = Path(sys.argv[2])
expected = sha_file.read_text(encoding="utf-8").strip().split()[0].lower()
if len(expected) != 64:
    raise SystemExit(f"error: invalid checksum file {sha_file}")
h = hashlib.sha256()
with archive.open("rb") as f:
    for chunk in iter(lambda: f.read(65536), b""):
        h.update(chunk)
actual = h.hexdigest().lower()
if actual != expected:
    raise SystemExit(f"error: SHA-256 mismatch for {archive.name}: expected {expected}, got {actual}")
PY
}

configure_path() {
    local bin_dir="$1"
    local line="export PATH=\"${bin_dir}:\$PATH\""
    local updated=()
    local rc
    for rc in "${HOME}/.bashrc" "${HOME}/.zshrc"; do
        if [ -f "${rc}" ]; then
            if ! grep -Fq "${bin_dir}" "${rc}" 2>/dev/null; then
                printf '\n# Elthoria Harness\n%s\n' "${line}" >> "${rc}"
                updated+=("${rc}")
            fi
        fi
    done
    if [ "${#updated[@]}" -eq 0 ]; then
        local profile="${HOME}/.profile"
        if ! grep -Fq "${bin_dir}" "${profile}" 2>/dev/null; then
            printf '\n# Elthoria Harness\n%s\n' "${line}" >> "${profile}"
            updated+=("${profile}")
        fi
    fi
    if [ "${#updated[@]}" -gt 0 ]; then
        info "Added ${bin_dir} to PATH in: ${updated[*]}"
    fi
}

step "Resolving Elthoria Harness release (${CHANNEL} channel)"
RESOLVED_VERSION="$(resolve_version)" || {
    error "could not resolve an Elthoria release on channel '${CHANNEL}'. Try --channel prerelease or --version <ver>."
    exit 1
}
ARCHIVE_NAME="elthoria-harness-${RESOLVED_VERSION}-any.zip"
if [ -n "${BASE_URL}" ]; then
    DOWNLOAD_BASE="${BASE_URL%/}"
else
    DOWNLOAD_BASE="https://github.com/${GITHUB_REPO}/releases/download/v${RESOLVED_VERSION}"
fi

TEMP_DIR="$(mktemp -d "${TMPDIR:-/tmp}/elthoria-install.XXXXXX")"
ARCHIVE_PATH="${TEMP_DIR}/${ARCHIVE_NAME}"
SHA_PATH="${ARCHIVE_PATH}.sha256"

step "Downloading Elthoria Harness ${RESOLVED_VERSION}"
info "Source: ${DOWNLOAD_BASE}/${ARCHIVE_NAME}"
download_file "${DOWNLOAD_BASE}/${ARCHIVE_NAME}" "${ARCHIVE_PATH}"
download_file "${DOWNLOAD_BASE}/${ARCHIVE_NAME}.sha256" "${SHA_PATH}"

step "Verifying SHA-256 checksum"
verify_sha256 "${ARCHIVE_PATH}" "${SHA_PATH}"
info "Checksum verified"

step "Installing into ${INSTALL_DIR}"
EXTRACT_DIR="${TEMP_DIR}/extract"
mkdir -p "${EXTRACT_DIR}"
python3 - "${ARCHIVE_PATH}" "${EXTRACT_DIR}" <<'PY'
import os
import sys
import zipfile
from pathlib import Path

archive = Path(sys.argv[1])
dest = Path(sys.argv[2]).resolve()
with zipfile.ZipFile(archive) as zf:
    for info in zf.infolist():
        target = (dest / info.filename).resolve()
        if not str(target).startswith(str(dest)):
            raise SystemExit(f"error: unsafe archive entry: {info.filename}")
        zf.extract(info, dest)
        if not info.is_dir():
            mode = info.external_attr >> 16
            if mode:
                os.chmod(target, mode & 0o777)
PY

DIST_ROOT="${EXTRACT_DIR}/elthoria-harness-${RESOLVED_VERSION}-any"
if [ ! -d "${DIST_ROOT}" ]; then
    error "extracted archive missing elthoria-harness-${RESOLVED_VERSION}-any/"
    exit 1
fi

chmod 755 "${DIST_ROOT}/bin/elthoria" "${DIST_ROOT}/libexec/elthoria-server"
if [ -d "${DIST_ROOT}/runtime/kompile/bin" ]; then
    chmod 755 "${DIST_ROOT}/runtime/kompile/bin"/* 2>/dev/null || true
fi

COMPONENT_ROOT="${INSTALL_DIR}/components/elthoria"
RELEASE_ID="${RESOLVED_VERSION}-$(date +%Y%m%d%H%M%S)-$$"
RELEASE_DIR="${COMPONENT_ROOT}/releases/${RELEASE_ID}"
mkdir -p "${RELEASE_DIR}" "${INSTALL_DIR}/bin"
cp -a "${DIST_ROOT}/." "${RELEASE_DIR}/"

CURRENT_TMP="${COMPONENT_ROOT}/.current.${RELEASE_ID}"
BINARY_TMP="${INSTALL_DIR}/bin/.elthoria.${RELEASE_ID}"
ln -s "${RELEASE_DIR}" "${CURRENT_TMP}"
python3 -c 'import os,sys; os.replace(sys.argv[1], sys.argv[2])' "${CURRENT_TMP}" "${COMPONENT_ROOT}/current"
ln -s "../components/elthoria/current/bin/elthoria" "${BINARY_TMP}"
python3 -c 'import os,sys; os.replace(sys.argv[1], sys.argv[2])' "${BINARY_TMP}" "${INSTALL_DIR}/bin/elthoria"

if [ "${MODIFY_PATH}" = "1" ]; then
    configure_path "${INSTALL_DIR}/bin"
fi

if [ "${RUN_DOCTOR}" = "1" ]; then
    step "Running elthoria doctor"
    ELTHORIA_HOME="${INSTALL_DIR}" "${INSTALL_DIR}/bin/elthoria" doctor || true
fi

step "Installed Elthoria Harness ${RESOLVED_VERSION}"
info "Command:   ${INSTALL_DIR}/bin/elthoria"
info "Release:   ${RELEASE_DIR}"
printf '\nNext steps:\n'
printf '  export PATH="%s/bin:$PATH"   # or open a new terminal\n' "${INSTALL_DIR}"
printf '  elthoria web --web-port 9181 --open-browser   # Web Play UI\n'
printf '  elthoria                                      # Terminal GM Chat\n'
printf '  elthoria doctor                               # Verify setup\n'

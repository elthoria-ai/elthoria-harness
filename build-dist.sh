#!/usr/bin/env bash
# Build the portable JBang / any-platform JVM distribution for Elthoria Harness.
# Mirrors Kompile's build-dist.sh (cli-harness-any) without requiring native images,
# Angular, or an adjacent elthoria-game checkout.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
VARIANT="harness-any"
VERSION=""
OUTPUT_DIR="${ROOT}/target/dist"
SKIP_TESTS=false
SKIP_FRONTEND=false
SKIP_MAVEN=false
GAME_JAR=""

usage() {
    cat <<'USAGE'
Usage: ./build-dist.sh [any|harness-any] [OPTIONS]

Options:
  --version VERSION       Version embedded in archives and VERSION metadata (default: root pom.xml version)
  --output-dir DIR        Directory for built archives and .sha256 checksums (default: target/dist)
  --game-jar PATH         Optional compiled elthoria-app.jar to bundle into lib/elthoria-app.jar
  --skip-tests            Skip frontend and Maven unit tests during packaging
  --skip-frontend         Reuse already-built frontend/apps/*/dist assets
  --skip-maven            Reuse already-built elthoria-mcp-server/target JARs
  -h, --help              Show this help
USAGE
}

while [ "$#" -gt 0 ]; do
    case "$1" in
        any|harness-any|jbang)
            VARIANT="harness-any"
            shift
            ;;
        --version)
            VERSION="${2:?--version requires a value}"
            shift 2
            ;;
        --version=*)
            VERSION="${1#*=}"
            shift
            ;;
        --output-dir)
            OUTPUT_DIR="${2:?--output-dir requires a value}"
            shift 2
            ;;
        --output-dir=*)
            OUTPUT_DIR="${1#*=}"
            shift
            ;;
        --game-jar)
            GAME_JAR="${2:?--game-jar requires a value}"
            shift 2
            ;;
        --game-jar=*)
            GAME_JAR="${1#*=}"
            shift
            ;;
        --skip-tests)
            SKIP_TESTS=true
            shift
            ;;
        --skip-frontend)
            SKIP_FRONTEND=true
            shift
            ;;
        --skip-maven)
            SKIP_MAVEN=true
            shift
            ;;
        -h|--help)
            usage
            exit 0
            ;;
        *)
            echo "error: unsupported argument: $1" >&2
            usage >&2
            exit 2
            ;;
    esac
done

if [ -z "${VERSION}" ]; then
    VERSION="$(python3 - "${ROOT}/pom.xml" <<'PY'
import sys, xml.etree.ElementTree as ET
tree = ET.parse(sys.argv[1])
root = tree.getroot()
ns = {'m': 'http://maven.apache.org/POM/4.0.0'}
ver = root.findtext('m:version', default='', namespaces=ns).strip()
print(ver or '1.0-SNAPSHOT')
PY
)"
fi

if [[ ! "${VERSION}" =~ ^[A-Za-z0-9][A-Za-z0-9._-]*$ ]]; then
    echo "error: invalid version: ${VERSION}" >&2
    exit 2
fi

if [ -n "${GAME_JAR}" ] && [ ! -f "${GAME_JAR}" ]; then
    echo "error: --game-jar not found: ${GAME_JAR}" >&2
    exit 1
fi

echo "==> Building Elthoria Harness (${VARIANT}) version=${VERSION}"

if [ "${SKIP_FRONTEND}" != "true" ]; then
    if [ ! -d "${ROOT}/frontend/node_modules" ] || [ "${CI:-}" = "true" ]; then
        npm --prefix "${ROOT}/frontend" ci --no-audit --no-fund
    fi
    if [ "${SKIP_TESTS}" = "true" ]; then
        npm --prefix "${ROOT}/frontend" run build
    else
        npm --prefix "${ROOT}/frontend" test
    fi
fi

PLAY_PANELS_DIST="${ROOT}/frontend/apps/elthoria-play-panels/dist"
HEX_HOST_DIST="${ROOT}/frontend/apps/hex-board-host/dist"
for required_web in \
    "${PLAY_PANELS_DIST}/index.html" \
    "${PLAY_PANELS_DIST}/main.js" \
    "${PLAY_PANELS_DIST}/styles.css" \
    "${HEX_HOST_DIST}/index.html" \
    "${HEX_HOST_DIST}/main.js"; do
    if [ ! -f "${required_web}" ]; then
        echo "error: missing built web asset: ${required_web}" >&2
        exit 1
    fi
done

if [ "${SKIP_MAVEN}" != "true" ]; then
    MVN_BIN="${MVN_BIN:-mvn}"
    if ! command -v "${MVN_BIN}" >/dev/null 2>&1 && [ -x "${ROOT}/mvnw" ]; then
        MVN_BIN="${ROOT}/mvnw"
    fi
    MVN_ARGS=(-B -ntp -pl elthoria-mcp-server -am package)
    if [ "${SKIP_TESTS}" = "true" ]; then
        MVN_ARGS+=(-DskipTests)
    fi
    (cd "${ROOT}" && "${MVN_BIN}" "${MVN_ARGS[@]}")
fi

shopt -s nullglob
launcher_candidates=("${ROOT}"/elthoria-mcp-server/target/elthoria-mcp-server-*.jar)
shopt -u nullglob
LAUNCHER_JAR=""
for candidate in "${launcher_candidates[@]}"; do
    case "$(basename "${candidate}")" in
        original-*|*-sources.jar|*-javadoc.jar|*-tests.jar) continue ;;
    esac
    LAUNCHER_JAR="${candidate}"
    break
done
if [ -z "${LAUNCHER_JAR}" ] || [ ! -f "${LAUNCHER_JAR}" ]; then
    echo "error: missing built elthoria-mcp-server JAR under elthoria-mcp-server/target" >&2
    exit 1
fi

LIBS_DIR="${ROOT}/elthoria-mcp-server/target/libs"
if [ ! -d "${LIBS_DIR}" ]; then
    echo "error: missing elthoria-mcp-server runtime libs directory: ${LIBS_DIR}" >&2
    exit 1
fi

BASE="elthoria-harness-${VERSION}-any"
STAGE_PARENT="${OUTPUT_DIR}/.staging"
STAGE_ROOT="${STAGE_PARENT}/${BASE}"
rm -rf "${STAGE_ROOT}"
mkdir -p "${OUTPUT_DIR}" \
    "${STAGE_ROOT}/bin" \
    "${STAGE_ROOT}/libexec" \
    "${STAGE_ROOT}/jbang" \
    "${STAGE_ROOT}/lib/deps" \
    "${STAGE_ROOT}/share/elthoria/harness/.kompile/roles" \
    "${STAGE_ROOT}/share/elthoria/harness/.kompile/skills" \
    "${STAGE_ROOT}/share/elthoria/harness/.web" \
    "${STAGE_ROOT}/share/elthoria/harness/.hex-board-host" \
    "${STAGE_ROOT}/share/elthoria/spin"

cp "${ROOT}/elthoria-mcp-server/elthoria" "${STAGE_ROOT}/bin/elthoria"
cp "${ROOT}/elthoria-mcp-server/elthoria-server.cmd" "${STAGE_ROOT}/bin/elthoria-server.cmd"
cp "${ROOT}/elthoria-mcp-server/start-mcp-server.sh" "${STAGE_ROOT}/libexec/elthoria-server"
cp "${ROOT}/elthoria-mcp-server/spin-build.py" "${STAGE_ROOT}/libexec/elthoria-spin-build.py"
cp "${ROOT}/elthoria-mcp-server/install.sh" "${STAGE_ROOT}/install.sh"
cp "${ROOT}/jbang/Elthoria.java" "${STAGE_ROOT}/jbang/Elthoria.java"
cp "${ROOT}/elthoria-mcp-server/src/main/distribution/jbang-catalog.json" "${STAGE_ROOT}/jbang-catalog.json"
cp "${ROOT}/JBANG.md" "${STAGE_ROOT}/JBANG.md"
cp "${LAUNCHER_JAR}" "${STAGE_ROOT}/lib/elthoria-mcp-server.jar"
cp "${LIBS_DIR}"/*.jar "${STAGE_ROOT}/lib/deps/"

BUNDLED_APP="false"
if [ -n "${GAME_JAR}" ]; then
    cp "${GAME_JAR}" "${STAGE_ROOT}/lib/elthoria-app.jar"
    BUNDLED_APP="true"
fi

cp "${ROOT}/elthoria-mcp-server/src/main/harness/.mcp.json" "${STAGE_ROOT}/share/elthoria/harness/.mcp.json"
cp "${ROOT}/elthoria-mcp-server/src/main/harness/product-mcp.json" "${STAGE_ROOT}/share/elthoria/harness/product-mcp.json"
cp "${ROOT}/elthoria-mcp-server/src/main/harness/product-chat-policy.json" "${STAGE_ROOT}/share/elthoria/harness/product-chat-policy.json"
cp "${ROOT}/elthoria-mcp-server/src/main/harness/AGENTS.md" "${STAGE_ROOT}/share/elthoria/harness/AGENTS.md"
cp "${ROOT}/elthoria-mcp-server/src/main/harness/.kompile/roles/elthoria-gm.md" \
    "${STAGE_ROOT}/share/elthoria/harness/.kompile/roles/elthoria-gm.md"
cp "${ROOT}/elthoria-mcp-server/src/main/harness/.kompile/skills"/elthoria-*.md \
    "${STAGE_ROOT}/share/elthoria/harness/.kompile/skills/"
cp "${PLAY_PANELS_DIST}/index.html" "${PLAY_PANELS_DIST}/main.js" "${PLAY_PANELS_DIST}/styles.css" \
    "${STAGE_ROOT}/share/elthoria/harness/.web/"
cp "${HEX_HOST_DIST}/index.html" "${HEX_HOST_DIST}/main.js" \
    "${STAGE_ROOT}/share/elthoria/harness/.hex-board-host/"
cp -R "${ROOT}/elthoria-mcp-server/src/main/spin/." "${STAGE_ROOT}/share/elthoria/spin/"
printf '%s\n' "${VERSION}" > "${STAGE_ROOT}/share/elthoria/VERSION"

chmod 755 \
    "${STAGE_ROOT}/bin/elthoria" \
    "${STAGE_ROOT}/libexec/elthoria-server" \
    "${STAGE_ROOT}/install.sh" \
    "${STAGE_ROOT}/jbang/Elthoria.java"

GIT_COMMIT="$(git -C "${ROOT}" rev-parse --short=12 HEAD 2>/dev/null || echo 'unknown')"

python3 - "${STAGE_ROOT}" "${VERSION}" "${GIT_COMMIT}" "${BUNDLED_APP}" <<'PY'
import json
import sys
from datetime import datetime, timezone
from pathlib import Path

stage_root = Path(sys.argv[1])
version = sys.argv[2]
git_commit = sys.argv[3]
bundled_app = sys.argv[4] == "true"

info = {
    "schemaVersion": "elthoria.dist-info.v1",
    "product": "elthoria-harness",
    "version": version,
    "variant": "harness",
    "platform": "any",
    "execution": "jbang-jvm",
    "javaMinimum": 17,
    "gitCommit": git_commit,
    "builtAtUtc": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
    "components": {
        "launcher": {"path": "bin/elthoria", "jbang": True, "native": False},
        "jbangEntrypoint": {"path": "jbang/Elthoria.java", "catalog": "jbang-catalog.json"},
        "mcpServer": {"path": "lib/elthoria-mcp-server.jar", "jar": True, "native": False},
        "webPanels": {"path": "share/elthoria/harness/.web", "zeroAngular": True, "hexBoardTab": True},
        "hexBoardHost": {"path": "share/elthoria/harness/.hex-board-host", "zeroAngular": True},
        "gameApp": {"path": "lib/elthoria-app.jar", "bundled": bundled_app}
    }
}
(stage_root / ".dist-info.json").write_text(json.dumps(info, indent=2) + "\n", encoding="utf-8")
PY

ARCHIVE="${OUTPUT_DIR}/${BASE}.zip"
STABLE_ARCHIVE="${OUTPUT_DIR}/elthoria-harness-any.zip"
PANELS_ARCHIVE="${OUTPUT_DIR}/elthoria-play-panels.zip"
STANDALONE_JAR="${OUTPUT_DIR}/elthoria-mcp-server.jar"

rm -f "${ARCHIVE}" "${ARCHIVE}.sha256" \
    "${STABLE_ARCHIVE}" "${STABLE_ARCHIVE}.sha256" \
    "${PANELS_ARCHIVE}" "${PANELS_ARCHIVE}.sha256" \
    "${STANDALONE_JAR}" "${STANDALONE_JAR}.sha256"

python3 - "${STAGE_PARENT}" "${BASE}" "${ARCHIVE}" "${PLAY_PANELS_DIST}" "${PANELS_ARCHIVE}" <<'PY'
import os
import stat
import sys
import zipfile
from pathlib import Path

stage_parent = Path(sys.argv[1])
base_name = sys.argv[2]
archive_path = Path(sys.argv[3])
panels_dir = Path(sys.argv[4])
panels_archive = Path(sys.argv[5])

def zip_directory(root_dir: Path, prefix: str, out_zip: Path) -> None:
    with zipfile.ZipFile(out_zip, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as zf:
        for path in sorted(root_dir.rglob("*")):
            rel = path.relative_to(root_dir).as_posix()
            arcname = f"{prefix}/{rel}" if prefix else rel
            if path.is_dir():
                info = zipfile.ZipInfo(arcname + "/")
                info.date_time = (2026, 1, 1, 0, 0, 0)
                info.external_attr = (stat.S_IFDIR | 0o755) << 16
                zf.writestr(info, "")
            elif path.is_file():
                mode = stat.S_IMODE(path.stat().st_mode)
                info = zipfile.ZipInfo(arcname)
                info.date_time = (2026, 1, 1, 0, 0, 0)
                info.compress_type = zipfile.ZIP_DEFLATED
                info.external_attr = (stat.S_IFREG | mode) << 16
                zf.writestr(info, path.read_bytes())

zip_directory(stage_parent / base_name, base_name, archive_path)
zip_directory(panels_dir, "", panels_archive)
PY

cp "${ARCHIVE}" "${STABLE_ARCHIVE}"
cp "${LAUNCHER_JAR}" "${STANDALONE_JAR}"

(
    cd "${OUTPUT_DIR}"
    sha256sum "$(basename "${ARCHIVE}")" > "$(basename "${ARCHIVE}").sha256"
    sha256sum "$(basename "${STABLE_ARCHIVE}")" > "$(basename "${STABLE_ARCHIVE}").sha256"
    sha256sum "$(basename "${PANELS_ARCHIVE}")" > "$(basename "${PANELS_ARCHIVE}").sha256"
    sha256sum "$(basename "${STANDALONE_JAR}")" > "$(basename "${STANDALONE_JAR}").sha256"
)

rm -rf "${STAGE_PARENT}"

python3 "${ROOT}/tools/release/verify-dist-any.py" \
    --archive "${ARCHIVE}" \
    --base "${BASE}" \
    --version "${VERSION}"

echo "==> Built portable JBang / any-platform distribution:"
ls -lh "${OUTPUT_DIR}"

#!/usr/bin/env bash
# Build the self-contained portable JBang / any-platform JVM distribution for Elthoria Harness.
# Bundles Kompile's public cli-harness-any runtime, Elthoria MCP server + deps, GM role/skills,
# and zero-Angular web play panels in one go — zero separate Kompile install or Angular required.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
VARIANT="harness-any"
VERSION=""
OUTPUT_DIR="${ROOT}/target/dist"
KOMPILE_VERSION="${ELTHORIA_KOMPILE_VERSION:-0.1.0-rc.3}"
KOMPILE_REPO="${ELTHORIA_KOMPILE_REPO:-GetKompile/kompile}"
KOMPILE_ZIP=""
KOMPILE_CHAT_JAR="${ELTHORIA_KOMPILE_CHAT_JAR:-}"
KOMPILE_HOME="${ELTHORIA_KOMPILE_HOME:-}"
SKIP_TESTS=false
SKIP_FRONTEND=false
SKIP_MAVEN=false
GAME_JAR="${ELTHORIA_GAME_JAR:-}"

usage() {
    cat <<'USAGE'
Usage: ./build-dist.sh [any|harness-any] [OPTIONS]

Options:
  --version VERSION          Version embedded in archives and VERSION metadata (default: root pom.xml version)
  --output-dir DIR           Directory for built archives and .sha256 checksums (default: target/dist)
  --kompile-version VERSION  Public GetKompile/kompile release version to bundle (default: 0.1.0-rc.3)
  --kompile-zip PATH         Use a pre-downloaded kompile-dist-*-cli-harness-any.zip instead of downloading
  --kompile-chat-jar PATH    Override runtime/kompile/lib/kompile-chat-harness.jar with a locally built JAR
  --kompile-home DIR         Do not bundle Kompile: build for the installed Kompile at DIR (e.g. ~/.kompile).
                             For local installs; the launcher resolves that engine at run time.
  --game-jar PATH            Optional compiled elthoria-app.jar to bundle into lib/elthoria-app.jar
  --skip-tests               Skip frontend and Maven unit tests during packaging
  --skip-frontend            Reuse already-built frontend/apps/*/dist assets
  --skip-maven               Reuse already-built elthoria-mcp-server/target JARs
  -h, --help                 Show this help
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
        --kompile-version)
            KOMPILE_VERSION="${2:?--kompile-version requires a value}"
            shift 2
            ;;
        --kompile-version=*)
            KOMPILE_VERSION="${1#*=}"
            shift
            ;;
        --kompile-zip)
            KOMPILE_ZIP="${2:?--kompile-zip requires a value}"
            shift 2
            ;;
        --kompile-zip=*)
            KOMPILE_ZIP="${1#*=}"
            shift
            ;;
        --kompile-chat-jar)
            KOMPILE_CHAT_JAR="${2:?--kompile-chat-jar requires a value}"
            shift 2
            ;;
        --kompile-chat-jar=*)
            KOMPILE_CHAT_JAR="${1#*=}"
            shift
            ;;
        --kompile-home)
            KOMPILE_HOME="${2:?--kompile-home requires a value}"
            shift 2
            ;;
        --kompile-home=*)
            KOMPILE_HOME="${1#*=}"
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

BUNDLE_KOMPILE=true
if [ -n "${KOMPILE_HOME}" ]; then
    if [ -n "${KOMPILE_ZIP}" ] || [ -n "${KOMPILE_CHAT_JAR}" ]; then
        echo "error: --kompile-home cannot be combined with --kompile-zip or --kompile-chat-jar" >&2
        exit 2
    fi
    KOMPILE_HOME="$(cd "${KOMPILE_HOME}" 2>/dev/null && pwd || true)"
    if [ -z "${KOMPILE_HOME}" ] || [ ! -x "${KOMPILE_HOME}/bin/kompile" ] \
            || [ ! -f "${KOMPILE_HOME}/lib/kompile-cli.jar" ] \
            || [ ! -f "${KOMPILE_HOME}/lib/kompile-chat-harness.jar" ]; then
        echo "error: --kompile-home must be a Kompile installation with bin/kompile and lib/kompile-{cli,chat-harness}.jar" >&2
        exit 1
    fi
    BUNDLE_KOMPILE=false
    KOMPILE_VERSION="installed"
fi

if [ "${BUNDLE_KOMPILE}" = "true" ]; then
    echo "==> Building self-contained Elthoria Harness (${VARIANT}) version=${VERSION} (bundling Kompile ${KOMPILE_VERSION})"
else
    echo "==> Building Elthoria Harness (${VARIANT}) version=${VERSION} for the installed Kompile at ${KOMPILE_HOME} (not bundled)"
fi

# 1. Resolve & SHA-256 verify the public Kompile cli-harness-any runtime
if [ "${BUNDLE_KOMPILE}" != "true" ]; then
    :
elif [ -z "${KOMPILE_ZIP}" ]; then
    CACHE_DIR="${ELTHORIA_BUILD_CACHE_DIR:-${RUNNER_TEMP:-${HOME}/.cache/elthoria-build}/kompile}"
    mkdir -p "${CACHE_DIR}"
    KOMPILE_ASSET="kompile-dist-${KOMPILE_VERSION}-cli-harness-any.zip"
    KOMPILE_ZIP="${CACHE_DIR}/${KOMPILE_ASSET}"
    KOMPILE_SHA="${KOMPILE_ZIP}.sha256"
    KOMPILE_URL="https://github.com/${KOMPILE_REPO}/releases/download/v${KOMPILE_VERSION}/${KOMPILE_ASSET}"
    NEED_DOWNLOAD=false
    if [ ! -f "${KOMPILE_ZIP}" ] || [ ! -f "${KOMPILE_SHA}" ]; then
        NEED_DOWNLOAD=true
    else
        REMOTE_SHA="${KOMPILE_SHA}.remote"
        if curl -fsSL -o "${REMOTE_SHA}" "${KOMPILE_URL}.sha256" 2>/dev/null; then
            if ! cmp -s "${REMOTE_SHA}" "${KOMPILE_SHA}"; then
                echo "==> Cached ${KOMPILE_ASSET} checksum differs from upstream v${KOMPILE_VERSION}; refreshing..."
                NEED_DOWNLOAD=true
            fi
            rm -f "${REMOTE_SHA}"
        else
            rm -f "${REMOTE_SHA}"
        fi
    fi
    if [ "${NEED_DOWNLOAD}" = "true" ]; then
        echo "==> Downloading public Kompile runtime ${KOMPILE_ASSET}..."
        curl -fsSL -o "${KOMPILE_ZIP}.part" "${KOMPILE_URL}"
        curl -fsSL -o "${KOMPILE_SHA}.part" "${KOMPILE_URL}.sha256"
        mv "${KOMPILE_ZIP}.part" "${KOMPILE_ZIP}"
        mv "${KOMPILE_SHA}.part" "${KOMPILE_SHA}"
    fi
    (
        cd "${CACHE_DIR}"
        sha256sum -c "$(basename "${KOMPILE_SHA}")"
    )
elif [ ! -f "${KOMPILE_ZIP}" ]; then
    echo "error: --kompile-zip not found: ${KOMPILE_ZIP}" >&2
    exit 1
fi

# 2. Build zero-Angular frontend SDKs + web play panels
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
TACTICAL_HOST_DIST="${ROOT}/frontend/apps/tactical-board-host/dist"
for required_web in \
    "${PLAY_PANELS_DIST}/index.html" \
    "${PLAY_PANELS_DIST}/main.js" \
    "${PLAY_PANELS_DIST}/styles.css" \
    "${HEX_HOST_DIST}/index.html" \
    "${HEX_HOST_DIST}/main.js" \
    "${TACTICAL_HOST_DIST}/index.html" \
    "${TACTICAL_HOST_DIST}/main.js"; do
    if [ ! -f "${required_web}" ]; then
        echo "error: missing built web asset: ${required_web}" >&2
        exit 1
    fi
done

# 3. Build Elthoria MCP server + pure-Java runtime dependencies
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

# 4. Stage self-contained portable distribution tree (including runtime/kompile)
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
    "${STAGE_ROOT}/share/elthoria/harness/.kompile/agents" \
    "${STAGE_ROOT}/share/elthoria/harness/.web" \
    "${STAGE_ROOT}/share/elthoria/harness/.hex-board-host" \
    "${STAGE_ROOT}/share/elthoria/harness/.tactical-board-host" \
    "${STAGE_ROOT}/share/elthoria/integrations/foundry-vtt/elthoria-acp-bridge" \
    "${STAGE_ROOT}/share/elthoria/config" \
    "${STAGE_ROOT}/share/elthoria/spin"

if [ "${BUNDLE_KOMPILE}" = "true" ]; then
mkdir -p "${STAGE_ROOT}/runtime/kompile"
python3 - "${KOMPILE_ZIP}" "${STAGE_ROOT}/runtime/kompile" <<'PY'
import os
import shutil
import sys
import tempfile
import zipfile
from pathlib import Path

zip_path = Path(sys.argv[1])
dest = Path(sys.argv[2])

with tempfile.TemporaryDirectory(prefix="elthoria-kompile-unpack-") as tmp:
    tmp_path = Path(tmp)
    with zipfile.ZipFile(zip_path) as zf:
        for info in zf.infolist():
            target = (tmp_path / info.filename).resolve()
            if not str(target).startswith(str(tmp_path.resolve())):
                raise SystemExit(f"error: unsafe entry in Kompile archive: {info.filename}")
            zf.extract(info, tmp_path)
            if not info.is_dir():
                mode = info.external_attr >> 16
                if mode:
                    os.chmod(target, mode & 0o777)

    # Unwrap top-level kompile-dist-*-cli-harness-any/ directory
    children = [p for p in tmp_path.iterdir() if p.is_dir()]
    source_root = children[0] if len(children) == 1 and (children[0] / "lib").is_dir() else tmp_path
    if not (source_root / "lib/kompile-cli.jar").is_file():
        raise SystemExit(f"error: Kompile archive missing lib/kompile-cli.jar under {source_root}")
    shutil.copytree(source_root, dest, dirs_exist_ok=True)

# Ensure canonical bin/kompile entry point exists and is executable
bin_dir = dest / "bin"
if not (bin_dir / "kompile").is_file() and (bin_dir / "kompile.sh").is_file():
    shutil.copy2(bin_dir / "kompile.sh", bin_dir / "kompile")
for script in bin_dir.iterdir():
    if script.is_file() and not script.name.endswith(".cmd"):
        os.chmod(script, 0o755)
PY

if [ -n "${KOMPILE_CHAT_JAR}" ]; then
    if [ ! -f "${KOMPILE_CHAT_JAR}" ]; then
        echo "error: --kompile-chat-jar not found: ${KOMPILE_CHAT_JAR}" >&2
        exit 1
    fi
    echo "==> Overriding runtime/kompile/lib/kompile-chat-harness.jar with ${KOMPILE_CHAT_JAR}"
    cp "${KOMPILE_CHAT_JAR}" "${STAGE_ROOT}/runtime/kompile/lib/kompile-chat-harness.jar"
fi
ENGINE_LIB="${STAGE_ROOT}/runtime/kompile/lib"
else
ENGINE_LIB="${KOMPILE_HOME}/lib"
fi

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

# Product-host channel management (Chat Channels page + live session attach) is shipped only when
# every policy parser of the targeted engine accepts `channels`; older engines reject the field.
PRODUCT_CHANNELS=false
if python3 "${ROOT}/tools/release/kompile_capabilities.py" product-channels "${ENGINE_LIB}"; then
    PRODUCT_CHANNELS=true
    python3 - "${STAGE_ROOT}/share/elthoria/harness/product-chat-policy.json" \
        "${ROOT}/elthoria-mcp-server/src/main/harness/product-chat-channels.json" <<'PY'
import json
import sys
from pathlib import Path

policy_path, channels_path = Path(sys.argv[1]), Path(sys.argv[2])
policy = json.loads(policy_path.read_text(encoding="utf-8"))
channels = json.loads(channels_path.read_text(encoding="utf-8"))
if "channels" in policy:
    raise SystemExit("error: source product-chat-policy.json must not declare channels; use product-chat-channels.json")
staged = {}
for key, value in policy.items():
    staged[key] = value
    if key == "mcpServers":
        staged["channels"] = channels
staged.setdefault("channels", channels)
policy_path.write_text(json.dumps(staged, indent=2) + "\n", encoding="utf-8")
PY
    echo "==> Targeted Kompile supports product-host channels: enabled Chat Channels in product-chat-policy.json"
else
    echo "==> Targeted Kompile lacks product-host channels: product-chat-policy.json ships without channels"
fi
cp "${ROOT}/elthoria-mcp-server/src/main/harness/AGENTS.md" "${STAGE_ROOT}/share/elthoria/harness/AGENTS.md"
cp "${ROOT}/elthoria-mcp-server/src/main/harness/.kompile/roles/elthoria-gm.md" \
    "${STAGE_ROOT}/share/elthoria/harness/.kompile/roles/elthoria-gm.md"
cp "${ROOT}/elthoria-mcp-server/src/main/harness/.kompile/skills"/elthoria-*.md \
    "${STAGE_ROOT}/share/elthoria/harness/.kompile/skills/"
cp "${ROOT}/elthoria-mcp-server/src/main/harness/.kompile/agents/elthoria-discord-gm.md" \
    "${STAGE_ROOT}/share/elthoria/harness/.kompile/agents/elthoria-discord-gm.md"
cp "${PLAY_PANELS_DIST}/index.html" "${PLAY_PANELS_DIST}/main.js" "${PLAY_PANELS_DIST}/styles.css" \
    "${STAGE_ROOT}/share/elthoria/harness/.web/"
cp "${HEX_HOST_DIST}/index.html" "${HEX_HOST_DIST}/main.js" \
    "${STAGE_ROOT}/share/elthoria/harness/.hex-board-host/"
cp "${TACTICAL_HOST_DIST}/index.html" "${TACTICAL_HOST_DIST}/main.js" \
    "${STAGE_ROOT}/share/elthoria/harness/.tactical-board-host/"
cp -R "${ROOT}/elthoria-mcp-server/src/main/spin/." "${STAGE_ROOT}/share/elthoria/spin/"
if [ -d "${ROOT}/elthoria-mcp-server/src/main/config" ]; then
    cp -R "${ROOT}/elthoria-mcp-server/src/main/config/." "${STAGE_ROOT}/share/elthoria/config/"
fi
cp -R "${ROOT}/integrations/foundry-vtt/elthoria-acp-bridge/." \
    "${STAGE_ROOT}/share/elthoria/integrations/foundry-vtt/elthoria-acp-bridge/"
printf '%s\n' "${VERSION}" > "${STAGE_ROOT}/share/elthoria/VERSION"

chmod 755 \
    "${STAGE_ROOT}/bin/elthoria" \
    "${STAGE_ROOT}/libexec/elthoria-server" \
    "${STAGE_ROOT}/install.sh" \
    "${STAGE_ROOT}/jbang/Elthoria.java"

GIT_COMMIT="$(git -C "${ROOT}" rev-parse --short=12 HEAD 2>/dev/null || echo 'unknown')"

python3 - "${STAGE_ROOT}" "${VERSION}" "${KOMPILE_VERSION}" "${GIT_COMMIT}" "${BUNDLED_APP}" \
    "${BUNDLE_KOMPILE}" "${PRODUCT_CHANNELS}" <<'PY'
import json
import sys
from datetime import datetime, timezone
from pathlib import Path

stage_root = Path(sys.argv[1])
version = sys.argv[2]
kompile_version = sys.argv[3]
git_commit = sys.argv[4]
bundled_app = sys.argv[5] == "true"
bundled_kompile = sys.argv[6] == "true"
product_channels = sys.argv[7] == "true"
if bundled_kompile:
    kompile_component = {
        "version": kompile_version,
        "path": "runtime/kompile",
        "bundled": True,
        "variant": "cli-harness-any",
        "cliJar": "runtime/kompile/lib/kompile-cli.jar",
        "webChatJar": "runtime/kompile/lib/kompile-chat-harness.jar"
    }
else:
    # Local build: the launcher resolves the installed engine at run time
    # (ELTHORIA_KOMPILE, KOMPILE_INSTALL_DIR, PATH, then ~/.kompile).
    kompile_component = {"version": "installed", "bundled": False}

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
        "kompile": kompile_component,
        "productChannels": {"enabled": product_channels},
        "mcpServer": {"path": "lib/elthoria-mcp-server.jar", "jar": True, "native": False},
        "tabletopRuntime": {"path": "lib/deps", "selfContained": True},
        "webPanels": {"path": "share/elthoria/harness/.web", "zeroAngular": True, "hexBoardTab": True},
        "hexBoardHost": {"path": "share/elthoria/harness/.hex-board-host", "zeroAngular": True},
        "tacticalBoardHost": {"path": "share/elthoria/harness/.tactical-board-host", "zeroAngular": True},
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
    with zipfile.ZipFile(out_zip, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as zf:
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

VERIFY_FLAGS=()
if [ -n "${KOMPILE_CHAT_JAR}" ]; then
    VERIFY_FLAGS+=(--require-product-chat)
fi
if [ "${BUNDLE_KOMPILE}" != "true" ]; then
    VERIFY_FLAGS+=(--kompile-home "${KOMPILE_HOME}")
fi

python3 "${ROOT}/tools/release/verify-dist-any.py" \
    --archive "${ARCHIVE}" \
    --base "${BASE}" \
    --version "${VERSION}" \
    "${VERIFY_FLAGS[@]}"

if [ "${BUNDLE_KOMPILE}" = "true" ]; then
    echo "==> Built self-contained JBang / any-platform distribution:"
else
    echo "==> Built local distribution for the installed Kompile at ${KOMPILE_HOME} (not for publishing):"
fi
ls -lh "${OUTPUT_DIR}"

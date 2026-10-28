#!/usr/bin/env bash
# Full Elthoria MCP server launcher used by the dedicated `elthoria` harness.
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MAIN="ai.elthoria.mcp.server.StandaloneMcpServerApplication"

usage() {
    cat <<'USAGE'
Usage: elthoria server [OPTIONS] [SPRING_ARGS...]

Options:
  --transport stdio|sse   MCP transport (default: sse).
  --port PORT             Servlet port (stdio defaults to an isolated port).
  --ready-file PATH       Write readiness metadata after the full context starts.
  --data-dir PATH         Persistent Elthoria database directory.
  -h, --help              Show this help.

Raw Spring arguments such as --server.address=0.0.0.0 are passed through.
USAGE
}

first_jar() {
    local candidate
    for candidate in "$@"; do
        [ -f "$candidate" ] || continue
        case "$(basename "$candidate")" in
            original-*) continue ;;
        esac
        printf '%s\n' "$candidate"
        return 0
    done
    return 1
}

if [ -f "$HERE/../lib/elthoria-mcp-server.jar" ]; then
    DIST_HOME="$(cd "$HERE/.." && pwd)"
    LAUNCHER_JAR="${ELTHORIA_SERVER_JAR:-$DIST_HOME/lib/elthoria-mcp-server.jar}"
    APP_JAR="${ELTHORIA_APP_JAR:-$DIST_HOME/lib/elthoria-app.jar}"
    LIBS_DIR="${ELTHORIA_LIBS:-$DIST_HOME/lib/deps}"
else
    shopt -s nullglob
    launcher_candidates=("$HERE"/target/elthoria-mcp-server-*.jar)
    shopt -u nullglob
    LAUNCHER_JAR="${ELTHORIA_SERVER_JAR:-$(first_jar "${launcher_candidates[@]}" || true)}"
    GAME_VERSION="${ELTHORIA_GAME_VERSION:-1.0-SNAPSHOT}"
    MAVEN_REPO="${MAVEN_REPO_LOCAL:-$HOME/.m2/repository}"
    APP_JAR="${ELTHORIA_APP_JAR:-$MAVEN_REPO/org/example/campaign-builder/$GAME_VERSION/campaign-builder-$GAME_VERSION.jar}"
    LIBS_DIR="${ELTHORIA_LIBS:-$HERE/target/libs}"
fi

resolve_java() {
    if [ -n "${ELTHORIA_JAVA:-}" ] && [ -x "$ELTHORIA_JAVA" ]; then
        printf '%s\n' "$ELTHORIA_JAVA"
    elif [ -n "${KOMPILE_JAVA:-}" ] && [ -x "$KOMPILE_JAVA" ]; then
        printf '%s\n' "$KOMPILE_JAVA"
    elif [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
        printf '%s\n' "$JAVA_HOME/bin/java"
    elif command -v java >/dev/null 2>&1; then
        command -v java
    elif [ -n "${KOMPILE_INSTALL_DIR:-}" ] \
            && [ -x "$KOMPILE_INSTALL_DIR/runtime/bin/java" ]; then
        printf '%s\n' "$KOMPILE_INSTALL_DIR/runtime/bin/java"
    else
        return 1
    fi
}

require_value() {
    local option="$1"
    local value="${2:-}"
    if [ -z "$value" ]; then
        echo "error: $option requires a value" >&2
        exit 2
    fi
}

transport=""
port_set=false
datasource_set=false
logging_set=false
local_harness_child="${ELTHORIA_KOMPILE_HARNESS_CHILD:-false}"
case "$local_harness_child" in true|false) ;; *)
    echo "error: ELTHORIA_KOMPILE_HARNESS_CHILD must be true or false" >&2
    exit 2
esac
data_dir="${ELTHORIA_DATA_DIR:-${ELTHORIA_HOME:-$HOME/.elthoria}/data}"
runtime_dir="${ELTHORIA_RUNTIME_DIR:-${ELTHORIA_HOME:-$HOME/.elthoria}/runtime}"
knowledge_workspace="${ELTHORIA_KNOWLEDGE_WORKSPACE:-${ELTHORIA_WORKSPACE:-${ELTHORIA_HARNESS_DIR:-${ELTHORIA_HOME:-$HOME/.elthoria}/kompile-harness}}}"
knowledge_sources="${ELTHORIA_KNOWLEDGE_SOURCES_DIR:-$knowledge_workspace/data/input_documents/elthoria}"
knowledge_leaf="${knowledge_workspace%/}"
knowledge_leaf="${knowledge_leaf##*/}"
knowledge_slug="$(printf '%s' "$knowledge_leaf" | tr '[:upper:]' '[:lower:]' | tr -c 'a-z0-9._-' '-')"
while [ "${knowledge_slug#-}" != "$knowledge_slug" ]; do knowledge_slug="${knowledge_slug#-}"; done
while [ "${knowledge_slug%-}" != "$knowledge_slug" ]; do knowledge_slug="${knowledge_slug%-}"; done
[ -n "$knowledge_slug" ] || knowledge_slug="project"
knowledge_base="${ELTHORIA_KNOWLEDGE_BASE:-$knowledge_slug-knowledge}"
if [[ ! "$knowledge_base" =~ ^[A-Za-z0-9][A-Za-z0-9._-]{0,127}$ ]]; then
    echo "error: invalid ELTHORIA_KNOWLEDGE_BASE: $knowledge_base" >&2
    exit 2
fi
user_args=()

while [ "$#" -gt 0 ]; do
    case "$1" in
        -h|--help)
            usage
            exit 0
            ;;
        --transport)
            require_value "$1" "${2:-}"
            transport="$2"
            shift 2
            ;;
        --transport=*)
            transport="${1#*=}"
            shift
            ;;
        --mcp.server.transport=*)
            transport="${1#*=}"
            shift
            ;;
        --port)
            require_value "$1" "${2:-}"
            port_set=true
            user_args+=("--server.port=$2")
            shift 2
            ;;
        --port=*|--server.port=*)
            port_set=true
            user_args+=("${1/--port=/--server.port=}")
            shift
            ;;
        --ready-file)
            require_value "$1" "${2:-}"
            user_args+=("--mcp.server.ready-file=$2")
            shift 2
            ;;
        --ready-file=*)
            user_args+=("--mcp.server.ready-file=${1#*=}")
            shift
            ;;
        --data-dir)
            require_value "$1" "${2:-}"
            data_dir="$2"
            shift 2
            ;;
        --data-dir=*)
            data_dir="${1#*=}"
            shift
            ;;
        --spring.datasource.url=*)
            datasource_set=true
            user_args+=("$1")
            shift
            ;;
        --logging.config=*)
            logging_set=true
            user_args+=("$1")
            shift
            ;;
        --kompile.local.enabled*|--kompile.local.workspace*|--kompile.local.sources-directory*|--kompile.local.knowledge-base*)
            echo "error: $1 is managed by the Elthoria harness" >&2
            exit 2
            ;;
        --kompile.remote.enabled*|--kompile.remote.managed-chat-enabled*)
            if [ "$local_harness_child" = true ]; then
                echo "error: $1 cannot override the generated local harness child" >&2
                exit 2
            fi
            user_args+=("$1")
            shift
            ;;
        *)
            user_args+=("$1")
            shift
            ;;
    esac
done

case "$transport" in
    "") transport="sse" ;;
    stdio|sse) ;;
    *)
        echo "error: unsupported MCP transport: $transport" >&2
        exit 2
        ;;
esac

if [ ! -f "$LAUNCHER_JAR" ]; then
    echo "error: Elthoria MCP launcher jar not found: ${LAUNCHER_JAR:-<unset>}" >&2
    echo "Build it with: ./mvnw -pl elthoria-mcp-server -am package -DskipTests" >&2
    exit 1
fi
if [ ! -f "$APP_JAR" ]; then
    echo "error: full Elthoria application jar not found: ${APP_JAR:-<unset>}" >&2
    echo "Install org.example:campaign-builder from https://github.com/elthoria-ai/elthoria-game or set ELTHORIA_APP_JAR to a published game jar." >&2
    echo "For source-launcher artifact lookup, set MAVEN_REPO_LOCAL and ELTHORIA_GAME_VERSION as needed; no game checkout is searched." >&2
    exit 1
fi

java_bin="$(resolve_java || true)"
if [ -z "$java_bin" ]; then
    echo "error: Java 17+ is required; set ELTHORIA_JAVA, KOMPILE_JAVA, or JAVA_HOME" >&2
    exit 1
fi

mkdir -p "$data_dir" "$runtime_dir"
data_dir="$(cd "$data_dir" && pwd -P)"
runtime_dir="$(cd "$runtime_dir" && pwd -P)"
if [ "$local_harness_child" = true ]; then
    if ! command -v python3 >/dev/null 2>&1; then
        echo "error: python3 is required for folder-local Elthoria knowledge" >&2
        exit 1
    fi
    knowledge_workspace="$(python3 -c 'import os,sys; print(os.path.realpath(sys.argv[1]))' "$knowledge_workspace")"
    knowledge_sources="$(python3 -c 'import os,sys; print(os.path.realpath(sys.argv[1]))' "$knowledge_sources")"
    managed_input_root="$knowledge_workspace/data/input_documents"
    case "$knowledge_sources/" in
        "$managed_input_root"/*) ;;
        *)
            echo "error: Elthoria knowledge sources must be a strict descendant of $managed_input_root" >&2
            exit 2
            ;;
    esac
    python3 - "$knowledge_workspace" "$knowledge_sources" <<'PY'
import os, sys
workspace, sources = sys.argv[1:]
for path in (workspace, sources):
    current = path
    while current and current != os.path.dirname(current):
        if os.path.islink(current):
            raise SystemExit("refusing symbolic-link local knowledge path: " + current)
        current = os.path.dirname(current)
os.makedirs(workspace, exist_ok=True)
os.makedirs(sources, exist_ok=True)
PY
fi

# Only the JVM owns the lock, using the same POSIX protocol as the direct product
# bootstrap. Linux flock(2) and Java's fcntl locks do not exclude each other.
# Clear inherited requests on intentional ordinary datasource/concurrency/SSE bypasses.
unset ELTHORIA_SERVER_DATA_LOCK
if [ "$transport" = "stdio" ] && [ "$datasource_set" = false ] \
        && [ "${ELTHORIA_ALLOW_CONCURRENT:-0}" != "1" ]; then
    export ELTHORIA_SERVER_DATA_LOCK="$data_dir/.elthoria-server.lock"
fi

cd "$runtime_dir"
default_args=(
    "--mcp.server.enabled=true"
    "--mcp.server.name=elthoria"
    "--mcp.server.transport=$transport"
    "--mcp.autoconfig.enabled=false"
    "--spring.h2.console.enabled=false"
    "--server.address=127.0.0.1"
)

if [ "$local_harness_child" = true ]; then
    default_args+=(
        "--kompile.remote.enabled=false"
        "--kompile.remote.managed-chat-enabled=false"
        "--kompile.local.enabled=true"
        "--kompile.local.workspace=$knowledge_workspace"
        "--kompile.local.sources-directory=$knowledge_sources"
        "--kompile.local.knowledge-base=$knowledge_base"
    )
fi

if [ "$port_set" = false ] && [ "$transport" = "stdio" ]; then
    default_args+=("--server.port=0")
fi
if [ "$datasource_set" = false ]; then
    # A committed game command must survive a short stdio-child shutdown grace.
    # H2's delayed-write window can otherwise outlive the native client's stop budget.
    default_args+=("--spring.datasource.url=jdbc:h2:file:$data_dir/elthoria;DB_CLOSE_ON_EXIT=FALSE;WRITE_DELAY=0")
fi
if [ "$logging_set" = false ]; then
    default_args+=("--logging.config=classpath:elthoria-mcp-logback.xml")
fi
if [ "$transport" = "stdio" ]; then
    # Per-client MCP children must be deterministic and must not run autonomous
    # clocks or maintenance jobs merely because a chat stayed open.
    default_args+=(
        "--elthoria.worldsim.auto-advance.enabled=${ELTHORIA_AUTO_ADVANCE:-false}"
        "--campaignbuilder.wal.archive.scheduled=false"
    )
fi

classpath="$LAUNCHER_JAR"
if [ -d "$LIBS_DIR" ]; then
    # In source builds, freshly compiled core/GM libraries must override copies
    # embedded in an older shaded app while iterating on the launcher.
    classpath="$classpath:$LIBS_DIR/*"
fi
classpath="$classpath:$APP_JAR"

java_opts=()
if [ -n "${ELTHORIA_JAVA_OPTS:-}" ]; then
    read -r -a java_opts <<< "$ELTHORIA_JAVA_OPTS"
fi

exec "$java_bin" "${java_opts[@]}" \
    -Dfile.encoding=UTF-8 \
    -Dspring.devtools.restart.enabled=false \
    -cp "$classpath" \
    "$MAIN" \
    "${default_args[@]}" \
    "${user_args[@]}"

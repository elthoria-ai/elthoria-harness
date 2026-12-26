#!/usr/bin/env bash
# Install Elthoria into its dedicated home while reusing an existing Kompile runtime.
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DIST_ROOT="${1:-$HERE/target/elthoria}"
ELTHORIA_ROOT="${ELTHORIA_INSTALL_DIR:-$HOME/.elthoria}"
KOMPILE_ROOT="${KOMPILE_INSTALL_DIR:-$HOME/.kompile}"

required=(
    "bin/elthoria"
    "lib/elthoria-mcp-server.jar"
    "libexec/elthoria-server"
    "share/elthoria/VERSION"
    "share/elthoria/harness/.mcp.json"
    "share/elthoria/harness/.kompile/roles/elthoria-gm.md"
    "share/elthoria/harness/.kompile/skills/elthoria-play.md"
    "share/elthoria/harness/.kompile/skills/elthoria-turn.md"
    "share/elthoria/harness/.kompile/skills/elthoria-recap.md"
    "share/elthoria/harness/.kompile/skills/elthoria-rules.md"
    "share/elthoria/harness/.kompile/skills/elthoria-board-watch.md"
    "share/elthoria/harness/.kompile/agents/elthoria-discord-gm.md"
    "share/elthoria/harness/AGENTS.md"
)

if [ -x "$DIST_ROOT/runtime/kompile/bin/kompile" ]; then
    KOMPILE_ROOT="$DIST_ROOT/runtime/kompile"
elif [ ! -x "$KOMPILE_ROOT/bin/kompile" ]; then
    echo "error: Kompile runtime not found (neither bundled in $DIST_ROOT/runtime/kompile nor at $KOMPILE_ROOT)" >&2
    echo "Build the self-contained distribution with ./build-dist.sh any, or set KOMPILE_INSTALL_DIR." >&2
    exit 1
fi
if ! command -v python3 >/dev/null 2>&1; then
    echo "error: python3 is required for atomic Elthoria component publication" >&2
    exit 1
fi
for relative in "${required[@]}"; do
    if [ ! -e "$DIST_ROOT/$relative" ]; then
        echo "error: incomplete Elthoria distribution; missing $relative" >&2
        exit 1
    fi
done

if [ ! -x "$DIST_ROOT/bin/elthoria" ] || [ ! -x "$DIST_ROOT/libexec/elthoria-server" ]; then
    echo "error: Elthoria distribution launchers must be executable" >&2
    exit 1
fi

# Keep archive policy in the launcher so doctor and installation use exactly one
# bounded, recursive scanner. This command performs no application startup.
"$DIST_ROOT/bin/elthoria" verify-artifact "$DIST_ROOT/lib/elthoria-mcp-server.jar"
shopt -s nullglob
tabletop_jars=("$DIST_ROOT"/lib/deps/elthoria-tabletop-runtime-*.jar)
shopt -u nullglob
if [ "${#tabletop_jars[@]}" -gt 0 ]; then
    "$DIST_ROOT/bin/elthoria" verify-artifact "${tabletop_jars[0]}"
    if [ -f "$DIST_ROOT/lib/elthoria-app.jar" ]; then
        "$DIST_ROOT/bin/elthoria" verify-artifact "$DIST_ROOT/lib/elthoria-app.jar"
    fi
elif [ -f "$DIST_ROOT/lib/elthoria-app.jar" ]; then
    "$DIST_ROOT/bin/elthoria" verify-artifact "$DIST_ROOT/lib/elthoria-app.jar"
else
    echo "error: incomplete Elthoria distribution; missing lib/deps/elthoria-tabletop-runtime-*.jar (or lib/elthoria-app.jar)" >&2
    exit 1
fi

version="$(tr -d '\r\n' < "$DIST_ROOT/share/elthoria/VERSION")"
if [ -z "$version" ] || [[ "$version" == */* ]]; then
    echo "error: invalid Elthoria distribution version: $version" >&2
    exit 1
fi

component_root="$ELTHORIA_ROOT/components/elthoria"
release_id="$version-$(date +%Y%m%d%H%M%S)-$$"
release_dir="$component_root/releases/$release_id"
mkdir -p "$release_dir" "$ELTHORIA_ROOT/bin"

# Reflink when supported so local development installs do not duplicate the
# multi-gigabyte shaded app. The result is still an independent versioned tree.
if cp --help 2>&1 | grep -q -- '--reflink'; then
    cp -a --reflink=auto "$DIST_ROOT/." "$release_dir/"
else
    cp -a "$DIST_ROOT/." "$release_dir/"
fi
chmod 755 "$release_dir/bin/elthoria" "$release_dir/libexec/elthoria-server"

# Qualify the staged release before either public symlink changes. A failed
# compatibility check leaves the previously active release untouched.
KOMPILE_INSTALL_DIR="$KOMPILE_ROOT" ELTHORIA_HOME="$ELTHORIA_ROOT" \
    ELTHORIA_DIST_HOME="$release_dir" "$release_dir/bin/elthoria" doctor

current_tmp="$component_root/.current.$release_id"
binary_tmp="$ELTHORIA_ROOT/bin/.elthoria.$release_id"
ln -s "$release_dir" "$current_tmp"
python3 -c 'import os,sys; os.replace(sys.argv[1], sys.argv[2])' \
    "$current_tmp" "$component_root/current"
ln -s "../components/elthoria/current/bin/elthoria" "$binary_tmp"
python3 -c 'import os,sys; os.replace(sys.argv[1], sys.argv[2])' \
    "$binary_tmp" "$ELTHORIA_ROOT/bin/elthoria"

"$ELTHORIA_ROOT/bin/elthoria" doctor

echo "Installed Elthoria $version"
echo "  component: $release_dir"
echo "  command:   $ELTHORIA_ROOT/bin/elthoria"

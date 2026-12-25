#!/usr/bin/env bash
# Build and run a host stock-GraalVM 21 shared-library C ABI smoke test for elthoria-mobile-aot.
# Validates GraalVM Native Image reachability, Jackson reflection feature registration,
# @CEntryPoint ABI bindings, world simulation, Kompile graph reasoning, and bot hooks end-to-end.
set -euo pipefail

fail() { echo "ERROR: $*" >&2; exit 1; }

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
GRAALVM_HOME="${GRAALVM_HOME:-${JAVA_HOME:-}}"
MAVEN_BIN="${MAVEN_BIN:-mvn}"
JOBS="${JOBS:-$(getconf _NPROCESSORS_ONLN 2>/dev/null || nproc 2>/dev/null || echo 4)}"
WORK_DIR="$SCRIPT_DIR/target/host-smoke-work"
NATIVE_IMAGE_MAX_HEAP="${MOBILE_HARNESS_NATIVE_IMAGE_MAX_HEAP:-8g}"

while [[ $# -gt 0 ]]; do
    case "$1" in
        --graalvm-home) GRAALVM_HOME="${2:?}"; shift 2 ;;
        --maven) MAVEN_BIN="${2:?}"; shift 2 ;;
        --jobs) JOBS="${2:?}"; shift 2 ;;
        --work-dir) WORK_DIR="${2:?}"; shift 2 ;;
        *) fail "Unknown argument: $1" ;;
    esac
done

[[ -x "$GRAALVM_HOME/bin/native-image" ]] || fail "native-image not found in $GRAALVM_HOME"
CC_BIN="${CC:-$(command -v clang || command -v gcc || true)}"
[[ -n "$CC_BIN" ]] || fail "No C compiler (clang/gcc) found on PATH"

rm -rf "$WORK_DIR"
mkdir -p "$WORK_DIR/lib" "$WORK_DIR/data"

CP_FILE="$WORK_DIR/harness-runtime.cp"
"$MAVEN_BIN" -B -ntp -q -DskipTests -f "$SCRIPT_DIR/pom.xml" \
    compile dependency:build-classpath \
    -DincludeScope=runtime \
    -DexcludeScope=provided \
    -Dmdep.includeScope=runtime \
    -Dmdep.excludeScope=provided \
    -Dmdep.outputFile="$CP_FILE"
[[ -s "$CP_FILE" ]] || fail "Failed to generate runtime classpath"

RAW_CP="$(<"$CP_FILE")"
FILTERED_CP=""
IFS=':' read -r -a CP_ENTRIES <<< "$RAW_CP"
for entry in "${CP_ENTRIES[@]}"; do
    [[ -n "$entry" ]] || continue
    case "$entry" in
        */org/graalvm/*) continue ;;
    esac
    if [[ -z "$FILTERED_CP" ]]; then
        FILTERED_CP="$entry"
    else
        FILTERED_CP="$FILTERED_CP:$entry"
    fi
done
HARNESS_CP="$SCRIPT_DIR/target/classes:$FILTERED_CP"

"$GRAALVM_HOME/bin/native-image" \
    -J-Xmx"$NATIVE_IMAGE_MAX_HEAP" \
    -J-XX:+UseParallelGC \
    -J-XX:ActiveProcessorCount="$JOBS" \
    --shared --no-fallback \
    --initialize-at-build-time=org.slf4j \
    -H:+UnlockExperimentalVMOptions \
    -H:NumberOfThreads="$JOBS" \
    -H:Name="$WORK_DIR/lib/libelthoria_harness" \
    -H:+AddAllCharsets \
    -H:+ReportExceptionStackTraces \
    -H:+RemoveSaturatedTypeFlows \
    -H:IncludeResources='META-INF/services/.*' \
    -H:IncludeResources='META-INF/native-image/.*' \
    -H:IncludeResources='ai/elthoria/.*\.(json|yaml|yml|properties|txt)' \
    -H:IncludeResources='ai/kompile/.*\.json' \
    -H:IncludeResources='rules/.*' \
    -H:IncludeResources='oracle/.*' \
    -H:-SpawnIsolates \
    -H:-AOTPriorityInline \
    -H:-UnlockExperimentalVMOptions \
    -cp "$HARNESS_CP"

SMOKE_BIN="$WORK_DIR/emh_smoke"
shopt -s nullglob
FORBIDDEN_AWT=("$WORK_DIR/lib"/libawt* "$WORK_DIR/lib"/libfontmanager* "$WORK_DIR/lib"/liblcms* "$WORK_DIR/lib"/libjavajpeg*)
shopt -u nullglob
if [[ ${#FORBIDDEN_AWT[@]} -gt 0 ]]; then
    fail "Mobile AOT closure must not pull desktop AWT/ImageIO libraries: ${FORBIDDEN_AWT[*]}"
fi

"$CC_BIN" -O2 -Wall -Wextra \
    -I"$SCRIPT_DIR/include" \
    -L"$WORK_DIR/lib" \
    -Wl,-rpath,"$WORK_DIR/lib" \
    -o "$SMOKE_BIN" \
    "$SCRIPT_DIR/src/test/c/emh_smoke.c" \
    -lelthoria_harness

"$SMOKE_BIN" "$WORK_DIR/data"
ls -lh "$WORK_DIR/lib"/libelthoria_harness.*

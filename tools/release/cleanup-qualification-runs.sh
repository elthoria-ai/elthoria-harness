#!/usr/bin/env bash
# Remove disposable payloads, not receipts, from completed Elthoria test runs.
# Default: preview. Apply: bash tools/release/cleanup-qualification-runs.sh --apply
set -euo pipefail
shopt -s nullglob

apply=false
case "${1:-}" in
  '') ;;
  --apply) apply=true ;;
  *) printf 'Usage: bash %s [--apply]\n' "$0" >&2; exit 2 ;;
esac
[[ $# -le 1 ]] || { printf 'Unexpected arguments\n' >&2; exit 2; }
[[ -n ${HOME:-} && $HOME == /* && $HOME != / ]] || exit 2
root="$HOME/.elthoria/qualification"
[[ -d $root && ! -L $root && ! -L $HOME/.elthoria ]] || {
  printf 'Missing or symlinked qualification root; refusing cleanup.\n' >&2; exit 1;
}
[[ $(cd -- "$root" && pwd -P) == "$root" ]] || {
  printf 'Qualification root contains symlinked ancestors; refusing cleanup.\n' >&2; exit 1;
}
[[ -d /proc/self/fd ]] || { printf 'Linux /proc is required.\n' >&2; exit 1; }
command -v flock >/dev/null
exec 9>"$root/.cleanup.lock"
flock -n 9 || { printf 'Another cleanup is active.\n' >&2; exit 1; }

# Keep the latest diagnostic tree of EACH family, plus the current known failure.
# Artifact staging roots never match the strict eight-character run suffix.
newest_board=''
newest_web=''
for run in "$root"/harness-board-* "$root"/product-web-*; do
  [[ -d $run && ! -L $run ]] || continue
  name=${run##*/}
  if [[ $name =~ ^harness-board-[a-z0-9_]{8}$ ]]; then
    if [[ -z $newest_board || $run -nt $newest_board ]]; then newest_board=$run; fi
  elif [[ $name =~ ^product-web-[a-z0-9_]{8}$ ]]; then
    if [[ -z $newest_web || $run -nt $newest_web ]]; then newest_web=$run; fi
  fi
done

# Best-effort active-use guard: refuse the entire operation while a qualification
# driver runs. Also skip individual trees referenced by process argv/cwd/open FDs.
# This is not a process-admission lock: do not start tests while applying cleanup.
refs=()
for proc in /proc/[0-9]*; do
  [[ -r $proc/cmdline ]] || continue
  args=()
  while IFS= read -r -d '' arg; do args+=("$arg"); done <"$proc/cmdline" 2>/dev/null || true
  for arg in "${args[@]}"; do
    if [[ $arg == *test_product_web_chat_acceptance* ||
          $arg == *test_harness_board_acceptance* ||
          $arg == *product_web_ui_probe.cjs* ]]; then
      printf 'An active qualification driver exists; finish it before cleanup.\n' >&2
      exit 1
    fi
    [[ $arg == *"$root/"* ]] && refs+=("$arg")
  done
  for link in "$proc/cwd" "$proc"/fd/*; do
    target=$(readlink -- "$link" 2>/dev/null) || continue
    [[ $target == "$root/"* ]] && refs+=("$target")
  done
done

before=$(du -sk -- "$root")
before=${before%%[[:space:]]*}
count=0
for run in "$root"/harness-board-* "$root"/product-web-*; do
  [[ -d $run && ! -L $run ]] || continue
  name=${run##*/}
  [[ $name =~ ^(harness-board|product-web)-[a-z0-9_]{8}$ ]] || continue
  if [[ $run == "$newest_board" || $run == "$newest_web" || $name == product-web-gnjfh0vw ]]; then
    printf 'KEEP latest diagnostics: %s\n' "$name"
    continue
  fi
  active=false
  for ref in "${refs[@]}"; do
    if [[ $ref == "$run" || $ref == "$run/"* || $ref == *"$run/"* ]]; then active=true; break; fi
  done
  if $active; then printf 'KEEP active reference: %s\n' "$name"; continue; fi

  # Only fixed, immediate disposable child directories. No shell-expanded rm
  # target, no following symlinked roots, no removal of receipts/logs/screenshots.
  for child in home installation probe-classes tmp xdg elthoria workspace; do
    payload="$run/$child"
    [[ -d $payload && ! -L $payload ]] || continue
    if mountpoint -q -- "$payload"; then
      printf 'KEEP mounted payload: %s\n' "$payload"
      continue
    fi
    printf '%s %s\n' "$( $apply && printf REMOVE || printf PREVIEW )" "$payload"
    if $apply; then rm -r --one-file-system -- "$payload"; fi
    count=$((count + 1))
  done
done
after=$(du -sk -- "$root")
after=${after%%[[:space:]]*}
if $apply; then
  printf 'Removed %d payload directories; reclaimed %d KiB allocated space.\n' "$count" "$((before - after))"
else
  printf 'Preview only: %d payload directories. Run with --apply to delete.\n' "$count"
fi
printf 'Candidate artifacts, latest run trees, receipts, logs and screenshots retained.\n'

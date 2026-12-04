---
name: elthoria-play
display_name: Start Elthoria Play
description: Establish a safe campaign context and begin or resume player-facing Elthoria play.
category: game-master
tools: mcp_tool_search, mcp_tool_call
---
# Start or resume Elthoria play

Use the player's request as context: {{args}}

1. Read the player-safe state first with
   `mcp_tool_call {"tool":"mcp__elthoria__get_play_dashboard","arguments":{}}`.
2. If the dashboard says setup is required, discover campaigns with the exact catalog query
   `mcp_tool_search {"query":"list_games"}` and call the returned
   `mcp__elthoria__list_games` target. Ask the player when more than one campaign is
   plausible. Never treat a suggested campaign as selected.
3. Read `mcp__elthoria__get_play_connection` with `{}` to identify this runtime's transport.
   On per-client stdio, establish an approved selection with
   `mcp_tool_call {"tool":"mcp__elthoria__set_session_context","arguments":{"campaign_id":...}}`;
   include `character_id`, `campaign_map_id`, or `grid_id` only when known and intended.
   Shared transports do not support that pin: pass the approved `campaign_id` explicitly
   on each domain read/command and dashboard read instead.
4. Verify any context mutation by calling
   `mcp__elthoria__get_play_dashboard` again (with explicit campaign on shared transport)
   before saying play is ready.
5. Continue from the returned Scene, Combat, Map, and Next lines. Use
   `mcp_tool_search` before any target whose schema is uncertain.

## Attach a GM board UI only when requested

- Use `get_play_connection` from this same MCP connection. Only a READY result with a
  non-null `apiBaseUrl` describes an attachment origin. Its `runtimeId` is correlation
  metadata, NOT authentication; the URL expires when a private child exits. Do not start
  another server/database owner merely to show a board. No UI has been started by this read.
- The pinned TUI dashboard is a read-only summary, not a grid renderer. A trusted external
  browser/UI attaches to that API origin; do not claim native TUI grid rendering or UI startup.
- Discover `list_saved_grids`, `get_tactical_board`, and `apply_tactical_board_command`.
  Select saved-grid and campaign IDs deliberately. Activation requires the loaded
  `board_revision`, unique `command_id`, explicit layout and approved `base_cells` when
  legacy glyphs obscure terrain. Never guess an underlay or silently claim ownership.
- Tactical snapshots are `audience: GM`, `playerSafe: false`; never forward them to a
  player-facing view. A client opt-in or connection URL is not permission proof.
- Use the exact observed revision for a supported entity move. It is GM board editing,
  NOT combat/rules-validated movement or automatic world advancement. UI intents are requests,
  not successful actions. For campaign hex edits, use the corresponding `get_hex_board` /
  `apply_hex_board_command` read/command pair rather than stale whole-map replacement.
- After success re-read the relevant board and dashboard. On stale/conflict, re-read and
  obtain a new approved choice; never silently rebase. Retry an uncertain network result
  only with the identical complete request, original revision and command ID.

These instructions orchestrate MCP calls; they do not execute them by themselves. Only
claim that context or game state changed after `mcp_tool_call` returns success. Keep the
answer player-facing, concise, and free of raw payloads or hidden-GM speculation.

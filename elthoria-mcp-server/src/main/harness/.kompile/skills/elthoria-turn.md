---
name: elthoria-turn
display_name: Run Elthoria Turn
description: Resolve one grounded player turn through Elthoria tools and verify resulting state.
category: game-master
tools: mcp_tool_search, mcp_tool_call
---
# Run one grounded turn

Resolve this player turn: {{args}}

1. Establish current context with
   `mcp_tool_call {"tool":"mcp__elthoria__get_play_dashboard","arguments":{}}`.
   On shared transport include the explicitly approved `campaign_id`; do not attempt a
   process-wide pin. If setup is required, follow `/elthoria-play` rather than guessing IDs.
2. Translate the declared action into the narrowest live domain tool. Use
   `mcp_tool_search` for its schema, then call the exact `mcp__elthoria__...` target
   through `mcp_tool_call`.
3. For uncertain outcomes, roll before narrating them. Prefer exact targets such as
   `mcp__elthoria__roll_skill_check`, `mcp__elthoria__roll_saving_throw`, or
   `mcp__elthoria__roll_attack`; use `mcp__elthoria__roll_dice` only for a generic roll.
4. Let Elthoria own combat order. Start it with `mcp__elthoria__start_combat`, modify it
   with the campaign-scoped combatant/initiative tools, and advance only with
   `mcp__elthoria__next_turn` after the active combatant's consequences are resolved.
   Treat the dashboard round and current actor as authoritative; never track initiative
   in prose or use a tracker from another campaign. An explicit `campaign_id` must match
   the pinned campaign.
5. Treat proposals and failed calls as not done. After every mutation, verify with the
   relevant read tool and finish with
   `mcp__elthoria__get_play_dashboard` so the visible state is current.
6. Narrate only what the successful results establish. Present consequences and a clear
   next choice without dumping internal JSON, NPC stat blocks, secrets, or rule internals.

## Board requests

For a board-related action, discover the live persisted-board schemas first. Read
`get_tactical_board` / `get_hex_board` with explicit campaign and saved-grid/map IDs, then
use the corresponding `apply_tactical_board_command` / `apply_hex_board_command` with the
exact observed revision and a unique command ID. Tactical activation requires explicit
layout and approved base cells when needed. Supported tactical entity placement is a GM
edit, not rules-validated movement: do not use it to bypass initiative or infer a world tick.
Keep GM-only snapshots (`playerSafe: false`) out of player-facing output.

A renderer intent, proposal or failed command is not canon. Verify the successful board
snapshot and `get_play_dashboard`. Conflicts require a fresh read and approved choice, not
a silent rebase; uncertain network retries must retain the exact complete request and ID.
For an external GM UI, `get_play_connection` supplies this same runtime's local API origin
only when READY. Do not launch a second server or claim it starts a UI or renders the grid
inside the read-only TUI dashboard. Shared transports still require explicit campaign IDs.

This skill is prompt orchestration, not direct execution. Never say an attack, turn,
travel step, HP change, or world advance occurred until its MCP result succeeds.

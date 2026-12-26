---
name: elthoria-board-watch
display_name: Watch Physical or VTT Tabletop Board
description: Capture a real tabletop or VTT board via Kompile computer/phone/browser tools + VLM, map minis onto the 5-ft square grid, reconcile moves against combat or roleplay rules, and record the session beat.
category: game-master
tools: mcp_tool_search, mcp_tool_call, computer, phone, browser, dictation
---
# Watch & Sync Physical or VTT Board (5 ft = 1 square)

Process this tabletop board update: {{args}}

All Kompile capture tools (`computer`, `phone`, `browser`, `dictation`) are gated by host
permissions — never bypass permissions or execute shell commands to capture screens.
Treat VLM visual detections as untrusted proposals until reconciled and committed through
Elthoria's canonical 5-ft square board and combat services.

## 1. Establish campaign, board, and calibration
1. Call `mcp__elthoria__get_play_dashboard` and `mcp__elthoria__get_tactical_board`
   for the active `campaign_id` and `saved_grid_id`.
2. Call `mcp__elthoria__list_board_minis` to check whether the 4-corner calibration
   (`feet_per_cell = 5`) and miniature visual bindings exist.
3. If uncalibrated:
   - Capture the board (`computer {"action":"screenshot"}` for desktop/OBS/VTT window,
     `phone {"action":"screenshot"}` for an overhead mobile camera, or
     `browser {"action":"screenshot"}` for a browser VTT).
   - Identify the 4 clockwise pixel corners of the playable 5-ft grid (`[TL, TR, BR, BL]`)
     and save them with `mcp__elthoria__calibrate_physical_board`.
   - Bind each miniature/token to its board `subject_id` (plus `character_id`,
     `encounter_entry_id`, `stealth_npc_id`, and/or `world_sim_entity_id`) using
     `mcp__elthoria__register_board_mini` (color, base tag, visual cue).

## 2. Capture frame + optional player voice/text input
1. Capture the latest frame via `computer` / `phone` / `browser` (`screenshot`). Record the
   returned file path and Kompile replay frame reference if available.
2. If players are speaking at the table and voice capture is requested, transcribe their
   declaration with `dictation {"action":"listen"}` (or use the user's chat text as
   `player_utterance`).
3. Call `mcp__elthoria__prepare_board_vision_frame` with `source_image_path`.
   - It warps the board top-down, draws crisp `(x,y)` 5-ft coordinate labels on every square,
     highlights `changedCells`, and sets `handOcclusionDetected=true` if a hand/arm covers
     a large region.
   - If `handOcclusionDetected` is true, wait briefly and re-capture rather than guessing.

## 3. Two-stage VLM mini & position identification
1. Inspect the rectified labeled board image (`rectifiedLabeledImagePath`) and identify every
   visible mini's `(cell_x, cell_y)` coordinate by reading the printed coordinate badge in its
   square — do not count squares from the edge.
2. For any ambiguous or visually similar mini in `changedCells`, call
   `prepare_board_vision_frame` with `focus_cell_x` / `focus_cell_y` (or `computer {"action":"zoom", ...}`)
   to inspect a native-resolution crop before assigning its `matched_mini_id` / `base_tag`.

## 4. Reconcile against 5-ft rules (Combat vs. Roleplay)
1. Call `mcp__elthoria__ingest_board_observation` with `occupants`, `player_utterance`,
   `replay_frame_id`, and `mode="AUTO"` (or explicit `"COMBAT"` / `"ROLEPLAY"`).
2. Inspect the returned `BoardSyncProposal`:
   - In **COMBAT**, Elthoria checks initiative turn order, ordinary ground speed allowance,
     5/10/5 diagonals, difficult terrain (10 ft ortho / 15 ft diag), walls, and occupancy.
   - If `illegalMoveCount > 0` or `ambiguousCount > 0`, report the exact `ruleIssue`
     (e.g., *"Valeros moved 35 ft; speed allowance is 30 ft"* or *"moved out of turn"*) and
     ask the GM/player to correct the mini or explicitly select `approved_delta_ids`.
   - In **ROLEPLAY**, legal unobstructed 5-ft moves update the board, run stealth LOS checks,
     append a session journal beat, and push bound entity observations into the active
     living-world simulation graph.

## 5. Commit, verify, and narrate
1. Call `mcp__elthoria__commit_board_sync` with `proposal_id` (and `approved_delta_ids` when
   selectively approving) plus `record_journal: true` and `sync_world_sim: true`.
2. Verify committed state with `mcp__elthoria__show_tactical_board` and
   `mcp__elthoria__get_play_dashboard`.
3. Narrate only the committed moves, rule flags, stealth sight alerts, and world consequences.

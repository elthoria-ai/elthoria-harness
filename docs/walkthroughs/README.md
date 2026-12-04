# Roleplay Walkthroughs

These step-by-step walkthroughs show how to run real tabletop sessions using Elthoria's roleplay tools — either interactively through the Kompile GM harness (`elthoria` / `elthoria web`) or directly against `elthoria server` from any MCP client.

Every walkthrough uses **original, clean scenario data** (*Lanterns at Greywater*) so you can follow along in a disposable workspace without importing any third-party datasets.

---

## The five-step External-GM Turn Loop

Whether you are playing solo or guiding a group, every turn in Elthoria follows the same grounded loop:

1. **Discover & Query** — confirm active context (`get_session_context`, `get_play_dashboard`, `get_combat_status`, `get_world_sim_overview`).
2. **Roll Uncertain Outcomes** — roll dice, checks, or oracle questions (`roll_dice`, `roll_skill_check`, `roll_weapon_attack`, `fate_check`, `roll_custom_table`).
3. **Commit Authoritative Mutations** — update HP, advance initiative, edit boards, record world events, or advance a week (`update_hit_points`, `execute_combat_command`, `next_turn`, `report_world_event`, `advance_world_week`).
4. **Verify & Refresh** — confirm the mutation succeeded and refresh `get_play_dashboard` (automatic in the Kompile harness TUI). If something went wrong, roll back cleanly with `undo_last_action`.
5. **Narrate Only Canon** — deliver player-facing narration backed strictly by tool results, keeping `audience: GM` / `gm_only` state private.

---

## Choose a walkthrough

| Walkthrough | What you will practice | Primary tools |
| --- | --- | --- |
| **[1. Launching Your First Campaign](/walkthroughs/first-campaign)** | Create an empty campaign, pin stdio context, build & equip a hero, seed a blank living world, log a journal entry, and verify persistence | `create_game`, `set_session_context`, `create_character`, `add_class_level`, `equip_weapon`, `get_combat_sheet`, `create_world_sim`, `create_journal_entry`, `get_play_dashboard` |
| **[2. Tactical Combat, Initiative & Stealth](/walkthroughs/combat-and-tactics)** | Activate a tactical battle board, configure movement terrain, run initiative, ask the DF-QuAD tactical advisor, execute adjudicated attacks/moves, and run a stealthed NPC ambush | `generate_grid`, `save_grid`, `apply_tactical_board_command`, `start_combat`, `roll_initiative`, `recommend_combat_action`, `execute_combat_command`, `initialize_stealth_npc`, `stealth_perception_check`, `next_turn` |
| **[3. Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)** | Build custom weighted tables, roll `fate_check` with live chaos factor, inspect deterministic story candidates, preview consequences counterfactually, plan party travel, and advance a world week | `create_table`, `add_table_entry`, `roll_custom_table`, `fate_check`, `roll_random_event`, `get_world_story_candidates`, `preview_world_story_choice`, `choose_world_story_candidate`, `plan_party_travel`, `advance_world_week`, `explain_world_fact` |
| **[4. Hex Crawls, Dungeons & Persisted Boards](/walkthroughs/maps-and-exploration)** | Generate an overland hex campaign map, edit hexes safely with revision checks, link a procedural dungeon grid to a hex, inspect ASCII/ANTLR map DSLs, and attach a same-runtime local board UI | `generate_world_map`, `get_hex_board`, `apply_hex_board_command`, `create_hex_location`, `generate_encounter_for_hex`, `link_grid_to_hex`, `generate_procedural_layout`, `get_play_connection` |
| **[5. Rulebooks, Lorebooks & Content Workbench](/walkthroughs/lore-and-content-workbench)** | Author keyword-triggered Lorebooks, crawl user-owned documents into the unified Kompile knowledge base, and step through the guarded PDF Content Workbench & Pathfinder 1e roll-table catalog import | `create_lorebook`, `create_lorebook_entry`, `get_activated_entries`, `elthoria_knowledge_workspace`, `elthoria_content_sources`, `elthoria_document_inspect`, `elthoria_content_publish`, `elthoria_content_playable_import` |

---

## Built-in Kompile play skills

When running inside `~/.elthoria/bin/elthoria`, you can invoke the packaged prompt-orchestration skills directly in chat:

- `/elthoria-play` — orient the GM on the active campaign, dashboard, and current scene
- `/elthoria-turn` — run one full grounded turn (query → roll → mutate → verify → narrate)
- `/elthoria-recap` — produce a player-safe recap grounded in journal entries and world chronology
- `/elthoria-rules` — look up exact rules/mechanics across Elthoria typed records and local Kompile search/graph tools
- `/elthoria-content` — drive the guarded PDF Content Workbench intake, review, publication, and qualification flow

*(Need help authenticating a model provider, switching models with `/model`, or running in the browser with `kompile chat --web`? See **[Upstream Kompile Agent Walkthroughs ↗](https://getkompile.github.io/kompile/getting-started/agent-walkthroughs)**.)*

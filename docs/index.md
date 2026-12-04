---
layout: home

hero:
  name: Elthoria Harness
  text: The Authoritative State Engine for AI-Assisted Tabletop Roleplay
  tagline: Self-contained AI tabletop GM harness with deterministic rules, combat & stealth tracking, living world simulation, zero-Angular tactical & hex boards, and 300+ MCP tools — with Kompile bundled in one download.
  image:
    light: /images/logo/elthoria-logo-blue.svg
    dark: /images/logo/elthoria-logo-white.svg
    alt: Elthoria Harness Logo
  actions:
    - theme: brand
      text: For Game Masters
      link: /gm/
    - theme: alt
      text: For Developers
      link: /developers/
    - theme: alt
      text: Start a Campaign
      link: /walkthroughs/first-campaign

features:
  - title: Deterministic Rules & Character Sheets
    details: Pathfinder-style ability breakdowns, typed bonus stacking, buffs & conditions, spell preparation and slots, equipment, NPC statblock parsing, and full combat sheets via MCP.
    link: /roleplay-tools/characters-and-rules
    linkText: Characters & rules tools
  - title: Tactical Combat, Initiative & Stealth
    details: Campaign-scoped initiative tracker, DF-QuAD tactical action advisor, adjudicated combat commands with idempotency receipts, and an AI stealth NPC state machine with Perception checks.
    link: /roleplay-tools/combat-and-stealth
    linkText: Combat & stealth tools
  - title: Living World Simulation & Oracle
    details: Deterministic weekly world simulation with factions, conflicts, rumors, travel plans, counterfactual story-choice previews, and a generic percentile fate oracle bound to live chaos factor.
    link: /roleplay-tools/living-world-and-scenes
    linkText: World sim & oracle tools
  - title: Hex Maps, Dungeons & Persisted Boards
    details: Procedural hex world generation, ASCII + ANTLR map DSLs, revision-checked hex and tactical boards, encounter linking, and same-runtime GM board attachment.
    link: /roleplay-tools/maps-and-boards
    linkText: Maps & boards tools
  - title: Content Workbench & Unified Knowledge
    details: Guarded PDF inspection, pinned parsing profiles, reviewable library publication, Pathfinder 1e roll-table catalog import, keyword-triggered Lorebooks, and one folder-local Kompile KB.
    link: /roleplay-tools/content-workbench-and-rag
    linkText: Content workbench & RAG
  - title: Self-Contained with Kompile Bundled
    details: Ships in one portable cross-platform download with Kompile CLI + Web Chat bundled under runtime/kompile — no separate Kompile installation, no Angular toolchain, and automatic runtime provisioning on first launch.
    link: /getting-started/upstream-kompile
    linkText: How Elthoria & Kompile fit together
---

<InstallWidget />

<div class="vp-doc" style="max-width: 820px; margin: 0 auto 48px;">

## Choose your path

| If you are… | Start here | Highlighted guides |
| --- | --- | --- |
| **A Game Master or Solo Player** running tabletop campaigns | **[For Game Masters & Players](/gm/)** | [How Your AI GM Remembers](/gm/memory) · [Running Sessions & Prep](/gm/running-sessions) · [5 Tabletop Walkthroughs](/walkthroughs/) |
| **A Developer or Integrator** hosting, extending, or building on Elthoria | **[For Developers](/developers/)** | [Memory Architecture Deep Dive](/concepts/memory) · [MCP Server & Tools](/roleplay-tools/) · [Upstream Kompile Integration](/getting-started/upstream-kompile) |

---

## Real-world GM scenarios: how the harness assists you at the table

Elthoria is built for the real bottlenecks that slow down tabletop sessions, break continuity across months of play, or derail prose-only AI chat. Here are six concrete situations you hit as a Game Master — and exactly how the harness handles each one.

### 1. Mid-combat crunch & bonus-stacking disputes
> *"Wait — Rowan has **Bless**, **Power Attack**, and flanking, and just drank **Bull's Strength**. What's the exact attack modifier, did it hit AC 17, and who's up next?"*

- **How you use it:** Tell the harness *"Apply Bull's Strength and Power Attack to Rowan, check his attack breakdown, roll his longsword strike against the Smuggler, and advance the turn."* (Or run `/elthoria-turn`.)
- **What the harness does:** Calls `apply_buff_to_character` / `toggle_character_buff` → `get_attack_bonus_breakdown` (applying typed stacking rules deterministically instead of LLM arithmetic) → `roll_weapon_attack` & `roll_damage` → `update_hit_points` → `next_turn`, while automatically refreshing the pinned `get_play_dashboard`.
- **When someone forgets a reaction:** Call `undo_last_action` to roll back the hit or turn cleanly without manually editing a sheet.
- **Full guide:** [Walkthrough 2: Tactical Combat, Initiative & Stealth](/walkthroughs/combat-and-tactics)

### 2. Players go completely off-rail in a sandbox
> *"They ignored the guild bounty, hired a skiff at midnight, and sailed straight to an unmapped coastal ruin you haven't prepped."*

- **How you use it:** Ask *"Roll coastal atmosphere and weather, check the oracle on whether smugglers are already anchored at the ruin, generate a tactical dungeon layout for hex (4, 6), and stat out a CR 2 sentry."*
- **What the harness does:** Batches `bulk_roll_tables` / `generate_exploration_set` (mixing built-in neutral tables with your custom weighted tables), resolves `fate_check` using the living world's live chaos factor (logging the ruling as canon), generates and links a playable battle map via `generate_procedural_layout` + `save_grid` + `link_grid_to_hex`, and persists the new NPC via `create_npc` or `parse_npc_statblock`.
- **Why it helps:** Everything improvised at 10 PM is saved with real IDs, coordinates, and journal links — so when the party returns six sessions later, the ruins, hex terrain, and survivors are still exactly where you left them.
- **Full guides:** [Walkthrough 3: Living World & Oracle](/walkthroughs/living-world-and-oracle) · [Walkthrough 4: Hex Crawls & Boards](/walkthroughs/maps-and-exploration)

### 3. Running a stealthed assassin without accidentally leaking spoilers
> *"An invisible or hidden rogue is stalking the party across wet pier planks, and you want fair Pathfinder 1e Perception checks without exposing the foe's coordinates."*

- **How you use it:** Put the ambusher into Elthoria's stealth runtime (`initialize_stealth_npc`), queue their stalking path (`plan_stealth_moves` / `execute_stealth_move`), and ask the harness to resolve each PC's Perception check as they cross the pier.
- **What the harness does:** Evaluates `stealth_perception_check` against the NPC's active Stealth total and `SquarePerceptionGeometry`, runs tactical movement rules (`execute_combat_command` with `adjudicate_npc_move` over `square-single-cell-ground.v2` difficult terrain), and enforces strict separation between GM-only snapshots (`get_tactical_board` / `get_stealth_npc`, marked `audience: GM`, `playerSafe: false`) and player-safe dashboard summaries (`get_play_dashboard`).
- **Full guide:** [Walkthrough 2: Tactical Combat, Initiative & Stealth](/walkthroughs/combat-and-tactics)

### 4. Between-session prep: advancing the world while the party travels
> *"The party spends two weeks marching north. What do the rival factions do, what rumors reach the tavern, and what happens if they side with the Dockmasters instead of the Harbor Watch?"*

- **How you use it:** Schedule travel (`plan_party_travel`), advance time deliberately (`advance_world_week` — background auto-ticks are disabled so time only moves on your cue), then ask *"Show me this week's digest, active rumors, and grounded story candidates — and preview what happens if the party exposes the guild."*
- **What the harness does:** Queries `get_world_latest_week`, `get_world_rumors`, and `get_world_story_candidates`, clones the simulation in isolation via `preview_world_story_choice` to show counterfactual consequences **without mutating canon**, commits only what the players actually pick (`choose_world_story_candidate`), and traces any surprising outcome back to its causal derivation via `explain_world_fact` and `query_historical_world_graph`.
- **Full guide:** [Walkthrough 3: Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)

### 5. Instant session recaps & catching lore contradictions after 12+ sessions
> *"Wait — didn't Harbor Master Pell lose the brass key in Session 4? Give me a spoiler-free recap for the players and verify my opening monologue doesn't contradict canon."*

- **How you use it:** Run `/elthoria-recap` before players sit down, and check active World Info triggers before narrating a big reveal.
- **What the harness does:** Pulls chronological facts from `get_game_journal_entries` and `get_world_event_log`, checks which keyword-triggered Lorebook entries fire on recent dialogue (`get_activated_entries`), searches your indexed campaign docs via Kompile's local `knowledge_search` and `graph_reasoning_query`, and validates drafted GM prose against authoritative world state with `validate_narration`.
- **Full guide:** [Walkthrough 5: Rulebooks, Lorebooks & Content Workbench](/walkthroughs/lore-and-content-workbench)

### 6. Bringing your own rulebook PDFs & homebrew tables safely into play
> *"You own a 40-page Pathfinder 1e homebrew supplement PDF with encounter tables, monster notes, and GM-only plot twists. You want the encounter tables rollable and the player lore searchable — without leaking GM secrets."*

- **How you use it:** Run `/elthoria-content` inside the Kompile harness.
- **What the harness does:** Registers immutable originals outside shared retrieval (`elthoria_content_sources`), inspects physical pages deterministically (`elthoria_document_inspect`), builds an explicit extraction plan for Kompile's outer `pipeline` tool (`elthoria_content_parse_plan`), validates and reviews untrusted captures (`elthoria_content_validate` / `elthoria_content_review`), publishes only accepted `player_safe` derivatives into `data/input_documents/elthoria/` (`elthoria_content_publish`), and atomically imports verified Pathfinder 1e roll tables into `table_roller_catalog` (`elthoria_content_playable_import`) so you can roll them live with `roll_custom_table`.
- **Full guide:** [Walkthrough 5: Rulebooks, Lorebooks & Content Workbench](/walkthroughs/lore-and-content-workbench)

---

## What the Elthoria harness assumes

Elthoria is built around three practical rules for running long-form, stateful tabletop campaigns with AI Game Masters and solo players:

- **The server owns canon; the model owns narration.** Never ask an LLM to remember hit points, spell slots, bonus stacking, initiative order, hex coordinates, or faction treaties in prose. Every roll (`roll_dice`, `roll_weapon_attack`, `fate_check`), every state mutation (`update_hit_points`, `advance_world_week`, `apply_tactical_board_command`), and every lookup (`get_play_dashboard`, `get_world_sim_overview`) goes through deterministic MCP tools backed by persistent storage.
- **Query before narrating; roll before resolving; verify before claiming canon.** Every GM turn follows the same loop: inspect live state, roll uncertain outcomes, commit mutations explicitly, refresh `get_play_dashboard`, and narrate only what actually succeeded. Proposed actions and failed commands never silently become canon, and reversible mutations can be rolled back cleanly with `undo_action` / `undo_last_action`.
- **Separate the reasoning harness from the roleplay state engine.** Elthoria deliberately stays a headless RPG domain runtime and MCP server (`~/.elthoria`) while the upstream **[Kompile Harness](https://getkompile.github.io/kompile/)** owns model providers, OAuth/API credentials, chat transcripts, persistent memory, policy enforcement, local model serving, and document crawling/knowledge graphs.

## What Elthoria Harness is not

- **Not a replacement for the upstream Kompile CLI or Web Harness.** For model setup, provider authentication, slash commands, subagent tiering, Enforcer/Judge policies, peer sync, or local GPU models, use the upstream **[Kompile Documentation](https://getkompile.github.io/kompile/)**.
- **Not a prose-only "AI dungeon" prompt wrapper.** Elthoria enforces explicit campaign IDs, revision-checked board edits, idempotent combat commands, visibility boundaries (`gm_only` vs. `player_safe`), and deterministic bonus math.
- **Not a bundle of proprietary third-party rulebooks or datasets.** Built-in random tables are neutral original examples. Users bring their own reviewed rulebooks, PDFs, and custom CSV/Markdown tables into their local `~/.elthoria` workspace.

## How Elthoria layers onto upstream Kompile

| Layer | Owned by | What it provides | Learn more |
| --- | --- | --- | --- |
| **Roleplay State & MCP Tools** | **Elthoria Harness** (`~/.elthoria`) | 300+ RPG tools: characters, rules/bonuses, combat/initiative/stealth, dice/oracle/tables, living world sim, hex/tactical boards, journals, lorebooks, and the PDF content workbench. | [Roleplay Tools Overview](/roleplay-tools/) |
| **Reasoning Harness, Chat & Models** | **Upstream Kompile** (`~/.kompile`) | Interactive TUI (`kompile chat`), browser workspace (`kompile chat --web`), cloud/local model routing, OAuth/API auth, Enforcer, Judge, subagents, skills, and reminders. | [Kompile Docs ↗](https://getkompile.github.io/kompile/) |
| **Knowledge Base, RAG & Graphs** | **Shared Folder Identity** (`~/.elthoria/kompile-harness`) | One folder-scoped Kompile project (`kompile-harness-knowledge`) crawling `data/input_documents/elthoria/` into `data/crawls/.../graph.kgraph` — no second Kompile backend. | [Upstream Kompile Bridge](/getting-started/upstream-kompile) |
| **Memory & Recall (5 Layers)** | **Elthoria + Kompile** (`elthoria-memory` & `~/.kompile/memory`) | Authoritative canon, epistemic campaign facts, bounded `<untrusted-memory>` turn recall, journals/Lorebooks, folder-local KB, and Kompile `<memory_context>` + BM25/dense search. | [Memory Deep Dive](/concepts/memory) |
| **Optional Game UI & Persistence Host** | **`elthoria-game`** (`campaign-builder` JAR) | Headless Spring Boot application artifact composed into `elthoria.dist` (and optional Angular play panels via `-Delthoria.web`). | [Installation & Builds](/getting-started/installation) |

## Next steps

- **New to Elthoria?** Follow the **[Quick Start](/getting-started/)** to verify your install with `elthoria doctor`, then play through **[Walkthrough 1: Launching Your First Campaign](/walkthroughs/first-campaign)**.
- **Want to understand how campaign memory works?** Read the **[Memory Deep Dive](/concepts/memory)** covering authoritative canon, `elthoria-memory`, Lorebooks, `kompile-harness-knowledge`, and Kompile persistent memory (`<memory_context>`, FTS5/BM25, dense vectors, and `/enforcer memory`).
- **Running combat or stealth encounters?** Walk through **[Walkthrough 2: Tactical Combat, Initiative & Stealth](/walkthroughs/combat-and-tactics)** covering initiative, DF-QuAD recommendations, adjudicated combat commands, and stealthed NPCs.
- **Playing solo or sandbox campaigns?** Walk through **[Walkthrough 3: Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)** for `fate_check`, custom weighted tables, story candidates, counterfactual previews, and weekly world advancement.
- **Building hex crawls and battle grids?** Walk through **[Walkthrough 4: Hex Crawls, Dungeons & Persisted Boards](/walkthroughs/maps-and-exploration)** for `generate_world_map`, ANTLR map DSLs, and revision-checked boards.
- **Bringing your own rulebooks and PDFs?** Walk through **[Walkthrough 5: Rulebooks, Lorebooks & Content Workbench](/walkthroughs/lore-and-content-workbench)** for keyword-triggered Lorebooks, unified Kompile crawling, and guarded Pathfinder 1e roll-table catalog imports.
- **Want deeper harness tooling (models, auth, Enforcer, Judge, local GPUs, peers, spins)?** Head to the upstream **[Kompile Harness Documentation ↗](https://getkompile.github.io/kompile/)**.

</div>

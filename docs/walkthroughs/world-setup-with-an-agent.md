# Setting Up a World with an AI Agent (Player, GM & Developer Overview)

Elthoria already includes deep guides for every piece of a living campaign — world simulation layers, persistent NPCs, hex maps, Obsidian vaults, PDF rulebooks, and 358 deterministic MCP tools. This page ties all of those existing resources together in one place and walks through **how to set up a brand-new campaign world using an AI agent** from three perspectives:

- **[Player Perspective](#player-perspective-spoiler-free-world-setup)** — spin up a living world with your AI GM in five minutes while staying completely spoiler-free.
- **[GM Perspective](#gm-perspective-co-authoring-curating-a-living-world)** — co-author factions, settlements, persistent NPCs, hex boards, rumors, secrets, and custom tables with an AI co-pilot.
- **[Developer Perspective](#developer-perspective-programmatic-mcp-headless-world-setup)** — provision worlds deterministically over MCP (`stdio`/`sse`) or headless `elthoria exec` / `stream-json` using the exact tool contracts and persistence layers.

---

## Map of Existing World-Building Resources

Before diving into the walkthroughs, here is where every deeper topic already lives across the documentation so you can jump straight to the detail you need:

| What you need | Player / GM Guide | Hands-On Walkthrough | Developer / Architecture Spec |
| --- | --- | --- | --- |
| **How the 6 world layers work** *(realms, markets, hexes, settlements, factions, cast, rumors)* | [How an Elthoria World Works](/gm/how-a-world-works) | [3. Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle) | [Living World Architecture](/concepts/world-architecture) |
| **How choices & history persist** *(weekly chronicles, delayed crises, causal traces)* | [Persistent History & Choices](/gm/history-and-consequences) | [3. Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle) | [Persistent History & Causality](/concepts/persistent-history-and-causality) |
| **NPCs, parties & off-screen agency** *(traits, goals, dispositions, non-omniscient AI)* | [How Persistent NPCs Work](/gm/persistent-npcs) · [Parties & NPC Conversations](/gm/party-and-npcs) · [How NPCs & World Decide](/gm/how-npcs-and-world-think) | [1. Launching Your First Campaign](/walkthroughs/first-campaign) | [Persistent NPCs & Lifecycle](/concepts/persistent-npcs) · [Agent Reasoning & Decisions](/concepts/agent-reasoning-and-decisions) |
| **Hex crawls, dungeons & boards** *(persisted terrain, linked battle grids)* | [Maps & Living World Guide](/gm/maps-and-living-world) · [Combat, Movement & Stealth](/gm/combat) | [4. Hex Crawls, Dungeons & Persisted Boards](/walkthroughs/maps-and-exploration) | [ANTLR DSL & World Sim Format](/concepts/antlr-and-world-sim-format) · [Maps & Boards MCP Tools](/roleplay-tools/maps-and-boards) |
| **Lore, memory, Obsidian & PDFs** *(Lorebooks, RAG bookshelf, Fantasy Statblocks, roll tables)* | [How Your AI GM Remembers](/gm/memory) · [Connecting Obsidian & Graphs](/players/obsidian) · [Random Tables & Oracle](/gm/tables) | [5. Rulebooks, Lorebooks & Content Workbench](/walkthroughs/lore-and-content-workbench) | [Memory Architecture Deep Dive](/concepts/memory) · [World State Presented to an LLM](/concepts/llm-world-context) · [Content Workbench & RAG Tools](/roleplay-tools/content-workbench-and-rag) |
| **Solo play, VTTs & save backups** *(Foundry VTT bridge, `ELTHORIA_HOME` portability)* | [For Solo Players](/players/) · [Foundry VTT & External VTTs](/gm/vtt) · [Campaign Saves & Backups](/gm/campaign-saves) | [1. Launching Your First Campaign](/walkthroughs/first-campaign) | [Total Campaign Save State](/concepts/campaign-save-state) · [CLI & Launcher Reference](/reference/cli-and-launcher) · [Headless & Streaming Mode](/reference/streaming-and-headless) |
| **Full MCP tool contracts** *(358 tools, 11 resources, 17 prompts)* | [Running Sessions: Combat, Stealth, Maps & Prep](/gm/running-sessions) | [Walkthroughs Overview](/walkthroughs/) | [Living World & Scenes MCP Tools](/roleplay-tools/living-world-and-scenes) · [358 Roleplay MCP Tools](/roleplay-tools/) · [MCP Server & Prompts](/reference/mcp-and-prompts) |

---

## Three Ways to Bootstrap Any World

Regardless of which perspective you wear, every Elthoria world starts from one of three patterns — and you can blend them at any time:

| Bootstrap mode | Best for | What the agent does |
| --- | --- | --- |
| **1. Generated Living World** *(fastest — ~2 min)* | Solo players and GMs who want an immediate frontier with factions, settlements, trade markets, persistent NPCs, and a hex map ready to explore | Runs `create_world_sim` with `blank_canvas: false`, a theme (`FRONTIER`, `GRIM_DARK`, `WAR_TORN`, `MYTHIC`, `EXPLORATION`, `PEACEFUL`, `BALANCED`, `POST_APOCALYPTIC`), and a difficulty preset (`StoryFirst`, `Balanced`, `HostileWorld`, `CruelWorld`). |
| **2. Blank Canvas + Co-Authoring** *(total homebrew control)* | GMs with a specific setting bible or players who want to grow a map one region at a time | Runs `create_world_sim` with `blank_canvas: true`, then populates **regions → settlements & factions → persistent NPCs → rumors & secrets** via `ingest_world_lore` and `add_world_entity`. |
| **3. Seeded from Obsidian / PDFs** *(bring your existing vault)* | Players and GMs who already keep campaign notes, `.canvas` boards, Fantasy Statblocks, roll tables, or PDF rulebooks | Indexes `Player-Safe/` notes into `graph.kgraph` (`elthoria harness` / `elthoria source ingest obsidian --local`), imports NPCs & roll tables (`import_obsidian_statblocks`, `import_obsidian_roll_tables`, `/elthoria-content`), then seeds the world simulation from them. |

---

## Player Perspective: Spoiler-Free World Setup

**Goal:** Go from a fresh `elthoria web` window to standing in your first town with a real character sheet, a live hex map, and a breathing world behind the scenes — **without ever seeing GM secrets, hidden villains, or unrevealed plots**.

> [!TIP]
> New to solo play in Elthoria? Pair this setup with **[Elthoria for Solo Players](/players/)** for the full Session 0 → combat → hex crawl → recap loop, and **[Connecting Obsidian & Graphs](/players/obsidian)** if you keep a personal campaign notebook.

### Step 1 — Launch your table and sign in to an AI provider

```bash
elthoria web --web-port 9181 --open-browser
```

On first launch, click **AI Providers & Sign-In** in the browser (see **[AI Providers & Sign-In](/gm/providers)** if you need help connecting ChatGPT, Claude, Gemini, GitHub Copilot, OpenRouter, or an API key).

### Step 2 — Set your Session 0 table contract (spoiler boundary first)

Start your chat with `/elthoria-play` and tell your AI GM the rules of the table once — Elthoria remembers these across sessions (see **[How Your AI GM Remembers](/gm/memory)**):

> *`/elthoria-play` OOC: Let's set up a new solo campaign called **Salt & Survey**. Act as my Game Master in Pure Player Mode: keep hidden enemies, faction conspiracies, traps, and unrevealed NPC motives strictly behind the screen. Never narrate my character's choices or dialogue — stop and ask me what I do.*

### Step 3 — Ask the agent to spin up your world without revealing secrets

Pick a tone and difficulty preset (or let the agent surprise you):

> *OOC: Create a living world called **The Sunken Reach** using the `FRONTIER` theme and `Balanced` difficulty, with a generated hex world map. Keep all secret faction plots behind the screen — only tell me what a traveler arriving at the starting harbor town would publicly know, plus two or three tavern rumors.*

Behind the scenes, your agent calls `create_world_sim` (automatically binding **The Sunken Reach** as the primary living world and generating a persisted hex map), checks `get_world_sim_overview` and `get_world_rumors`, and hands you **only public knowledge**.

### Step 4 — Create your hero (or solo party) and anchor them in town

> *OOC: Create my character **Sera Vane**, a level 1 Human Ranger with a longbow, leather armor, and a waterproof map case. Place her in the starting harbor settlement, log a short Session 0 backstory entry in the campaign journal, and show me my play dashboard.*

*(Want a 2–4 character solo party instead? See **[Creating & Maintaining a Party and Talking to NPCs](/gm/party-and-npcs)**.)*

### Step 5 — (Optional) Plug in your `Player-Safe/` Obsidian notes or custom tables

If you already have player-safe setting notes, Fantasy Statblocks, or random tables in an Obsidian vault, keep `GM-Secrets/` out of shared retrieval and ask your agent:

> *OOC: Inspect `~/Documents/MyCampaignVault/Player-Safe` with `inspect_obsidian_vault`, then import my Markdown roll tables with `name_prefix: "Vault"` so we can roll on them during exploration.*

See **[Connecting Obsidian & Graphs](/players/obsidian)** for live vault indexing and `.canvas` graph extraction.

### Step 6 — Check your player-safe map and step into Scene 1

1. Click the **Hex board** Play Panel in `elthoria web` to inspect your starting coastline visually (no chat clutter).
2. Drop the `OOC:` prefix and enter the scene in character:
   > *Back IC: Sera pushes open the salt-warped door of the harbor tavern, shakes rain off her cloak, and scans the room for anyone wearing a surveyor's brass compass.*

From here, time in the living world **never** advances behind your back — weeks only tick forward when your travels or downtime call for it (see **[How an Elthoria World Works](/gm/how-a-world-works)**).

---

## GM Perspective: Co-Authoring & Curating a Living World

**Goal:** Use your AI agent as a structured **world-building co-pilot** during prep so every region, settlement, faction, noble house, persistent NPC, secret, hex edit, Lorebook, and roll table is stored in Elthoria's real database and graph — ready for live play or **[Foundry VTT](/gm/vtt)**.

> [!TIP]
> Want the deep mechanics behind each layer as you prep? Keep **[How an Elthoria World Works](/gm/how-a-world-works)**, **[How Persistent NPCs Work](/gm/persistent-npcs)**, **[How NPCs & World Decide](/gm/how-npcs-and-world-think)**, and **[Maps & Living World Guide](/gm/maps-and-living-world)** open as companion references.

### Step 1 — Choose your starting canvas (Generated, Blank Canvas, or Hybrid)

Open `elthoria web --web-port 9181 --open-browser` (or `elthoria harness --web-port 9182 --open-browser` if you are also connecting an Obsidian vault) and work in **`OOC (GM):`** mode:

- **Blank Canvas (homebrew setting):**
  > *`OOC (GM):` Create a new campaign called **Crown of Ash** and start a blank-canvas living world named **The Ashmark** (`Balanced` preset). Don't invent extra factions yet — we'll build it together layer by layer.*
- **Generated + Curated (fast sandbox prep):**
  > *`OOC (GM):` Create a `GRIM_DARK` world called **The Iron Fen** (`HostileWorld` preset) with a hex map, then summarize the generated regions, factions, and active conflicts so I can rename and tweak what I want.*

### Step 2 — Paste your existing setting notes and extract live entities (preview first)

You don't need to enter every faction or town one by one. Paste a page of campaign notes and have the agent preview extraction before committing anything:

> *`OOC (GM):` Run a preview-only lore extraction (`ingest_world_lore` with `apply: false`) on these notes so I can review the entities and relationships before we materialize them:*
>
> ```text
> Region: The Saltglass Coast — fog-choked cliffs and tidal channels.
> Settlement: Greywater Harbor — located in The Saltglass Coast, famous for its shuttered lighthouse.
> Faction: Dockmasters Guild — controls customs and pilot boats in Greywater Harbor.
> Faction: Lantern Keepers — opposes Dockmasters Guild and maintains the coastal beacons.
> Person: Captain Mara — serves Lantern Keepers; secretly investigates forged customs manifests.
> Secret: Pier 4 Smuggling Tunnel — concealed under the old salt warehouse in Greywater Harbor.
> ```

Once you verify the preview, tell the agent:

> *`OOC (GM):` Looks right — apply that lore extraction and save it to the campaign Lorebook.*

### Step 3 — Layer persistent NPCs, faction goals, rumors, and secrets

When refining by hand, build in dependency order (**Regions → Settlements & Factions → People → Rumors & Secrets**) so every link resolves cleanly:

1. **Promote key campaign NPCs into autonomous living-world actors:**
   > *`OOC (GM):` Create a combat statblock for **Captain Mara** (CR 3 human officer, AC 16, HP 58) and promote her into the living world as a `FACTION_LEADER` with starting party disposition `+15` and goal `"Expose who is bribing the Pier 4 harbor watch"`.*
   *(See **[How Persistent NPCs Work](/gm/persistent-npcs)** — bestiary mooks stay out of the world sim while named story movers evolve off-screen.)*
2. **Seed both public tavern rumors and hidden truths:**
   > *`OOC (GM):` Add a public rumor (`truth_value: 0.7`) that the South Beacon failed because someone stole its brass lens, and add a GM-only secret linking the Dockmasters' deputy to the missing lens.*
3. **Add keyword-triggered Lorebooks** for lore that should only surface when players mention specific names or places (see **[Walkthrough 5: Rulebooks, Lorebooks & Content Workbench](/walkthroughs/lore-and-content-workbench)**).

### Step 4 — Sculpt your Hex World Map and link starting dungeons

1. Open the **Hex board** panel in `elthoria web` (or ask the agent to generate an overland hex map — see **[Walkthrough 4: Hex Crawls, Dungeons & Persisted Boards](/walkthroughs/maps-and-exploration)**).
2. Paint coastlines, roads, hazards, and settlements directly in the panel — or ask your agent:
   > *`OOC (GM):` Paint hex `(4, 3)` as coastal harbor terrain for **Greywater Harbor**, add a fog-shrouded reef at `(5, 3)`, and generate a linked tactical battle board for the **South Beacon Pier** so it's ready if combat breaks out in Session 1.*

### Step 5 — Import your Obsidian bestiary, custom roll tables, or PDF supplements

- **From Obsidian:** Run `inspect_obsidian_vault`, `import_obsidian_statblocks` (Fantasy Statblocks YAML → Elthoria NPCs), and `import_obsidian_roll_tables` (Markdown pipe tables → weighted `TableRoller` tables). See **[Connecting Obsidian & Graphs](/players/obsidian)**.
- **From PDFs:** Run `/elthoria-content` to inspect rulebooks privately, quarantine GM-only chapters, publish player-safe lore, and import verified encounter tables. See **[Walkthrough 5: Rulebooks, Lorebooks & Content Workbench](/walkthroughs/lore-and-content-workbench)** and **[Random Tables & Oracle](/gm/tables)**.

### Step 6 — Run a pre-session sanity check & counterfactual dry run

Before inviting players (or switching to your Player Hat):

1. **Check for lore contradictions:**
   > *`OOC (GM):` Validate lore constraints across The Ashmark and flag any contradictions with our world state.*
2. **Test a "what-if?" story branch safely (no canon mutation):**
   > *`OOC (GM):` Show me the deterministic story candidates right now and run a counterfactual preview of what happens if the party exposes the Dockmasters Guild — don't commit it.*
   *(See **[Persistent History & Choices](/gm/history-and-consequences)** and **[Walkthrough 3](/walkthroughs/living-world-and-oracle)**.)*
3. **Verify your player-safe opening recap & take a checkpoint backup:**
   Run `/elthoria-recap` to confirm zero secrets leak, and optionally back up `~/.elthoria` before Session 1 (see **[Campaign Saves & Backups](/gm/campaign-saves)**).

---

## Developer Perspective: Programmatic, MCP & Headless World Setup

**Goal:** Provision, seed, validate, and inspect a persistent Elthoria world programmatically from any MCP client (Kompile, Claude Code, Codex, Antigravity, custom agent) or non-interactive CI/automation script (`elthoria exec`, `stream-json`).

> [!TIP]
> For module boundaries, H2 + `.kgraph` persistence internals, and full schema catalogs, see **[Developer Overview](/developers/)**, **[Living World Architecture](/concepts/world-architecture)**, **[ANTLR DSL & World Sim Format](/concepts/antlr-and-world-sim-format)**, **[World State Presented to an LLM](/concepts/llm-world-context)**, and **[Living World & Scenes MCP Tools](/roleplay-tools/living-world-and-scenes)**.

### How agent tool calls flow into persistent world state

```mermaid
flowchart LR
    Agent["AI Agent / MCP Client<br/>(Kompile, Claude, Codex, Script)"] -->|MCP stdio / SSE| MCP["Elthoria MCP Server<br/>(elthoria-tabletop-runtime · 358 tools)"]
    MCP -->|JPA / Flyway| H2["H2 Canonical DB<br/>(elthoria.mv.db)"]
    MCP -->|Deterministic Sim| Sim["World Simulation Engine<br/>(elthoria-world-simulation-*)"]
    Sim -->|Primary World Sync| Lore["Living World Lorebook<br/>& Bounded LLM Context"]
    Sim -->|Historical Archive| Graph["Unified World & Vault Graph<br/>(graph.kgraph)"]
    MCP -->|Revision-Checked Boards| Boards["Hex & Tactical Boards<br/>(ANTLR Map DSL + UI Panels)"]
```

### 1. Connect your agent or start the standalone MCP server

- **Per-client `stdio` (recommended for coding/agent harnesses):**
  ```bash
  elthoria server --transport stdio --port 0
  ```
- **Local HTTP/SSE (for multi-client dev rigs; bind to `127.0.0.1` only):**
  ```bash
  elthoria server --transport sse --port 8083
  ```
  *(On a shared SSE server, always pass explicit `campaign_id` / `simulation_id` on every tool call rather than relying on process-wide `set_session_context`.)*
- **Discover exact JSON schemas on demand** via `search_tools` / `get_tool_details` (or `mcp_tool_search` in Kompile) so you never bloat prompts with all 358 schemas. See **[MCP Server, Prompts & Resources](/reference/mcp-and-prompts)**.

### 2. Canonical deterministic world-setup tool sequence

Every step below uses verified tool names from `elthoria-tabletop-runtime` (`SessionContextMcpTools`, `WorldSimMcpTools`, `WorldNarrativeMcpTools`, `NpcMcpTools`, `NpcAgentMcpTools`, `HexMcpTools`, `HexBoardMcpTools`, `LorebookMcpTools`, `ObsidianMcpTools`):

| Phase | MCP Tools | Key Arguments & Invariants |
| --- | --- | --- |
| **1. Campaign scope & seed check** | `set_session_context` *(stdio)* · `preview_world_sim_seed` | Pin `campaign_id` (or pass explicitly on SSE). `preview_world_sim_seed` is read-only and shows what existing campaign factions/NPCs/lore would project into a new world. |
| **2. Create & bind primary world** | `create_world_sim` · `set_primary_world` | `name` (required); `blank_canvas: true\|false`; `difficulty_preset` (`StoryFirst`, `Balanced`, `HostileWorld`, `CruelWorld`); `world_theme` (`PEACEFUL`, `BALANCED`, `WAR_TORN`, `EXPLORATION`, `POST_APOCALYPTIC`, `MYTHIC`, `GRIM_DARK`, `FRONTIER`); `generate_world_map: true\|false`; `max_agents` (default `60`); `include_story_npcs` (default `true`). The first world automatically becomes primary (synced to `Living World` lorebook & AI GM context). |
| **3. Ingest lore & author entities** | `ingest_world_lore` · `add_world_entity` · `list_world_entities` · `validate_lore_constraints` · `resolve_lore_constraint` | Call `ingest_world_lore` with `apply: false` first to inspect extracted entities & relations (`serves`, `opposes`, `located in`, `worships`, `owns`, `descended from`), then `apply: true` (`persist_lore: true`). For manual building, call `add_world_entity` in order: `region` → `settlement` / `faction` / `noble house` → `person` → `rumor` / `secret` / `artifact` / `deity`. |
| **4. Promote NPCs & import vault assets** | `create_npc` / `parse_npc_statblock` · `register_npc_agent` · `inspect_obsidian_vault` · `import_obsidian_statblocks` · `import_obsidian_roll_tables` · `create_lorebook` | `register_npc_agent` promotes an `npc_id` into `agent.npc.<npcId>` with `agent_type` (`ANTAGONIST`, `FACTION_LEADER`, `ALLY`, `QUEST_GIVER`, `MERCHANT`, `DIALOGUE`, `AMBIENT`), `disposition_to_party` (`-100..100`), and `primary_goal`. Obsidian tools support `dry_run: true` before DB writes. |
| **5. Persist hex & tactical boards** | `get_hex_board` · `apply_hex_board_command` · `save_hex_campaign_map` · `generate_hex_map_text` · `generate_world_scene_map` · `generate_world_scene_grid` | `apply_hex_board_command` is revision-checked for safe concurrent edits; `generate_hex_map_text` / `parse_hex_map_text` round-trip the ANTLR `HexMap.g4` grammar (see **[ANTLR Map DSLs](/concepts/antlr-and-world-sim-format)**). |
| **6. Verify, preview & guard narration** | `get_world_sim_overview` · `get_world_atlas` · `get_world_story_candidates` · `preview_world_story_choice` · `validate_narration` · `get_play_dashboard` | `preview_world_story_choice` clones the simulation in isolation (zero canon mutation). `validate_narration` checks drafted prose against authoritative world facts. `get_play_dashboard` verifies player-safe projection. |

#### Example MCP call sequence (Blank-Canvas + Lore Ingestion)

```json
// 1. Create a blank-canvas primary world
{
  "tool": "create_world_sim",
  "arguments": {
    "campaign_id": 1,
    "name": "The Saltglass Reach",
    "blank_canvas": true,
    "difficulty_preset": "Balanced"
  }
}

// 2. Preview freeform lore extraction (read-only)
{
  "tool": "ingest_world_lore",
  "arguments": {
    "campaign_id": 1,
    "text": "Region: Saltglass Coast\nSettlement: Greywater Harbor — located in Saltglass Coast.\nFaction: Dockmasters Guild — controls harbor customs.\nPerson: Captain Mara — opposes Dockmasters Guild.",
    "apply": false
  }
}

// 3. Apply extraction and persist to campaign Lorebook
{
  "tool": "ingest_world_lore",
  "arguments": {
    "campaign_id": 1,
    "text": "Region: Saltglass Coast\nSettlement: Greywater Harbor — located in Saltglass Coast.\nFaction: Dockmasters Guild — controls harbor customs.\nPerson: Captain Mara — opposes Dockmasters Guild.",
    "apply": true,
    "persist_lore": true
  }
}

// 4. Add a targeted secret entity and inspect the live overview
{
  "tool": "add_world_entity",
  "arguments": {
    "campaign_id": 1,
    "kind": "secret",
    "name": "Pier 4 Smuggling Tunnel",
    "summary": "Hidden beneath the old salt warehouse; used by corrupt customs pilots."
  }
}
```

### 3. Headless / scripted agent provisioning (`elthoria exec` & `stream-json`)

For repeatable campaign fixtures, CI smoke tests, or automated world seeding without opening a UI, drive the bundled agent non-interactively (see **[Headless & Streaming Mode](/reference/streaming-and-headless)** and **[CLI & Launcher Reference](/reference/cli-and-launcher)**):

```bash
# Isolate into a dedicated test/campaign vault (never touches your main ~/.elthoria)
export ELTHORIA_HOME="$HOME/.elthoria-saltglass-dev"

# Optional: ingest player-safe Obsidian notes & .canvas boards into graph.kgraph first
elthoria source ingest obsidian --local --skip-reasoning-learning \
  --path ~/Documents/MyCampaignVault/Player-Safe

# Provision the living world and verify via one non-interactive agent turn
elthoria exec --output-format stream-json \
  "Create a Balanced FRONTIER living world named 'Saltglass Reach' with a hex map, \
   import statblocks and roll tables from ~/Documents/MyCampaignVault/Player-Safe, \
   validate lore constraints, and return a JSON summary of get_world_sim_overview."
```

### 4. Inspecting persistence, backups & LLM context projection

Once provisioned, every piece of your world lives in deterministic files under `$ELTHORIA_HOME` (detailed in **[Total Campaign Save State](/concepts/campaign-save-state)**):

- **Canonical RPG & World Sim DB:** `$ELTHORIA_HOME/data/elthoria.mv.db` (H2 + Flyway migrations from `elthoria-tabletop-runtime`).
- **Unified Workspace Knowledge & Vault Graph:** `$ELTHORIA_HOME/kompile-harness/data/crawls/kompile-harness-knowledge/graph.kgraph`.
- **LLM Context Assembly:** See **[World State Presented to an LLM](/concepts/llm-world-context)** for how `Living World` lorebooks, `get_play_dashboard`, and bounded `<untrusted-memory>` recall are projected into every turn without leaking GM-only state.

---

## Next Steps by Track

- **Playing solo?** Continue to **[Elthoria for Solo Players](/players/)** or **[Connecting Obsidian & Graphs](/players/obsidian)**.
- **Prepping a campaign as GM?** Walk through **[1. Launching Your First Campaign](/walkthroughs/first-campaign)** and **[3. Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)**.
- **Building integrations or automation?** Jump to **[Developer Overview](/developers/)**, **[Living World & Scenes MCP Tools](/roleplay-tools/living-world-and-scenes)**, and **[Headless & Streaming Mode](/reference/streaming-and-headless)**.

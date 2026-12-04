# Elthoria Harness

**Authoritative tabletop roleplay state engine, living world simulation, combat/stealth runtime, and MCP Game Master harness — built on top of the upstream [Kompile Harness](https://getkompile.github.io/kompile/).**

- **Documentation & Walkthroughs:** https://elthoria-ai.github.io/elthoria-harness/
- **Repository:** https://github.com/elthoria-ai/elthoria-harness
- **Game application:** https://github.com/elthoria-ai/elthoria-game
- **Upstream Kompile Harness:** https://getkompile.github.io/kompile/

This repository starts with fresh Git history. The legacy `campaign-builder` checkout is not a parent, submodule, build input, or migration target.

---

## How the harness works

Elthoria splits **reasoning & chat infrastructure** from **authoritative tabletop game state** across two cooperating processes:

```text
┌────────────────────────────────────────────────────────────────────┐
│  Upstream Kompile Harness (`kompile chat` / `kompile chat --web`)  │
│  • Model providers, OAuth/API auth, local-runtime GPUs             │
│  • Terminal TUI & Web Chat, transcripts, persistent memory         │
│  • Enforcer, Judge, subagents, skills, reminders, peers            │
│  • Unified folder-local crawl, hybrid RAG & graph.kgraph reasoning │
│  • On-demand MCP discovery (`mcp_tool_search`, `mcp_tool_call`)    │
└───────────────────────────────┬────────────────────────────────────┘
                                │ stdio (.mcp.json)
                                ▼
┌────────────────────────────────────────────────────────────────────┐
│  Elthoria MCP Server (`elthoria server --transport stdio --port 0`)│
│  • Authoritative campaign, character, NPC, inventory & spell DB    │
│  • Deterministic rules engine, typed bonus stacking & dice rolls   │
│  • Campaign-scoped initiative, adjudicated combat & stealth AI     │
│  • Living world simulation, story candidates & percentile oracle   │
│  • Persisted hex/tactical boards, ANTLR map DSL & Lorebooks        │
│  • Pinned `get_play_dashboard` & guarded PDF Content Workbench     │
└────────────────────────────────────────────────────────────────────┘
```

### Core principles

1. **The server owns canon; the AI owns narration and pacing.** Hit points, spell slots, typed bonus stacking, initiative order, hex coordinates, faction standings, and stealth Perception DCs live in deterministic Java services and persistent storage — never in fragile chat prose.
2. **Every GM turn follows the same grounded loop:**
   - **Query** live state (`get_play_dashboard`, `get_combat_status`, `get_world_sim_overview`)
   - **Roll** uncertain outcomes (`roll_dice`, `roll_skill_check`, `roll_weapon_attack`, `fate_check`, `roll_custom_table`)
   - **Mutate** state explicitly (`update_hit_points`, `execute_combat_command`, `next_turn`, `apply_hex_board_command`, `advance_world_week`)
   - **Verify & refresh** (`get_play_dashboard` refreshes automatically in Kompile's TUI after gameplay mutations; reversible edits can be rolled back via `undo_last_action`)
   - **Narrate** only what succeeded, keeping `audience: GM` and `gm_only` state strictly out of player-facing output.
3. **No schema bloat on every prompt.** Elthoria exposes 300+ RPG tools, resources, and prompts. The `elthoria-gm` role exposes only `mcp_tool_search` and `mcp_tool_call` (alongside Kompile's native knowledge/pipeline tools) so the model discovers and invokes exact Elthoria tools on demand.
4. **One folder-scoped knowledge identity.** On first run, `elthoria` provisions `~/.elthoria/kompile-harness` with `.mcp.json`, the `elthoria-gm` role, `/elthoria-{play,turn,recap,rules,content}` skills, `AGENTS.md`, and a single Kompile project (`kompile-harness-knowledge`) crawling `data/input_documents/elthoria/` into `data/crawls/kompile-harness-knowledge/graph.kgraph`. Elthoria never starts a second Kompile backend.

---

## How to use it

### Prerequisites

- **No separate Kompile installation required** — `./build-dist.sh any` and GitHub Releases ship a **self-contained** distribution bundling Kompile CLI + Web Chat (`runtime/kompile/`), Elthoria MCP server, GM role & skills, and zero-Angular Tactical/Hex/World panels in one package.
- **No pre-installed JDK required** when using [JBang](https://www.jbang.dev) (auto-provisions Java 17+ on Linux, macOS, and Windows). Building from source uses Java 17+, Maven, Node 22, and Python 3.10+.

### 1. Run via JBang (self-contained, any OS) or build in one go

Using [JBang](https://www.jbang.dev) directly from GitHub Releases (auto-provisions Java 17+ and downloads the self-contained `elthoria-harness-any.zip` with Kompile bundled into `~/.elthoria`, leaving `~/.kompile` untouched — see [JBANG.md](JBANG.md)):

```bash
jbang elthoria-web@elthoria-ai/elthoria-harness --web-port 9181 --open-browser
jbang elthoria-chat@elthoria-ai/elthoria-harness
jbang elthoria-server@elthoria-ai/elthoria-harness --transport stdio --port 0
jbang elthoria@elthoria-ai/elthoria-harness doctor
```

Or build the self-contained `any` distribution locally in one command (downloads & verifies Kompile's public `cli-harness-any` runtime, builds the zero-Angular web panels, builds `elthoria-mcp-server`, and packages `target/dist/elthoria-harness-<version>-any.zip` + `.sha256`):

```bash
./build-dist.sh any
```

### 2. Run as your AI Game Master (CLI, Web, or One-Shot)

```bash
# Interactive Kompile TUI preloaded with the elthoria-gm role and pinned play dashboard
~/.elthoria/bin/elthoria

# Pass any standard Kompile model/provider flags directly
~/.elthoria/bin/elthoria chat --model gpt-5.6-sol

# Trusted-local browser play chat with one persistent game runtime
~/.elthoria/bin/elthoria web --web-port 9181 --open-browser

# One non-interactive GM turn from a script or terminal
~/.elthoria/bin/elthoria exec "Summarize the active campaign dashboard and open quest threads"
```

Inside chat, invoke the packaged play skills whenever you want structured turn orchestration:

- `/elthoria-play` — establish campaign context, dashboard, and active scene
- `/elthoria-turn` — run a full query → roll → mutate → verify → narrate turn
- `/elthoria-recap` — generate a player-safe recap grounded in journal entries and world chronology
- `/elthoria-rules` — look up exact rules across typed Elthoria records and local Kompile search/graph tools
- `/elthoria-content` — run the guarded PDF Content Workbench (inspect, parse via Kompile `pipeline`, review, publish, and import verified Pathfinder 1e roll tables)

### 3. Add user-owned rulebooks & lore to the unified local knowledge base

```bash
# Print the resolved workspace, managed source dir, KB ID, and graph.kgraph path
~/.elthoria/bin/elthoria knowledge paths

# Copy player-safe, user-owned rulebooks or campaign notes into the managed input folder
cp my-players-guide.md ~/.elthoria/kompile-harness/data/input_documents/elthoria/

# Crawl into the single folder-local Kompile knowledge base
~/.elthoria/bin/elthoria crawl --pipeline-id standard-text
~/.elthoria/bin/elthoria project crawl-list
```

Keep GM-only adventure PDFs and raw originals out of `data/input_documents/elthoria/` — stage them privately through `/elthoria-content` (`elthoria_content_sources`).

### 4. Run standalone as an MCP server (Claude Desktop, Codex, Antigravity, custom clients)

```bash
# Per-client isolated stdio server (ideal for .mcp.json / Claude Desktop)
~/.elthoria/bin/elthoria server --transport stdio --port 0

# Shared localhost SSE server (serves /mcp/sse — keep bound to 127.0.0.1)
~/.elthoria/bin/elthoria server --transport sse --port 8083 --server.address=127.0.0.1
```

Example `.mcp.json` / Claude Desktop entry:

```json
{
  "mcpServers": {
    "elthoria": {
      "command": "elthoria",
      "args": ["server", "--transport", "stdio", "--port", "0"]
    }
  }
}
```

For Codex / Gemini CLI against a shared localhost SSE server (note the `/mcp/sse` path):

```bash
codex mcp add elthoria --url http://127.0.0.1:8083/mcp/sse
gemini mcp add elthoria http://127.0.0.1:8083/mcp/sse
```

When connecting an external harness as the GM, fetch the built-in `elthoria_gm_manual` (or `elthoria_gm_quickstart`) MCP prompt and pass `--ready-file /tmp/elthoria-mcp.ready` to wait cleanly for startup.

### 5. Run the mechanical smoke check

Verify MCP handshake, campaign creation, weighted table rolling, board persistence, initiative advancement, and restart recovery in a disposable home (no LLM calls):

```bash
bash elthoria-mcp-server/stdio-smoke.sh
```

---

## Roleplay tool surface at a glance

| Domain | What it provides | Key MCP tools |
| --- | --- | --- |
| **Characters & Rules** | Creation, multiclassing, feats, HP, typed bonus breakdowns, buffs/conditions, equipment/gold, spell preparation, NPC statblock parsing | `create_character`, `get_combat_sheet`, `calculate_attack_bonus`, `apply_buff_to_character`, `equip_weapon`, `prepare_spell`, `parse_npc_statblock` |
| **Combat, Initiative & Stealth** | Campaign-scoped initiative, DF-QuAD tactical advisor, adjudicated combat commands with idempotency receipts, Pathfinder 1e stealth NPC state machine | `start_combat`, `roll_initiative`, `next_turn`, `recommend_combat_action`, `execute_combat_command`, `initialize_stealth_npc`, `stealth_perception_check` |
| **Dice, Oracle & Tables** | Dice notation, DC/actor-aware checks, percentile Fate Chart bound to live chaos factor, improvisation generators, custom weighted tables | `roll_dice`, `roll_skill_check`, `fate_check`, `roll_random_event`, `create_table`, `roll_custom_table`, `bulk_roll_tables`, `generate_exploration_set` |
| **Living World & Lore** | Weekly world sim, factions/rumors/conflicts, counterfactual story previews, NPC world agents, SceneExperience cues, journals, keyword Lorebooks | `get_world_sim_overview`, `advance_world_week`, `get_world_story_candidates`, `preview_world_story_choice`, `explain_world_fact`, `create_journal_entry`, `create_lorebook` |
| **Maps & Persisted Boards** | Procedural hex worlds, ASCII + ANTLR map DSLs, revision-checked hex & tactical boards, encounter linking, same-runtime UI attachment | `generate_world_map`, `get_hex_board`, `apply_hex_board_command`, `generate_procedural_layout`, `apply_tactical_board_command`, `link_grid_to_hex`, `get_play_connection` |
| **Content Workbench & Knowledge** | Guarded PDF inspection, pinned parsing profiles, reviewable `player_safe` library publication, Pathfinder 1e roll-table catalog import, offline qualification | `elthoria_knowledge_workspace`, `elthoria_content_sources`, `elthoria_document_inspect`, `elthoria_content_publish`, `elthoria_content_playable_import` |

See the full **[Roleplay Tools Reference](docs/roleplay-tools/README.md)** and **[Step-by-Step Walkthroughs](docs/walkthroughs/README.md)** (or browse the published GitHub Pages site). For model auth, local GPU serving, Enforcer/Judge policies, subagents, slash commands, and spins, see the **[Upstream Kompile Docs](https://getkompile.github.io/kompile/)**.

---

## Repository ownership

The Maven reactor owns the reusable `elthoria-*` libraries and their consumer/conformance modules: domain and rules, gameplay/scene/world runtimes, authoring/content/asset/media services, integrations, memory, AI contracts, and MCP infrastructure (`elthoria-mcp-server-core`, `elthoria-mcp-server-gm`, `elthoria-mcp-server`).

`frontend/` owns the framework-neutral, zero-Angular TypeScript SDKs (`@elthoria/hex-board`, `@elthoria/hex-board-view`, `@elthoria/tactical-grid`, `@elthoria/tactical-grid-view`, `@elthoria/world-travel`, `@elthoria/world-simulation-api`, `@elthoria/world-simulation-http`, and standalone `@elthoria/integration-runtime`) plus two browser apps (`apps/elthoria-play-panels` for `elthoria web` with Tactical Board, Hex Board tab, and World Inspection; and standalone `apps/hex-board-host`). See [frontend/README.md](frontend/README.md).

The separate game repository (`elthoria-ai/elthoria-game`) owns its Spring Boot application, persistence and transport adapters, Angular Studio UI, and application/E2E tests. It consumes versioned harness artifacts, not this source tree. Existing Maven coordinates are intentionally retained during the repository split.

---

## Build from source

Requires Java 17+, Maven, and access to the declared external snapshot dependencies. No native ND4J/DL4J source build is part of this reactor.

```sh
mvn -DskipTests install
# Focused source tests; no model serving or application startup:
mvn -pl elthoria-domain,elthoria-integrations,elthoria-rules-engine -am test
```

After installing or publishing the harness artifacts, the game builds in its own checkout using `elthoria.version`. The repositories need not be adjacent. External Maven dependencies are not bundled in source or silently replaced by copied JARs.

For the zero-Angular frontend SDKs, `elthoria-play-panels` web UI, and `hex-board-host`:

```sh
npm --prefix frontend install
npm --prefix frontend test

# Standalone integration-runtime package:
npm --prefix frontend/packages/integration-runtime ci
npm --prefix frontend/packages/integration-runtime test
```

To stage the compiled `elthoria-play-panels` into `elthoria web` (zero Angular required):

```sh
mvn -nsu -pl elthoria-mcp-server -am package -Delthoria.dist -Delthoria.web \
  -Delthoria.game.web.dir="$(pwd)/frontend/apps/elthoria-play-panels/dist"
```

For the VitePress documentation site:

```sh
npm --prefix docs ci
npm --prefix docs run dev     # local preview
npm --prefix docs run build   # production build into docs/.vitepress/dist
```

---

## MCP launcher, optional composed distribution & `.kspin`

See [elthoria-mcp-server/README.md](elthoria-mcp-server/README.md). The normal reactor builds the standalone launcher and reusable runtime modules without resolving or compiling the game application.

The opt-in `-Delthoria.dist` profile composes a runnable `bin/` + `lib/` distribution using the separately installed/published game artifact:

```sh
mvn -f /path/to/elthoria-game/pom.xml -Delthoria.dist -DskipTests install
./mvnw -pl elthoria-mcp-server -am package -Delthoria.dist -DskipTests
```

A development launch may use `ELTHORIA_APP_JAR` or the selected game artifact in the local Maven repository; it does not search another source checkout. Optional web assets require an explicit `-Delthoria.game.web.dir=...` input (`-Delthoria.web`). Self-contained `.kspin` archives can be assembled with `elthoria-mcp-server/elthoria spin build --runtime-dir <kompile-full> --output <out.kspin>`. Cross-product qualification tests are opt-in and may take an explicit game fixture checkout; they are not normal build dependencies.

Runtime installations and data belong under `~/.elthoria` (or explicit configured locations), never in the repository. Do not commit databases, WAL archives, models, credentials, crawl state, dependencies, or generated output.

---

## Publishing and compatibility

The BOM is `org.example:elthoria-bom`; the reactor parent remains `org.example:elthoria-parent`. Consumers select an installed/published harness version rather than importing this reactor as a sibling parent. The game retains `org.example:campaign-builder` as its application artifact for launcher compatibility; this is an artifact name, not a checkout dependency.

Repository separation does not imply automatic version changes, a third shared repository, or a release to Maven/npm registries. Publish artifacts through the configured artifact repositories when a release is prepared.

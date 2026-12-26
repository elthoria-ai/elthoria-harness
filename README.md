# Elthoria — TTRPG Agentic Game Environment

**A self-contained tabletop RPG agentic game environment: authoritative rules & character sheets, tactical combat & stealth, autonomous living world simulation with persistent NPCs, interactive hex & battle boards, and 358 deterministic MCP tools — powered by [Kompile](https://getkompile.github.io/kompile/).**

- **Documentation, How to Play & Walkthroughs:** https://elthoria-ai.github.io/elthoria-harness/
- **Open-Source Runtime & Distribution Repository (`elthoria-harness`):** https://github.com/elthoria-ai/elthoria-harness
- **Full Studio Game Application:** https://github.com/elthoria-ai/elthoria-game
- **Underlying Agent Runtime (Kompile):** https://getkompile.github.io/kompile/

This repository starts with fresh Git history. The legacy `campaign-builder` checkout is not a parent, submodule, build input, or migration target.

---

## How the agentic game environment works

Elthoria separates **AI reasoning & chat runtime** from **authoritative TTRPG game state and world simulation** across two cooperating processes:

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
3. **No schema bloat on every prompt.** Elthoria exposes 358 RPG tools, 11 read-only resources, and 17 GM prompts natively inside `elthoria-tabletop-runtime`. The `elthoria-gm` role exposes only `mcp_tool_search` and `mcp_tool_call` (alongside Kompile's native knowledge/pipeline tools) so the model discovers and invokes exact Elthoria tools on demand.
4. **One folder-scoped knowledge identity.** On first run, `elthoria` provisions `~/.elthoria/kompile-harness` with `.mcp.json`, the `elthoria-gm` role, `/elthoria-{play,turn,recap,rules,content}` skills, `AGENTS.md`, and a single Kompile project (`kompile-harness-knowledge`) crawling `data/input_documents/elthoria/` into `data/crawls/kompile-harness-knowledge/graph.kgraph`. Elthoria never starts a second Kompile backend.

---

## How to use it

### Prerequisites

- **No separate Kompile installation required** — Elthoria ships as a **self-contained** download bundling Kompile CLI + Web Chat, Elthoria MCP server, GM role & skills, and zero-Angular Tactical/Hex/World panels in one package.
- **No pre-installed JDK required** — if Java 17+ isn't found on your system, Elthoria provisions one automatically under `~/.elthoria/runtime/` on first run. (Building from source uses Java 17+, Maven, Node 22, and Python 3.10+.)

### 1. Install (macOS, Linux, Windows)

```bash
# macOS & Linux (installs into ~/.elthoria, never modifies ~/.kompile)
curl -fsSL https://raw.githubusercontent.com/elthoria-ai/elthoria-harness/main/install.sh | bash
```

```powershell
# Windows (PowerShell)
irm https://raw.githubusercontent.com/elthoria-ai/elthoria-harness/main/install.ps1 | iex
```

Verify your installation:

```bash
elthoria doctor
```

Or build the self-contained distribution locally from source in one command:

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
- `/elthoria-board-watch` — track a physical tabletop battlemat (webcam/phone/OBS) or VTT window via Kompile `computer`/`phone`/`browser`/`dictation` + VLMs, calibrate 5 ft = 1 square homography, identify minis, reconcile moves against combat or roleplay rules, and record the session beat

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

The Maven reactor is **100% self-contained** and owns all reusable `elthoria-*` libraries and runtimes: domain and rules, gameplay/scene/world runtimes, authoring/content/asset/media services, integrations, memory, AI contracts, `elthoria-workbench-runtime` (zero-JPA workbench/WAL/backup/session runtime), `elthoria-tabletop-runtime` (headless Spring Data JPA, Flyway migrations, REST controllers, and `ElthoriaMcpProviders` registering 358 MCP tools, 11 resources, and 17 prompts), and MCP infrastructure (`elthoria-mcp-server-core`, `elthoria-mcp-server-gm`, `elthoria-mcp-server`).

`frontend/` owns **16 framework-neutral, zero-Angular TypeScript SDKs** (`@elthoria/hex-board`, `@elthoria/hex-board-view`, `@elthoria/tactical-grid`, `@elthoria/tactical-grid-view`, `@elthoria/world-travel`, `@elthoria/world-simulation-api`, `@elthoria/world-simulation-http`, `@elthoria/scene-journal`, `@elthoria/media`, `@elthoria/oracle`, `@elthoria/quest-generation`, `@elthoria/world-lore`, `@elthoria/entity-authoring`, `@elthoria/player-core`, `@elthoria/scene-recap-extension`, `@elthoria/session-export-integration`, plus standalone `@elthoria/integration-runtime`) and **4 zero-Angular apps** (`apps/elthoria-play-panels`, `apps/hex-board-host`, `apps/tactical-board-host`, and `apps/embedded-single-player`). See [frontend/README.md](frontend/README.md).

The optional downstream game repository (`elthoria-ai/elthoria-game`) consumes `org.example:elthoria-tabletop-runtime` and retains only its Spring Boot Studio entrypoint (`Application`), private Mythic adapters (`MythicGMEService`, `MythicTableService`, `MythicTableController`, `resources/mythic/**`), Angular Studio UI + Angular `*-ui` libraries, and E2E tests. Existing Maven coordinates are intentionally retained during the repository split.

---

## Build from source

Requires Java 17+, Maven, and `kompile-graph-reasoning:0.1.0-SNAPSHOT` (on a fresh machine, install it once from [GetKompile/kompile](https://github.com/GetKompile/kompile) via `mvn -f kompile/pom.xml -pl kompile-app/kompile-data/kompile-graphs/kompile-graph-reasoning -am -DskipTests -Dkompile.skip.nd4j.backend=true install`). No native ND4J/DL4J source build or `elthoria-game` checkout is required.

```sh
mvn -DskipTests install
# Focused source tests; no model serving or application startup:
mvn -pl elthoria-domain,elthoria-integrations,elthoria-rules-engine -am test
# Verify the self-contained MCP server boots all 358 tools, 11 resources, and 17 prompts:
./mvnw -pl elthoria-mcp-server -am test
# Build the self-contained cross-platform distribution zip (bundles elthoria-tabletop-runtime + play panels + Kompile):
./build-dist.sh any
```

For the 16 zero-Angular frontend SDKs and 4 browser/Node apps:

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

### Mobile AOT Embedded Harness (Android & iOS, Zero Gluon)

`elthoria-mobile-aot` compiles Elthoria's deterministic world simulation, Kompile graph reasoning (`GraphQueryEngine`, OWL-RL, Louvain/Brandes, entity admission, relation discovery), bot world-state hooks (`bot.observe`, `bot.evaluate_action`, `bot.delta`), lore preview, and QE QBAF tactical combat advisor into a native C shared library (`emh_*` C ABI in [elthoria_harness.h](elthoria-mobile-aot/include/elthoria_harness.h)) with zero JVM, zero Spring Boot, zero JPA/Hibernate, and zero Gluon — borrowing Kompile's stock Oracle GraalVM 21.0.10 + Android NDK r28b / Apple Silicon Xcode XCFramework pipeline.

```sh
# 1. Host GraalVM 21.0.10 native shared-library build + C ABI smoke test
GRAALVM_HOME=/path/to/graalvm-21.0.10 bash elthoria-mobile-aot/build-host-smoke.sh

# 2. Android arm64-v8a (16 KiB aligned, RELRO/BIND_NOW, verified ELF)
bash elthoria-mobile-aot/build-android-ndk.sh \
  --android-ndk /path/to/android-ndk-28.1.13356709 \
  --graalvm-home /path/to/graalvm-21.0.10 \
  --kompile-src ../kompile

# 3. iOS arm64 + iOS Simulator arm64 dual-slice XCFramework (Apple Silicon macOS)
bash elthoria-mobile-aot/build-ios-xcframework.sh \
  --graalvm-home /path/to/graalvm-21.0.10 \
  --kompile-src ../kompile
```

Releases publish `elthoria-mobile-aot-<version>-android-arm64.zip` and `elthoria-mobile-aot-<version>-ios-arm64.xcframework.zip` alongside their `.sha256` checksums.

### Native Mobile Apps with Local SDX Model Execution (`mobile/`)

`mobile/android/` (Jetpack Compose + Kotlin + direct zero-JavaCPP JNI) and `mobile/ios/` (SwiftUI + XcodeGen) port Kompile's proven `kompile-chat-local` SDX AOT local model execution stack (`libsdx_llm.so` across `vulkan`/`hexagon`/`tensorG3`/`tensorG5` on Android, `SdxLlm.xcframework` Metal/CoreML-ANE on iOS) directly onto `elthoria-mobile-aot` for completely offline AI Game Mastering, Kompile graph reasoning, and 5-ft square battlemap tracking. See [mobile/README.md](mobile/README.md).

---

## MCP launcher, optional downstream game composition & `.kspin`

See [elthoria-mcp-server/README.md](elthoria-mcp-server/README.md). As of **`v0.1.4`**, `elthoria-mcp-server` and `./build-dist.sh any` bundle `elthoria-tabletop-runtime` natively and run completely standalone with zero `elthoria-app.jar` / `elthoria-game` checkout required.

If you explicitly want to compose a distribution against a custom downstream `elthoria-game` (`org.example:campaign-builder`) shaded JAR, use the opt-in `-Delthoria.dist` profile:

```sh
mvn -f /path/to/elthoria-game/pom.xml -Delthoria.dist -DskipTests install
./mvnw -pl elthoria-mcp-server -am package -Delthoria.dist -DskipTests
```

A development launch may optionally override the runtime JAR with `ELTHORIA_APP_JAR` or `ELTHORIA_GAME_VERSION`; when `elthoria-tabletop-runtime-*.jar` is present, no game JAR is needed. Optional web assets require an explicit `-Delthoria.game.web.dir=...` input (`-Delthoria.web`). Self-contained `.kspin` archives can be assembled with `elthoria-mcp-server/elthoria spin build --runtime-dir <kompile-full> --output <out.kspin>`. Cross-product qualification tests are opt-in and may take an explicit game fixture checkout; they are not normal build dependencies.

Runtime installations and data belong under `~/.elthoria` (or explicit configured locations), never in the repository. Do not commit databases, WAL archives, models, credentials, crawl state, dependencies, or generated output.

---

## Publishing and compatibility

The BOM is `org.example:elthoria-bom`; the reactor parent remains `org.example:elthoria-parent`. Consumers select an installed/published harness version rather than importing this reactor as a sibling parent. The game retains `org.example:campaign-builder` as its application artifact for launcher compatibility; this is an artifact name, not a checkout dependency.

Repository separation does not imply automatic version changes, a third shared repository, or a release to Maven/npm registries. Publish artifacts through the configured artifact repositories when a release is prepared.

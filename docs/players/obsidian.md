# Connecting Obsidian to Elthoria (Step-by-Step Tutorial)

Many solo RPG players and Game Masters already live inside **Obsidian** — keeping campaign wikis, NPC dossiers, hex notes, session journals, `[[wikilinks]]`, and visual relationship graphs in a local Markdown vault.

Because Elthoria Harness runs on top of the bundled Kompile engine, you can connect Obsidian **wholly through Elthoria** — using the browser **Web Harness** (`elthoria harness`), in-chat slash commands (`/integrations`), your running AI agent, and clean `elthoria` wrapper commands — without installing a separate Kompile CLI or copying notes around by hand.

This tutorial walks through **five progressive levels of integration**, starting with a 3-minute zero-plugin setup and building up to live vault sync, `.kgraph` knowledge-graph import/export, and multi-hop graph reasoning over your campaign world.

| Level | What you unlock | Setup time | Plugins / extras needed |
| --- | --- | --- | --- |
| **[Level 1](#level-1-drop-in-obsidian-notes-zero-plugins)** | Make your Obsidian lore & session notes searchable in live play | ~3 min | None |
| **[Level 2](#level-2-connect-your-vault-in-the-web-harness-typed-obsidian-crawl)** | Register your real Obsidian vault in place via the Web Harness UI or chat agent, with automatic `.obsidian/` & spoiler exclusions | ~5 min | None |
| **[Level 3](#level-3-live-obsidian-local-rest-api-two-way-notesync)** | Encrypted Local REST API connection, live vault watching, and two-way frontmatter-safe note sync | ~10 min | Obsidian **Local REST API** plugin (optional) |
| **[Level 4](#level-4-importing-merging-reasoning-over-campaign-graphs-kgraph-json)** | Import existing `.kgraph` or JSON graphs, merge setting graphs, curate extracted entities, and run multi-hop relationship reasoning | ~10 min | None |
| **[Level 5](#level-5-exporting-graphs-round-tripping-to-obsidian-graph-view-dual-pane-play)** | Export full-fidelity `.kgraph` backups, visualize campaign webs in Obsidian Graph View, and run a dual-pane solo/VTT desk | ~5 min | Optional Foundry VTT |

---

## Before You Start: Mental Model & Spoiler Safety

Keeping one clear boundary between **Obsidian** and **Elthoria** prevents spoilers and canon drift:

- **Obsidian owns your personal notebook & visual wiki:** Worldbuilding notes, campaign essays, custom tables, `[[wikilinks]]`, Dataview dashboards, and visual Graph View.
- **Elthoria owns live game canon & indexed search:** Authoritative character sheets, HP, combat math, living-world state, and your workspace's unified knowledge base (`kompile-harness-knowledge` + `graph.kgraph`).

### Recommended vault folder layout (spoiler-safe by design)

Split your Obsidian vault into two top-level folders before connecting it:

```text
MyCampaignVault/
├── Player-Safe/
│   ├── Locations/       # Towns, taverns, roads the hero knows
│   ├── NPCs/            # People you have met (public facts & impressions)
│   ├── Factions/        # Guilds, noble houses, public rumors
│   ├── House-Rules/     # Solo table rules & custom mechanics
│   └── Sessions/        # Session logs & recaps
└── GM-Secrets/          # Unrevealed plots, dungeon traps, villain motives
```

> [!WARNING]
> **Keep `GM-Secrets/` out of shared retrieval.** Search topics in a knowledge base are **not** access controls. Anything crawled into `kompile-harness-knowledge` can surface in general lore lookup, so exclude `GM-Secrets/**` from shared crawls (Level 2) or copy only `Player-Safe/` (Level 1). Also never symlink `~/.elthoria/kompile-harness/data/input_documents/elthoria` — Elthoria enforces a regular-file `NOFOLLOW` check on managed source directories.

### Two Web Modes in Elthoria (When to Use Each)

| Command | Mode | Best for |
| --- | --- | --- |
| **`elthoria web --web-port 9181 --open-browser`** | **Play Table** *(locked-down GM play + Tactical/Hex/World Play Panels)* | Running live RPG sessions with spoiler-safe play panels and `/elthoria-play`, `/elthoria-turn`, `/elthoria-recap` |
| **`elthoria harness --web-port 9182 --open-browser`** | **Full Underlying Harness** *(same `~/.elthoria/kompile-harness` workspace)* | Connecting Obsidian vaults in the browser UI (**Connections → Obsidian**), configuring Sources/NoteSync, and letting your agent run `integrations`, typed `OBSIDIAN` crawls, `graph_import`, and `graph_export` |

Both modes share the **exact same workspace, knowledge base (`kompile-harness-knowledge`), and `graph.kgraph`** — configure and index your vault in `elthoria harness`, and your GM table in `elthoria web` (or `elthoria`) searches it immediately.

---

## Level 1: Drop-In Obsidian Notes (Zero Plugins)

If you just want your AI Game Master to remember the lore notes you already wrote in Obsidian, start here — no plugins, no REST tokens, no configuration files.

### 1. Find your managed lore folder

```bash
elthoria knowledge paths
```

This prints your workspace's authoritative paths, including:
- `sources=/home/<you>/.elthoria/kompile-harness/data/input_documents/elthoria`
- `knowledge_base=kompile-harness-knowledge`
- `graph=/home/<you>/.elthoria/kompile-harness/data/crawls/kompile-harness-knowledge/graph.kgraph`

### 2. Copy your `Player-Safe/` Markdown notes in

Copy (don't symlink) your player-safe Obsidian folders into a subfolder inside `sources`:

```bash
cp -r ~/Documents/MyCampaignVault/Player-Safe \
  ~/.elthoria/kompile-harness/data/input_documents/elthoria/obsidian-lore
```

### 3. Crawl and index your notes

For a fast, deterministic local index (~5 seconds, no LLM crawl worker required):

```bash
elthoria source ingest obsidian --local --skip-reasoning-learning \
  --path ~/.elthoria/kompile-harness/data/input_documents/elthoria/obsidian-lore
```

*(Alternatively, `elthoria crawl` runs Kompile's full offline crawl worker against `data/input_documents/elthoria/`, which also runs an LLM crawl-worker agent if you want agentic extraction.)*

Elthoria reads every Markdown file, splits it into searchable chunks, indexes it for hybrid retrieval, and writes extracted entities and relationships directly into `graph.kgraph`.

### 4. Test it live at your table

Open `elthoria web --web-port 9181 --open-browser` (or `elthoria`) and ask:

> *`/elthoria-rules` Search my campaign notes for everything we established about the Dockmasters Guild and Greywater Harbor.*

Your AI GM queries `kompile-harness-knowledge` directly and cites your actual Obsidian notes instead of inventing contradictory lore.

---

## Level 2: Connect Your Vault in the Web Harness (Typed `OBSIDIAN` Crawl)

Tired of copying files every time you edit a note in Obsidian? Connect your real Obsidian vault **in place** using the Web Harness UI or your chat agent.

### Option A — Point-and-click in the Web Harness (`elthoria harness`)

1. Launch the full Elthoria Web Harness:
   ```bash
   elthoria harness --web-port 9182 --open-browser
   ```
2. Open **Connections → Provider Accounts & Sign-In** and select the **Obsidian** tab.
3. Under **Add / Update Obsidian Vault**:
   - **Profile name:** e.g. `campaign`
   - **Local vault directory path:** click **`Browse…`** and choose your Obsidian vault folder (e.g. `~/Documents/MyCampaignVault`)
   - Check **Enabled** (and optionally **Auto-watch vault** + sync interval)
   - Click **Save Obsidian Vault**

Your vault profile is stored locally in `~/.kompile/config/obsidian-vaults.json`.

### Option B — Let your chat agent or `/integrations` configure it

Inside **`elthoria harness`** (browser chat) or **`elthoria harness chat`** (terminal), you can configure the vault right from the conversation:

- **Direct slash command:**
  ```text
  /integrations obsidian set campaign path=~/Documents/MyCampaignVault watch=true interval=15
  /integrations obsidian
  ```
- **Or simply ask the agent in plain English:**
  > *"Register my Obsidian vault at `~/Documents/MyCampaignVault` as profile `campaign`, then run a local `OBSIDIAN` crawl of `Player-Safe/**` while excluding `GM-Secrets/**`."*

Behind the scenes, the agent calls the non-secret `integrations` tool (`obsidian_configure`) and `crawl_documents` with `sourceType: "OBSIDIAN"`, which **automatically excludes** `**/.obsidian/**`, `**/.trash/**`, and `**/.git/**` while indexing your Markdown notes and building `graph.kgraph`.

### Option C — One-line CLI shortcut (`elthoria source`)

If you prefer scripting a fast (~5s, zero-LLM) refresh before game night directly against your vault's `Player-Safe/` folder:

```bash
elthoria source ingest obsidian --local --skip-reasoning-learning \
  --path ~/Documents/MyCampaignVault/Player-Safe
```

*(Omit `--skip-reasoning-learning` if you also want to run local PSL/MEBN graph reasoning weight training during ingest.)*

### Writing Obsidian notes that produce sharp RAG & graph results

Elthoria's Obsidian pipeline preserves your existing YAML frontmatter (`aliases`, `cssclasses`, Dataview fields) and extracts a deterministic, zero-LLM knowledge graph directly into `graph.kgraph` from:

- **Typed YAML frontmatter relationships (`Relations` plugin & Obsidian Properties):** Properties whose values contain `[[wikilinks]]` (such as `faction: "[[Dockmasters Guild]]"` or `allies: ["[[Captain Mara]]"]`) become typed edges (`FACTION`, `ALLIES`, `LOCATED_IN`) rather than flat text.
- **Body `[[wikilinks]]` & aliases:** `[[Target]]`, `[[Target|Alias]]`, and `[[Target#Heading]]` outside fenced code blocks become `LINKS_TO` edges (and resolve cleanly across `aliases:`). Binary image embeds like `![[map.png]]` are skipped.
- **Dataview inline fields:** `[located_in:: [[Greywater Harbor]]]` emits a typed `LOCATED_IN` edge, while scalar fields like `reputation:: Trusted` attach as entity attributes. Unexecuted ```` ```dataview ```` / ```` ```dataviewjs ```` query blocks are stripped automatically so query boilerplate does not dilute RAG embeddings.
- **JSON Canvas (`.canvas`) boards:** Canvas `file`, `text`, `group`, and `link` nodes plus labeled edges (`"suspicious of"` → `SUSPICIOUS_OF`) are rendered both into clean Markdown chunks for RAG and into first-class nodes/edges inside `graph.kgraph`.
- **Excalidraw (`.excalidraw.md`) diagrams:** Compressed JSON drawing blobs (`%% # Drawing ... compressed-json %%`) are automatically stripped while keeping `# Text Elements` searchable.

A lightweight template like this gives both Obsidian and Elthoria maximum signal:

```markdown
---
type: npc
faction: "[[Dockmasters Guild]]"
allies:
  - "[[Captain Mara]]"
aliases: [Old Tobin, The Harbor Clerk]
tags: [npc, greywater, player-safe]
---

# Tobin Vance

[located_in:: [[Greywater Archive]]]
reputation:: Nervous

Nervous night clerk at the [[Greywater Archive]]. Owes a gambling debt to
[[Captain Varek]] of the [[Dockmasters Guild]], though he secretly warned
[[Sera Vane]] about the midnight audit.
```

---

## Solo RPG Plugin Compatibility & Direct Vault Import

Real solo RPG vaults rarely consist of plain prose alone — they use **Fantasy Statblocks**, **Markdown roll tables** (Dice Roller / Inline Scripts / Mythic / Ironsworn oracles), **JSON Canvas**, **Relations**, **Dataview**, and **Excalidraw**. Here is how Elthoria handles each one:

| Obsidian plugin / format | How Elthoria handles it | Tool or pipeline |
| --- | --- | --- |
| **`[[Wikilinks]]` & `aliases`** | Deterministic `LINKS_TO` edges in `graph.kgraph` with alias resolution (outside code fences; skips image embeds) | Built into `elthoria source ingest obsidian --local` / `crawl_documents` |
| **Relations / Typed YAML frontmatter** (`faction: "[[Guild]]"`) | Typed edges (`FACTION`, `ALLIES`, `LOCATED_IN`, etc.) + entity typing from `type:` in `graph.kgraph` | Built into local Obsidian crawl graph extractor |
| **Obsidian Canvas (`.canvas`)** | Indexed as structured Markdown for RAG + `CANVAS` / `CANVAS_NODE` / `CANVAS_GROUP` entities & labeled edges in `graph.kgraph` | Built into local Obsidian crawl & graph extractor |
| **Fantasy Statblocks** (```` ```statblock ```` YAML) | Parses AC, HP, hit dice, CR, ability scores (`stats: [STR..CHA]`), speed, senses, traits & actions directly into Elthoria's **NPC database** | MCP tool: **`import_obsidian_statblocks`** |
| **Markdown pipe roll tables** (`\| 1d6 \| Result \|`, `\| 2d6 \|`, `\| d100 \|`) | Parses dice ranges (`1-3`, `96-00`) & exact `2d6`/`3d6` bell-curve weights directly into rollable **`TableRoller`** custom tables (`roll_custom_table`) | MCP tool: **`import_obsidian_roll_tables`** |
| **Excalidraw (`.excalidraw.md`)** | Strips compressed JSON drawing payloads while keeping `# Text Elements` clean and searchable | Built into local Obsidian crawl sanitizer |
| **Dataview** | Preserves inline fields (`key:: value`, `[key:: [[Note]]]`) as attributes/edges; strips unexecuted ```` ```dataview ```` / ```` ```dataviewjs ```` fences | Built into local Obsidian crawl sanitizer & graph extractor |
| **Iron Vault / Mythic GME callouts & Markdown logs** | Indexed natively as prose and callout blocks in `kompile-harness-knowledge` | Built into local Obsidian crawl |
| **Obsidian Bases (`.base`)** | Underlying `.md` notes & YAML properties are crawled and indexed directly (no separate `.base` view export needed) | Built into local Obsidian crawl |

### Inspect & import Fantasy Statblocks and roll tables directly in chat

Elthoria ships three dedicated Obsidian MCP tools inside `elthoria-tabletop-runtime` (`ObsidianMcpTools`), available in both **`elthoria web`** and **`elthoria harness`**:

1. **Dry-run inspect your vault first (`inspect_obsidian_vault`):**
   > *"Run `inspect_obsidian_vault` on `~/Documents/MyCampaignVault/Player-Safe` and tell me how many notes, Canvas boards, Fantasy Statblocks, and roll tables it found."*
2. **Import Fantasy Statblocks into Elthoria's NPC bestiary (`import_obsidian_statblocks`):**
   > *"Run `import_obsidian_statblocks` on `~/Documents/MyCampaignVault/Player-Safe/NPCs` with `dry_run: true` first; once I confirm, import them into the NPC database."*
   Every imported NPC immediately works with `start_combat`, `roll_initiative`, `get_npc`, and tactical encounters.
3. **Import Markdown roll tables into Elthoria's weighted roller (`import_obsidian_roll_tables`):**
   > *"Run `import_obsidian_roll_tables` on `~/Documents/MyCampaignVault/Player-Safe/Tables` with `name_prefix: "Obsidian"`, then roll once on `Obsidian Harbor Night Encounters` using `roll_custom_table`."*
   Linear dice ranges (`1-3` → weight `3`, `96-00` on `d100` → weight `5`) and bell-curve tables (`2d6`, `3d6`) are automatically converted into exact integer weights so `roll_custom_table` and `bulk_roll_tables` preserve the table's true odds.

---

### Using a Real Obsidian Sync Account (Desktop Sync, `obsidian-headless`, or `obsidian-git`)

Official **Obsidian Sync** uses end-to-end AES-256-GCM encryption and does **not** expose a direct cloud REST API for third-party servers. Instead, connect your synced vault cleanly in one of three ways:

1. **Desktop Obsidian Sync (most solo players on one computer):**
   Keep the Obsidian desktop app syncing your vault as usual, and point Elthoria (Level 2 or Level 3) at your local `Player-Safe/` folder on disk. Every edit synced from your phone or tablet lands locally and is picked up automatically on your next refresh or auto-watch cycle.
2. **Remote / Linux / Headless server via official `obsidian-headless`:**
   Obsidian maintains an official headless Sync CLI (`obsidian-headless`) for keeping a local vault directory synced on servers or terminal-only machines without running the Obsidian GUI:
   ```bash
   npm install -g obsidian-headless
   ob login
   ob sync-list-remote
   ob sync-setup --vault "MyCampaignVault" --path ~/Documents/MyCampaignVault
   ob sync --path ~/Documents/MyCampaignVault --continuous
   ```
   Then point `elthoria harness` or `elthoria source ingest obsidian --local --path ~/Documents/MyCampaignVault/Player-Safe` at that synced directory.
   > [!WARNING]
   > **Never run Obsidian Desktop Sync and `obsidian-headless` simultaneously on the same vault on the same machine.** Pick one sync client per device to avoid sync conflicts.
3. **Free Git-based Sync (`obsidian-git`):**
   If you sync your vault across devices with the **Obsidian Git** community plugin, you can either point Elthoria at your local Git checkout (`--store=obsidian`) or read/write directly through Kompile's Git-backed Markdown store (`elthoria knowledge markdown --store=git-repository --path=~/Documents/MyCampaignVault list`).

You can also read or create notes directly from scripts using `elthoria knowledge markdown` (note that `--store` and `--path` go **before** `list` / `create`, and YAML frontmatter is generated automatically):

```bash
# List notes in your vault
elthoria knowledge markdown \
  --store=obsidian \
  --path=~/Documents/MyCampaignVault/Player-Safe \
  list

# Create a frontmatter-safe session note right into your vault
elthoria knowledge markdown \
  --store=obsidian \
  --path=~/Documents/MyCampaignVault/Player-Safe/Sessions \
  create \
  --title="Session 04 — The Red Wax Note" \
  --content="Sera found her mentor's seal inside the [[Greywater Archive]]." \
  --tags=session,greywater
```

---

## Level 3: Live Obsidian Local REST API & Two-Way NoteSync

If you keep Obsidian open while playing and want live read/write sync (or automatic file watching via Crawl Manager NoteSync), add the optional **Obsidian Local REST API** plugin.

### 1. Enable the plugin in Obsidian

1. In Obsidian, open **Settings → Community Plugins → Browse** and install **Local REST API**.
2. Enable it and copy its **API Key** and local URL (default: `https://127.0.0.1:27124`).

### 2. Save the encrypted token in Elthoria (never in plaintext or chat)

Secrets and API tokens are **never** accepted by AI tool calls or stored in `obsidian-vaults.json`. Save the token securely in one of two ways:

- **In `elthoria harness` (Web UI):** Open **Connections → Provider Accounts & Sign-In → Obsidian**, click **Edit** on your `campaign` vault, paste the **Local REST API URL** (`https://127.0.0.1:27124`) and **Local REST API Token**, and click **Save Obsidian Vault**.
- **In chat REPL:** Run the masked interactive prompt:
  ```text
  /integrations obsidian-token campaign
  ```

The token is stored encrypted in Kompile's `CredentialStore` under `obsidian-rest`.

### 3. Enable live watching & bidirectional NoteSync

When running with Crawl Manager NoteSync enabled, toggle live Obsidian sync right inside the **Obsidian** tab (**Crawl Manager NoteSync Server** card) or via `/integrations` / `elthoria source`:

```text
# Inside chat (elthoria harness / elthoria harness chat):
/integrations sync-config obsidian=true watch=true
/integrations sync-connections 1
/integrations sync-test 1
/integrations sync-trigger 1 --pull-only --yes
```

Or via the `elthoria source` wrapper:

```bash
elthoria source sync-config --obsidian-enabled=true --obsidian-watch=true
elthoria source connect obsidian \
  --fact-sheet-id 1 \
  --scope ~/Documents/MyCampaignVault/Player-Safe \
  --api-url https://127.0.0.1:27124 \
  --token-stdin --enable
```

When notes sync back to Obsidian, Elthoria attaches non-destructive frontmatter metadata (`kompile_note_id`, `kompile_fact_sheet`, `tags`, `updated`) while keeping all of your existing Dataview fields, aliases, and `[[wikilinks]]` untouched.

---

## Level 4: Importing, Merging & Reasoning Over Campaign Graphs (`.kgraph` & JSON)

Every crawl of your Obsidian vault automatically builds and updates your workspace's persistent knowledge graph at:

```text
~/.elthoria/kompile-harness/data/crawls/kompile-harness-knowledge/graph.kgraph
```

At Level 4, you go beyond text search and treat your campaign world as a **queryable relationship graph** — importing pre-built setting graphs, merging vaults, curating entities, and running multi-hop reasoning right inside chat.

### 1. Ask multi-hop graph questions in live play

In **either** `elthoria web` or `elthoria harness`, your agent already has `graph_search`, `knowledge_graph`, and `graph_reasoning_query` wired directly to `graph.kgraph`:

> *"Using the campaign knowledge graph, trace the shortest relationship path between **Tobin Vance** and the **South Beacon Smugglers**, and list every faction connected to Greywater Harbor."*

### 2. Import an existing `.kgraph` archive (zero-server, full fidelity)

Have a shared setting `.kgraph` from another machine, a friend's campaign, or a previous backup? `.kgraph` is Kompile's full-fidelity round-trip format — preserving nodes, edges, confidence scores, learned weights, and embeddings.

- **Works out of the box with no separate server — ask your agent inside `elthoria harness` (Web UI or `elthoria harness chat`):**
  > *"Import `/path/to/greywater-setting.kgraph` into my workspace knowledge graph using `graph_import`, then summarize the top factions and hubs."*
  The in-harness `graph_import` tool uses `LocalProjectGraphBackend` directly against `data/crawls/kompile-harness-knowledge/graph.kgraph`.

### 3. Advanced CLI graph management (`elthoria graph` — requires running `kompile-server`)

> [!NOTE]
> **Local agent tools vs. `elthoria graph` CLI:** Inside `elthoria harness`, `graph_search`, `graph_reasoning_query`, `graph_import`, and `graph_export` work **100% locally** on `graph.kgraph` with no background server. The standalone `elthoria graph ...` CLI subcommands below talk to a running `kompile-server` with graph support enabled — use them when you run the full Kompile server stack for JSON/GraphML merges, Cypher queries, and entity proposal review.

```bash
# Full-fidelity .kgraph import (via running kompile-server)
elthoria graph import --file=/path/to/greywater-setting.kgraph --format=kgraph

# Import a JSON node/edge graph (e.g., exported from Obsidian plugins) & merge setting graphs
elthoria graph import --file=~/Documents/MyCampaignVault/vault-graph.json --format=json
elthoria graph merge --files=frontier-regions.json,harbor-factions.json

# Inspect statistics, search entities, run Cypher queries & curate extracted proposals
elthoria graph stats
elthoria graph search --query="Dockmasters Guild"
elthoria graph communities
elthoria graph query "MATCH (n)-[r]->(m) RETURN n, r, m LIMIT 25"
elthoria graph proposals list
elthoria graph proposals accept --id=<proposal-id>
elthoria graph proposals reject --id=<proposal-id>
```

---

## Level 5: Exporting Graphs, Round-Tripping to Obsidian Graph View & Dual-Pane Play

### 1. Checkpoint & export your campaign graph

Before major story arcs — or whenever you want to back up or share your world — export your graph:

- **Zero-server (recommended) — ask your agent inside `elthoria harness`:**
  > *"Export the current knowledge graph to `~/Backups/salt-and-survey-week-12.kgraph` using `graph_export` (and also save an `ascii` or `png` snapshot)."*
- **With a running `kompile-server` (`elthoria graph export`):**
  ```bash
  # Full-fidelity round-trip archive (structure + confidence + embeddings + learned state)
  elthoria graph export --output=~/Backups/salt-and-survey.kgraph

  # Structural exports for external visualization tools (Gephi, yEd, custom scripts)
  elthoria graph export --output=~/Backups/salt-and-survey.graphml --format=graphml
  elthoria graph export --output=~/Backups/salt-and-survey.json    --format=json
  ```

### 2. Visualizing your graph in Obsidian's native Graph View

Kompile's `kompile-knowledge-graph` library also ships `ObsidianVaultExporter`, which renders any portable graph into an Obsidian-ready folder layout:

```text
obsidian-vault/
├── index.md                 # Overview grouped by entity type with [[entities/...]] links
└── entities/
    ├── Dockmasters_Guild.md # YAML frontmatter (id, type, tags) + Outgoing/Incoming [[wikilinks]]
    ├── Greywater_Harbor.md
    └── Tobin_Vance.md
```

Opening that exported folder (or dropping generated entity notes into a `Graph-Export/` subfolder of your vault) lights up Obsidian's **Graph View** with every extracted NPC, faction, location, and relationship edge.

### 3. The recommended dual-pane solo & GM desk

Once you've wired Levels 1–4, here is the cleanest everyday loop for solo players and GMs:

1. **Left monitor / window — Obsidian:** Keep your `Player-Safe/` campaign wiki, Graph View, and personal session scratchpad open while you play.
2. **Right monitor / window — `elthoria web`** *(or **Foundry VTT** connected via `elthoria acp --ws`)*: Run live turns with `/elthoria-play`, `/elthoria-turn`, interactive Tactical/Hex Play Panels, and spoiler-free `/elthoria-recap`.
3. **Between sessions (30 seconds):**
   - Drop your `/elthoria-recap` summary into `Player-Safe/Sessions/Session-XX.md` in Obsidian.
   - Re-index updated vault notes in `elthoria harness` (or run `elthoria source ingest obsidian --local --path ...` / `elthoria crawl`).
   - Optionally checkpoint `elthoria graph export --output=~/Backups/campaign.kgraph` alongside your `ELTHORIA_HOME` backup.

---

## Where to go next

- **[Elthoria for Solo Players](/players/)** — full player-perspective walkthrough from Session 0 through hex crawls and Foundry VTT.
- **[How Your AI GM Remembers Your Campaign](/gm/memory)** — how your Obsidian bookshelf fits alongside live character canon, session recall, Lorebooks, and house rules.
- **[Campaign Save Files, Backups & Moving Machines](/gm/campaign-saves)** — full cold-backup guide for `ELTHORIA_HOME` (`elthoria.mv.db`, `graph.kgraph`, and workspace files).
- **[CLI & Launcher Reference](/reference/cli-and-launcher)** — complete reference for `elthoria harness`, `elthoria source`, `elthoria graph`, `elthoria knowledge`, and `elthoria crawl`.
- **[Upstream Kompile Knowledge & Graph Docs ↗](https://getkompile.github.io/kompile/concepts/graphs-and-reasoning)** — deeper technical documentation on `.kgraph`, ontologies, and graph reasoning.

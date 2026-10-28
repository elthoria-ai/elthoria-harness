# Headless Elthoria user guide

This guide describes the intended local scope for the public headless candidate.
Installation instructions assume a reviewed distribution, not approval of the
current development checkout. See the [integration evidence](architecture.md#integration-evidence--2026-09-07)
for the focused build, fresh-home gameplay, isolated installer and external
memory/graph persistence checks that passed. Dependency provenance, installed
crawl-step compatibility and live external GM acceptance remain separate gates.

## Prerequisites

- Java 17; Maven and Python 3.10+ are needed when building from source (Python
  preserves per-dependency license/notice resources during headless packaging);
- a Kompile installation and normal chat/model authentication for the external GM
  harness (the mechanical MCP server can run without Kompile);
- a local filesystem location for Elthoria state;
- no Angular, Node, browser, GPU, or remote Kompile server requirement for the
  headless path.

The normal GM route uses the external Kompile process with the generated local
unified project knowledge base. The harness child uses `remote.enabled=false` and
memory-enabled local operation by default; the launcher supplies the safe child
configuration. Elthoria does not start a second Kompile service for this route.

## Install and start locally

The distribution installs into its own root and does not install or replace
Kompile. The default root is `~/.elthoria`; set `ELTHORIA_INSTALL_DIR` to use a
separate local directory.

```bash
./elthoria-mcp-server/install.sh
~/.elthoria/bin/elthoria doctor
~/.elthoria/bin/elthoria server --transport stdio --port 0
```

For a shared local process, keep it bound to localhost and use the full MCP SSE
endpoint expected by the client:

```bash
~/.elthoria/bin/elthoria server --transport sse --port 8083
```

The launcher keeps H2 console disabled, binds local defaults safely, and disables
timed world advancement so controlled play advances only through explicit commands.
The process still hosts application HTTP endpoints; headless does not mean
MCP-only or authenticated. Keep it on localhost. Public-network hosting needs a
separate access-control and deployment review.
A client that spawns stdio must tolerate the application's deliberately slow JPA
startup. Use the readiness-file option when the client supports it rather than
inventing a fixed sleep.

Useful local overrides are `ELTHORIA_RUNTIME_DIR` and `ELTHORIA_DATA_DIR`. Keep
both outside the source checkout when possible. Do not point them at the repository
DB files, backup directories, logs, or generated crawl state.

## Kompile knowledge and memory

On first harness use, the launcher creates a workspace under
`${ELTHORIA_HOME:-~/.elthoria}/kompile-harness` with one local project/knowledge-base
identity. Put only documents you own or are licensed to use in its managed source
directory, then use the existing Kompile crawl/search/graph tools. The external
GM can search the local graph and ask for derivations; it does not need a separate
remote Kompile endpoint for ordinary play.

The normal flow is:

```bash
~/.elthoria/bin/elthoria knowledge paths
# copy user-owned rule/lore documents into the printed input directory
~/.elthoria/bin/elthoria crawl
~/.elthoria/bin/elthoria project crawl-list
```

Treat a crawl as user data. Back it up with the workspace/data backup procedure,
not by adding its files to a source release. Never commit graph snapshots,
transcripts, embeddings, database files, or private corpus material.

## Create a campaign without the UI

Call the MCP tool `create_game` with these arguments:

```json
{"name":"Lanterns at Greywater","description":"An original local adventure","game_system":"Custom"}
```

Use the returned `id` as `campaign_id` for campaign-scoped tools. Creation does not
select an active campaign, seed content, or generate a world. The GM should discover
and call the existing context/session tools before playing; a blank persistent world
can be created with `create_world_sim` using that campaign id and `blank_canvas: true`.

## Generic table imports without Mythic content

The generic importer accepts CSV with `weight,value` (or `value,weight`) columns:

```csv
weight,value
20,Clear weather
60,Clouds gather
20,Heavy rain
```

These are relative weights, not literal dice-result ranges. The CSV importer does
not interpret a first column such as `1-20` as a range. The Markdown importer can
interpret a first-column numeric range as its inclusive weight.

Without Angular, import through the local application HTTP API:

- `POST /api/roller/import/csv`
- `POST /api/roller/import/markdown`

Both accept JSON with `name`, optional `description` and `tags`, and the document
in `content`. For example, against the localhost server on port 8083:

```json
{"name":"Original weather","content":"weight,value\n20,Clear weather\n60,Clouds gather\n20,Heavy rain"}
```

The returned table contains `entries` with `entryValue` and `weight`. Inspect them:
malformed structured rows can be skipped rather than rejected. Duplicate table
names are rejected. This is not a strict content or licensing validator.

There is no CSV/Markdown import MCP tool yet. A stdio-only client can instead use
`create_table` followed by `add_table_entry` for each parsed row, and inspect or roll
the result with `get_table` and `roll_custom_table`.

Use original names and text, and validate imports in a disposable workspace before
relying on them in a session. The release must not ship Mythic tables, Mythic data
files, or private campaign rows; users bring their own reviewed content.

## Original-content gameplay smoke scenario

Use a clean, user-owned workspace and an original scenario such as **Lanterns at
Greywater**. Keep this small enough to inspect manually:

1. Create a local campaign and one player character.
2. Import the three-row weather table above, verify its entries and weights, and
   confirm a roll returns one of those entries without changing campaign state.
3. Create a small original map with two named locations and a non-proprietary NPC.
4. Start combat, add the character and NPC, roll/set initiative, perform one attack
   or skill action, and advance one turn.
5. Persist a journal/world event, query the world graph, and request a derivation or
   explanation for that event.
6. Ask the external Kompile GM for a player-facing recap, then verify the persisted
   result through MCP before continuing.
7. Optionally perform one explicit world-week advance and inspect the bounded
   dashboard/read model.

Do not use the repository's campaign JSON, SQL exports, H2 files, private
Markdown, generated corpus, or Mythic datasets as smoke-test input.

For the automated mechanical/persistence subset, run from the repository root
against a freshly built distribution:

```bash
bash elthoria-mcp-server/stdio-smoke.sh
```

The script creates a disposable home and database. It checks the MCP handshake and
tool catalog, creates an empty campaign, rolls a single-entry original table, moves
and saves a board piece, advances initiative and one world week, then restarts the
server and verifies persisted state. It neither installs into your normal home nor
calls an external model. A pass does **not** validate an external GM chat turn,
model authentication, or a graph-reasoning round trip; those remain separate checks.

## Phase gates

A parent acceptance run should record these gates separately:

- **G0 — source hygiene:** the candidate manifest has no unresolved provenance;
  private/generated/DB/export categories are excluded or manually resolved.
- **G1 — artifact hygiene:** the final distribution contains the server/app JARs at
  exactly `lib/elthoria-mcp-server.jar` and `lib/elthoria-app.jar`; its outer files
  and final JAR closure have no blocked static, source-map, database, backup, or
  Mythic entries; every remaining binary/content category has a human decision.
- **G2 — headless build:** parent-owned serial Maven build and module/launcher tests
  pass with the confirmed `elthoria.dist` profile. Angular remains opt-in.
- **G3 — isolated install:** parent-owned install uses a disposable
  `ELTHORIA_INSTALL_DIR`, a disposable data/runtime directory, localhost-only
  defaults, and an existing Kompile executable.
- **G4 — gameplay:** the original-content scenario covers persistence, graph
  reasoning, initiative/combat, and an external Kompile GM turn.
- **G5 — review:** the parent records license/provenance/manual-review evidence.

No gate is satisfied by a filename check alone. Record acceptance evidence for the
exact candidate rather than treating these instructions as a passing test receipt.

## Persistence and backup basics

Use a dedicated local data directory and stop the server before filesystem-level
backups so H2 files are consistent. Prefer the application's existing export/import
workflow for user-owned data, writing the export to a path outside the checkout.
Treat SQL, `.mv.db`, trace, backup, log, crawl, graph, and transcript files as
private data. Never paste their contents into an issue or release review. Restore
into a disposable directory first and verify the campaign through MCP before
replacing a working local copy.

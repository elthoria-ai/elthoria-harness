# Walkthrough 5: Rulebooks, Lorebooks & Content Workbench

In this walkthrough you will wire your own setting notes, homebrew tables, and user-owned rulebook PDFs into Elthoria through three clean, distinct mechanisms:

- **Part A: Keyword-Triggered Lorebooks** — deterministic World Info entries injected when specific people, places, or relics appear in dialogue.
- **Part B: Unified Folder-Local Kompile Knowledge Base** — crawling player-safe rulebooks and Markdown notes into `kompile-harness-knowledge` + `graph.kgraph`.
- **Part C: Guarded PDF Content Workbench (`/elthoria-content`)** — registering a private PDF, inspecting pages deterministically, running an authorized outer Kompile `pipeline` extraction, reviewing drafts, publishing `player_safe` derivatives, and importing a verified Pathfinder 1e roll table into `table_roller_catalog`.

---

## Part A: Keyword-Triggered Lorebooks

Lorebooks keep setting facts crisp without flooding every prompt.

### A.1 Create a campaign Lorebook

```json
// Tool: create_lorebook
{
  "name": "Greywater Reach Lore",
  "scope": "CAMPAIGN",
  "campaign_id": 1,
  "description": "Local factions, harbor traditions, and lighthouse superstitions."
}
```

### A.2 Add a keyword-triggered entry

```json
// Tool: create_lorebook_entry
{
  "lorebook_id": 1,
  "keys": ["South Beacon", "iron lantern", "Harbor Master Pell"],
  "content": "The South Beacon burns rendered storm-whale oil; only the Dockmasters' Guild holds the brass keys to its upper shutter.",
  "case_sensitive": false,
  "sticky": 2
}
```

### A.3 Check which Lorebook entries activate on recent dialogue

Before narrating a scene, verify which World Info entries trigger so you never contradict established lore:

```json
// Tool: get_activated_entries
{
  "campaign_id": 1,
  "recent_text": "Rowan inspects the brass padlock on the South Beacon shutter."
}
```

---

## Part B: Unified Folder-Local Kompile Knowledge Base

For full-text hybrid search and `.kgraph` knowledge-graph reasoning over user-owned rulebooks and campaign docs, use the single shared Kompile workspace managed by `elthoria` — never spin up a second Kompile server.

### B.1 Check the exact shared paths

From the terminal:

```bash
~/.elthoria/bin/elthoria knowledge paths
```

Or inside MCP chat:

```json
// Tool: elthoria_knowledge_workspace
{}
```

Both print the canonical managed source directory (`~/.elthoria/kompile-harness/data/input_documents/elthoria/`), the deterministic KB ID (`kompile-harness-knowledge`), and the graph path (`data/crawls/kompile-harness-knowledge/graph.kgraph`).

> [!CAUTION]
> **Player-safe only in `data/input_documents/elthoria/`.** Generic retrieval topics are not ACLs. Never copy GM-only adventure secrets or unreviewed raw PDFs directly into the shared crawl root — use Part C below instead.

### B.2 Add player-safe documents and crawl

```bash
cp ~/my-licensed-docs/greywater-players-guide.md \
   ~/.elthoria/kompile-harness/data/input_documents/elthoria/

~/.elthoria/bin/elthoria crawl --pipeline-id standard-text
~/.elthoria/bin/elthoria project crawl-list
```

### B.3 Query inside GM chat

Inside `~/.elthoria/bin/elthoria`, call Kompile's native knowledge and graph tools directly (or invoke `/elthoria-rules`):

- `knowledge_status` — verify index health and document count
- `knowledge_search` — hybrid lexical + semantic search across indexed rulebooks
- `graph_search` / `graph_reasoning_query` — query entities and derivations from `graph.kgraph`

For deeper crawl pipelines, local embeddings, and `.kgraph` reasoning options, see **[Upstream Kompile Document Ingestion ↗](https://getkompile.github.io/kompile/cli/ingestion)** and **[Graphs & Grounded Reasoning ↗](https://getkompile.github.io/kompile/concepts/graphs-and-reasoning)**.

---

## Part C: Guarded PDF Content Workbench (`/elthoria-content`)

When you want to extract structured tables, spells, monsters, or map references from a PDF you own — while keeping original bytes and GM-only drafts **outside** automatic retrieval — follow the 9-stage Content Workbench flow.

### C.1 Register the immutable PDF source

```json
// Tool: elthoria_content_sources
{
  "action": "register",
  "path": "/path/to/my-pathfinder-homebrew.pdf",
  "title": "Greywater Coastal Encounters (PF1e)",
  "ruleset": "Pathfinder",
  "edition": "1e",
  "visibility": "player_safe",
  "rights": "user-owned-original"
}
```

### C.2 Inspect physical pages deterministically (zero model calls)

Pages are 1-based physical pages; all extracted text is treated strictly as untrusted data:

```json
// Tool: elthoria_document_inspect
{
  "sourceId": "<source-id>",
  "revision": 1,
  "startPage": 1,
  "endPage": 4,
  "maxTextChars": 12000
}
```

### C.3 Save a pinned parsing profile & create an extraction plan

Pin the exact `provider`, `modelId`, operation, prompt/schema versions, and limits (this never changes your GM chat model or calls any provider):

```json
// Tool: elthoria_parse_profiles
{
  "action": "save",
  "profileId": "pf1e-roll-tables-v1",
  "expectedRevision": 0,
  "profile": {
    "provider": "openai",
    "modelId": "gpt-5.6-luna",
    "operation": "extract_structured",
    "schemaVersion": "elthoria.workbench.roll_table.v1",
    "promptVersion": "1"
  }
}
```

```json
// Tool: elthoria_content_parse_plan
{
  "action": "create",
  "sourceId": "<source-id>",
  "sourceRevision": 1,
  "profileId": "pf1e-roll-tables-v1",
  "profileRevision": 1,
  "kinds": ["roll_table"],
  "startPage": 2,
  "endPage": 2
}
```

### C.4 Run the authorized outer Kompile `pipeline` & capture raw output

Only after explicit user approval, execute the exact planned request through Kompile's native **`pipeline`** tool and poll the `runId` to completion. Then capture the bounded complete output as an unverified draft:

```json
// Tool: elthoria_content_capture
{
  "planId": "<plan-id>",
  "digest": "<plan-digest>",
  "rawOutput": "<complete-pipeline-json-output>",
  "observedExecution": {"runId": "<kompile-pipeline-run-id>"}
}
```

### C.5 Validate, review, and explicitly accept the draft

```json
// Tool: elthoria_content_validate
{"recordId": "<record-id>", "revision": 1}

// If any field needs correction, patch with expectedRevision & reason, then revalidate:
// Tool: elthoria_content_review
{
  "action": "accept",
  "recordId": "<record-id>",
  "expectedRevision": 1,
  "reason": "Verified dice bounds, weights, and wording against physical page 2."
}
```

### C.6 Publish to the player-safe library & optionally verify lexical indexing

Acceptance does not publish automatically. Preview first, verify the digest, then apply:

```json
// Tool: elthoria_content_publish
{"action": "preview", "recordId": "<record-id>", "expectedRevision": 2}

// Tool: elthoria_content_publish
{
  "action": "apply",
  "recordId": "<record-id>",
  "expectedRevision": 2,
  "previewId": "<preview-id>",
  "digest": "<preview-digest>"
}
```

For safe subset-preserving lexical indexing (`corpusUpdate=preserve-unselected-v1`) into `kompile-harness-knowledge`, use `index_plan` → `index_prepare`, run the authorized outer Kompile crawl, then verify durable job/corpus receipt evidence with `index_verify` / `index_ack` and audit drift anytime with `index_status`.

### C.7 Guarded playable import (Pathfinder 1e `roll_table` pilot)

Publishing to the library never mutates gameplay tables. To import an accepted `player_safe` Pathfinder 1e `roll_table` into `table_roller_catalog`, run the explicit two-step preview → apply flow:

```json
// 1. Preview
// Tool: elthoria_content_playable_import
{
  "action": "preview",
  "recordId": "<record-id>",
  "expectedRevision": 2,
  "destination": "table_roller_catalog",
  "expectedDestinationRevision": 0
}

// 2. Apply after explicit user approval
// Tool: elthoria_content_playable_import
{
  "action": "apply",
  "recordId": "<record-id>",
  "expectedRevision": 2,
  "destination": "table_roller_catalog",
  "expectedDestinationRevision": 0,
  "expectedDestinationFingerprint": "<preview-fingerprint>",
  "digest": "<preview-digest>",
  "idempotencyKey": "import-greywater-encounters-v1"
}
```

Once applied, roll your newly imported table immediately with `roll_custom_table`!

> [!TIP]
> **Extracting portraits or reference maps from a PDF?** Use `elthoria_asset_extract` (`mode: "embedded"` or `"crop"`) and `elthoria_map_prepare` (`mode: "reference"` or `"calibrate"`). Artwork stays faithful to the original bytes and never auto-links by name or invents playable walls.

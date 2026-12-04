# Walkthrough 4: Hex Crawls, Dungeons & Persisted Boards

In this walkthrough you will generate an overland hex campaign map, inspect and edit hexes safely using revision-checked board commands, generate and link a procedural dungeon tactical grid to a frontier hex, round-trip maps through Elthoria's ANTLR DSL, and attach an optional same-runtime local GM board UI.

---

## Step 1: Generate an overland hex campaign map (`generate_world_map`)

Create a complete procedural hex map with terrain, hydrology, settlements, roads, factions, POIs, and encounter tables, saved directly to your campaign:

```json
// Tool: generate_world_map
{
  "campaign_id": 1,
  "title": "Greywater Coast Hex Crawl",
  "width": 12,
  "height": 10,
  "seed": 4207
}
```

Record the returned `map_id` (for example, `3`). You can list maps anytime with `list_hex_campaign_maps` or inspect the structured `HexMap.g4` DSL with `get_hex_map_antlr_text`.

---

## Step 2: Author or enrich a specific hex location

Inspect a hex by coordinates first:

```json
// Tool: get_hex_location_by_coords
{
  "map_id": 3,
  "x": 4,
  "y": 6
}
```

Update its narrative metadata (name, POI type, danger level, rumors, explored state) without disturbing tactical grids:

```json
// Tool: update_hex_location_data
{
  "map_id": 3,
  "x": 4,
  "y": 6,
  "name": "Sunken Beacon Ruins",
  "poi_type": "RUIN",
  "danger_level": "MODERATE",
  "description": "Half-submerged basalt lighthouse foundations exposed only at low tide.",
  "explored": true
}
```

---

## Step 3: Edit persisted hex terrain with optimistic concurrency (`HexBoardMcpTools`)

When making persisted hex-board edits during play, always follow the **read → revision-checked command → verify** cycle:

### 3.1 Read the player-safe persisted hex board

```json
// Tool: get_hex_board
{
  "map_id": 3,
  "campaign_id": 1
}
```

Note the returned `revision` (for example, `1`).

### 3.2 Apply a revision-checked terrain edit

```json
// Tool: apply_hex_board_command
{
  "map_id": 3,
  "campaign_id": 1,
  "expected_revision": 1,
  "command_id": "cmd-hex-flood-4-6",
  "type": "set-terrain",
  "x": 4,
  "y": 6,
  "terrain": "S"
}
```

> [!NOTE]
> `apply_hex_board_command` is a **GM terrain edit**, not rules-validated party travel. If a revision conflict is returned because another edit landed first, re-read with `get_hex_board` and confirm before issuing a new command — never silently rebase.

---

## Step 4: Generate a procedural dungeon & link it to the hex

### Option A — Generate 3 tailored tactical proposals for the hex

```json
// Tool: generate_encounter_for_hex
{
  "map_id": 3,
  "campaign_id": 1,
  "x": 4,
  "y": 6
}
```

### Option B — Generate a procedural dungeon layout directly and inspect ASCII/DSL

```json
// Tool: generate_procedural_layout
{
  "width": 24,
  "height": 18,
  "theme": "coastal_ruin",
  "room_count": 6
}
```

Inspect both the visual ASCII map (showing rooms, passages, traps, and loot markers) and the `TTRPGMap.g4` ANTLR DSL:

```json
// Tool: get_grid_text
{
  "grid_id": "<generated-grid-id>"
}
```

Tweak individual cells or rectangular areas (such as adding a flooded trench or secret alcove) in one batch:

```json
// Tool: update_grid_cells_batch
{
  "grid_id": "<generated-grid-id>",
  "updates": [
    {"x": 8, "y": 5, "terrain": "WATER"},
    {"x": 9, "y": 5, "terrain": "WATER"}
  ]
}
```

Save the grid (`save_grid`, returning e.g. `saved_grid_id: 9`) and link it directly to the Sunken Beacon hex:

```json
// Tool: link_grid_to_hex
{
  "map_id": 3,
  "x": 4,
  "y": 6,
  "saved_grid_id": 9
}
```

Now whenever the party enters hex `(4, 6)` during play, the Sunken Beacon dungeon grid is linked as its tactical encounter map!

---

## Step 5: Attach a local GM UI to the same running runtime (optional)

If you want to view the persisted hex or tactical board in a local browser panel while staying in your Kompile chat session, **do not** start a second Elthoria server or second database owner. Instead, query same-runtime attachment metadata:

```json
// Tool: get_play_connection
{}
```

When `status` is `READY` and `apiBaseUrl` is non-null:

- Point your local GM board viewer at `apiBaseUrl` (remember: for a private stdio child, this URL expires when the chat process exits; `runtimeId` is correlation metadata, not authentication).
- To request an inline display of an already-activated tactical board in a GM surface, call `show_tactical_board` (read-only; **`audience: GM`, `playerSafe: false`**).
- Remember that calling `show_tactical_board` is a display request only — never canon. Always verify state via `get_tactical_board` / `get_hex_board` and `get_play_dashboard`.

Continue with **[Walkthrough 5: Rulebooks, Lorebooks & Content Workbench](/walkthroughs/lore-and-content-workbench)**.

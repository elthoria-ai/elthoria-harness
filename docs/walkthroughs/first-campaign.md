# Walkthrough 1: Launching Your First Campaign

In this walkthrough you will bootstrap a brand-new local campaign (**Lanterns at Greywater**), build and equip your first player character, inspect their full calculated combat sheet, create a blank living world simulation, record an opening journal entry, and confirm everything persists across restarts.

> [!TIP]
> **Using an isolated sandbox?** Set `ELTHORIA_HOME=/tmp/elthoria-sandbox` before running `~/.elthoria/bin/elthoria` so you can experiment freely without touching your main `~/.elthoria` campaigns.

---

## Step 1: Launch the Elthoria GM harness (or standalone server)

### Option A — Interactive Kompile GM Chat

```bash
~/.elthoria/bin/elthoria doctor
~/.elthoria/bin/elthoria
```

Once chat opens, you can prompt the GM naturally (or run `/elthoria-play`). Under the hood, Kompile invokes Elthoria tools via `mcp_tool_call` with the `mcp__elthoria__` prefix.

### Option B — Direct MCP client (stdio)

If you are driving `elthoria server --transport stdio --port 0` from Claude Desktop, Codex, or your own MCP harness, first pull the GM playbook prompt so your agent knows the exact rules:

1. `initialize`
2. `tools/list` (or call `list_tool_categories` / `search_tools`)
3. `prompts/get` → `elthoria_gm_manual` (or `elthoria_gm_quickstart`)

---

## Step 2: Create the campaign (`create_game`)

`create_game` creates a clean, empty campaign with zero bundled third-party data:

```json
// Tool: create_game
{
  "name": "Lanterns at Greywater",
  "description": "A coastal frontier mystery where harbor lanterns vanish on fogbound nights.",
  "game_system": "Pathfinder 1e"
}
```

Record the returned `id` (for example, `campaign_id: 1`).

> [!IMPORTANT]
> `create_game` intentionally **does not** auto-select an active campaign or seed a world. Always pass `campaign_id` explicitly (or pin it in stdio mode in Step 3).

---

## Step 3: Pin session context (stdio only)

When running a single-client **stdio** server (such as the default Kompile harness), pin your new campaign so dashboard refreshes and campaign-scoped queries target it automatically:

```json
// Tool: set_session_context
{
  "campaign_id": 1
}
```

Verify the pinned state with `get_session_context`. *(If you are on a shared SSE server, skip process-wide pinning and pass `campaign_id: 1` explicitly on each call.)*

---

## Step 4: Build, level, and equip a hero

Create a level-1 fighter named **Rowan Vane**, verify their starting stats, equip gear, and inspect the live calculated combat sheet:

### 4.1 Create the character

```json
// Tool: create_character
{
  "campaign_id": 1,
  "name": "Rowan Vane",
  "race": "Human",
  "character_class": "Fighter",
  "alignment": "Neutral Good",
  "strength": 16,
  "dexterity": 14,
  "constitution": 14,
  "intelligence": 10,
  "wisdom": 12,
  "charisma": 10
}
```

Record the returned `character_id` (for example, `10`).

### 4.2 Add a feat and optional multiclass level

```json
// Tool: add_feat
{
  "character_id": 10,
  "feat_name": "Power Attack"
}
```

When Rowan levels up later in the campaign, use `add_class_level` (multiclassing works automatically):

```json
// Tool: add_class_level
{
  "character_id": 10,
  "class_name": "Fighter",
  "levels": 1
}
```

### 4.3 Equip armor and a weapon

Check available items (`list_weapons`, `list_armor`) or author custom frontier gear (`create_weapon`, `create_armor`), then equip:

```json
// Tool: create_weapon
{
  "name": "Harbor Longsword",
  "damage_dice": "1d8",
  "critical_range": "19-20",
  "critical_multiplier": 2,
  "weapon_type": "MELEE"
}
```

```json
// Tool: equip_weapon
{
  "character_id": 10,
  "weapon_id": 1
}
```

### 4.4 Inspect the calculated combat sheet & bonus breakdown

Never compute AC, attack bonuses, or saving throws manually in prose — query the rules engine:

```json
// Tool: get_combat_sheet
{
  "character_id": 10
}
```

If a player asks *why* Rowan's AC or attack bonus is a specific number, call `calculate_armor_class` or `calculate_attack_bonus` for a source-by-source breakdown (base, ability, armor, shield, enhancement, buffs, size).

---

## Step 5: Seed a blank living world (`create_world_sim`)

Give the campaign a persistent living world simulation that starts clean so you can populate settlements, factions, and NPCs as you play:

```json
// Tool: create_world_sim
{
  "campaign_id": 1,
  "name": "Greywater Reach",
  "blank_canvas": true
}
```

Add an initial settlement and local faction directly to the world simulation:

```json
// Tool: add_world_entity
{
  "campaign_id": 1,
  "entity_type": "SETTLEMENT",
  "name": "Greywater Harbor",
  "description": "A misty timber-and-slate fishing port guarded by three iron beacon towers."
}
```

---

## Step 6: Record the opening journal entry

Persist session canon in the campaign journal so `/elthoria-recap` and `search_journal` always have grounded history:

```json
// Tool: create_journal_entry
{
  "game_id": 1,
  "title": "Session 1 — The Darkened South Beacon",
  "entry_type": "SESSION_NOTES",
  "content": "Rowan Vane arrived at Greywater Harbor at dusk. Harbor Master Pell reported that the South Beacon lantern went dark two nights ago and the watchman never returned."
}
```

---

## Step 7: Verify the pinned dashboard & restart persistence

Read the player-safe play dashboard:

```json
// Tool: get_play_dashboard
{}
```

In the Kompile TUI, this summary stays pinned automatically and refreshes after every gameplay mutation.

To verify persistence (just as `stdio-smoke.sh` does), exit and restart `~/.elthoria/bin/elthoria`, then call `list_games`, `list_characters`, and `get_world_sim_overview`. Your campaign, Rowan Vane's sheet, Greywater Reach, and the opening journal entry are all preserved on disk under `~/.elthoria`.

---

## What to do next

- Ready to spring an ambush at the South Beacon? Continue with **[Walkthrough 2: Tactical Combat, Initiative & Stealth](/walkthroughs/combat-and-tactics)**.
- Want to ask the oracle what happened to the watchman and advance the frontier by a week? Jump to **[Walkthrough 3: Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)**.

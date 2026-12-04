# Dice, Oracle & Random Tables

> [!TIP]
> **Looking for a non-technical tabletop overview of random tables and the Fate Oracle?** Start with **[Random Tables, Fate Oracle & Generators (GM Guide)](/gm/tables)**.

Whether you run a traditional group campaign or a solo/GM-emulator session, Elthoria gives you deterministic dice rolling, actor-aware checks, a generic percentile fate oracle tied to your living world's chaos factor, improvisation seeds, and custom weighted random tables.

---

## Dice & character-aware checks (`DiceMcpTools`)

| Tool | Purpose |
| --- | --- |
| `roll_dice` | Roll any standard dice notation (`1d20`, `2d6+3`, `4d6kh3`, etc.) |
| `roll_attack` | Roll an attack using a character's live calculated bonuses |
| `roll_skill_check` | Roll a DC- and character-aware skill check (auto-incorporates ranks, ability, class skill, items, and active buffs) |
| `roll_saving_throw` | Roll a character-aware Fortitude, Reflex, or Will save |

---

## Generic percentile Fate Oracle (`WorldSimMcpTools` & `DiceMcpTools`)

Elthoria ships a clean, original percentile fate chart (`elthoria-oracle`) with nine odds tiers and a 1–9 chaos factor:

| Tool | When to use it |
| --- | --- |
| `fate_check` | **Preferred when a living world simulation is running.** Automatically reads the simulation's live chaos factor, resolves the yes/no question (including exceptional results and random-event triggers), and can log the ruling directly into world canon. |
| `lookup_chaos_factor` | Resolve a generic percentile fate-chart question with an **explicit** chaos factor and odds when no world simulation is active (or for ad-hoc rulings). |
| `set_world_sim_chaos_factor` | Adjust the living world's chaos factor (1–9) when scenes escalate or stabilize. |
| `get_world_sim_oracle` | Inspect the world simulation's current oracle state, chaos factor, and injected tables. |
| `inject_world_sim_table` / `update_world_sim_table` | Bind custom weighted tables directly into a world simulation's oracle runtime. |

> [!NOTE]
> **Original neutral content only.** Elthoria's built-in oracle and descriptor tables ship neutral, original examples — never proprietary third-party datasets. Import your own reviewed tables via `create_table` + `add_table_entry` or the guarded Content Workbench roll-table pilot.

---

## Event meaning & improvisation generators (`TableRollerMcpTools`)

| Tool | Purpose |
| --- | --- |
| `roll_random_event` | Roll a complete random event (event focus + optional action/subject meaning) using neutral or caller-imported tables |
| `roll_event_meaning` / `lookup_event_meaning` | Roll an action + subject pair to spark unexpected twists or NPC motives |
| `list_adjective_tables` | List all available built-in neutral descriptor tables (`CHARACTER_APPEARANCE`, `TERRAIN_DESCRIPTORS`, `SOUNDS`, etc.) |
| `roll_adjective` | Roll on one descriptor/adjective table |
| `bulk_roll_tables` | Roll across multiple built-in and custom database-backed tables in a single MCP call (much faster than sequential rolls) |
| `generate_exploration_set` | Generate a complete exploration bundle in one call: location details, sensory atmosphere, NPC traits, creature behaviors, plot hooks, and optional custom-table rolls |
| `generate_character_traits` | Generate random character traits for quick NPC improvisation |
| `generate_location_description` | Generate sensory and architectural details for a location |
| `generate_creature_traits` | Generate random traits and behaviors for a monster or creature |

---

## Custom weighted random tables (`TableRollerMcpTools`)

Build persistent weighted tables for weather, tavern rumors, region encounters, treasure, or downtime events:

| Tool | Purpose |
| --- | --- |
| `create_table` | Create a new named custom random table (duplicate names are rejected) |
| `add_table_entry` | Add a weighted entry (`entryValue` + `weight`) to an existing custom table |
| `get_table` | Inspect a custom table and all its entries/weights |
| `list_custom_tables` | List all saved custom tables |
| `roll_custom_table` | Roll on a custom table using exact entry weights without mutating campaign state |
| `delete_table` | Permanently delete a custom table |

### Example: Creating and rolling a weighted weather table via stdio MCP

```json
// 1. create_table
{"name": "Greywater Weather", "description": "Autumn coastal weather around Greywater"}

// 2. add_table_entry (repeat per row)
{"table_id": 1, "entry_value": "Clear weather", "weight": 20}
{"table_id": 1, "entry_value": "Clouds gather", "weight": 60}
{"table_id": 1, "entry_value": "Heavy rain", "weight": 20}

// 3. roll_custom_table
{"table_id": 1}
```

If you also extract roll tables from a Pathfinder 1e PDF you own, see **[Content Workbench & Knowledge](/roleplay-tools/content-workbench-and-rag)** for the guarded `elthoria_content_playable_import` flow into `table_roller_catalog`.

See **[Walkthrough 3: Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)** to run an end-to-end oracle + world-sim session.

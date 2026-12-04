# Walkthrough 2: Tactical Combat, Initiative & Stealth

In this walkthrough you will run a full tactical encounter at the **South Beacon Pier**: create an NPC ambusher, build and activate a persisted tactical board with difficult terrain, initialize a stealthed foe, roll initiative, use the **DF-QuAD tactical advisor**, resolve attacks/buffs/adjudicated combat movement, and roll back a misclick cleanly with `undo_last_action`.

---

## Step 1: Create the opposing NPCs

You can either create an NPC from structured fields (`create_npc`) or paste a Pathfinder/D&D text statblock into `parse_npc_statblock`:

```json
// Tool: create_npc
{
  "campaign_id": 1,
  "name": "Tide-Stalker Smuggler",
  "challenge_rating": "1",
  "hit_points": 15,
  "armor_class": 14,
  "initiative_bonus": 3,
  "notes": "Carries a hooded lantern and shortblade; uses pier pilings for concealment."
}
```

Record the returned `npc_id` (for example, `21`).

---

## Step 2: Generate, save, and activate a tactical battle board

### 2.1 Generate and persist a tactical grid

```json
// Tool: generate_grid
{
  "width": 12,
  "height": 10,
  "theme": "docks",
  "name": "South Beacon Pier"
}
```

Persist it to the campaign so it gets a stable `saved_grid_id` and board revision:

```json
// Tool: save_grid
{
  "campaign_id": 1,
  "name": "South Beacon Pier",
  "grid_id": "<generated-grid-id>"
}
```

Check the persisted grid ID and initial revision with `list_saved_grids` (for example, `saved_grid_id: 5`, `revision: 1`) and inspect its ASCII layout with `get_grid_ascii`.

### 2.2 Read the GM tactical board and configure movement

Read the persisted board before issuing any revision-checked command:

```json
// Tool: get_tactical_board
{
  "saved_grid_id": 5,
  "campaign_id": 1
}
```

> [!WARNING]
> **GM-only payload.** `get_tactical_board` returns `audience: GM`, `playerSafe: false`. Never render raw GM tactical board responses directly into a player-facing view.

Activate the board and declare explicit `v2` ground movement geometry (`feetPerCell: 5`, explicit `traversableCells`, and wet slick planks as `difficultCells` costing 10 ft orthogonally / 15 ft diagonally):

```json
// Tool: apply_tactical_board_command
{
  "saved_grid_id": 5,
  "campaign_id": 1,
  "expected_revision": 1,
  "command_id": "cmd-pier-configure-move-1",
  "type": "configure-movement",
  "profile": {
    "schema": "square-single-cell-ground.v2",
    "feetPerCell": 5,
    "traversableCells": [
      {"x": 2, "y": 4}, {"x": 3, "y": 4}, {"x": 4, "y": 4}, {"x": 5, "y": 4},
      {"x": 2, "y": 5}, {"x": 3, "y": 5}, {"x": 4, "y": 5}, {"x": 5, "y": 5}
    ],
    "difficultCells": [
      {"x": 4, "y": 4}, {"x": 4, "y": 5}
    ]
  }
}
```

Place starting tokens on the grid using `add_entity_to_grid` (GM setup — not combat movement).

---

## Step 3: Set up a stealthed NPC ambusher

Before combat starts, put the Tide-Stalker Smuggler into Elthoria's Pathfinder 1e stealth runtime (`StealthNpcMcpTools`) so their hidden position and Perception DC are tracked authoritatively:

```json
// Tool: initialize_stealth_npc
{
  "campaign_id": 1,
  "npc_id": 21,
  "stealth_bonus": 8,
  "position": {"x": 5, "y": 5}
}
```

Queue tactical repositioning moves without executing them yet (`plan_stealth_moves`), then execute one step when the smuggler creeps behind a crate:

```json
// Tool: execute_stealth_move
{
  "campaign_id": 1,
  "npc_id": 21
}
```

When Rowan steps onto the pier and scans the fog, resolve Perception against the smuggler's active Stealth result using square perception geometry:

```json
// Tool: stealth_perception_check
{
  "campaign_id": 1,
  "character_id": 10,
  "npc_id": 21
}
```

- If Rowan **fails**, narrate only the creak of wet timber and salt mist — never leak the smuggler's coordinates from `get_stealth_npc`.
- If Rowan **succeeds**, reveal the ambusher (`set_stealth_visibility` → `"visible"`) and roll initiative!

---

## Step 4: Start combat & roll initiative

Start a campaign-scoped combat encounter and add both combatants:

```json
// Tool: start_combat
{
  "campaign_id": 1,
  "name": "Ambush at South Beacon Pier"
}
```

```json
// Tool: add_combatant
{"campaign_id": 1, "character_id": 10}

// Tool: add_combatant
{"campaign_id": 1, "npc_id": 21}
```

Roll initiative for each combatant (or `reroll_initiative` for everyone at once):

```json
// Tool: reroll_initiative
{"campaign_id": 1}
```

Inspect the live turn order and current acting combatant:

```json
// Tool: get_combat_status
{"campaign_id": 1}
```

---

## Step 5: Run a tactical round (Buffs, DF-QuAD Advice, Attacks & Adjudicated Moves)

### 5.1 Toggle a combat buff / stance

Rowan activates **Power Attack** (or receives a buff like *Bless*):

```json
// Tool: apply_buff_to_character
{
  "character_id": 10,
  "buff_name": "Bless"
}
```

Because buffs immediately feed into `BonusCalculationMcpTools` and `CombatActionMcpTools`, Rowan's next attack roll automatically includes the `+1 morale` bonus.

### 5.2 Ask the DF-QuAD tactical advisor (optional)

Need tactical options for an NPC (or advice for a player)? Ask `recommend_combat_action` for explainable DF-QuAD rankings of legal actions:

```json
// Tool: recommend_combat_action
{
  "campaign_id": 1,
  "actor_id": 21
}
```

### 5.3 Execute adjudicated combat movement or NPC melee

For rules-checked ground movement across the configured pier grid (respecting the `10 ft` / `15 ft` difficult terrain cost on wet planks), use `execute_combat_command` instead of a raw board-editor move:

```json
// Tool: execute_combat_command
{
  "campaign_id": 1,
  "saved_grid_id": 5,
  "command_id": "cmd-round1-rowan-move",
  "command_type": "adjudicate_pc_move",
  "actor_id": 10,
  "path": [{"x": 2, "y": 4}, {"x": 3, "y": 4}, {"x": 4, "y": 4}]
}
```

> [!TIP]
> **Idempotent retries:** If a tool call times out over the network, retry with the **exact same `command_id`** and identical payload. The service receipt guarantees the move or attack is never double-applied.

### 5.4 Roll weapon attack, damage, and apply HP

```json
// Tool: roll_weapon_attack
{
  "character_id": 10,
  "weapon_id": 1,
  "target_ac": 14
}
```

If the attack hits, roll damage and apply it:

```json
// Tool: roll_damage
{
  "character_id": 10,
  "weapon_id": 1
}
```

*(For casters, use `cast_spell` to expend a slot/prepared copy, or `use_resource` for ki points, rage rounds, or channel energy.)*

### 5.5 Advance the turn

```json
// Tool: next_turn
{"campaign_id": 1}
```

Advancing past the last combatant increments the round counter and fires `RoundAdvanceListener` for timed effects.

---

## Step 6: Recover from an accidental mutation (`undo_last_action`)

Applied damage to the wrong target or moved the wrong piece? Check recent undoable mutations and roll back cleanly:

```json
// Tool: get_undoable_actions
{"limit": 5}

// Tool: undo_last_action
{}
```

---

## Step 7: End combat and clean up stealth state

Once the smuggler flees or surrenders:

```json
// Tool: dismiss_stealth_npc
{"campaign_id": 1, "npc_id": 21}

// Tool: end_combat
{"campaign_id": 1}
```

Record the outcome in the journal (`create_journal_entry`) or feed it directly into the living world simulation (`report_world_event`) so harbor rumors pick up the story next week!

Continue with **[Walkthrough 3: Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)**.

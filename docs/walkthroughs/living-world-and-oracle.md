# Walkthrough 3: Living World, Oracle & Custom Tables

In this walkthrough you will use Elthoria as a **living-world sandbox and solo/co-op oracle engine**: author a custom weighted table, resolve uncertain story questions with `fate_check` tied to your world's live chaos factor, promote an NPC into an autonomous world agent, preview a story candidate counterfactually before committing it, plan overland travel, advance a simulated week, and trace why a rumor or conflict emerged.

---

## Step 1: Inspect the living world overview

Always open a sandbox or solo session by checking the authoritative simulation state:

```json
// Tool: get_world_sim_overview
{"campaign_id": 1}
```

Inspect active pressures, rumors, and open threads:

```json
// Tool: get_world_conflicts
{"campaign_id": 1}

// Tool: get_world_rumors
{"campaign_id": 1}

// Tool: get_world_threads
{"campaign_id": 1}
```

---

## Step 2: Create and roll a custom weighted table

Create an original coastal weather table for **Greywater Reach** (using only user-authored content):

```json
// Tool: create_table
{
  "name": "Greywater Harbor Weather",
  "description": "Autumn fog and squall table for Greywater Reach"
}
```

Add weighted rows (using the returned `table_id`, e.g., `1`):

```json
// Tool: add_table_entry
{"table_id": 1, "entry_value": "Clear crisp dusk", "weight": 20}

// Tool: add_table_entry
{"table_id": 1, "entry_value": "Thick harbor fog", "weight": 60}

// Tool: add_table_entry
{"table_id": 1, "entry_value": "Gale-force squall", "weight": 20}
```

Verify the entries with `get_table`, then roll without mutating campaign state:

```json
// Tool: roll_custom_table
{"table_id": 1}
```

Need sensory texture on the fly? Combine built-in neutral descriptor tables and your custom table in one batch call:

```json
// Tool: bulk_roll_tables
{
  "tables": ["TERRAIN_DESCRIPTORS", "SOUNDS", "Greywater Harbor Weather"]
}
```

---

## Step 3: Ask the Fate Oracle (`fate_check`) & trigger random events

Rowan questions the captured smuggler: *"Did the Dockmasters' Guild actually pay to extinguish the South Beacon?"*

Because a living world simulation is running, **prefer `fate_check`** over `lookup_chaos_factor` — it reads the simulation's live chaos factor automatically and can record the ruling as world canon:

```json
// Tool: fate_check
{
  "campaign_id": 1,
  "question": "Did the Dockmasters' Guild pay to extinguish the South Beacon?",
  "odds": "LIKELY",
  "record_as_canon": true
}
```

If `fate_check` flags a **random event** (or if you want an unexpected complication while exploring the harbor), roll on the neutral event and meaning tables:

```json
// Tool: roll_random_event
{}

// Tool: roll_event_meaning
{}
```

If the scene escalates sharply (say, an alarm bell rings across the harbor), adjust the world's chaos factor:

```json
// Tool: set_world_sim_chaos_factor
{
  "campaign_id": 1,
  "chaos_factor": 6
}
```

---

## Step 4: Promote a campaign NPC into a simulated world agent

Promote **Harbor Master Pell** (or the captured **Tide-Stalker Smuggler**) into the living simulation so they pursue goals between sessions:

```json
// Tool: register_npc_agent
{
  "campaign_id": 1,
  "npc_id": 21,
  "agent_type": "FACTION_OPERATIVE",
  "party_disposition": "HOSTILE",
  "goal": "Smuggle contraband crates past the darkened South Beacon before the autumn fleet arrives"
}
```

Check their world context anytime with `get_npc_world_context`, or record a personal turning point (such as turning informant) with `apply_npc_personal_event`.

---

## Step 5: Inspect story candidates & preview choices counterfactually

Rather than guessing what political or faction moves are grounded in the simulation, pull the deterministic, **player-safe** story candidates:

```json
// Tool: get_world_story_candidates
{"campaign_id": 1}
```

Inspect *why* a candidate appeared using only its grounded facts:

```json
// Tool: explain_world_story_candidate
{
  "campaign_id": 1,
  "candidate_id": "<candidate-id>"
}
```

Want to see what happens if the party confronts the Dockmasters' Guild publicly — **without committing it yet**? Run a counterfactual preview on an isolated clone of the world simulation:

```json
// Tool: preview_world_story_choice
{
  "campaign_id": 1,
  "candidate_id": "<candidate-id>"
}
```

Once the players make their decision, commit (or explicitly decline) the still-current candidate:

```json
// Tool: choose_world_story_candidate
{
  "campaign_id": 1,
  "candidate_id": "<candidate-id>"
}
// Or if declined:
// Tool: reject_world_story_candidate
```

*(You can also report freeform table outcomes back into the sim using `report_world_event`, and sanity-check drafted GM narration against canon with `validate_narration` before speaking.)*

---

## Step 6: Plan party travel and advance one simulated week

Schedule an overland journey from **Greywater Harbor** to **Saltmarsh Watchtower**:

```json
// Tool: plan_party_travel
{
  "campaign_id": 1,
  "destination": "Saltmarsh Watchtower"
}
```

Because the launcher disables automatic background ticks, time only moves when play calls for it. Advance one deterministic week:

```json
// Tool: advance_world_week
{"campaign_id": 1}
```

---

## Step 7: Review the week's digest & trace causal explanations

Read what changed across the frontier during the elapsed week:

```json
// Tool: get_world_latest_week
{"campaign_id": 1}

// Tool: get_world_event_log
{"campaign_id": 1}
```

Spot a surprising faction shift or new rumor? Ask Elthoria to explain the causal derivation directly from the world graph:

```json
// Tool: explain_world_fact
{
  "campaign_id": 1,
  "fact_id": "<fact-id>"
}
```

Or query historical state across past weeks with `query_historical_world_graph` and generate grounded hooks for next session with `generate_quest_hooks` (and `materialize_quest_hook` once chosen).

Continue with **[Walkthrough 4: Hex Crawls, Dungeons & Persisted Boards](/walkthroughs/maps-and-exploration)**.

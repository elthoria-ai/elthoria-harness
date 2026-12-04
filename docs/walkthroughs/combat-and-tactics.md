# Walkthrough 2: Tactical Combat, Initiative & Stealth

In this walkthrough you will run a complete tactical ambush at the **South Beacon Pier**: create an opposing smuggler, open and configure a live tactical battle board with slippery difficult terrain, stalk the party with a hidden stealthed foe, run initiative with the **Tactical Advisor**, execute rules-checked movement and attacks, and undo a mistake cleanly.

---

## Step 1: Create the opposing NPC

Tell your AI GM what the party is facing (or paste any Pathfinder/d20 statblock directly into chat):

> *"Create an enemy NPC for Lanterns at Greywater named **Tide-Stalker Smuggler** (CR 1, 15 HP, AC 14, Initiative +3) — carries a hooded lantern and shortblade, and uses pier pilings for concealment."*

**Or in the Elthoria Game UI:** Open **NPCs → Create NPC** (or use **Entity Generator** to parse a pasted statblock).

---

## Step 2: Generate, save, and open the tactical battle board

Ask your AI GM to build the pier battle map and mark the slick wet planks as difficult terrain:

> *"Generate a 12×10 docks tactical battle grid called **South Beacon Pier**, save it to our campaign, activate it with 5-foot square movement, mark the wet planks along the middle of the pier as difficult terrain, and place Rowan on the west end of the pier."*

**Using the Tactical Board UI in `elthoria web`:**
1. Click the **`Tactical board`** tab in the side Play Panels drawer to view the confirmed live board.
2. Notice the panel defaults to **read-only** so stray clicks never corrupt canon.
3. To reposition tokens directly with your mouse during GM setup, check **`Enable entity move proposals (GM opt-in; never auto-commit)`**, drag/propose the move, and click **`GM: approve and persist this exact move`** (or **`Discard proposal`**).

> [!WARNING]
> **GM-only view:** The Tactical Board panel shows hidden enemies, traps, and GM notes — keep it on your GM screen rather than sharing it directly with players.

---

## Step 3: Stalk the party with a hidden stealthed ambusher

Before initiative starts, put the smuggler into Elthoria's private stealth tracker so you never accidentally leak their square:

> *"Put the Tide-Stalker Smuggler into stealth behind the pilings on the east side of the pier with a +8 Stealth bonus, queue a sneaky move behind the crates, and execute that first step."*

When Rowan walks onto the pier and scans the fog, ask:

> *"Rowan stops to peer through the mist — run his Perception check against the hidden Tide-Stalker Smuggler."*

**What happens behind the scenes:**
- Elthoria checks exact square line-of-sight against opaque pilings/crates (no diagonal corner peeking) and distance penalties against the smuggler's active Stealth roll.
- If Rowan **fails**, your AI GM narrates only the creak of wet timber and salt mist without revealing coordinates.
- If Rowan **succeeds**, just say *"Reveal the smuggler and start combat!"*

---

## Step 4: Start combat and roll initiative

Tell your AI GM:

> *"Start combat for **Ambush at South Beacon Pier** with Rowan Vane and the Tide-Stalker Smuggler, roll initiative for everyone, and show me the turn order."*

**Or in the Elthoria Game UI:** Open **Combat Manager**, add Rowan and the Tide-Stalker Smuggler, and click **Roll Initiative**.

---

## Step 5: Run a full tactical round

### 5.1 Apply a buff and ask the Tactical Advisor
If Rowan has an ally's blessing or activates a stance:

> *"Apply **Bless** to Rowan."*

When it is the smuggler's turn and you want an in-character tactical call:

> *"It's the Tide-Stalker Smuggler's turn — ask the Tactical Advisor to recommend his best legal move given he's cautious and values escape over a slugfest."*

Elthoria weighs expected impact, battlefield fit, hit confidence, counterattack exposure, and resource cost — and explains *why* it ranked each option.

### 5.2 Execute a full combat turn (`/elthoria-turn`)
Use **`/elthoria-turn`** or describe the player's turn naturally:

> *"`/elthoria-turn` — Rowan moves east across the wet pier planks into melee range of the Tide-Stalker Smuggler, strikes with his Harbor Longsword (including Bless), applies damage if he hits, and advances to the next turn."*

**What happens behind the scenes:**
- Elthoria validates Rowan's path using **rules-checked 5-foot movement** (charging 10 ft straight / 15 ft diagonally for entering the slick difficult planks — distinct from GM setup dragging).
- Automatically includes Rowan's `+1 morale` bonus from *Bless*, checks critical threats/confirmations, rolls exact damage, updates the smuggler's HP (and dying/stabilization state if dropped to 0 or below), updates the live **Tactical board**, and advances initiative — automatically ticking down timed buffs whenever a full round wraps.

---

## Step 6: Undo a mistake cleanly

Forgot the smuggler had partial cover or applied damage to the wrong creature? Just say:

> *"Wait — undo that last hit! Show me what changed and let's re-roll with cover."*

Elthoria rolls back the last committed action cleanly without manual HP or board repairs.

When the fight finishes, just say *"End combat and record the outcome in our session journal."*

---

## Next step

Ready to interrogate the smuggler, ask the Fate Oracle who paid him, and advance the living frontier by a week? Continue to **[Walkthrough 3: Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)**.

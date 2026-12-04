# Creating & Maintaining a Party and Talking to NPCs

Whether you are running a **four-player tabletop group** or a **solo hero with companions**, two of the things you will do every single session are **keeping your party roster up to date** and **talking to NPCs in character**. This guide shows how to do both cleanly through everyday conversation with your AI GM and Elthoria's visual UIs.

---

## Part 1: Creating & Maintaining a Party

### 1. Building your party roster

You can start with one hero and recruit companions later, or create a full party right at Session 0. Just describe each character naturally to your AI GM:

> *"Create three companions to join **Rowan Vane** in **Lanterns at Greywater**:*
> - ***Mira Thorne** — Halfling Cleric 1 (Neutral Good), STR 10, DEX 14, CON 12, INT 10, WIS 16, CHA 14, equipped with chain shirt, heavy wooden shield, and morningstar.*
> - ***Bramble Voss** — Dwarf Wizard 1 (Lawful Neutral), STR 10, DEX 12, CON 14, INT 17, WIS 12, CHA 8, with a quarterstaff and spellbook.*
> - ***Tamsin Rook** — Elf Rogue 1 (Chaotic Good), STR 10, DEX 17, CON 10, INT 14, WIS 12, CHA 12, with leather armor, shortbow, and twin daggers.*
>
> *Show me the full party roster with each character's HP, AC, and initiative bonus."*

**Or in the Elthoria Game UI:**
1. Open **Characters → New Character** to create each party member (race, class, stats, feats, skills).
2. Equip weapons, armor, and accessories under **Equipment / Inventory**, and configure spells under **Spells**.
3. Open the **Party Bar** during play to see every party member's portrait, level badge, live HP bar, AC, active buffs, and grid indicator — and drag any unplaced hero directly onto the tactical battle grid.

> [!TIP]
> **Switching the spotlight hero:** Your pinned play dashboard tracks one focal hero at a time while keeping the whole party active in the campaign. Say *"Focus the play dashboard on Mira Thorne"* whenever another character takes point in a scene.

---

### 2. Everyday party maintenance (between & during sessions)

You never have to edit spreadsheets by hand — ask your AI GM (or update any hero in **Characters** / **Inventory** / **Spells**):

| Routine task | What to tell your AI GM | What Elthoria updates |
| --- | --- | --- |
| **Inspect the whole party** | *"List all characters in our campaign with current HP, AC, active buffs, and remaining spell slots."* | Pulls live calculated sheets for every hero |
| **Level up / multiclass** | *"Level the whole party to level 2 — give Rowan Fighter 2 with Cleave, Mira Cleric 2, Bramble Wizard 2, and add 1 level of Fighter to Tamsin."* | Updates hit dice, BAB, saves, class features, feats, and spells per day automatically |
| **Split loot & equip gear** | *"Add a +1 Cloak of Resistance to Mira and equip it, add a Healing Potion to Rowan's pack, and split 400 gp evenly across all four party members."* | Updates each character's inventory, gold, and recalculated AC/saves |
| **Apply party-wide buffs** | *"Cast Bless (+1 morale to attacks and fear saves) on the whole party, and toggle Power Attack on for Rowan."* | Attaches typed buffs with exact stacking rules (never double-counts morale or enhancement bonuses) |
| **Take a full rest** | *"The party rests overnight at the Salt-Lantern Inn — heal everyone to full HP, reset daily spell slots and class resource pools, and let Mira prepare Bless and Cure Light Wounds."* | Restores HP, resets spell slots & resource pools (channel energy, ki, rage rounds, bardic performance), and saves morning prepared spells |
| **Plan overland travel** | *"Plan overland travel for the party from Greywater Harbor to Saltmarsh Watchtower."* | Computes hex route, travel-hours, and ETA week (and *"Cancel our travel route"* aborts cleanly) |

---

### 3. Party reputation, casualties & roster changes

Your party is a real acting unit inside Elthoria's living world (`PartyState`), not just a list of character sheets:

- **Party standing & reputation:** Ask *"What is our party's reputation and faction standing across Greywater Reach?"* to see how towns, noble houses, and guilds currently view the group.
- **When a hero falls, goes missing, or retires:** Tell your AI GM immediately:
  > *"Record that Tamsin Rook fell at the Sunken Beacon Ruins, and introduce a new recruit — **Corin Ash**, Human Ranger 1 — to join the party."*
  - Elthoria writes the casualty into the living world **right away** (before the next week even ticks), so allies mourn, rivals seize the opening, and NPCs remember who the party lost.
- **Retiring or removing a character:** Say *"Remove that test character from the campaign"* (or delete them in **Characters**).

---

## Part 2: Having Grounded Conversations with NPCs

In normal AI chat, NPCs either forget what they told you three sessions ago or accidentally blurt out plot twists they could never possibly know. In Elthoria, every persistent NPC speaks from **their own living-world knowledge, loyalties, mood, and speech style**.

### 1. Just walk up and talk In Character

You don't need a special "dialogue mode" — simply describe what your character does and says in quotes:

> *Rowan steps onto the slick dock planks and slides a damp brass seal across Harbor Master Pell's ledger. "Found this wedged under the South Beacon pilings, Pell. Two nights dark, and a missing watchman. Care to explain?"*

**Want to be 100% sure your AI GM grounds the NPC before they speak?** Add a quick `OOC:` cue on the first turn of an important scene (your AI GM normally checks automatically, and this guarantees it):

> *"`OOC:` Pull Harbor Master Pell's living-world context and active Lorebook entries first, then answer strictly in character from what Pell actually knows."*

---

### 2. What makes an Elthoria NPC conversation feel real

When your AI GM checks an NPC's world context before voicing them, Elthoria gives the GM six grounded anchors:

1. **Who they are right now:** Their current mood, dominant traits, pressing needs, personal history, and evolving speech markers — not just a static Session 0 blurb.
2. **Who they speak for:** If the NPC belongs to a guild, noble house, or faction, Elthoria tells the GM what that group has *actually become* over the campaign so when the NPC says *"we"*, it reflects live faction politics.
3. **Where they are standing:** The current tension, security, and recent history of the town or harbor where the conversation takes place.
4. **What they actually know (non-omniscient):** Only the **rumors they have heard** (and whether they believe them, doubt them, or are spreading them) and the **secrets they hold or suspect**. An NPC will never accidentally know about a conversation you had in another town or a hidden ambusher they can't see.
5. **How they feel about you:** Their real relationship axes toward the party and toward other NPCs (`trust`, `affinity`, `suspicion`, `fear`, `obligation`).
6. **Keyword-triggered Lorebooks:** Mentioning `"South Beacon"`, `"Dockmasters' Guild"`, or `"storm-whale oil"` automatically pulls your setting Lorebook entries so the NPC never contradicts established lore.

---

### 3. Rolling social skill checks mid-conversation

Keep roleplay and dice working together without breaking the flow of the scene:

- **Persuading / negotiating (Diplomacy):**
  > *Mira sets a lantern between them and lowers her voice. "We aren't here to hang you, Pell — we want the beacon lit before the autumn fleet hits the rocks. Help us, and we keep your name out of the Watch report." Roll Mira's Diplomacy check and have Pell respond based on the result.*
- **Reading a lie or hidden fear (Sense Motive):**
  > *Rowan watches Pell's ink-stained fingers while he answers. Roll Rowan's Sense Motive against Pell's Bluff.*
- **Bluffing or intimidating:**
  > *Tamsin leans against the doorframe. "Funny — Captain Veyra's patrol is already checking Warehouse Four." Roll Tamsin's Bluff!*
- **Pausing mid-conversation for table talk:** Prefix with **`OOC:`** (*"`OOC:` What is Mira's Diplomacy bonus right now, and does she get a synergy bonus?"*) and step right back in with **`Back IC:`** — see **[Walkthrough 1, Step 6](/walkthroughs/first-campaign#step-6-switch-cleanly-in-character-ic-and-out-of-character-ooc)**.

---

### 4. Making conversations matter after they end

A great tabletop conversation should leave a permanent mark on the campaign. Tell your AI GM when a scene changes things:

| What happened in the conversation | What to tell your AI GM | What persists |
| --- | --- | --- |
| **An improvised side character stole the scene** | *"Create an NPC for **Old Barnaby** (harbor watchman) and promote him into a persistent living-world ally (disposition +40) whose goal is watching the South Pier for smugglers."* | Joins the live world simulation, gains off-screen agency, and remembers the party next month |
| **A bargain, betrayal, or trust breakthrough** | *"Record a personal turning point for Harbor Master Pell: he secretly gave Rowan the spare brass shutter key in exchange for protection from the Guild, and update his disposition toward the party to +35."* | Updates Pell's personal event log, skills/continuity, and disposition toward the party |
| **A public accusation or rumor planted** | *"Report to the living world that Rowan publicly accused the Dockmasters' Guild in the Salt-Lantern Tavern."* | Immediate canon in the world + triggers rumors, faction reactions, and delayed consequences when the week turns |
| **Important clues or promises made** | *"Log a Session Notes journal entry summarizing Pell's bargain and the warehouse lead."* | Shows up in future `/elthoria-recap` player recaps |

---

### 5. Multi-NPC parleys & party camp banter

You aren't limited to 1-on-1 conversations:

- **Three-way faction negotiations:**
  > *"Run a tense parley at the harbor hall between Rowan, Harbor Master Pell, and Captain Veyra of the Harbor Watch — check both NPCs' living-world contexts so each speaks from their own loyalties and knowledge."*
- **Inter-party camp scenes (great for solo play):**
  > *"While the party makes camp outside Saltmarsh Watchtower, play a short in-character debate between Mira and Bramble over whether to trust Pell's brass key — keep it grounded in their alignments and what happened today."*

---

## Quick Prompt Cheat Sheet

| Goal | Ready-to-use prompt |
| --- | --- |
| **Check party health & resources** | *"Show the full party status: HP, AC, active buffs, spell slots, and gold."* |
| **Buff the whole party** | *"Apply Bless to every party member and show updated attack bonuses."* |
| **Long rest & morning prep** | *"The party takes a full night's rest — restore HP, reset daily spell slots and class resources."* |
| **Start a grounded NPC scene** | *"Pull Harbor Master Pell's living-world context and Lorebook entries, then let's play out Rowan confronting him at the pier."* |
| **Social check in dialogue** | *"Mira tries to win Pell's trust — roll Diplomacy and have him answer in character."* |
| **Lock in conversation fallout** | *"Record a personal turning point for Pell (gave Rowan the brass key) and raise his disposition to +35."* |
| **Promote a favorite NPC** | *"Promote Old Barnaby into a persistent living-world ally with disposition +40."* |

---

## Next steps

- **[How Persistent NPCs Work](/gm/persistent-npcs)** — see every attribute, need, skill, relationship axis, and off-screen growth rule that powers recurring NPCs
- **[Running Sessions: Combat, Stealth, Maps & Prep](/gm/running-sessions)** — IC/OOC play, combat turns, stealth ambushers, and resuming sessions
- **[Walkthrough 1: Launching Your First Campaign](/walkthroughs/first-campaign)** — build your first hero, practice IC/OOC dialogue with Harbor Master Pell, and save your campaign
- **[Walkthrough 3: Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)** — promote NPCs into living-world movers, ask the Fate Oracle, and advance a simulated week

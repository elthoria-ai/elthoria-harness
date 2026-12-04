# How Persistent NPCs Work

One of the hardest jobs of a Game Master is keeping recurring NPCs feeling alive across dozens of sessions: remembering what motivates the guildmaster, noticing when a rescued scout grows bolder over time, tracking who owes whom a favor, and making sure a character who died in Session 4 doesn't accidentally wander back into Session 19.

Elthoria models **persistent NPCs** as durable, evolving characters who live in your campaign database, connect to your living world, develop skills and personal histories off-screen, and remember what happened to them.

> [!TIP]
> **Looking for the exact `SimAgent` fields, `NpcAgent` bridge table, `NpcDevelopmentSystem` formulas, and `HiddenTracker` thresholds?** Switch over to **[Persistent NPC Architecture, Attributes & Lifecycle](/concepts/persistent-npcs)** on the Developer side.

---

## Background cast vs. Persistent NPCs

Not every guard or shopkeeper needs a full off-screen biography — otherwise your campaign would drown in noise. Elthoria naturally organizes NPCs into **three attention tiers**:

| Tier | Who belongs here | How they behave between sessions |
| --- | --- | --- |
| **Tier A (Major Movers)** | Faction heads, main villains, key allies, rivals, and promoted campaign NPCs | Full weekly planning, multi-step schemes, private theory-of-mind about who might betray them, personal life events, and skill growth |
| **Tier B (Notable Cast)** | Lieutenants, merchants, noble heirs, recurring quest contacts | Focused weekly planning and continuity tracking without dominating the spotlight |
| **Tier C (Ambient Cast)** | Local guards, minor villagers, background courtiers | Ambient reactions to local unrest, rumors, and prices — until the party pulls them into the story |

### How an ordinary NPC becomes Persistent (two ways)

1. **You promote them directly:** Loved that random ferrywoman you improvised tonight? Tell your AI GM *"Promote Mara the Ferrywoman into a living-world agent"* (using `register_npc_agent`). She immediately becomes a **persistent NPC** linked directly to her campaign character sheet and synced into your living world.
2. **They earn persistence naturally through play:** Whenever a background NPC becomes important enough — by leading a faction, forming a strong bond or rivalry with the party, getting tied to a quest, surviving major world pressure, or accumulating recurring events — Elthoria automatically promotes them into **persistent** status so they start developing off-screen too.

---

## What attributes every persistent NPC carries

Every persistent NPC in your world carries **both** a numeric engine profile (so their plans and rolls stay consistent) **and** a narrative profile (so their voice and personality read naturally in scenes):

### 1. Identity, allegiance & status
- **Role & Status:** Party ally, rival, family, faction head, antagonist candidate, quest target, or side NPC — plus durable life status (**Active**, **Dead**, **Missing**, or **Departed**).
- **Home & Loyalties:** Their noble house or household, primary and secondary factions, current region on the world map, and exact scene location (e.g., *Ashford Tavern — Back Room*).

### 2. Personality traits (12 core traits)
Every NPC has calibrated scores across **12 personality traits**: *ambition, cowardice, cruelty, curiosity, discipline, duty bias, empathy, jealousy, opportunism, piety, pride,* and *romanticism*. These shape whether they prefer honor, bribery, stealth, diplomacy, or ruthless force.

### 3. Driving needs (9 pressures)
NPCs act because their **needs** push them: *affection, autonomy, certainty, legitimacy, revenge, security, status, stress,* and *wealth*. Contradictory rumors raise *certainty* and *stress*; regional unrest raises *security*; house debt raises *wealth*.

### 4. Practical skills (10 skills) & resources (4 assets)
- **Skills:** *charisma, commerce, divine power, etiquette, intelligence, magic, politics, resilience, stealth,* and *swordplay*.
- **Personal resources:** *information, influence, money,* and *reputation*.

### 5. Public standing & social web
- **Public image:** How much public **attention** they draw, how much **scandal** is clinging to them, and how much **virtue** the public believes they have.
- **8-part directed relationships:** Toward every person they know, an NPC tracks **affinity, attraction, envy, fear, obligation, respect, suspicion,** and **trust** — independently in each direction (so Mara can respect Voss while Voss secretly fears Mara).
- **Private beliefs & secrets:** Which rumors they have heard (and whether they are a *Spreader*, *Silent Believer*, *Skeptic*, or *Stifler*), plus which secrets they hold or suspect.

### 6. Continuity, goals & narrative personality
- **What they're doing right now:** Current activity state (*Investigating, Scheming, Recovering, Supporting, Opposing, Gathering Rumors, Managing Resources, Seeking Protection, Guarding, Social Positioning,* or *Quest Watching*), loyalty direction, attitude toward the party (*Devoted* through *Hostile*), and momentum so they don't flip personality every week.
- **Narrative profile & speaking style:** A one-line *"who they are right now"* description, speech fingerprint, and open-ended story traits (like a spymaster's `cover_identity` or a farmer's `harvest_debt`) that fit your specific genre.

---

## How persistent NPCs grow and change over time

Persistent NPCs don't stay frozen at Week 1 — and they don't randomly transform overnight either:

### 1. Off-screen personal events & skill growth
Between sessions, persistent NPCs experience **personal turning points** driven by what's actually happening around them:
- **Faction assignments or crises** (sharpening *politics* and faction-specific skills)
- **Strengthening party alliances or sharpening rivalries** (growing *charisma, resilience,* or *stealth*)
- **Consequential social exchanges, local unrest, training, setbacks, or lucky breaks**

Each personal event is saved to that NPC's **personal history log** (up to 40 turning points), adds real **experience** (in *faction, social, party alliance, party rivalry, survival,* and *personal* buckets), and permanently nudges their skills and public attention.

### 2. Gradual personality evolution (no sudden character flips)
Elthoria separates how fast different parts of an NPC can change:
- **Fast (1 scene):** Immediate mood or short-term intent can shift after a single tense conversation.
- **Moderate (a few reinforcing scenes):** Attitudes and working relationships shift only after repeated evidence.
- **Slow (a sustained pattern):** Core personality, loyalty, and worldview accumulate hidden signals over multiple weeks — if nothing reinforces a bad week, the signal fades; only a sustained pattern rewrites who they are.
- **Anchors (never rewritten):** Name, bloodline, and foundational identity stay fixed unless you explicitly change them.

### 3. Death, capture, and disappearance are permanent
When a persistent NPC is killed, goes missing, or leaves the realm during a session:
- Their status flips **immediately** so the AI GM and UI reflect it in the very next scene.
- On the next weekly tick, the world reacts naturally — grief, succession struggles, faction power vacuums, rumors, and delayed aftershocks ripple out from their absence, and they stop taking active turns.

---

## Plain-English GM prompts for Persistent NPCs

| What you want to do | What to ask your AI GM |
| --- | --- |
| **Promote a favorite NPC** | *"Promote Mara the Ferrywoman into a persistent world agent — she's friendly to the party and wants to break the harbor toll monopoly."* |
| **Check what an NPC has been up to** | *"Give me Warden Voss's living-world context: his current goals, recent personal events, rumors he believes, and how he feels about the party."* |
| **Give an NPC a turning point** | *"Record a personal setback for Lord Aldric — his northern caravan was seized by bandits, increasing his stress and rivalry with the Iron Wardens."* |
| **Record a death or disappearance** | *"Captain Thorne died defending the south bridge tonight — update the living world immediately."* |
| **Retire an NPC from off-screen turns** | *"Retire Old Barnaby as an active world agent now that he's settled down safely in Highspire."* |

---

## Where to go next

- **[How an Elthoria World Works](/gm/how-a-world-works)** — see how realms, hex regions, settlements, factions, and noble houses fit around your cast.
- **[How NPCs, Villains & Your World Make Decisions](/gm/how-npcs-and-world-think)** — see how persistent NPCs plan, find social bridges, and weigh pros, cons, and doubts.
- **[Persistent NPC Architecture, Attributes & Lifecycle](/concepts/persistent-npcs)** *(Developer track)* — full technical specification of `SimAgent`, `NpcAgent`, `SimKeys`, `NpcDevelopmentSystem`, and `HiddenTracker`.

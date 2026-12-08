# Elthoria for Solo Players

Playing a tabletop RPG solo is one of the most rewarding ways to enjoy the hobby — no group scheduling, complete creative freedom, and campaigns that run at your pace whether you have twenty minutes on a weeknight or three hours on a Sunday.

Yet anyone who has played solo with **pen and paper** or a **manual VTT setup** knows the catch: you end up wearing **every hat at the table**. You invent the dungeon, play the enemies, track hit points and buff stacking, consult your oracle and random tables, update your thread and NPC lists, draw the hex map, and transcribe a session journal — all while trying *not* to spoil yourself on the mystery you just rolled up.

This guide walks through **how solo RPG players actually play** — comparing classic pen-and-paper and VTT solo setups against running your solo table inside **Elthoria's TTRPG agentic game environment** — and takes you step by step through a real solo session from a **player's perspective**.

> [!TIP]
> **Want the 2-minute session loop first?** Read **[How to Play Elthoria](/how-to-play)** or **[Setting Up a World with an Agent (Player Perspective)](/walkthroughs/world-setup-with-an-agent#player-perspective-spoiler-free-world-setup)**. Looking for the Game Master handbook or technical internals? Browse **[Elthoria for Game Masters & Players](/gm/)** or **[Elthoria for Developers](/developers/)**.

---

## Why solo play feels different (and where classic setups bog down)

Across classic solo RPG guides — from **Mythic GME** and **Ironsworn** to pen-and-paper oracle play, Obsidian vaults, and solo **Foundry VTT** setups — almost every solo campaign runs on the same core engine:

1. **A protagonist with an immediate problem** (who you are, what you want, what stands in the way).
2. **An oracle and random tables** that answer uncertain questions honestly (*Yes / No / Exceptional Yes / Exceptional No* plus unexpected twists) so you aren't just writing a story whose ending you already know.
3. **A ruleset** that resolves risky actions fairly (skill checks, combat math, travel, resources).
4. **A living ledger** of threads, NPCs, locations, maps, and session notes so the world still makes sense three weeks later.

In traditional pen-and-paper or manual VTT setups, four friction points commonly stall solo campaigns:

- **The "Two Hats" meta-knowledge burden:** When you roll up a trap, an ambush, or an NPC's hidden motive yourself, you immediately *know* the secret. Solo players invent clever workarounds (strictly sensory oracle phrasing, "Schrödinger's cat" parking-lot notes), but it is still hard to be genuinely surprised by an ambush or a lying NPC.
- **Bookkeeping & combat fatigue:** Running a crunchy d20/Pathfinder-style hero (or a 2–4 character solo party) alongside monster statblocks, initiative, buffs, spell slots, and 5-10-5 grid movement quickly turns a fun exploration scene into spreadsheet duty.
- **Journaling burnout:** Trying to write polished prose while also resolving mechanics slows play to a crawl — while taking *no* notes makes it painful to resume after a busy week.
- **Context switching across tools:** Bouncing between a PDF rulebook, an oracle chart, a hex map app, a VTT tactical board, a character sheet, and an Obsidian/notebook log breaks immersion.

---

## Classic solo setup vs. Elthoria

If you already play solo with pen & paper, Obsidian, or a VTT, here is how every piece of a standard solo toolkit maps directly into Elthoria:

| What solo players juggle traditionally | Classic Pen & Paper / Manual VTT Setup | How Elthoria handles it for you |
| --- | --- | --- |
| **GM Hat & Hidden Secrets** | You switch between Player Hat and GM Hat, trying not to metagame | **True Player-Safe Boundary:** Elthoria tracks hidden stealthed foes, non-omniscient NPC beliefs, and faction plots behind the screen — keeping your play dashboard and `/elthoria-recap` spoiler-free |
| **Oracle & Random Twists** | Mythic GME Fate Chart, One Page Solo Engine, index-card d6 tables, or VTT roll-table macros | **Built-in Percentile Fate Oracle** (9 odds tiers × live 1–9 Chaos Factor, *Exceptional Yes/No*, doubles-triggered Random Events) + **Custom Weighted Tables** + **Built-in Sensory/Exploration Generators** |
| **Character Sheet & Party Math** | Paper sheet, Pathbuilder, or VTT actor sheets + scratch HP/buff notes | **Authoritative Live Sheets:** Exact HP, AC, typed bonus stacking, buffs, spell slots, inventory, leveling, long rests, and **one-step undo** if you forget a reaction or modifier |
| **Threads, Cast & World Clocks** | Mythic Threads/Characters lists, faction turns, progress tracks, Obsidian Dataview notes | **[Living World Simulator](#how-the-world-works-the-living-world-simulator) + Persistent NPCs + Lorebooks:** Deterministic realms, 12-good markets, factions, rumors, delayed consequences, and NPC relationships that evolve week by week (only when you advance time) |
| **Hex Crawl & Battle Maps** | Graph paper, Hexographer, Owlbear Rodeo, or Foundry VTT Scenes | **Built-in Interactive Hex Board & Tactical Battle Board** inside `elthoria web` (linked hexes ↔ dungeon grids that stay persisted across sessions) — **or** connect directly to **Foundry VTT** via `elthoria-acp-bridge` |
| **Session Log & Continuity** | Notebook, bullet shorthand, Markdown play reports | **Automatic Campaign Journal + Cross-Session Memory + `/elthoria-recap`:** Play in quick dialogue or rich prose, resume weeks later with a 30-second spoiler-free recap, and optionally plug in your **[Obsidian vault & `.kgraph`](/players/obsidian)** |
| **Rulebooks & Solo Supplements** | Stack of PDFs open in another window (risking adventure spoilers) | **Guarded Content Workbench (`/elthoria-content`):** Extract, validate, and import your own PDF rules and encounter tables privately while quarantining GM-only text |

---

## Choose your solo play style

Solo players don't all want the same balance of control. Before your first scene, decide which of these four styles fits you best — and tell Elthoria once so it remembers your style as a standing house rule:

| Solo play style | Who holds the GM hat? | What to tell Elthoria in Session 0 |
| --- | --- | --- |
| **1. Pure Player Mode** *(Surprises & Immersion)* | **Elthoria is your GM.** You stay strictly in your hero's shoes and discover the world through their senses. | *"Act as my Game Master. Keep hidden enemies, traps, and NPC secrets strictly behind the screen. Never narrate my character's speech or choices — stop and ask me what I do."* |
| **2. Classic Oracle-First / Co-GM Mode** *(Pen-and-Paper Feel)* | **Shared.** You call the Fate Oracle questions, set the odds, and steer scene framing; Elthoria runs the rolls, math, boards, and prose. | *"Run this in classic solo oracle style. Whenever I ask a Fate Oracle question, roll it honestly with the odds I give you, show the raw result and any Random Event trigger, and let me help interpret twists."* |
| **3. Tactical Party-of-One** *(Dungeon & Hex Crawl)* | **Elthoria runs monsters, fog, and world simulation** while you command a 1–4 hero party on Tactical and Hex grids. | *"I'm playing a solo party of three adventurers. Track full initiative, 5-10-5 movement, bonus stacking, and stealth Perception checks strictly by the rules."* |
| **4. 20-Minute Micro-Sessions** *(Low-Friction Journaling)* | **Fast drop-in/drop-out.** One tight scene per evening, logged automatically to your campaign journal. | *"Keep scenes brisk and punchy — 1 to 2 short paragraphs per beat — and log a concise journal entry whenever we wrap a scene."* |

---

## Player walkthrough: your first solo session from start to finish

Let's walk through a real solo session from the player's seat — using the same best practices experienced solo roleplayers swear by.

### Step 0: Start small (a 3-sentence hook, not a 50-page setting)

The #1 mistake solo beginners make is spending three evenings building continents, pantheons, and ten-session plots before rolling a single die. Solo play shines when you start with **one character, one concrete goal, and one immediate obstacle** and let the world grow outward as you play.

Launch Elthoria's browser table:

```bash
elthoria web --web-port 9181 --open-browser
```

*(Prefer a distraction-free terminal? Run `elthoria` instead.)*

Click **`AI Providers & Sign-In`** if it's your first time (see **[Connecting an AI Provider](/gm/providers)**), then start your campaign with **`/elthoria-play`** and a crisp three-sentence premise:

> `/elthoria-play`
>
> *Start a new solo campaign called **Salt & Survey**.*
>
> *My character is **Sera Vane**, Human Rogue 1 (Chaotic Good), STR 10, DEX 16, CON 12, INT 14, WIS 12, CHA 12 — leather armor, shortbow, rapier, thieves' tools, and a battered brass sextant.*
>
> *Premise: Sera is a disgraced frontier cartographer trying to recover her stolen survey maps from the Greywater Harbor archive before the Dockmasters Guild uses them to seize three border villages.*
>
> *Solo table rules (remember these):*
> 1. *Never narrate Sera's words or decisions — pause and ask me what she does.*
> 2. *Follow `Ruleset > Oracle > Improvisation`: use real skill checks and combat rules first, and use the Fate Oracle honestly when the answer is uncertain.*
> 3. *Keep hidden enemies, traps, and NPC motives strictly behind the screen.*
> 4. *Accept bad rolls and "No, and…" twists — don't soften consequences to help me win.*

**What happens behind the scenes:**
- Elthoria creates the campaign and Sera's real, calculated character sheet (HP, AC, initiative, skills, and gear).
- Your four solo table rules are saved to persistent memory so they carry across every future session — even if you switch AI models next week.
- Your pinned **Play Dashboard** updates with Sera's live HP, AC, active scene, and world state — strictly player-safe.

---

### Step 1: Frame Scene 1 and run the classic solo loop

Experienced solo players follow a clean rhythm:

```text
  Set the Scene  ──►  Act In Character  ──►  Ruleset Check and/or Fate Oracle
        ▲                                                 │
        │                                                 ▼
  Advance / Pivot  ◄──  Commit Canon & Refresh  ◄──  Narrate Outcome
```

And they follow a golden rule for avoiding meta-gaming and rules drift: **`Ruleset > Oracle > Player`** —

- **Action Event (you try something):** Roll the **ruleset mechanic first** (e.g., Stealth, Perception, Disable Device). If you succeed, *then* ask the Oracle what you find. If you fail, you don't get a free Oracle peek!
- **Reaction Event (the world reacts to you):** Ask the **Fate Oracle first** (*"Is the map case trapped?"* or *"Does a watch patrol round the corner?"*). If the Oracle says **Yes**, roll your ruleset check or saving throw to deal with it.

Here is how that plays out naturally in Elthoria:

**1. Set the scene and act In Character (IC):**

> *Sera slips into the rain-slicked alley behind the Greywater Harbor archive at midnight. She checks the side shutter for locks or light inside, staying low behind the salt barrels. `/elthoria-turn`*

Elthoria rolls Sera's real **Stealth** and **Perception** checks against the archive's watchman, updates no HP/gear yet, and describes only what Sera can actually see and hear through the cracked shutter: a single guttering tallow candle on the clerk's desk, an unlocked latch, and muddy boot prints leading *away* from the map cabinet.

**2. Ask an honest Fate Oracle question (OOC or IC):**

Notice how solo players phrase questions neutrally — never *"The maps are still there, right?"* — and accept whatever the dice deal:

> `OOC:` *Ask the Fate Oracle (50/50 odds) whether Sera's survey maps are still in the cabinet, and show me the roll.*

Suppose Elthoria rolls on the percentile Fate Chart and gets **Yes — with doubles triggering a Random Event** (for example, *Action: Betray / Subject: Alliance*):
- The maps *are* still inside the cabinet — **but** half the border margins have been freshly traced in red wax ink, and a sealed note tucked beneath them is addressed in the handwriting of Sera's own former mentor.
- You didn't invent that twist, and the AI didn't gently hand you an easy victory — the oracle injected a genuine surprise that immediately spawns a new campaign thread.

**3. Handle a Reaction Event with rules + oracle together:**

> *Sera kneels beside the cedar map chest and tests the clasp carefully. `OOC:` Ask the Fate Oracle (Unlikely odds) if someone left a needle trap on the clasp; if yes, roll Sera's Perception to spot it before she opens it. `/elthoria-turn`*

If the Fate Oracle answers **Yes**, Elthoria immediately rolls Sera's exact **Perception** modifier (and **Disable Device** if she spots it and disarms it) using her live sheet — no page flipping, no hand-waving.

---

### Step 2: Talk to NPCs without inventing their secrets yourself

One of the hardest parts of solo pen-and-paper play is roleplaying a tense interrogation or negotiation when *you* know whether the NPC is lying.

In Elthoria, NPCs are **non-omniscient**: they only know what they personally witnessed, heard via rumors, or hold in their faction beliefs. Stay In Character and talk to them directly:

> *Sera steps into the dim glow of the Salt-Lantern Tavern and slides a silver coin toward **Tobin**, the nervous harbor clerk. "Who had the archive key after curfew, Tobin? And don't tell me it was the watch captain."*
>
> *`/elthoria-turn` Roll Sera's Diplomacy — and Sense Motive if he looks like he's holding something back.*

- Elthoria rolls Sera's **Diplomacy** and **Sense Motive** against Tobin's real disposition and Bluff.
- If Tobin hides a secret and Sera misses her Sense Motive check, **Elthoria will not leak the secret to you**. You experience the scene purely as Sera — complete with hunches, uncertainty, and genuine reveals later when another clue contradicts his story.
- Because Tobin is now a persistent NPC in the campaign, his attitude toward Sera, what she told him, and whether she threatened or paid him will stick if she runs into him six sessions later.

See **[Creating & Maintaining a Party and Talking to NPCs](/gm/party-and-npcs)** and **[How Persistent NPCs Work](/gm/persistent-npcs)** for more on recruiting solo companions and NPC relationships.

---

### Step 3: Tactical combat & hidden ambushers (without playing both sides in your head)

Many solo players avoid crunchy tactical combat because running three bandits, flanking math, cover, buffs, and hidden archers by yourself feels exhausting.

In Elthoria, you just play your hero (or your small solo party) while Elthoria runs the tactical board and rules:

1. **Generate and open a live battle board:**
   > *"Generate a tactical battle grid for the Greywater Archive warehouse — crates, a mezzanine catwalk, two exits, and rain-slicked flagstones — and open it on the Tactical Board."*
2. **Play your turn with `/elthoria-turn`:**
   > *Sera dashes 20 feet behind the stacked timber crates for cover and looses a shortbow arrow at the lantern-bearer on the catwalk. `/elthoria-turn`*
   - Elthoria validates real **5-10-5 movement** and difficult terrain, calculates attack bonuses (Dexterity, range, cover, buffs) without double-stacking typed bonuses, rolls damage, updates enemy HP, and advances initiative.
3. **Hidden enemies stay genuinely hidden:**
   - If a Guild crossbowman is lurking behind the mezzanine rafters, Elthoria tracks their square in its **Stealth runtime** behind the screen and rolls fair Perception checks as Sera moves — you won't know where the ambusher is until Sera spots them or a bolt whistles out of the shadows.
4. **Undo a mistake cleanly:**
   > `OOC:` *Hold on — undo that last arrow shot; I forgot Sera was wearing her +1 cloak and wanted to ready an action instead.*
   - Elthoria rolls back the logged action cleanly without manual sheet surgery.

*(Solo party-of-one tip: If a lone level-1 hero feels too fragile for classic d20/Pathfinder encounters, recruit 1–3 companions into your roster or tell Elthoria to scale encounters for a solo protagonist — see **[Creating & Maintaining a Party](/gm/party-and-npcs)**.)*

---

### Step 4: Hex crawling, custom tables & living-world downtime

Classic solo sandboxes shine during overland exploration — moving hex by hex across an uncharted frontier, rolling weather and encounters, and watching factions react while you're away.

1. **Spin up a persisted Hex Map:**
   > *"Generate a 10×8 coastal frontier hex map around Greywater Harbor with three border villages, a flooded salt marsh, a ruined signal tower, and fog-of-war on unexplored hexes. Save it to our campaign."*
   - Open the **Hex Board** panel in `elthoria web` to see your explored frontier visually. Whenever you enter a dangerous hex, ask Elthoria to link a tactical battle grid right to that hex — if you retreat and return three sessions later, the broken doors and survivors are still there.
2. **Add your favorite solo random tables:**
   > *"Create a custom weighted table called **Greywater Road Encounters** with weights: 35 Quiet rain and muddy ruts, 25 Salt-cart merchants with harbor gossip, 20 Guild toll collectors checking papers, 15 Marsh stalker tracks, 5 A courier carrying a sealed wax letter. Roll on it as Sera travels north."*
   - Own a favorite solo supplement PDF with encounter or dungeon tables? Run **`/elthoria-content`** to validate and import your own player-safe roll tables straight into your live table roller (see **[Random Tables, Fate Oracle & Generators](/gm/tables)**).
3. **Advance time between adventures (never behind your back):**
   > *"Sera spends a week laying low in Millford Village to heal and copy the stolen maps. Advance the living world by 1 week and give me the player-safe tavern rumors and news that reach the village."*
   - Elthoria only ticks the world calendar when you ask. Factions pursue their plans, rumors spread across regions, and your earlier choices ripple outward — while GM-only villain plots stay hidden until they cross Sera's path (see **[How the World Works](#how-the-world-works-the-living-world-simulator)** below).

---

### Step 5: Beat solo campaign abandonment (wrapping up & coming back weeks later)

Ask veteran solo roleplayers what kills more campaigns than a TPK, and almost everyone says the same thing: **real life gets busy for two weeks, you open your notebook, and you can't remember who the harbor clerk was or why you were hiding in Millford.**

Elthoria makes wrapping up and resuming effortless:

**At the end of a 20-minute or 3-hour session:**
> `OOC:` *Wrap up tonight's session — save a concise journal entry of what Sera uncovered at the archive, note our open threads (the mentor's wax-sealed note, Tobin's warning, and the Guild's deadline), and leave us paused at the edge of Millford Village.*

**Two weeks later, when you sit back down:**
1. Open `elthoria web --web-port 9181 --open-browser` (or `elthoria`).
2. Type **`/elthoria-play`** and load **Salt & Survey**.
3. Type **`/elthoria-recap`**.

In thirty seconds you get a **spoiler-free player recap** drawn from your real journal, active threads, world timeline, and Sera's live character sheet — zero scrolling through 400 messages, zero notebook archaeology, and zero accidental GM spoilers.

*(Want to pick up right in the middle of an active scene? Use `elthoria chat --continue` in the terminal or click **Open / reattach play session** in `elthoria web` — see **[Running Sessions](/gm/running-sessions)**.)*

---

## How the World Works (The Living World Simulator)

In ordinary AI chat, the world stops existing the moment you walk out of a room. In classic pen-and-paper solo sandboxes, keeping a world alive means running **manual faction turns, clocks, and rumor tables** by hand between every adventure.

Elthoria replaces both with a **deterministic Living World Simulator** running beneath your campaign. Even when you play a single lone hero, the setting around you behaves like a connected ecosystem:

```text
  1. REALMS & MARKETS        Kingdoms, wars, treasury, debt, 12-good economy (grain → mana crystals)
           │  ▲
           ▼  │  downward pressure / upward fallout
  2. REGIONS & HEXES         Provinces anchored to your hex map: harvests, weather, law & unrest
           │  ▲
           ▼  │
  3. TOWNS & ROOMS           Settlements, wards, taverns, barred doors & burned warehouses that stay broken
           │  ▲
           ▼  │
  4. FACTIONS & HOUSES       Guilds, temples, spy rings, noble houses — plus your own patron or home base
           │  ▲
           ▼  │
  5. PERSISTENT NPCs         Named cast with traits, needs, skills, memories, relationships & off-screen growth
           │  ▲
           ▼  │
  6. RELICS, RUMORS & LIES   Stolen artifacts, spreading gossip (with distortion), and guarded secrets
```

### What the simulator feels like from the player's seat

- **Start seeded or blank-canvas:** Generate a populated frontier directly from a hex map in one step, *or* start from a 3-sentence blank canvas and let the simulator begin tracking towns, guilds, and NPCs as your hero discovers them.
- **Time only moves when you say so:** Choices made in a scene stick **immediately** (a barred granary door stays barred; a slain smuggler stays dead), while off-screen faction schemes, trade shortages, and seasonal weather only advance when you tell Elthoria to tick forward a week during travel or downtime.
- **Downward pressure and upward fallout:** A border war or bad harvest pushes grain prices and unrest down into the village where you're resupplying — and conversely, exposing one corrupt harbor clerk can ripple upward to trigger a guild scandal, a watch crackdown, or a noble house crisis weeks later.
- **Non-omniscient NPCs & spreading rumors:** NPCs don't telepathically know what you did in another town. They react to what they saw, heard through social brokers, or still mistakenly believe — until a rumor spreads or gets debunked.
- **Traceable cause and effect (and optional "What-If?" previews):** Anytime a surprising twist lands (*"Wait, why are the Harbor Watch arresting salt merchants now?"*), you can ask Elthoria to trace the real chain of world events that caused it. And if you play in **Co-GM Mode**, you can open the **World Inspection** panel in `elthoria web` (or ask `OOC:`) to preview story choices in isolation before committing anything to canon — or keep it closed in **Pure Player Mode** to stay completely unspoiled.

### Dive deeper into the Living World Simulator

- **[How an Elthoria World Works](/gm/how-a-world-works)** — full plain-English tour of all six simulator layers, the 12-good economy, physical props, noble houses, and seasonal weekly ticks.
- **[Persistent History & How Player Choices Change the World](/gm/history-and-consequences)** — how broken rooms, slow faction/NPC evolution, immediate vs. weekly reactions, and delayed compound crises turn solo choices into permanent history.
- **[How Persistent NPCs Work](/gm/persistent-npcs)** — what attributes every NPC carries, how side characters earn recurring-cast status, off-screen skill growth, and permanent deaths.
- **[How NPCs, Villains & Your World Make Decisions](/gm/how-npcs-and-world-think)** — how non-omniscient NPCs weigh risks, use social brokers, and react when rumors are debunked.
- **[How Your AI GM Uses Maps & the Living World](/gm/maps-and-living-world)** — combining persisted hex maps, linked dungeon grids, and weekly simulation.
- *(Curious how the deterministic Java engine works under the hood? See **[Living World Architecture](/concepts/world-architecture)** and **[World Simulator Data Format](/concepts/antlr-and-world-sim-format)**.)*

---

## Hybrid setup: playing solo inside Foundry VTT

Already love running solo games in **Foundry VTT** for its dynamic lighting, walls, soundscapes, animated dice, and system-specific character sheets? You don't have to give Foundry up.

With Elthoria's installable **`elthoria-acp-bridge`** Foundry VTT module (v12 / v13), Foundry stays your visual tabletop while your local Elthoria game environment serves as your **AI Game Master, Fate Oracle, campaign memory, and living world** right inside Foundry's chat:

1. Install **`elthoria-acp-bridge`** via Foundry's 1-Click Manifest URL (see **[Connecting Foundry VTT & Other VTTs](/gm/vtt)**).
2. Run `elthoria acp --ws` locally (100% loopback `127.0.0.1`, token-authenticated).
3. Play directly from Foundry's chat bar:
   - **`/elthoria`** — narrate in character or ask your AI GM what happens in the current Foundry scene.
   - **`/elthoria-turn`** — resolve a structured action, oracle check, or combat beat.
   - **`/elthoria-ooc`** — step out of character to roll a Fate Oracle check, check a rule, or test a table without breaking immersion.
   - **`/elthoria-recap`** — get a spoiler-free recap at the start of your solo Foundry session.

This gives you the best of both worlds: Foundry's rich VTT canvas on screen, and Elthoria's persistent memory, non-omniscient NPCs, Fate Oracle, and living world running underneath.

---

## Quick cheat sheet: common solo pitfalls & how to fix them

| Classic solo pitfall | Why it happens | Quick fix in Elthoria |
| --- | --- | --- |
| **The AI speaks or decides for your hero** | Default chat models try to "complete" the scene for you | Tell Elthoria once: *"Save this table rule: never narrate my character's speech, thoughts, or choices — stop at the decision point and ask me."* |
| **Everything feels too easy ("yes-man" GM)** | LLMs tend to be overly helpful unless grounded by dice | Use **`/elthoria-turn`** and explicit **Fate Oracle** checks, and set a house rule: *"Honor every failed check and Exceptional No; let bad rolls create real setbacks."* |
| **Rolling the oracle for every tiny detail** | Too many oracle rolls make scenes feel chaotic and disjointed | Follow **`Ruleset > Oracle > Player`**: only roll when uncertainty would actually change your character's plan. |
| **Starting too big and burning out in Session 0** | Over-prepping kingdoms before your hero takes a step | Start with **3 sentences** (hero, goal, obstacle) and generate hexes, NPCs, and battle grids only when you walk into them. |
| **Journaling feels like homework** | Trying to write novel-quality prose mid-session | Play in casual shorthand or short dialogue beats — let Elthoria save the structured journal entries and generate **`/elthoria-recap`** for you. |
| **Hitting a model's quota mid-cliffhanger** | Subscription or API rate limit during a long session | Type **`/provider`** or **`/model <vendor>:<model>`** (or configure **`/model failover`**) — your character sheet, maps, journal, and table rules stay intact on the new model. |

---

## Where to go next

- **[How an Elthoria World Works](/gm/how-a-world-works)** — deep tour of the six-layer Living World Simulator beneath your solo campaign.
- **[Persistent History & How Player Choices Change the World](/gm/history-and-consequences)** — how immediate table actions mature into weekly faction reactions and lasting realm history.
- **[Connecting Obsidian & Campaign Graphs (5-Level Tutorial)](/players/obsidian)** — plug your Obsidian vault into Elthoria from a 3-minute drop-in lore folder up to live REST sync and `.kgraph` knowledge-graph import/export.
- **[Walkthrough 1: Launching Your First Campaign](/walkthroughs/first-campaign)** — step-by-step setup of your first hero and opening scene.
- **[Walkthrough 3: Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)** — hands-on practice with the percentile Fate Oracle, custom weighted tables, and advancing weeks.
- **[Walkthrough 4: Hex Crawls, Dungeons & Persisted Boards](/walkthroughs/maps-and-exploration)** — exploring overland hexes and linking persistent dungeon battle grids.
- **[How Your AI GM Remembers Your Campaign](/gm/memory)** — plain-English breakdown of live canon, session recall, Lorebooks, rulebooks, and house rules.
- **[Connecting Foundry VTT & Other VTTs](/gm/vtt)** — set up a hybrid Foundry VTT + Elthoria solo table in minutes.
- **[Campaign Save Files, Backups & Moving Machines](/gm/campaign-saves)** — back up your solo worlds or run separate `ELTHORIA_HOME` vaults for different genres.

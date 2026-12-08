# Tabletop Walkthroughs

These five step-by-step walkthroughs show how to run a real campaign — **Lanterns at Greywater** — the way Game Masters actually play: **talking to your AI Game Master in plain English** and using **Elthoria's interactive UI panels** (no code, no hand-written JSON, and no manual bookkeeping).

---

## Two ways to drive every step (mix and match anytime)

1. **Talk to your AI Game Master** — Open `elthoria web` (browser workspace) or `elthoria` (terminal) and ask for what you want in everyday language, or use the built-in slash commands (`/elthoria-play`, `/elthoria-turn`, `/elthoria-recap`, `/elthoria-rules`, `/elthoria-content`). Your AI GM handles all the underlying tools automatically.
2. **Click directly in the UI** —
   - In **`elthoria web`**, use the side **Play Panels** (**Tactical board**, **Hex board**, and **World inspection**) to view maps, approve GM token moves, edit hex terrain, and inspect story candidates/decisions.
   - If you also run the full **Elthoria Game** web app, you have dedicated visual editors for **Characters**, **Combat Manager**, **NPCs**, **My Tables**, **Studio → Worlds**, **Studio → Maps**, **Act Journal**, and **Import/Export**.

> [!TIP]
> **Developers looking for exact MCP tool names and schemas** can jump straight to the **[358 Roleplay MCP Tools Reference](/roleplay-tools/)**.

---

## The five-step tabletop turn rhythm

Every session turn follows the same grounded rhythm — handled automatically whenever you use `/elthoria-turn` or chat normally:

1. **Check the table** — Confirm who is active, where they stand, and what buffs or world pressures apply.
2. **Roll uncertain outcomes** — Let Elthoria roll dice, skill checks, attacks, Fate Oracle checks, or random tables.
3. **Commit what actually happened** — Update HP, spell slots, turn order, board positions, journal notes, or world events.
4. **Refresh & verify** — Watch the pinned party dashboard and live boards update immediately (and say *"Undo that last hit"* if anyone missed a reaction).
5. **Narrate canon only** — Keep GM-only secrets, hidden enemies, and unrevealed plots out of player-facing narration.

---

## Going In Character (IC) and Out of Character (OOC)

You don't need separate apps or chat windows to switch between roleplay and table talk — use one simple convention in chat (plus silent UI panels whenever you want zero clutter in the story log):

| Mode | How to signal it | What your AI GM does | Example |
| --- | --- | --- | --- |
| **In Character (IC)** | Speak or act directly as your character (or use **`/elthoria-turn`** for actions that need rolls) | Stays in scene, voices NPCs using only what they know, rolls checks when outcomes are uncertain, and keeps narration spoiler-free | *Rowan leans against the lantern post. "Two nights dark, Pell. Who holds the brass key to the South Beacon shutter?"* |
| **Out of Character (OOC)** | Prefix with **`OOC:`** or **`(OOC)`** (or use **`/elthoria-rules`**, **`/elthoria-recap`**) | Pauses the scene without advancing time or committing actions — answers rules/math questions, undoes mistakes, runs safe "what-if" previews, or adjusts sheets | `OOC: Why is Rowan's AC 16 right now?` / `OOC: Undo that last hit — he had partial cover.` |
| **Behind the Screen (GM OOC)** | Prefix with **`OOC (GM):`** | Accesses hidden stealth positions, faction motives, and world causal traces without leaking them into in-character dialogue | `OOC (GM): Move the stealthed smuggler behind the crates without revealing him to Rowan.` |
| **Back In Character** | Drop the prefix — or start with **`Back IC:`** | Resumes the scene right where you paused | *Back IC: Rowan narrows his eyes and watches Pell's hands for a lie.* |
| **Silent OOC (UI Panels)** | Click the side **Play Panels** in `elthoria web` or screens in **Elthoria Game** | Inspects maps, story candidates, character sheets, or runs deterministic **Ask the world** queries (`/news`, `/rumors`, `/where`, `/hooks`) without adding a single message to the story thread | Click **Tactical board**, **World inspection**, **Characters**, or **Bonus Calculator** |

> [!TIP]
> **Set your table contract once at the start of a session:** Tell your AI GM *"OOC: Keep narration in character and voice NPCs strictly from what they know. Never roll, advance time, or mutate canon on an `OOC:` message unless I explicitly ask you to."*

---

## Choose a walkthrough

| Walkthrough | What you will do | Primary experience |
| --- | --- | --- |
| **[Setting Up a World with an Agent (Player, GM & Dev)](/walkthroughs/world-setup-with-an-agent)** | Master map of all existing world-building guides plus end-to-end world setup walkthroughs from **Player** (spoiler-free), **GM** (co-authoring & lore extraction), and **Developer** (MCP & headless `exec`) perspectives | All three tracks (`elthoria web`, `elthoria harness`, MCP / `elthoria exec`) |
| **[1. Launching Your First Campaign](/walkthroughs/first-campaign)** | Open `elthoria web`, connect an AI provider, create *Lanterns at Greywater*, build & equip Rowan Vane, start a blank living world, log Session 1, switch cleanly between IC and OOC play, and verify restart persistence | AI GM chat (`/elthoria-play`) + Characters / Journal |
| **[2. Tactical Combat, Initiative & Stealth](/walkthroughs/combat-and-tactics)** | Generate and open the South Beacon Pier battle board, set wet-plank difficult terrain, stalk the party with a hidden stealthed smuggler, roll initiative, ask the Tactical Advisor, and test clean undo | AI GM chat (`/elthoria-turn`) + **Tactical board** panel / **Combat Manager** |
| **[3. Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)** | Create a coastal weather table, ask the Fate Oracle, promote an NPC into a living-world mover, inspect & preview story branches safely, plan travel, advance a week, and trace why twists happened | AI GM chat + **World inspection** panel / **My Tables** / **Studio → Worlds** |
| **[4. Hex Crawls, Dungeons & Persisted Boards](/walkthroughs/maps-and-exploration)** | Generate an overland hex crawl, edit terrain directly in the **Hex board** panel, generate a procedural dungeon linked to a frontier hex, and inspect live boards side-by-side with chat | AI GM chat + **Hex board** & **Tactical board** panels / **Studio → Maps** |
| **[5. Rulebooks, Lorebooks & Content Workbench](/walkthroughs/lore-and-content-workbench)** | Create keyword-triggered Lorebooks, add player-safe setting notes to your bookshelf, and walk through importing an encounter table from your own PDF safely via `/elthoria-content` | AI GM chat (`/elthoria-rules`, `/elthoria-content`) |

---

## Built-in slash commands

| Command | When to use it |
| --- | --- |
| **`/elthoria-play`** | Start a new campaign or orient your AI GM at the start of tonight's session |
| **`/elthoria-turn`** | Run one complete grounded action or combat turn |
| **`/elthoria-recap`** | Generate a spoiler-free, player-safe recap of past sessions and public world news |
| **`/elthoria-rules`** | Look up exact mechanics, spells, conditions, or your uploaded player-safe rulebooks |
| **`/elthoria-content`** | Walk step-by-step through safely inspecting, reviewing, and importing your own PDFs |

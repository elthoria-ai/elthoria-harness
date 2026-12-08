# How to Play Elthoria (And What a Typical Loop Looks Like)

Never played inside a **TTRPG agentic game environment** before? This page shows **how a real session actually feels from start to finish** — what you type, what Elthoria simulates and tracks deterministically behind the screen, how to bounce cleanly between roleplay and rules talk, and how a living world stays coherent across months of play.

> [!TIP]
> **Need to install first or build a brand-new setting?** Start with **[Quick Start & Setup](/getting-started/)** or **[Setting Up a World with an Agent (Player, GM & Developer)](/walkthroughs/world-setup-with-an-agent)**.

---

## The Big Picture: A Typical Session from Open to Close

Every session — whether it's a 20-minute solo evening scene or a 3-hour group night with Foundry VTT — follows the same four-stage loop:

```text
  1. Open Table              2. Core Turn Loop (repeat each beat)
  ┌─────────────────────┐    ┌──────────────────────────────────────────┐
  │ elthoria web        │    │ Act IC (/elthoria-turn)                  │
  │ /elthoria-play      ├───►│   → Check sheets & roll Rules / Oracle   │
  │ /elthoria-recap     │    │   → Commit canon & refresh Play Panels   │
  └─────────────────────┘    │   → Narrate spoiler-free outcome         │
                             └───────────────┬──────────────▲───────────┘
                                             │              │
                     ┌───────────────────────▼────┐    ┌────┴──────────────────────┐
                     │ 3. Optional World Tick     │    │ 4. Wrap & Save            │
                     │ Advance 1 week on travel/  │    │ Log a quick journal recap │
                     │ downtime (never automatic) │    │ Auto-saved in ~/.elthoria │
                     └────────────────────────────┘    └───────────────────────────┘
```

1. **Open your table (`elthoria web --web-port 9181 --open-browser` or `elthoria`):** Run `/elthoria-play` to load your campaign and `/elthoria-recap` for a 30-second **spoiler-free** refresher of where you left off.
2. **Play scene by scene:** Talk and act **In Character (IC)**; Elthoria checks your real sheets, rolls dice or the Fate Oracle when outcomes are uncertain, updates HP/boards/inventory only when actions succeed, and narrates what your character actually perceives.
3. **Advance the world only when play calls for it:** When you travel across a frontier or spend a week recovering, advance the living world by 1 week to see faction moves, shifting markets, and fresh tavern rumors.
4. **Close whenever you want:** Every character stat, battle grid, hex map, journal entry, and world tick is saved automatically under `~/.elthoria`. Come back next week (or next month) and pick up in 30 seconds.

---

## Inside One Turn: The Core Play Loop

Normal AI chat blurs storytelling and math together — so it invents hit points, forgets buffs, or spoils hidden enemies. Elthoria keeps every turn grounded in five crisp steps:

```text
  1. Frame / Inspect   ──►   2. Act In Character (IC)   ──►   3. Roll Ruleset and/or Fate Oracle
          ▲                                                                  │
          │                                                                  ▼
  5. Next Beat / Pivot ◄──   4. Commit Canon & Refresh Dashboard/Boards  ◄──┘
```

### The priority rule: `Ruleset > Oracle > Improvisation`

- **When your character tries something risky (Action Event):** Roll the **real rules check first** (Stealth, Perception, Diplomacy, Attack, Saving Throw). Elthoria reads your live sheet and bonus stacking automatically — never guessing numbers from chat history.
- **When you want to know how the world responds (Reaction Event):** Ask the **Fate Oracle** (*"Is the back shutter barred?"* or *"Does a patrol round the corner?"*) or roll on a custom weighted table. Elthoria rolls honestly on the percentile Fate Chart (with live Chaos Factor and doubles-triggered Random Events).
- **When nothing is uncertain:** Just talk and explore in character — no unnecessary rolls.

### Staying cleanly In Character (IC) vs. Out of Character (OOC)

You never need separate chats for roleplay and table talk. Use this simple convention (plus silent UI clicks whenever you want zero clutter in your story log):

| What you want to do | What you type (or click) | What Elthoria does |
| --- | --- | --- |
| **Act or speak In Character** | Just speak/act naturally — add **`/elthoria-turn`** when you want rolls & state updates | Voices NPCs strictly from what they know, rolls checks, commits real changes, and keeps hidden plots spoiler-free |
| **Pause Out of Character** | Start with **`OOC:`** (or **`/elthoria-rules`**) | Pauses the scene without advancing time — explains AC/attack math, answers rules, previews *"what-if?"* branches, or **undoes** a mistake |
| **GM Prep Behind the Screen** | Start with **`OOC (GM):`** | Places hidden stealthed ambushers, inspects villain goals, or edits world entities without leaking them into player dialogue |
| **Jump Back Into the Scene** | Drop the prefix — or start with **`Back IC:`** | Resumes right where you paused |
| **Check Maps & Sheets Silently** | Click **Tactical board**, **Hex board**, or **World inspection** in `elthoria web` | Inspects live boards, terrain, and story candidates with zero messages added to the story transcript |

> [!TIP]
> **Forgot a buff, reaction, or cover bonus?** Just type `OOC: Undo that last attack — Rowan had partial cover.` Elthoria rolls back the logged mutation cleanly without manual sheet edits.

---

## What the Three Everyday Scene Loops Look Like

Most tabletop sessions cycle smoothly between three kinds of scenes. Here is what each loop looks like in practice:

### 1. Exploration, Social Scenes & Investigation

1. **You act IC:**
   > *Sera leans on the wet rail beside Harbor Master Pell. "Two nights dark, Pell. Who holds the brass key to the South Beacon shutter?" `/elthoria-turn`*
2. **Behind the screen:** Elthoria pulls Pell's persistent NPC sheet (his disposition toward Sera, what he actually knows vs. what he doesn't, and his current faction loyalty), triggers any matching keyword Lorebook entries, rolls Sera's **Diplomacy** or **Sense Motive**, and updates Pell's relationship state if a turning point happens.
3. **If you want a twist or unknown detail:**
   > *`OOC:` Ask the Fate Oracle (Likely odds) whether someone is watching us from the customs loft, and show the roll.*
4. **Go deeper:** [Parties & NPC Conversations](/gm/party-and-npcs) · [How Persistent NPCs Work](/gm/persistent-npcs) · [Random Tables & Fate Oracle](/gm/tables)

### 2. Tactical Combat & Hidden Ambushers

1. **Open the battle board:**
   > *"Generate a tactical battle grid for the South Beacon Pier with stacked timber crates, slick planks, and two alleys, then start combat and roll initiative."*
   Click **Tactical board** in `elthoria web` to watch tokens and terrain live alongside chat.
2. **Play your turn with `/elthoria-turn`:**
   > *Rowan activates Power Attack, moves 20 feet behind the crate pile for cover, and swings his longsword at the Dock Smuggler. `/elthoria-turn`*
   Elthoria enforces 5-10-5 movement, typed bonus stacking, critical confirmation, damage, HP updates, and turn advancement automatically.
3. **Hidden enemies stay genuinely hidden:** Any stealthed ambusher is tracked behind the screen; Elthoria rolls fair Perception checks against line-of-sight as you move so you never spoil yourself.
4. **Go deeper:** [How Combat, Movement & Stealth Work](/gm/combat) · [Walkthrough 2: Tactical Combat, Initiative & Stealth](/walkthroughs/combat-and-tactics)

### 3. Overland Hex Crawls & Living-World Downtime

1. **Travel on a persisted hex map:** Open the **Hex board** panel in `elthoria web` and move hex by hex across your frontier. Roll on built-in or custom weighted encounter/weather tables (including tables imported from your **[Obsidian vault](/players/obsidian)** or **[homebrew PDFs](/walkthroughs/lore-and-content-workbench)**).
2. **Zoom in when trouble hits:** Ask Elthoria to generate a tactical battle grid linked to that exact hex — if you retreat and return three sessions later, the broken doors and survivors are still there.
3. **Advance world time deliberately:**
   > *"Sera spends a week resting in Millford Village. Advance the living world by 1 week and give me only the public rumors and news that reach the tavern."*
   Factions pursue their goals, markets shift, and consequences from earlier choices ripple outward — while GM secrets stay concealed.
4. **Go deeper:** [How an Elthoria World Works](/gm/how-a-world-works) · [Walkthrough 3: Living World & Oracle](/walkthroughs/living-world-and-oracle) · [Walkthrough 4: Hex Crawls & Persisted Boards](/walkthroughs/maps-and-exploration)

---

## Five Slash Commands Worth Memorizing

You can always just talk in plain English, and these five built-in shortcuts keep every session tight:

| Command | When you use it | What it does |
| --- | --- | --- |
| **`/elthoria-play`** | Starting a new campaign or opening tonight's session | Loads your active campaign, party dashboard, and current scene |
| **`/elthoria-turn`** | Taking an action or combat turn | Checks live stats, rolls rules/oracle, commits changes, refreshes dashboard, narrates |
| **`/elthoria-recap`** | Returning after days or weeks away | Generates a **spoiler-free** summary from your journal and public world history |
| **`/elthoria-rules`** | Checking a spell, feat, condition, or uploaded PDF | Queries exact rules and your player-safe bookshelf without advancing the scene |
| **`/elthoria-content`** | Bringing in your own PDF rulebooks or tables | Guides private PDF inspection, player-safe publishing, and encounter-table import |

> [!TIP]
> **Switching AI models mid-session:** Hit a rate limit or want a different model's prose style? Type **`/provider`** or **`/model <vendor>:<model>`** right in chat — your live campaign state, sheets, maps, and memory stay 100% intact across providers (see **[AI Providers & Sign-In](/gm/providers)**).

---

## Wrapping Up & Picking Back Up Weeks Later

Before closing your laptop at the end of a session (takes 15 seconds):

1. **Log a quick session bookmark:** *"Add a short Session Notes journal entry summarizing what happened tonight and our open leads."*
2. **Next time you sit down:**
   - Open `elthoria web` (or `elthoria` / `elthoria chat --continue` in terminal).
   - Run **`/elthoria-play`** and **`/elthoria-recap`**.
   - Glance at your **Play Dashboard** and **Hex / Tactical boards**, and drop right back into character.
3. **Using Obsidian or Foundry VTT alongside Elthoria?**
   - Drop your `/elthoria-recap` into your Obsidian `Player-Safe/Sessions/` folder (see **[Connecting Obsidian & Graphs](/players/obsidian)**).
   - Or play directly inside **Foundry VTT** via `elthoria acp --ws` (see **[Foundry VTT & External VTTs](/gm/vtt)**).

---

## Where to Go Next

- **[Setting Up a World with an Agent (Player, GM & Developer)](/walkthroughs/world-setup-with-an-agent)** — step-by-step world setup plus a complete map of every world-building doc.
- **[Elthoria for Solo Players](/players/)** — solo play styles, classic pen-and-paper comparison, and a full solo adventure walkthrough.
- **[Running Sessions: Combat, Stealth, Maps & Prep](/gm/running-sessions)** — deeper GM table playbook for combat, stealth, improvisation, and resuming games.
- **[Hands-On Walkthroughs (1–5)](/walkthroughs/)** — guided step-by-step sessions from your first campaign through hex maps and homebrew PDFs.
- **[How Your AI GM Remembers Your Campaign](/gm/memory)** — why live sheets always win over old chat, how Lorebooks work, and how GM secrets stay spoiler-free.

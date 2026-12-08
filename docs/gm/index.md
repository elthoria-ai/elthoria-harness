# Elthoria for Game Masters & Players

Welcome to the **tabletop side** of Elthoria — a **TTRPG agentic game environment** built for real campaigns. No code, no server jargon — just how to launch your table, run smoother sessions, let a living world and persistent NPCs evolve between adventures, and keep GM secrets safe from accidental spoilers.

> [!TIP]
> **Looking for architecture, MCP tools, Java modules, or building from source?** Switch over to **[Elthoria for Developers](/developers/)**.

---

## What Elthoria actually does at your table

Normal AI chat is great at describing a rain-soaked tavern, and terrible at remembering how many hit points the fighter has left, whether *Bless* stacks with *Heroism*, who is hiding behind the pillar, or what the harbor master promised four sessions ago.

Elthoria fixes that by splitting the job cleanly:

- **Elthoria keeps the real game state** — character sheets, hit points, spell slots, inventory, bonus stacking, initiative order, hidden monsters, tactical battle grids, hex maps, and your living world's calendar and factions.
- **Your AI Game Master handles the storytelling** — checking the real numbers before rolling, updating sheets only when actions succeed, and narrating what actually happened.
- **Nothing gets lost when a session ends** — close your laptop, come back three weeks later, and your party, boards, journals, house rules, and world timeline are right where you left them.

---

## Launch in two minutes

### 1. Install Elthoria (one command)

**macOS & Linux:**
```bash
curl -fsSL https://raw.githubusercontent.com/elthoria-ai/elthoria-harness/main/install.sh | bash
```

**Windows (PowerShell):**
```powershell
irm https://raw.githubusercontent.com/elthoria-ai/elthoria-harness/main/install.ps1 | iex
```

Everything comes in one download — you don't need to install extra engines or web tools separately.

### 2. Open your GM table

For the **browser workspace** (chat + interactive Tactical Battle Board + Hex World Map + World Inspector):

```bash
elthoria web --web-port 9181 --open-browser
```

Or if you prefer a **keyboard-first terminal table**:

```bash
elthoria
```

On first launch in `elthoria web`, just click **`AI Providers & Sign-In`** right in the browser to connect ChatGPT, Claude, Gemini, GitHub Copilot, OpenRouter, or any API-key provider — no local GPU and no terminal auth commands required. See **[Connecting an AI Provider (Subscriptions & API Keys)](/gm/providers)** for a walkthrough.

---

## Five slash commands every GM uses

Once your table is open, you can just talk normally — or use these built-in shortcuts:

| Command | When to use it | What happens |
| --- | --- | --- |
| **`/elthoria-play`** | Starting a brand-new campaign or resuming tonight's session | Loads your campaign dashboard, active scene, and party status |
| **`/elthoria-turn`** | Running a structured action or combat turn | Checks live stats, rolls dice, updates HP/conditions, refreshes the dashboard, and narrates |
| **`/elthoria-recap`** | Beginning of a session ("What happened last time?") | Generates a **spoiler-free, player-safe** recap from your campaign journal and world timeline |
| **`/elthoria-rules`** | Looking up a spell, feat, condition, or setting detail | Checks exact rules and your uploaded player-safe rulebooks before answering |
| **`/elthoria-content`** | Importing a rulebook PDF or homebrew encounter table | Guides you through reviewing PDFs safely and turning encounter tables into rollable tables |

---

## How your AI GM remembers your campaign (at a glance)

Instead of dumping everything into one messy chat history, Elthoria separates campaign memory into **five tabletop buckets** — just like an organized GM table:

| Tabletop bucket | What lives here | Why it helps at the table |
| --- | --- | --- |
| **1. Official Binder** *(Live Canon)* | Character sheets, exact HP, spell slots, inventory, initiative, maps, and committed world state | **Always wins** if old notes disagree — your GM never guesses stats from prose |
| **2. Session Recorder** *(Cross-Session Recall)* | Key dialogue and promises from past sessions | Remembers what happened weeks ago as **quoted story history**, never overriding rules |
| **3. Campaign Wiki & Almanac** *(Journals, Lorebooks & World History)* | Session logs, keyword-triggered Lorebooks, faction timelines, and unverified rumors | Powers spoiler-free `/elthoria-recap` summaries and injects NPC/faction lore only when mentioned |
| **4. Player Bookshelf** *(Rulebooks & Homebrew PDFs)* | Rulebooks and reviewed player-safe PDF pages | Search your own books live while keeping GM-only adventure spoilers locked in private prep |
| **5. GM Screen Sticky Notes** *(Table Rules & Style)* | House rules, narration tone, pacing, and *"always ask before rolling"* reminders | Carries automatically across every session — even if you switch AI models mid-campaign |

> [!IMPORTANT]
> **Two golden rules:** Live game state always wins over recalled chat, and GM-only secrets (hidden enemies, unrevealed villains, adventure modules) stay strictly separate from player-safe recaps and bookshelf search.

Read the full plain-English guide — including a *"Where should I put this?"* cheat sheet and rapid-combat tips — in **[How Your AI GM Remembers Your Campaign](/gm/memory)** (or jump to the **[Developer Memory Deep Dive](/concepts/memory)** for architecture internals).

---

## Where to go next

- **[How to Play Elthoria (Typical Session & Turn Loop)](/how-to-play)** — visual walkthrough of a real session from `/elthoria-play` and `/elthoria-recap` through IC/OOC turns, combat, hex crawls, and weekly downtime.
- **[Setting Up a World with an Agent (Player, GM & Developer Overview)](/walkthroughs/world-setup-with-an-agent)** — master index of existing world-building docs plus end-to-end walkthroughs for setting up a living world with an AI agent from Player, GM, and Developer perspectives.
- **[Elthoria for Solo Players (Player Perspective Walkthrough)](/players/)** — how solo RPG players use Elthoria compared to classic pen-and-paper and VTT setups, with a full Session 0 → first adventure → hex crawl → Foundry VTT hybrid walkthrough.
- **[Connecting an AI Provider (Subscriptions & API Keys)](/gm/providers)** — sign in with an existing subscription (ChatGPT, Claude, Gemini, GitHub Copilot, OpenCode) or a pay-as-you-go API key (OpenRouter, Anthropic, OpenAI, Gemini, DeepSeek, Fireworks, Together).
- **[How Your AI GM Remembers Your Campaign](/gm/memory)** — plain-English guide to character canon, session recall, Lorebooks, rulebooks, house rules, and keeping GM secrets spoiler-free.
- **[How an Elthoria World Works](/gm/how-a-world-works)** — plain-English tour of the six connected world layers: realms & markets, hex regions, settlements & physical props, factions & noble houses, persistent cast, and lore/rumors.
- **[Persistent History & How Player Choices Change the World](/gm/history-and-consequences)** — how broken rooms, slow NPC/faction evolution, weekly chronicles, time-capsule snapshots, immediate local truth vs. weekly reactions, and delayed compound crises turn table decisions into lasting realm history.
- **[Creating & Maintaining a Party and Talking to NPCs](/gm/party-and-npcs)** — build and maintain a full party roster (leveling, loot, party buffs, long rests, travel, casualties) and run grounded, non-omniscient in-character conversations with NPCs (Diplomacy/Bluff/Sense Motive checks, disposition shifts, turning points, and multi-NPC parleys).
- **[How Persistent NPCs Work](/gm/persistent-npcs)** — what attributes every NPC carries (traits, needs, skills, resources, reputation, relationships, narrative voice), how side characters earn persistence, off-screen growth, and permanent deaths.
- **[How Your AI GM Uses Maps & the Living World](/gm/maps-and-living-world)** — plain-English guide to asking your AI GM to generate and edit hex maps and tactical dungeons, track faction moves and rumors, run safe "what-if?" previews, and trace why world events happened.
- **[How NPCs, Villains & Your World Make Decisions](/gm/how-npcs-and-world-think)** — plain-English guide to non-omniscient NPC planning, social brokers, pros/cons combat recommendations, debunked-rumor cascades, realm pressure-point diagnostics, and tuning campaign tone.
- **[How Combat, Movement & Stealth Work](/gm/combat)** — plain-English guide to initiative, action economy, bonus stacking, crits, maneuvers & grappling, DR/dying, 5-10-5 square movement, hidden stealth ambushers, and tactical recommendations.
- **[Random Tables, Fate Oracle & Generators](/gm/tables)** — overview of built-in improvisation tables, custom weighted tables, the 9-tier percentile Fate Oracle, and PDF roll-table imports.
- **[Connecting Foundry VTT & Other VTTs](/gm/vtt)** — embed Elthoria inside Foundry VTT (or any browser VTT) over local ACP v1 WebSockets with private GM whispers and spoiler-safe scene sync.
- **[Campaign Save Files, Backups & Moving Machines](/gm/campaign-saves)** — what gets saved automatically, where every campaign folder lives, how to take a clean full backup or move laptops, running separate `ELTHORIA_HOME` vaults, and full backup vs. Studio Import/Export.
- **[Running Sessions: Combat, Stealth, Maps & Prep](/gm/running-sessions)** — practical GM playbook for IC/OOC play, mid-combat math, undo, hidden ambushers, sandbox improvisation, resuming games, vendor switching, and weekly world prep.
- **[Hands-On Tabletop Walkthroughs](/walkthroughs/)** — five step-by-step sessions from your first campaign through hex crawls and homebrew PDFs:
  1. [Launching Your First Campaign](/walkthroughs/first-campaign)
  2. [Tactical Combat, Initiative & Stealth](/walkthroughs/combat-and-tactics)
  3. [Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)
  4. [Hex Crawls, Dungeons & Persisted Boards](/walkthroughs/maps-and-exploration)
  5. [Rulebooks, Lorebooks & Content Workbench](/walkthroughs/lore-and-content-workbench)

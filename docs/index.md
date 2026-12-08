---
layout: home

hero:
  name: Elthoria
  text: The TTRPG Agentic Game Environment
  tagline: A persistent tabletop game environment where AI Game Masters, players, and autonomous NPCs play inside real rules, tactical battle grids, living hex worlds, faction economies, and spoiler-safe campaign memory — in one self-contained install.
  image:
    light: /images/logo/elthoria-logo-blue.svg
    dark: /images/logo/elthoria-logo-white.svg
    alt: Elthoria Logo
  actions:
    - theme: brand
      text: How to Play
      link: /how-to-play
    - theme: alt
      text: Set Up a World
      link: /walkthroughs/world-setup-with-an-agent
    - theme: alt
      text: For Solo Players
      link: /players/
    - theme: alt
      text: GM Guide
      link: /gm/
    - theme: alt
      text: For Developers
      link: /developers/

features:
  - title: Deterministic Rules, Sheets & Combat Math
    details: Tracks hit points, spell slots, buffs, conditions, equipment, and Pathfinder-style bonus stacking inside a real rules engine — agents act within real mechanics instead of guessing stats.
    link: /gm/combat
    linkText: Combat & rules engine
  - title: Autonomous Living World & Persistent NPCs
    details: Simulates realms, 12-good markets, factions, rumors, and non-omniscient NPCs with their own goals and beliefs — advancing week by week with causal traces and safe "what-if?" previews.
    link: /gm/how-a-world-works
    linkText: How the living world works
  - title: Tactical Battle Boards, Hex Maps & Stealth
    details: Persisted overland hex frontiers, linked dungeon battle grids, 5-10-5 movement, hidden stealthed ambushers behind the screen, one-step undo, and a native Foundry VTT bridge.
    link: /walkthroughs/maps-and-exploration
    linkText: Maps, boards & VTT
  - title: Spoiler-Safe Agentic Campaign Memory
    details: Separates live character canon, past-session recall, spoiler-free recaps, keyword-triggered Lorebooks, rulebooks, Obsidian vaults, and table house rules across months of play.
    link: /gm/memory
    linkText: How campaign memory works
  - title: Fate Oracle, Custom Tables & Generators
    details: Roll on the 9-tier percentile Fate Oracle with live Chaos Factor, build weighted custom tables, or import Markdown roll tables and Fantasy Statblocks straight from Obsidian.
    link: /gm/tables
    linkText: Tables & Fate Oracle
  - title: Agent-Native Runtime (358 MCP Tools)
    details: Play in Elthoria's built-in browser or terminal table with any AI provider — or connect Claude, Codex, Antigravity, Obsidian, Foundry VTT, or custom agents over MCP and ACP.
    link: /walkthroughs/world-setup-with-an-agent
    linkText: Set up a world with an agent
---

<InstallWidget />

<div class="vp-doc" style="max-width: 820px; margin: 0 auto 48px;">

## Why an agentic game environment (not just an AI chat wrapper)

Ordinary AI chat pretends to be a tabletop game inside a fragile text transcript — so hit points drift, buffs double-stack, hidden enemies leak into prose, and the world evaporates between sessions.

**Elthoria is a real TTRPG game environment built for AI agents and human players to share:**

| Pillar of the environment | What Elthoria runs deterministically | What your AI agent & players experience |
| --- | --- | --- |
| **1. Authoritative Rules & Combat State** | Character sheets, HP, AC, typed bonus stacking, initiative, 5-10-5 movement, hidden stealth perception, and reversible undo | Agents query live stats and roll real checks before narrating — failures never become canon |
| **2. Autonomous Living World** | 6 connected world layers (realms & markets, hex regions, settlements, factions, noble houses, persistent non-omniscient NPCs) | NPCs act on what *they* actually know, rumors mutate as they spread, and every twist has a traceable cause |
| **3. Persistent Spatial Boards & VTTs** | Interactive **Hex World Boards**, linked **Tactical Battle Boards**, ANTLR map DSLs, and a **Foundry VTT** ACP bridge | Break a door in Session 2 and return in Session 8 — the ruins, terrain, and survivors are still where you left them |
| **4. Bring-Your-Own Agent, Vault & Books** | 358 MCP tools, Fate Oracle, custom weighted tables, Obsidian vault & `.canvas` graph sync, and guarded PDF Content Workbench | Play with ChatGPT, Claude, Gemini, OpenRouter, or external MCP agents — and switch models mid-campaign without losing state |

---

## How to play: what a typical session loop looks like

Every session — whether a 20-minute solo scene or a 3-hour group night — follows the same grounded rhythm:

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

- **Act In Character (IC):** Speak or act naturally (add `/elthoria-turn` when you want dice, combat math, or state updates) — Elthoria checks your real sheets, keeps hidden ambushers behind the screen, and updates HP/boards only when actions succeed.
- **Pause Out of Character (`OOC:`):** Prefix with `OOC:` (or `/elthoria-rules`) to ask rules questions, check AC breakdowns, preview *"what-if?"* consequences, or say *"Undo that last attack"* without touching canon.
- **Click Play Panels silently:** Inspect **Tactical board**, **Hex board**, and **World inspection** side-by-side with zero clutter in the story log.
- **Resume weeks later in 30 seconds:** Run `/elthoria-play` + `/elthoria-recap` for a spoiler-free refresher pulled straight from your saved campaign.

- **Full step-by-step loop:** [How to Play Elthoria](/how-to-play) · [Setting Up a World with an Agent (Player, GM & Dev)](/walkthroughs/world-setup-with-an-agent) · [For Solo Players](/players/)

---

## How your AI GM remembers your campaign (at a glance)

Instead of cramming your entire campaign into one messy chat log, Elthoria organizes your game like a real GM table:

| Tabletop bucket | What lives here | Why it helps at the table |
| --- | --- | --- |
| **1. Official Binder** *(Live Canon)* | Character sheets, exact HP, spell slots, inventory, initiative, maps, and committed world state | **Always wins** if old notes disagree — your GM checks real stats instead of guessing |
| **2. Session Recorder** *(Cross-Session Recall)* | Key dialogue and promises from earlier sessions | Remembers what happened weeks ago as quoted story history, never overriding rules |
| **3. Campaign Wiki & Almanac** *(Journals, Lorebooks & World History)* | Session logs, keyword-triggered Lorebooks, faction timelines, and unverified rumors | Powers spoiler-free `/elthoria-recap` summaries and surfaces NPC/faction lore only when mentioned |
| **4. Player Bookshelf** *(Rulebooks & Homebrew PDFs)* | Rulebooks and reviewed player-safe PDF pages | Search your own books live while keeping GM-only adventure spoilers locked in private prep |
| **5. GM Screen Sticky Notes** *(Table Rules & Style)* | House rules, narration tone, pacing, and *"always ask before rolling"* reminders | Sticks automatically across every session — even if you switch AI models mid-campaign |

- **Plain-English GM guide:** [How Your AI GM Remembers Your Campaign](/gm/memory)
- **Under-the-hood engineering:** [Developer Memory Architecture Deep Dive](/concepts/memory)

---

## Real-world GM moments Elthoria handles for you

### 1. Mid-combat crunch & bonus-stacking disputes
> *"Wait — Rowan has **Bless**, **Power Attack**, and flanking, and just drank **Bull's Strength**. What's the exact attack modifier, did it hit AC 17, and who's up next?"*

Tell your GM what happened (or run `/elthoria-turn`). Elthoria applies the buffs, computes exact bonus stacking, rolls attack and damage, updates HP, advances initiative, and refreshes your party dashboard. Forgot a reaction or damage reduction? Just say *"Undo that last hit."* — **[Walkthrough 2: Tactical Combat, Initiative & Stealth](/walkthroughs/combat-and-tactics)**

### 2. Players go completely off-rail in a sandbox
> *"They ignored the guild bounty, hired a skiff at midnight, and sailed straight to an unmapped coastal ruin you haven't prepped."*

Ask the **Fate Oracle** a yes/no question weighted by your campaign's Chaos Factor *(inspired by the Mythic Game Master Emulator)*, roll on custom encounter or rumor tables, and generate a persistent hex region or dungeon grid on the spot. When the party sails back six sessions later, the ruins and survivors are still exactly where you left them. — **[Walkthrough 3: Living World & Oracle](/walkthroughs/living-world-and-oracle)** · **[Walkthrough 4: Maps & Exploration](/walkthroughs/maps-and-exploration)**

### 3. Hidden enemies without accidental spoilers
> *"An invisible rogue is stalking the party across wet pier planks, and you want fair Perception checks without giving away their square."*

Track hidden creatures privately in Elthoria's stealth tracker, queue their movement, and roll Perception checks against their real Stealth total and line of sight while player-facing dashboards and recaps stay spoiler-free. — **[Running Sessions: Combat, Stealth, Maps & Prep](/gm/running-sessions)**

### 4. Between-session world prep & safe "what if?" previews
> *"The party spends two weeks marching north. What do the rival factions do, and what happens if they expose the Dockmasters Guild?"*

Advance the living world one week at a time (time never moves behind your back), read the weekly digest and fresh tavern rumors, and **preview** major player choices in isolation to see the fallout before committing anything to canon. — **[Walkthrough 3: Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)**

### 5. Instant spoiler-free recaps & catching lore contradictions
> *"Give the players a quick recap of Sessions 1–4 and make sure my opening monologue doesn't contradict anything that already happened."*

Run `/elthoria-recap` for a player-safe summary pulled from your campaign journal and world timeline, trigger Lorebook entries automatically when keywords come up, and verify drafted GM narration against world history before reading it aloud. — **[How Your AI GM Remembers Your Campaign](/gm/memory)**

### 6. Bringing your own rulebook PDFs & homebrew tables safely into play
> *"You own a 40-page homebrew supplement PDF with encounter tables, player lore, and GM-only plot twists."*

Run `/elthoria-content` to register the PDF privately, review extracted drafts, publish **only player-safe pages** to shared search, and import verified Pathfinder 1e encounter tables straight into your live table roller. — **[Walkthrough 5: Rulebooks, Lorebooks & Content Workbench](/walkthroughs/lore-and-content-workbench)**

---

## Next steps for Game Masters

1. **[Start Here: GM Guide](/gm/)** — 2-minute launch and the five everyday GM slash commands.
2. **[Setting Up a World with an Agent (Player, GM & Dev)](/walkthroughs/world-setup-with-an-agent)** — master map of all existing world-building docs plus step-by-step agent world setup from Player, GM, and Developer perspectives.
3. **[Connecting an AI Provider (Subscriptions & API Keys)](/gm/providers)** — sign in with ChatGPT, Claude, Gemini, GitHub Copilot, OpenRouter, or any API key (no local GPU needed).
4. **[How Your AI GM Remembers Your Campaign](/gm/memory)** — canon, recaps, Lorebooks, house rules, and spoiler safety.
5. **[Random Tables, Fate Oracle & Generators](/gm/tables)** — built-in generators, custom weighted tables, percentile Fate Oracle, and PDF roll-table imports.
6. **[Running Sessions, Maps & Prep](/gm/running-sessions)** — combat, stealth, sandbox tools, and between-session world prep.
7. **[Hands-On Walkthroughs](/walkthroughs/)** — five step-by-step sessions from first campaign through hex maps and homebrew PDFs.

---

## Building, hosting, or integrating with Elthoria?

The site leads with playing and running campaigns in Elthoria's game environment, with a dedicated **[For Developers](/developers/)** track covering:

- **[Developer Overview & Architecture](/developers/)** — self-contained `elthoria-tabletop-runtime` & `elthoria-workbench-runtime` module map, living-world engine, Kompile runtime boundary, and 16 zero-Angular TypeScript SDKs + 4 browser apps
- **[Setting Up a World with an Agent (Developer Perspective)](/walkthroughs/world-setup-with-an-agent#developer-perspective-programmatic-mcp-headless-world-setup)** — deterministic MCP tool call pipeline and headless `elthoria exec --output-format stream-json` provisioning
- **[Memory Architecture Deep Dive](/concepts/memory)** — `elthoria-memory`, epistemic authority, bounded `<untrusted-memory>` turn recall, `.kgraph`, and hybrid FTS5/BM25 + dense vector search
- **[358 Roleplay MCP Tools Reference](/roleplay-tools/)** — complete tool contracts (plus 11 resources and 17 prompts) for characters, combat, stealth, living worlds, boards, Obsidian import, and Content Workbench
- **[CLI, MCP & Integration](/reference/cli-and-launcher)** — `stdio`/`sse` transports, launcher flags, and **[Upstream Kompile Docs ↗](https://getkompile.github.io/kompile/)**

---

## Attributions & Tabletop System Credits

- **Mythic Game Master Emulator (Mythic GME):** Elthoria's percentile **Fate Oracle**, **1–9 Chaos Factor**, and doubles-triggered **Random Event** workflow are inspired by the **Mythic Game Master Emulator** created by **Tana Pigeon** and published by **[Word Mill Games ↗](https://www.wordmillgames.com/)**. Elthoria ships its own original, neutral oracle and descriptor tables and is an independent project not affiliated with or endorsed by Word Mill Games.
- **Pathfinder Roleplaying Game (1st Edition) SRD:** Elthoria's combat rules engine — including action economy, typed bonus stacking, critical confirmation, CMB/CMD combat maneuvers, 5-10-5 grid movement, and dying/stabilization rules — implements Open Game Content from the **Pathfinder Roleplaying Game First Edition System Reference Document (SRD)** (© Paizo Inc.), used under the **Open Game License (OGL) v1.0a**. Pathfinder is a registered trademark of Paizo Inc.; Elthoria is an independent project not affiliated with or endorsed by Paizo Inc.

</div>

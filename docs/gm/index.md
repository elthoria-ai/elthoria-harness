# Elthoria for Game Masters & Players

Welcome to the **tabletop side** of the Elthoria documentation. No code, no server jargon — just how to install Elthoria, run smoother sessions, keep your campaign memory sharp across months of play, and keep GM secrets safe from accidental spoilers.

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

On first launch, follow the prompt to sign in to your preferred AI model (OpenAI, Claude, Gemini, local models, etc.).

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

## Where to go next

- **[How Your AI GM Remembers Your Campaign](/gm/memory)** — plain-English guide to character canon, session recall, Lorebooks, rulebooks, house rules, and keeping GM secrets spoiler-free.
- **[Running Sessions: Combat, Stealth, Maps & Prep](/gm/running-sessions)** — practical GM playbook for mid-combat math, undo, hidden ambushers, sandbox improvisation, and weekly world prep.
- **[Hands-On Tabletop Walkthroughs](/walkthroughs/)** — five step-by-step sessions from your first campaign through hex crawls and homebrew PDFs:
  1. [Launching Your First Campaign](/walkthroughs/first-campaign)
  2. [Tactical Combat, Initiative & Stealth](/walkthroughs/combat-and-tactics)
  3. [Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)
  4. [Hex Crawls, Dungeons & Persisted Boards](/walkthroughs/maps-and-exploration)
  5. [Rulebooks, Lorebooks & Content Workbench](/walkthroughs/lore-and-content-workbench)

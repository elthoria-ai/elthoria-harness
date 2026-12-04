# Walkthrough 1: Launching Your First Campaign

In this walkthrough you will launch Elthoria, create a brand-new campaign (**Lanterns at Greywater**), build and equip your first hero, start a blank living world, record Session 1 in the campaign journal, and confirm everything stays saved when you close and reopen the app.

---

## Step 1: Open Elthoria and connect your AI provider

Start the browser workspace (chat + interactive side panels):

```bash
elthoria web --web-port 9181 --open-browser
```

*(Prefer a keyboard-only terminal? Run `elthoria` instead.)*

On first launch, click **`AI Providers & Sign-In`** in the top bar and sign in with your ChatGPT, Claude, Gemini, GitHub Copilot, OpenCode, or API-key provider. See **[AI Providers & Sign-In](/gm/providers)** if you need a quick setup guide.

> [!TIP]
> **Want a throwaway test workspace?** Set `ELTHORIA_HOME=/tmp/elthoria-sandbox` before launching so your test campaign stays completely separate from your real campaigns.

---

## Step 2: Create the campaign

In chat, run **`/elthoria-play`** or simply tell your AI GM:

> *"Create a new Pathfinder 1e campaign called **Lanterns at Greywater** — a coastal frontier mystery where harbor lanterns vanish on fogbound nights — and set it as our active session."*

**Or in the Elthoria Game UI:** Click **New Campaign** on the **Campaign Selector** screen, enter the title and system, and open it.

**What happens behind the scenes:** Elthoria creates a clean, empty campaign (with zero third-party filler data) and pins it as your active session so every roll, character sheet, and board automatically belongs to *Lanterns at Greywater*.

---

## Step 3: Build, equip, and check your hero

Describe your character naturally to your AI GM:

> *"Create a level-1 Human Fighter named **Rowan Vane** (Neutral Good) with STR 16, DEX 14, CON 14, INT 10, WIS 12, CHA 10. Give him the **Power Attack** feat, create and equip a **Harbor Longsword** (1d8, 19–20/×2), and show me his calculated combat sheet."*

**Or in the Elthoria Game UI:** Open **Characters → New Character**, fill in Rowan's stats and feats, equip his gear under **Equipment / Inventory**, and check **Bonus Calculator** for the full breakdown.

**What you see:**
- Your AI GM creates Rowan's real character record, adds the feat, equips the weapon, and pulls the **live calculated combat sheet** (AC, HP, saves, attack bonuses, and damage).
- Whenever a player asks *"Wait, why is Rowan's AC 16?"*, just ask *"Break down Rowan's AC and attack bonus"* — Elthoria shows every contributing modifier by source (base, ability, armor, shield, enhancement, buffs, size) instead of guessing.
- Later when Rowan levels up, just say *"Level Rowan up to Fighter 2"* (or *"Add a level of Rogue to Rowan"* for multiclassing).
- **Running a full party instead of a solo hero?** Create additional party members the exact same way (*"Add Mira Thorne, Halfling Cleric 1, and Bramble Voss, Dwarf Wizard 1, to Lanterns at Greywater"*). See **[Creating & Maintaining a Party and Talking to NPCs](/gm/party-and-npcs)** for party-wide buffs, loot splits, long rests, and the **Party Bar**.

---

## Step 4: Start a blank living world

Ask your AI GM to attach a living world that starts as a clean slate you build as you play:

> *"Create a blank-canvas living world for this campaign called **Greywater Reach**, and add **Greywater Harbor** — a misty timber-and-slate fishing port guarded by three iron beacon towers — as our first settlement."*

**Or in the Elthoria Game UI:** Open **Studio → Worlds**, create **Greywater Reach** in blank-canvas mode, and add **Greywater Harbor**.

**What happens behind the scenes:** Your campaign now has a persistent living-world simulation ready to track factions, settlements, NPCs, rumors, and weekly travel — and time will never tick forward until you ask.

---

## Step 5: Record Session 1 in the campaign journal

Capture tonight's opening hook in your durable session log:

> *"Add a Session Notes journal entry titled **Session 1 — The Darkened South Beacon**: Rowan Vane arrived at Greywater Harbor at dusk. Harbor Master Pell reported that the South Beacon lantern went dark two nights ago and the watchman never returned."*

**Or in the Elthoria Game UI:** Open the **Act Journal** panel and add a new **Session Notes** entry.

Now whenever you start Session 2 next week and run **`/elthoria-recap`**, Elthoria builds a clean, spoiler-free player recap directly from your journal and public world history.

---

## Step 6: Switch cleanly In Character (IC) and Out of Character (OOC)

During live play, you will constantly bounce between talking **in character** to NPCs and pausing **out of character** to check rules, math, or plot options. Practice the rhythm right here on the docks with **Harbor Master Pell**:

### 1. Speak In Character (IC)
Just act or speak naturally — no special command needed:

> *Rowan steps onto the slick dock planks and meets Harbor Master Pell's eyes. "Two nights dark, Pell. Who holds the brass key to the South Beacon shutter?"*

Your AI GM stays in voice as Pell, answering only from what Pell knows and wants — keeping GM secrets hidden.

### 2. Pause Out of Character (`OOC:`)
Before Rowan commits to an accusation, step out of the scene with **`OOC:`** so nothing advances or mutates accidentally:

> *`OOC:` What is Rowan's Sense Motive modifier right now, and can he tell if Pell is nervous without making it obvious?*

Or check a rule without breaking the story:

> *`OOC:` `/elthoria-rules` — Does Sense Motive take an action in Pathfinder 1e or can Rowan read Pell's hunch during conversation?*

*(Want to check stats, gear, or maps completely silently without adding anything to chat? Open the **Play Panels** in `elthoria web`, or check **Characters** / **Bonus Calculator** / **Ask the world** in Elthoria Game.)*

### 3. Step Back In Character (`Back IC:`)
Drop the `OOC:` tag (or lead with **`Back IC:`**) to pick up the exact moment you paused:

> *Back IC: Rowan keeps his tone steady, watches Pell's hands, and asks, "Who paid you to look the other way?" Roll Sense Motive.*

Elthoria rolls Rowan's Sense Motive against Pell's Bluff, updates any relevant notes, and continues the scene in character.

> [!TIP]
> **GM-only sidebars & lasting NPC conversations:** If you are running a group or solo game and want behind-the-screen prep mid-scene, use **`OOC (GM):`** (for example, *"`OOC (GM):` Put a smuggler in stealth at the far end of the pier — don't reveal him to Rowan yet."*). For deeper NPC dialogue techniques — grounding NPCs in what they actually know, social skill checks, disposition shifts, and multi-NPC parleys — see **[Creating & Maintaining a Party and Talking to NPCs](/gm/party-and-npcs)**. Keep GM panels off shared player screens.

---

## Step 7: Resume your game & switch AI vendors anytime

Ask your AI GM:

> *"Show me the current play dashboard."*

In both the terminal (`elthoria`) and browser workspace (`elthoria web`), your party status, active campaign, and world summary refresh automatically after every change.

### Resuming after closing Elthoria (two ways)
Everything — Rowan's sheet, gear, journal entry, maps, and living world — is saved locally under `~/.elthoria/data`. Close the browser and stop Elthoria, then come back anytime:

1. **Start a fresh session on your saved campaign (great for Session 2 next week):**
   Launch `elthoria web` (or `elthoria`) and run:
   > *"`/elthoria-play` — load **Lanterns at Greywater**, then run `/elthoria-recap` so we can pick up right where we left off."*
2. **Resume the exact in-progress chat thread (same vendor or a different one):**
   - In **`elthoria web`**, click **Open / reattach play session** to jump right back into the same thread and live panels.
   - In the terminal:
     ```bash
     elthoria chat --continue          # Resume your most recent session
     elthoria chat --list              # Find an earlier session ID
     elthoria chat --resume <id>       # Resume that exact session

     # Or resume that same session on a DIFFERENT vendor/model:
     elthoria chat --resume <id> --provider openrouter --model anthropic/claude-sonnet-4-5
     ```

### Switching AI vendors mid-conversation
Want to switch from Claude to ChatGPT, OpenRouter, Gemini, or GitHub Copilot right in the middle of a scene (or when a subscription hits its limit)?

- **In `elthoria web`:** Click **`AI Providers & Sign-In`** (or type **`/provider`**), or jump straight with **`/model <vendor>:<model>`** (e.g., `/model openai:gpt-5.6-sol` or `/model openrouter:anthropic/claude-sonnet-4-5`).
- **In the terminal:** Type **`/auth`** (or **`/provider`**) to walk through **vendor → auth route → account → model** without losing your transcript or campaign state.
- **Automatic backup:** Run **`/model failover`** once to configure a backup vendor/account ladder if a subscription hits a quota wall mid-session.

See **[AI Providers & Sign-In](/gm/providers)** for full details.

---

## Next step

Ready to spring a fogbound ambush on the pier? Continue to **[Walkthrough 2: Tactical Combat, Initiative & Stealth](/walkthroughs/combat-and-tactics)**.

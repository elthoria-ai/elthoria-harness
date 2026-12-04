# Running Sessions: Combat, Stealth, Maps & World Prep

This guide shows how Game Masters and solo players use Elthoria during live play and between-session prep — without touching code or configuration files.

---

## 1. Going In Character (IC) and Out of Character (OOC)

In a real session, you constantly shift between roleplaying a scene and pausing for table talk. Keeping the boundary clear guarantees your AI GM never mistakes a rules question for a committed action — and never breaks immersion mid-dialogue:

- **Stay In Character (IC):** Speak or describe your character's actions naturally (e.g., *Rowan taps the lantern glass. "Who ordered the South Beacon snuffed?"*). Add **`/elthoria-turn`** whenever an action needs a roll, movement, or state update. Your AI GM stays in scene and voices NPCs strictly from what they know.
- **Step Out of Character (`OOC:`):** Prefix table talk with **`OOC:`** or **`(OOC)`** whenever you want to pause the scene without advancing time:
  - Check numbers or rules: *`OOC:` Break down Rowan's AC* or *`OOC:` `/elthoria-rules` how does cover interact with ranged attacks?*
  - Fix a mistake: *`OOC:` Hold on — undo that last strike, the smuggler had partial cover.*
  - Test a branch safely: *`OOC:` Run a what-if preview of exposing the Guild without committing it.*
- **Ask Behind the Screen (`OOC (GM):`):** Use **`OOC (GM):`** for GM-only prep — hiding stealthed enemies, inspecting NPC motives, or tracing why a faction made a move — without leaking secrets into player-facing narration.
- **Jump Back In Character:** Simply drop the prefix (or write **`Back IC:`**) and resume right where the scene paused.
- **Go OOC Silently in the UI:** In **`elthoria web`**, click the side **Play Panels** (**Tactical board**, **Hex board**, **World inspection**) anytime; in **Elthoria Game**, use **Characters**, **Bonus Calculator**, **My Tables**, or the Play Scene **Ask the world** bar (`/news`, `/rumors`, `/where`, `/hooks`, `/fate`) without interrupting the chat transcript at all.

---

## 2. Running a smooth combat turn (without mental math)

When a player stacks three buffs, Power Attack, flanking, and a magic weapon, you don't have to pause the table to verify whether morale and competence bonuses stack:

1. Tell your GM what changed: *"Apply Bull's Strength and Power Attack to Rowan, roll his longsword strike against the Smuggler, and move to the next turn."* (Or use **`/elthoria-turn`**.)
2. Elthoria checks the character sheet, applies exact bonus-stacking rules, rolls the attack and damage, updates HP, advances initiative, and refreshes the pinned party dashboard.
3. **Someone forgot a reaction or resistance?** Just say *"Undo that last hit"* — Elthoria rolls back the action cleanly without manual sheet edits.

See the full play-by-play in **[Walkthrough 2: Tactical Combat, Initiative & Stealth](/walkthroughs/combat-and-tactics)**.

---

## 3. Running hidden enemies without leaking coordinates

Want an invisible assassin or lurking archer stalking the party across a dock without accidentally revealing their square?

- Place the hidden creature in Elthoria's stealth tracker and plan their movement privately.
- As characters move across the map, ask Elthoria to roll fair Perception checks against the ambusher's stealth total and terrain line-of-sight.
- Your GM view shows the hidden coordinates while player-facing summaries stay strictly spoiler-free until a character actually spots them.

---

## 4. Improvising when players go completely off-rail

Players ignored your carefully prepped dungeon and hopped on a midnight ferry to a ruined lighthouse?

- **Ask the Fate Oracle:** Ask a yes/no question (*"Is the ferryman secretly working for the smugglers?"*) weighted by your campaign's current Chaos Factor.
- **Roll custom tables:** Roll on your own encounter, weather, or rumor tables to spark instant twists.
- **Generate a map on the spot:** Spin up an overland hex map or dungeon battle grid and save it directly to your campaign — when the party returns six sessions later, the ruins and survivors are still exactly where you left them.

See **[Walkthrough 3: Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)** and **[Walkthrough 4: Hex Crawls, Dungeons & Persisted Boards](/walkthroughs/maps-and-exploration)**.

---

## 5. Between-session world prep (with safe "what if?" previews)

Between sessions, your world doesn't freeze — and it doesn't run away behind your back either. Time only advances when you tell it to.

- **Advance a week at a time:** When the party spends two weeks traveling north, advance the living world one week at a time and read the digest of faction moves, conflicts, and fresh tavern rumors.
- **Preview consequences before committing:** Curious what happens if the party exposes the Dockmasters Guild instead of taking their bribe? Ask Elthoria to **preview** that choice in isolation — you see the ripple effects without changing canon until the players actually make the decision at the table.
- **Trace surprising twists:** Anytime you wonder *"Wait, why are the Harbor Watch arresting merchants now?"*, ask Elthoria to explain the world fact and get the exact chain of events that led there.

For a deeper plain-English walkthrough of how your AI GM uses maps and the living world together (with ready-to-use GM prompts), see **[How Your AI GM Uses Maps & the Living World](/gm/maps-and-living-world)**.

---

## 6. Bringing your own rulebooks & homebrew PDFs safely

Have a PDF supplement with new encounter tables, setting lore, and GM-only plot twists?

1. Run **`/elthoria-content`** to register your PDF privately.
2. Inspect pages, extract encounter tables or player-safe lore, and review every draft before accepting it.
3. Publish **only player-safe pages** to your shared bookshelf while keeping GM-only secrets private.
4. Import reviewed Pathfinder 1e encounter tables straight into your live table roller so you can roll them mid-session.

Walk through the full flow in **[Walkthrough 5: Rulebooks, Lorebooks & Content Workbench](/walkthroughs/lore-and-content-workbench)**.

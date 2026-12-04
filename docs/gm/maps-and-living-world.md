# How Your AI GM Uses Maps & the Living World

When you run a campaign with a normal AI chat, maps drift the moment you scroll past them (*"Wait, wasn't the secret door on the north wall?"*) and faction subplots fade away once the conversation gets long.

Elthoria gives your AI Game Master **real map tools and a living-world notebook** behind the scenes. You never have to write code, memorize map symbols, or edit files yourself — you just tell your AI GM what you want in plain English, and it uses those tools to keep every dungeon room, hex tile, faction move, and tavern rumor consistent from session to session.

> [!TIP]
> **Want the technical grammar specs and JSON schemas under the hood?** Switch over to **[ANTLR Map DSLs & World Simulator Data Format](/concepts/antlr-and-world-sim-format)** on the Developer side.

---

## How your AI GM works with maps (without losing track of rooms)

Instead of trying to "remember" a dungeon or continent inside a long chat thread, Elthoria stores every map as a structured, saved blueprint that both your AI GM and your browser board read from the same source of truth.

```text
  You speak in plain English          Your AI GM uses Elthoria's map tools
  ──────────────────────────          ────────────────────────────────────
  "Build a misty border valley   ──►  Generates & saves a hex map (terrain,
   with a ruined watchtower            roads, towns, faction borders, rumors)
   and a battle grid for its           + links a tactical battle grid to that
   cellar."                            exact hex — and shows it on your board.
```

### Two map scales that link together

1. **Overland Campaign Maps (Hex Maps)** — Your big-picture travel map: plains, forests, mountains, rivers, swamps, roads, settlements, faction territory, travel times, weather, and fog-of-war unexplored hexes.
2. **Tactical Battle & Dungeon Grids** — Your zoomed-in encounter map: walls, doors, secret passages, traps, water/difficult terrain, pillars, loot, monster placements, and stat blocks.

Because Elthoria links tactical grids directly to hexes on your campaign map, your AI GM can smoothly zoom from overland travel straight into a room-by-room dungeon — and if the party retreats and comes back three sessions later, the broken door, disarmed trap, and surviving monsters are still right where you left them.

### What you can ask your AI GM to do with maps

| What you say at the table | What your AI GM does behind the scenes | Why it helps you as GM |
| --- | --- | --- |
| *"Generate a 12×8 frontier hex map with three rival towns, a swamp, and a ruined keep."* | Builds a complete hex campaign map with terrain, roads, points of interest, rumors, and danger levels, then saves it to your campaign. | Instant sandbox prep with real coordinates you can open in the **Hex Board** panel. |
| *"Give me three encounter map ideas for the swamp hex the party just entered, then link my favorite to that hex."* | Generates tactical grid proposals matched to swamp terrain and danger level, then attaches the chosen dungeon/ambush grid to that hex. | No scrambling when players wander off the road — and the battle map stays permanently tied to that hex. |
| *"Flood the eastern river crossing on the hex map and mark the bridge washed out."* | Updates the exact hex terrain and location notes while keeping the rest of your campaign map untouched. | World events visibly reshape the map instead of living only in old chat paragraphs. |
| *"Add a tripwire bell trap near the cellar door, place two goblin scouts behind the crates, and show me the GM board."* | Edits the saved tactical grid, links monster placements to their stat blocks, and displays the board in your GM view without leaking hidden traps or ambushers to players. | Fast mid-session adjustments with zero manual drawing or accidental spoilers. |
| *"Keep the assassin hidden behind the pillars and check whether anyone spots them as they walk in."* | Tracks the hidden token privately on the GM board and rolls fair Perception checks against terrain and Stealth. | Your AI GM never accidentally reveals a hidden enemy's square in narration. |

> [!NOTE]
> **Safe editing vs. live combat:** When you ask your AI GM to move pieces during prep (*"put the bandits behind the barricades"*), it uses board-editing tools. During combat, it checks real movement speed and difficult terrain rules first so nobody teleports through walls or ignores mud and rubble.

---

## How your AI GM uses the Living World behind the scenes

Think of Elthoria's living world simulator as an **always-consistent GM campaign binder** that tracks what happens off-screen while your party is busy adventuring.

You don't have to manage spreadsheets or track twenty factions by hand. Your AI GM queries and updates the living world automatically whenever you ask about rumors, travel, politics, or downtime.

### What the living world keeps track of for you

- **Big-picture realm shifts:** Wars, trade blockades, grain/supply shortages, settlement unrest, and faction alliances or collapse.
- **Ground-level physical continuity:** Individual locations and props — like a granary gate barred with iron chains after a raid, a burned tavern, or a broken bridge — so later scenes actually remember what happened there.
- **Relationships & factions:** Who trusts, fears, respects, suspects, or owes a favor to whom — and *why* that feeling changed.
- **Rumors (including distorted gossip):** What different NPCs actually heard, how much they believe it, and whether they're spreading truth, half-truths, or planted lies.
- **Ticking deadlines & delayed fallout:** Promises, ultimatums, and consequences that don't blow up immediately, but come back to haunt the party two or three weeks later.
- **Spoiler-aware visibility:** Elthoria separates what the party saw firsthand (**Direct**), what they heard in town (**Reports & Rumors**), subtle clues (**Traces**), and secret schemes (**Hidden**) — so your AI GM knows the secret plot without blurting it out to players.

### How time moves (nothing runs away behind your back)

Elthoria uses a **two-speed rhythm** designed around real tabletop play:

1. **Right now, during the session (Immediate truth):** The moment your party slays a corrupt captain, burns a supply wagon, or strikes a deal, your AI GM logs that event right away. Every scene for the rest of the night immediately reflects that truth — no dead NPCs magically reappearing two messages later.
2. **Between sessions or during travel (One week at a time):** Time **never** ticks forward while you're away from your computer. When your party spends a week riding north or resting in town, you tell your AI GM to advance the world by one week. Behind the scenes, factions execute their plans, delayed consequences mature, rumors travel down the road, and your AI GM hands you a clean weekly recap of what changed and which fresh hooks the party would realistically notice.

---

## Four GM superpowers you get from the Living World

### 1. Safe "What-If?" previews before players choose
Wondering how dramatically the region will react if the party exposes the Dockmasters Guild instead of taking their bribe? Ask your AI GM to **preview that choice**. Elthoria spins up an isolated test copy of your world, runs the ripple effects forward, and shows you what would happen — **without changing a single fact in your real campaign** until the players actually commit at the table.

### 2. Instant "Wait, why is that happening?" explanations
If a weekly recap says the Harbor Watch is suddenly arresting northern merchants and you want the exact backstory to tell your players, just ask *"Why are the Harbor Watch arresting merchants?"*. Your AI GM checks the simulator's causal trail and gives you the exact chain of past events, pressures, and rumors that triggered it.

### 3. Automatic canon fact-checking before narration
Before your AI GM delivers a big tavern rumor, noble proclamation, or session intro, it can check its draft against authoritative world facts so it never contradicts an established treaty, location status, or NPC death.

### 4. Turning a favorite NPC into an active off-screen actor
Did your players fall in love with (or make a bitter enemy of) a random dockside fence you improvised last session? Tell your AI GM to **promote that NPC into a living-world agent** with a goal and attitude toward the party. From then on, they pursue their own plans between weeks, build relationships, react to rumors, and show up naturally when their goals collide with the party.

---

## Plain-English GM prompt cheat sheet

Just talk naturally — here are practical examples of how to invoke these capabilities during prep or live play:

| Situation | What you can say to your AI GM | What happens behind the scenes |
| --- | --- | --- |
| **Starting a living campaign** | *"Create a living world linked to our frontier hex map and give me a quick GM overview of the main factions and tensions."* | Links the hex map to a new living-world simulation and summarizes the current week, season, realm stability, and active pressures. |
| **Players derail the plot mid-session** | *"Record that the party burned the Iron Wardens' supply wagon at Ashford Crossing tonight."* | Writes the event immediately so tonight's scenes reflect the charred wagon, and queues faction outrage, rumors, and delayed fallout for the next weekly tick. |
| **Overland travel & downtime** | *"Plan the party's two-week trek from Ashford to Highspire, then advance one week and tell me what they hear on the road."* | Moves the party along the hex route, advances the world by one week, and returns visibility-filtered road rumors, traces, and fresh story hooks. |
| **Prepping next week's hooks** | *"Show me the top player-safe story leads available right now, and preview what happens if the party sides with the smugglers."* | Pulls grounded, spoiler-safe story candidates from live pressures and runs a non-destructive counterfactual preview of the smuggler branch. |
| **Tracing a surprise twist** | *"Why does Warden Voss suddenly distrust the party? Trace the facts."* | Looks up the exact causal derivation, relationship shifts, and rumor trail behind Voss's change in attitude. |
| **Promoting a memorable NPC** | *"Promote Mara the Ferrywoman into an active world agent — she's friendly to the party and wants to break the guild toll monopoly."* | Registers Mara in the living world so she acts, hears rumors, and shifts local politics between sessions. |
| **Catching up at session start** | *"`/elthoria-recap` — give the players a spoiler-free recap of where we are and what rumors they've heard."* | Combines journal entries and player-visible world events while keeping hidden plots and GM secrets strictly locked away. |

---

## Putting it together: one real session arc

Here is how maps and the living world reinforce each other across two sessions without extra bookkeeping from you:

1. **Session 1 (On the Hex Map):** Your party travels from **Ashford Crossing** along the Old King Road. You ask your AI GM to link a roadside ambush grid to hex `(1,1)`. During the fight, the party torches a rival guild's grain wagon to escape.
2. **End of Session 1 (Immediate update):** You tell your AI GM to record the burned grain wagon and the escaped courier. Ashford's location state updates right away, and the courier's survival queues a delayed consequence.
3. **Between Sessions (Advancing 1 week):** Before Session 2, you ask your AI GM to advance the world one week. Behind the scenes, grain scarcity ticks up, a distorted rumor spreads (*"bandits hired by northern spies burned the food stores"*), the town gate gets barred at night, and a bounty deadline starts ticking.
4. **Session 2 (Back at the Table):** You ask for a player-safe recap and tavern rumors. When the party returns to Ashford Crossing, the town's north gate is physically barred, guards ask sharp questions grounded in what they actually heard, and if the party sneaks into the watchtower cellar, the tactical grid you linked to that hex is waiting with every door and trap intact.

---

## Ready to try it step by step?

- **[How NPCs, Villains & Your World Make Decisions](/gm/how-npcs-and-world-think)** — see how non-omniscient NPCs plan, weigh risks, find social brokers, and adapt when lies are debunked.
- **[Walkthrough 3: Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)** — hands-on tutorial for advancing weeks, previewing story branches, and tracing world facts.
- **[Walkthrough 4: Hex Crawls, Dungeons & Persisted Boards](/walkthroughs/maps-and-exploration)** — hands-on tutorial for generating hex maps, linking tactical grids, and editing live boards.
- **[Running Sessions: Combat, Stealth, Maps & Prep](/gm/running-sessions)** — quick tabletop playbook for live sessions.
- **[ANTLR Map DSLs & World Simulator Data Format](/concepts/antlr-and-world-sim-format)** *(Developer track)* — technical reference for the underlying grammars, `WorldSimState` JSON format, and weekly tick pipeline.

# Persistent History & How Player Choices Change the World

In most tabletop games — and almost all normal AI chats — history only exists if the GM remembers to write it down and manually invent consequences later. In Elthoria, **world history is persistent, cumulative, and causal**: broken rooms stay broken, people and factions change gradually from repeated evidence, rumors spread only through characters who actually heard them, and bold decisions create delayed aftershocks weeks later.

> [!TIP]
> **Looking for the Java systems, thresholds, event ledgers, and weekly graph archive schema?** Switch to the developer deep dive: **[Persistent History, Causal Propagation & Decision Impact](/concepts/persistent-history-and-causality)**.

---

## How persistent history works across a campaign

Elthoria keeps your world's memory alive across **six connected layers**, so small scenes and huge political arcs stay consistent months into a campaign:

| History layer | What stays permanent | Example from *Lanterns at Greywater* |
| --- | --- | --- |
| **1. Physical Rooms & Props** | Damaged doors, burned granaries, looted vaults, and scene aftermaths stay exactly how the party left them — untouched rooms never randomly drift while you're away | Smash the South Beacon's brass padlock in Week 4; return in Week 12 and the busted housing is still busted unless someone repaired it |
| **2. Slow, Earned Evolution (People, Factions & Towns)** | NPCs, guilds, noble houses, and settlements don't flip personality after one stray remark — repeated evidence builds up quietly until it earns a permanent change | One tense argument with Harbor Master Pell builds suspicion; three public confrontations permanently shift the Dockmasters' Guild from *cautious bureaucrats* to *defensive hardliners* |
| **3. Week-by-Week Chronicle & Event Log** | Every major choice, death, treaty, rumor, and matured crisis is stamped with the exact week, location, and participants | Ask *"Give me the Greywater Reach chronology from Week 1 to Week 8"* anytime |
| **4. Time-Capsule Weekly Snapshots** | Each completed week preserves a read-only snapshot of who trusted whom, who allied with whom, and which rumors circulated *back then* | Ask *"Who controlled the harbor factions back in Week 2 compared to today?"* without changing live state |
| **5. World-Level Turning Points** | Only truly public, high-impact scenes rewrite the realm's overarching prose history (open breaches, public treaties, fallen landmarks) | A quiet alley scuffle stays local; exposing a guild conspiracy in the open harbor hall enters realm history |
| **6. Campaign Journal & Lorebooks** | Your own session notes and keyword-triggered setting entries sit beside the simulation ledger for spoiler-free `/elthoria-recap` summaries | Every player promise and discovered clue stays crisp between sessions |

---

## How one character decision ripples through the world

Trace what happens when Rowan makes a real choice at the table — say, **killing the Tide-Stalker Smuggler on the pier and publicly accusing the Dockmasters' Guild at the tavern**:

```text
  TABLE DECISION (Tonight's Session — Week 4)
  Rowan kills the smuggler & exposes the Guild's brass key in public
        │
        ├──► 1. RIGHT NOW (Five minutes later in the same session)
        │       • The smuggler is permanently dead in the living world.
        │       • The pier room records the fight's aftermath.
        │       • Every NPC you talk to tonight can already react to the local truth —
        │         without waiting for a weekly tick.
        │
        ├──► 2. WHEN THE WEEK TURNS (Week 5)
        │       • Rumors sprout in Greywater Harbor (some accurate, some distorted)
        │         and spread only to people connected to witnesses.
        │       • Harbor Master Pell's fear & suspicion shift; his guild gains
        │         desperation and opens counter-plans.
        │       • Evidence builds in the Guild's profile & the town's mood.
        │
        ├──► 3. WEEKS LATER (Weeks 6–8 — Delayed Aftershocks)
        │       • A scheduled retaliation or inquiry matures: tariffs spike,
        │         a rival merchant house moves in, or the Harbor Watch audits the docks.
        │       • If two unresolved crises overlap (e.g., guild scandal + autumn
        │         convoy shortage), they escalate into a compound harbor crisis!
        │
        └──► 4. REALM FEEDBACK (Weeks 8+)
                • Severe guild/faction fallout bubbles upward to provincial
                  legitimacy and trade — which then trickles back down as higher
                  grain prices, tighter patrols, and fresh quest hooks across the coast!
```

### Two speeds of consequences (why it feels natural)

1. **Immediate local truth:** When a hero kills an NPC, burns a warehouse, or loses a party member, Elthoria records the *local fact* right away — so NPCs in the next scene don't act as if a dead villain is still alive.
2. **Weekly world reaction:** The wider ripple — grief, faction succession, spreading rumors, economic pressure, and retaliatory schemes — unfolds cleanly when you advance the week (and **never** behind your back while the app is closed).

---

## What kinds of decisions move the needle?

Characters don't only change the world by swinging swords. Elthoria responds to **every style of tabletop play**:

- **Heroic & civic choices:** Helping commoners, funding famine relief, protecting threatened targets, or fortifying the party's home base raises party reputation and lowers regional unrest (at real cost to your party's wealth or attention).
- **Social & investigative choices:** Visiting allies, hosting gatherings, attending court audiences, investigating rumors, or exposing lies shifts personal trust/affinity/obligation vectors and can **debunk false rumors** across the social graph (causing downstream suspicions that depended *only* on that lie to collapse cleanly).
- **Aggressive or covert choices:** Confronting rivals, planting or suppressing rumors, bribing officials, or assassinating faction heads triggers faster hostility, higher scandal/attention, and delayed retaliation weeks later.
- **Inaction is also a choice:** Ignoring an active crisis or letting a week pass while traveling lets factions keep pursuing their own goals and deadlines without waiting for the party to arrive.

---

## Practical GM prompts for working with history & choices

| What you want to do | What to ask your AI GM |
| --- | --- |
| **Report a big freeform table event** | *"Report to the living world that Rowan publicly exposed the Dockmasters' Guild's brass key at the Salt-Lantern Tavern."* |
| **Preview consequences safely ("what-if?")** | *"Run a safe what-if preview of committing the 'Confront the Guild' story candidate — don't lock it in yet."* |
| **Commit or decline a story branch** | *"The party took the bribe instead — commit that story choice and decline the public confrontation."* |
| **Read the world's timeline** | *"Show me the Greywater Reach chronology and major event log across the past 6 weeks."* |
| **Look back at an earlier week** | *"Query our Week 2 historical world graph: who was allied with the Dockmasters' Guild before the beacon went dark?"* |
| **Trace why a surprise twist happened** | *"Why did the Harbor Watch suddenly arrest Harbor Master Pell this week? Trace the exact causal facts."* |
| **Give players a spoiler-free recap** | *"`/elthoria-recap`"* |

---

## Next steps

- **[How an Elthoria World Works](/gm/how-a-world-works)** — tour the six connected layers of a living world
- **[How NPCs, Villains & Your World Make Decisions](/gm/how-npcs-and-world-think)** — how non-omniscient NPCs and factions plan around what they believe
- **[Parties & NPC Conversations](/gm/party-and-npcs)** — how party casualties, reputation, and dialogue turning points feed straight into world history
- **[Walkthrough 3: Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)** — try safe what-if previews, weekly advancement, and causal explanations hands-on

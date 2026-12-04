# How an Elthoria World Works

An Elthoria campaign world isn't a wall of static lore text — it is a **connected ecosystem** built in layers, from kingdoms and trade routes all the way down to a barred granary door and the tavern keeper's personal grudge.

When something changes in one layer (a drought hits the northern plains, or your party burns a guild warehouse), the effects ripple both **downward** (famine raises town unrest and drives NPCs to desperate measures) and **upward** (an NPC's scandal drags down their noble house and destabilizes the crown).

> [!TIP]
> **Looking for the Java entity schemas, propagation loops, and exact `[0, 1]` state vectors?** Switch over to **[Living World Architecture & Entity Hierarchy](/concepts/world-architecture)** on the Developer side.

---

## The six layers of a living world

```text
  1. REALMS & ECONOMY        Kingdoms, wars, treasury, debt, 12-good markets (grain to mana crystals)
           │  ▲
           ▼  │  downward pressure / upward fallout
  2. REGIONS & HEXES         Provinces tied to hex map coordinates, climate, harvests, law & unrest
           │  ▲
           ▼  │
  3. TOWNS & PHYSICAL PLACES Settlements (ports, forts, villages) → nested rooms & props (barred gates)
           │  ▲
           ▼  │
  4. FACTIONS & HOUSES       Guilds, temples, spy rings, noble houses — and your party's own base
           │  ▲
           ▼  │
  5. PERSISTENT CAST & PARTY Active NPCs with traits, needs, skills, memories, goals & relationships
           │  ▲
           ▼  │
  6. LORE, RUMORS & SECRETS  Relics, deities, circulating gossip (with distortion), and hidden secrets
```

---

## 1. Realms, Wars & the Economy (the big picture)

At the top sits one or more **kingdoms (polities)** plus a continent-wide economy:

- **Realm health:** Stability, crown legitimacy, treasury, debt, food stockpiles, military strength, corruption, noble loyalty, commoner support, temple backing, succession pressure, war exhaustion, and collapse risk.
- **Markets & shortages:** Twelve real commodities circulate across the realm — **grain, livestock, fish, timber, iron, silver, stone, cloth, medicine, mana crystals, luxury goods, and books**. When war or banditry breaks trade routes, scarcity spikes and prices climb where your players are shopping.
- **Active wars & continental crises:** Ongoing wars, famine, plague, refugee flows, and magical catastrophes apply steady pressure across every region underneath.

---

## 2. Regions, Hexes & Settlements (the geography)

Each kingdom divides into **regions** anchored directly to coordinates on your **overland hex map**:

- **Regions** track terrain, climate, harvest quality, devastation, local food/medicine/luxury supply and prices, law & order, safety, unrest, fear, gossip heat, and refugee flow.
- **Settlements** live inside regions and on specific hexes — from **Villages** and **Frontier Hamlets** to **Market Towns, Port Cities, Fortress Towns, Temple Towns, Mining Towns, Academy Districts, Mage Enclaves,** and **Capital Wards**. Each tracks development, guilds, temples, road/market access, wages, security, and unrest.
- **Nested physical locations & props:** Inside a settlement, Elthoria tracks the exact places where scenes happen (a harbor ward → a dockside tavern → a back room) along with physical objects inside them — **fixtures, props, hazards, resources, thresholds/gates, vehicles, remains, and signs**. If a gate gets barred or a granary burns during a session, that physical condition stays true in future weeks.

---

## 3. Factions, Noble Houses & Your Party Base

Organizations turn big-picture pressures into human conflict:

- **Factions** (royal courts, merchant guilds, temples, military orders, criminal networks, spy rings, academies, mage towers, noble houses) each have a head NPC, territory, power, wealth, influence, legitimacy, spy reach, morale, corruption, agenda priorities, and a **party perception** tracking how the organization views your players.
- **Noble Houses & Households** track estate wealth, debt, court access, scandal exposure, servant loyalty, food reserves, marriage/military obligations, and active covert schemes. **Your party's own home base or patron household** is modeled here too, so debt, reputation, and rival schemes can hit close to home.
- **Collapse states:** Kingdoms, factions, and houses can slide toward real institutional collapse if debt, scandal, or war go unchecked — giving your campaign dramatic, earned stakes.

---

## 4. Persistent Cast, Relics, Rumors & Secrets

Populating those places and factions are:

- **Persistent NPCs** who carry full traits, needs, skills, reputations, relationships, goals, and personal life histories across months of play (see **[How Persistent NPCs Work](/gm/persistent-npcs)**).
- **Lore Objects** — named artifacts, deities, and cultural touchstones with current holders and rival claimants, so a stolen relic actually changes who has leverage over whom.
- **Rumors & Secrets** — claims circulating through the social network with truth values, distortion, and per-NPC beliefs, alongside closely guarded secrets whose leaks spark blackmail, purges, and counter-espionage.

---

## 5. How time moves (and how you stay in control)

You can start a world either **procedurally seeded** from a hex map (populating kingdoms, regions, factions, houses, and NPCs automatically) or as a **blank canvas** where you add your own towns, factions, and cast piece by piece.

Either way, **time never advances behind your back**:

- **Live at the table:** Player-caused events (an NPC killed, a town damaged, a faction betrayed) take effect immediately so tonight's scenes stay consistent.
- **One week at a time:** When you ask your AI GM to advance a week during travel or downtime, the world processes one clean seasonal tick (Spring → Summer → Autumn → Winter), cascades macro pressures down to towns and NPCs, lets factions and NPCs execute plans, spreads rumors, matures delayed consequences, stages background scenes, and hands you a spoiler-aware weekly recap.

---

## Where to go next

- **[How Persistent NPCs Work](/gm/persistent-npcs)** — what attributes every NPC carries, how side characters grow into recurring allies or villains, and how deaths and personal milestones stick.
- **[How NPCs, Villains & Your World Make Decisions](/gm/how-npcs-and-world-think)** — how non-omniscient NPCs weigh risks, navigate social bridges, and react when lies are debunked.
- **[How Your AI GM Uses Maps & the Living World](/gm/maps-and-living-world)** — plain-English prompts for running hex maps, tactical grids, and living-world sessions.
- **[Living World Architecture & Entity Hierarchy](/concepts/world-architecture)** *(Developer track)* — complete entity schemas, numeric vectors, and propagation architecture.

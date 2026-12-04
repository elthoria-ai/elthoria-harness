# Random Tables, Fate Oracle & Generators

Even the best AI Game Master tends to fall into ruts when improvising — reusing the same misty taverns, convenient rescues, and predictable plot twists. Elthoria solves that by giving your table **real, deterministic random tables and a percentile Fate Oracle**, so weather, encounters, rumors, NPC quirks, and solo twists are rolled fairly rather than invented to please the prompt.

> [!TIP]
> **Looking for exact MCP tool schemas and JSON payloads?** Jump to **[Dice, Oracle & Random Tables (Developer Reference)](/roleplay-tools/dice-oracle-and-tables)**.

---

## The five kinds of tables in Elthoria

| Table type | What it is for | Where it comes from |
| --- | --- | --- |
| **1. Built-In Improvisation Tables** | Sensory atmosphere, terrain texture, sounds, NPC traits, creature behaviors, and full exploration bundles | Ships built in with **original, neutral examples** (never proprietary third-party datasets) |
| **2. Custom Weighted Tables** | Your own weather, tavern rumors, regional encounters, treasure drops, or downtime tables | Created in plain English at the table and saved permanently to your local Elthoria workspace |
| **3. The Percentile Fate Oracle** | Answering uncertain yes/no questions in solo play or off-rail sandboxes, with automatic random-event twists | Built-in 9-tier odds × 1–9 Chaos Factor chart (`elthoria-oracle`), linked to your living world |
| **4. Living-World Oracle Tables** | Binding custom tables directly into your campaign's simulated world so regional themes shape ongoing events | Injected from your custom tables into a campaign's living world simulation |
| **5. PDF-Imported Roll Tables** | Turning encounter or loot tables from rulebooks and homebrew PDFs you own into live rollable tables | Extracted, validated, reviewed, and imported through the guarded **`/elthoria-content`** workflow |

---

## 1. Built-in improvisation & exploration generators

When the party kicks open a door you didn't prep — or sails into an unplanned cove — you can roll multiple tables at once without slowing down play:

- **Descriptor & sensory tables:** Roll on built-in neutral tables like terrain descriptors, ambient sounds, character appearance, and creature behavior.
- **Batch rolling:** Combine several built-in tables **and** your own custom tables in a single request (*"Roll terrain, sounds, and our Greywater Harbor Weather table"*).
- **One-shot exploration bundles:** Ask for a full exploration set to get a location hook, sensory atmosphere, NPC traits, creature behavior, and optional custom-table rolls in one step.

---

## 2. Custom weighted tables (your own campaign tables)

You can build permanent weighted tables for any region, faction, or theme simply by describing them to your GM:

> *"Create a custom table called **Greywater Harbor Weather** with weights: 20 Clear crisp dusk, 60 Thick harbor fog, and 20 Gale-force squall. Then roll on it."*

- **Exact weights, not uniform guesses:** A row with weight `60` is three times as likely as a row with weight `20`, selected deterministically by Elthoria's weighted roller rather than an LLM picking its favorite line.
- **Safe to roll anytime:** Rolling a custom table inspects and returns the rolled entry without mutating characters, HP, or world state until you decide how to narrate the consequence.
- **Reusable across sessions:** Your saved tables stay in your local database so you can roll them again months later — or combine them with built-in tables in batch rolls.

---

## 3. The Percentile Fate Oracle & Random Events

For solo play, co-op GM-less play, or moments when even the GM wants to be surprised (*"Did the dockmasters bribe the watch captain?"*), Elthoria includes a clean percentile Fate Oracle:

- **Nine odds tiers:** *Impossible*, *Nearly Impossible*, *Very Unlikely*, *Unlikely*, *50/50*, *Likely*, *Very Likely*, *Nearly Certain*, and *Certain*.
- **1–9 Chaos Factor:** Ties directly to your living world's live Chaos Factor (higher chaos makes "yes" answers and unexpected twists more frequent; lower chaos keeps the world calmer and steadier).
- **Four nuanced outcomes:** Every roll resolves to **Exceptional Yes**, **Yes**, **No**, or **Exceptional No** so answers naturally push scenes forward instead of dead-ending.
- **Doubles-triggered Random Events:** Rolling doubles (`11`, `22`, `33`, … up to your current Chaos Factor) automatically flags a **Random Event**, which you can pair with neutral **Event Focus** and **Action / Subject Meaning** rolls to spark a fresh twist.
- **Optional canon logging:** When running a living world simulation, you can commit confirmed oracle rulings directly into world history so future recaps and world checks remember what was decided.

> [!NOTE]
> **Attribution — Mythic Game Master Emulator:** The percentile Fate Chart, 1–9 Chaos Factor, and doubles-triggered Random Event paradigm are inspired by the **Mythic Game Master Emulator (Mythic GME)** by **Tana Pigeon / [Word Mill Games ↗](https://www.wordmillgames.com/)**. Elthoria implements this workflow with its own original, neutral built-in tables and is an independent project not affiliated with or endorsed by Word Mill Games.

---

## 4. Importing roll tables from your own PDFs (`/elthoria-content`)

Own a Pathfinder 1e homebrew supplement or adventure PDF packed with encounter tables? Use **`/elthoria-content`** to bring those tables into live play safely:

1. **Register your PDF privately** outside shared player search.
2. **Inspect & extract** the exact table pages through an explicit extraction plan.
3. **Validate & review** every row before accepting — Elthoria checks die ranges and endpoints deterministically (for example, remembering that a **`2d6` table has a bell-curve probability**, not a flat range width) and never silently invents missing entries.
4. **Publish & import** accepted `player_safe` Pathfinder 1e roll tables atomically into your live table roller catalog so you can roll them mid-session alongside your other custom tables.

> [!NOTE]
> **Keep GM-only tables private.** Only reviewed `player_safe` roll tables enter shared retrieval and the playable roll-table catalog; GM-only plot spoilers stay safely separated in private `data/content/`.

---

## Quick cheat sheet: which table should I use?

| Situation at the table | Best fit | What to ask your GM |
| --- | --- | --- |
| *"I need quick atmosphere for an unmapped alley or forest clearing"* | **Built-in generators** | *"Generate an exploration bundle with sensory details and a quick NPC trait"* |
| *"I want consistent regional weather or harbor rumors every session"* | **Custom weighted table** | *"Create a weighted table for Greywater Weather and roll it"* |
| *"Does the ferryman recognize the party's crest? Let fate decide."* | **Fate Oracle** | *"Ask the Fate Oracle (Likely odds) if the ferryman recognizes the sigil"* |
| *"A random event triggered — what's the twist?"* | **Event & Meaning tables** | *"Roll a random event and an action/subject meaning pair"* |
| *"I want to roll on the encounter table on page 14 of my Pathfinder 1e PDF"* | **Content Workbench (`/elthoria-content`)** | Run `/elthoria-content` to extract, review, and import the roll table |

---

## Next steps

- **[Walkthrough 3: Living World, Oracle & Custom Tables](/walkthroughs/living-world-and-oracle)** — hands-on session creating a weighted table, rolling `fate_check`, and advancing the living world
- **[Walkthrough 5: Rulebooks, Lorebooks & Content Workbench](/walkthroughs/lore-and-content-workbench)** — step-by-step PDF roll-table extraction, validation, and catalog import
- **[Dice, Oracle & Random Tables (Developer MCP Reference)](/roleplay-tools/dice-oracle-and-tables)** — exact tool names (`create_table`, `add_table_entry`, `roll_custom_table`, `bulk_roll_tables`, `fate_check`, `roll_random_event`) and JSON examples

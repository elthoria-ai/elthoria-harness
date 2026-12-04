# Walkthrough 4: Hex Crawls, Dungeons & Persisted Boards

In this walkthrough you will generate an overland coastal hex map for **Greywater Reach**, enrich a frontier hex with rumors and points of interest, edit hex terrain safely right in the **`Hex board`** panel of `elthoria web`, generate and link a procedural dungeon map to that hex, and keep both live boards open beside your AI GM chat.

*(For the full picture of how hex regions, tactical grids, and the living world fit together, see **[Maps, Hexes & Living Worlds](/gm/maps-and-living-world)**.)*

---

## Step 1: Generate an overland hex campaign map

Ask your AI GM to generate and save the regional hex crawl for **Lanterns at Greywater**:

> *"Generate a 12×10 overland hex map called **Greywater Coast Hex Crawl** (seed 4207) with coastline, rivers, settlements, roads, factions, points of interest, and encounter tables, and save it to our campaign."*

**Or in the Elthoria Game UI:** Open **Studio → Maps** (`/studio/maps`) to generate, browse, and organize your campaign's hex maps visually.

Now open the **`Hex board`** tab in `elthoria web`'s side Play Panels drawer to see the saved overland map immediately.

---

## Step 2: Enrich a specific frontier hex

Pick a coastal hex — say `(4, 6)` — and ask your AI GM to inspect what the generator placed there and customize it into a memorable adventure site:

> *"Inspect hex `(4, 6)` on the Greywater Coast Hex Crawl, then update it to be **Sunken Beacon Ruins** — a moderate-danger ruin described as half-submerged basalt lighthouse foundations exposed only at low tide, and mark it explored."*

Updating a hex's name, danger level, description, or explored flag keeps all linked tactical maps and terrain intact.

---

## Step 3: Edit hex terrain safely on the live Hex board

Suppose a sudden storm surge floods the shoals around hex `(4, 6)` into coastal swamp. You can make that GM terrain edit right in **`elthoria web`** — or ask your AI GM in chat.

### Option A — Directly in `elthoria web` (**Hex board** panel)
1. Click the **`Hex board`** tab in the side Play Panels drawer.
2. Notice the map starts **read-only** so accidental clicks never rewrite geography.
3. Check **`Enable GM hex terrain edits (opt-in; never auto-commit)`**.
4. Enter **`Coordinate`**: `4,6` and **`Terrain`**: `swamp` (or click the hex directly).
5. Click **`GM: apply terrain edit`**.

### Option B — In AI GM chat
> *"Storm surge flooded hex `(4, 6)` on Greywater Coast Hex Crawl — change its terrain to swamp and confirm the updated board."*

> [!NOTE]
> **GM edits vs. party travel:** Changing terrain on the Hex board is a **GM world edit**, separate from rules-checked party overland travel. Every edit is revision-checked behind the scenes so two edits can never silently overwrite each other.

---

## Step 4: Generate a procedural dungeon & link it to the hex

When the party reaches the **Sunken Beacon Ruins** at hex `(4, 6)`, you can either ask for quick encounter proposals or generate a full multi-room procedural dungeon:

### Option A — Ask for tailored encounter proposals
> *"Give me three tailored tactical encounter proposals for hex `(4, 6)` (**Sunken Beacon Ruins**) on the Greywater Coast Hex Crawl."*

### Option B — Generate, customize, and link a procedural dungeon
> *"Generate a 24×18 coastal ruin procedural dungeon with 6 rooms for the Sunken Beacon vaults and show me the map layout."*

Want to tweak a corridor before saving? Describe the edit in plain English:

> *"Turn the narrow passage at `(8, 5)` and `(9, 5)` into a flooded water trench, save the dungeon map, and link it to hex `(4, 6)` on the Greywater Coast Hex Crawl."*

**Or in the Elthoria Game UI:** Open **Grid Generator** (`/grid-generator`) or **Studio → Maps** (`/studio/maps`) to paint terrain tiles, place doors/water/traps, save the battle grid, and attach it to a hex visually.

Now whenever the party travels back to hex `(4, 6)`, the Sunken Beacon dungeon grid is ready as its linked tactical encounter map.

---

## Step 5: View live boards side-by-side while you play

In **`elthoria web`**, click **`All panels`** in the side Play Panels drawer (or switch between **`Tactical board`**, **`Hex board`**, and **`World inspection`**) to keep your maps and world state visible right next to your AI GM chat.

- **One workspace, one database:** `elthoria web` automatically connects to your active Elthoria campaign runtime — you never need to launch a second server or copy files between windows.
- **GM privacy:** Keep the **Tactical board** panel on your GM display whenever hidden enemies, traps, or secret doors are active on the map.
- **Want to verify the live board anytime in terminal chat?** Just ask your AI GM: *"Show me the current tactical board and party dashboard."*

---

## Next step

Ready to add keyword-triggered Lorebooks, index your own player-safe campaign guides, and import encounter tables from your own PDFs with step-by-step approval? Continue to **[Walkthrough 5: Rulebooks, Lorebooks & Content Workbench](/walkthroughs/lore-and-content-workbench)**.

package ai.elthoria.rules;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Canonical Pathfinder 1e spells-per-day lookup tables for all 11 core classes.
 *
 * <p>Tables are sourced from the Pathfinder 1e SRD (System Reference Document) and cover
 * character levels 1–20. Use {@link #getSpellSlotsPerDay(String, int, int)} for base slots,
 * {@link #getBonusSpellSlots(int, int)} for ability-score bonus slots, and
 * {@link #getTotalSlots(String, int, int, int)} for the combined total.</p>
 *
 * <p>Special slot values:</p>
 * <ul>
 *   <li>{@code -1} ({@link #CANNOT_CAST}) — the class cannot cast spells of that level at that class level.</li>
 *   <li>{@code -2} ({@link #AT_WILL}) — the class casts those spells at will (unlimited), used for
 *       Sorcerer cantrips (0th-level spells).</li>
 * </ul>
 *
 * <p>Non-casting classes (Barbarian, Fighter, Rogue, Monk) are represented with all-{@code -1}
 * tables and will always return {@code -1}.</p>
 */
@Component
@Slf4j
public class SpellSlotsTable {

    /** Sentinel: class cannot cast spells of this level at this class level. */
    public static final int CANNOT_CAST = -1;

    /** Sentinel: class casts these spells at will (unlimited uses per day). */
    public static final int AT_WILL = -2;

    // -------------------------------------------------------------------------
    // Internal table storage
    // -------------------------------------------------------------------------

    /**
     * Master map from canonical class name (lowercase) to a 2-D int array.
     *
     * <p>Dimensions: {@code [classLevel - 1][spellLevel]}, i.e. index 0 = class level 1,
     * index 1 = class level 2, … index 19 = class level 20.</p>
     *
     * <p>The spell-level axis always spans 0–9 (10 columns) for uniformity. Classes that
     * don't reach spell level 9 (Bard, Paladin, Ranger) have {@link #CANNOT_CAST} in the
     * columns beyond their maximum.</p>
     */
    private static final Map<String, int[][]> TABLES = new HashMap<>();

    static {
        buildTables();
    }

    // =========================================================================
    // Public API
    // =========================================================================

    /**
     * Returns the base spell slots per day for the given class, class level, and spell level.
     *
     * @param className        canonical class name (case-insensitive), e.g. {@code "wizard"}
     * @param classLevel       character level in the class, 1–20
     * @param spellLevel       spell level, 0–9
     * @return number of base spell slots, {@link #CANNOT_CAST} (-1) if the class cannot cast
     *         spells of that level at that class level, or {@link #AT_WILL} (-2) for at-will
     *         spells (Sorcerer cantrips).
     */
    public int getSpellSlotsPerDay(String className, int classLevel, int spellLevel) {
        if (className == null) {
            log.warn("getSpellSlotsPerDay called with null className");
            return CANNOT_CAST;
        }
        int[][] table = TABLES.get(className.toLowerCase());
        if (table == null) {
            log.warn("Unknown class '{}' requested in SpellSlotsTable", className);
            return CANNOT_CAST;
        }
        if (classLevel < 1 || classLevel > 20) {
            log.warn("classLevel {} out of range [1,20] for class '{}'", classLevel, className);
            return CANNOT_CAST;
        }
        if (spellLevel < 0 || spellLevel > 9) {
            log.warn("spellLevel {} out of range [0,9]", spellLevel);
            return CANNOT_CAST;
        }
        return table[classLevel - 1][spellLevel];
    }

    /**
     * Returns the bonus spell slots granted by a high casting ability score.
     *
     * <p>Pathfinder 1e rule: a caster with an ability modifier of {@code M} gains bonus slots
     * for spell levels {@code 1} through {@code M} (inclusive). Specifically, for each spell
     * level {@code S} where {@code 1 ≤ S ≤ M}:</p>
     * <pre>
     *   bonus = 1 + (M - S) / 4   (integer division)
     * </pre>
     * <p>Cantrips (spell level 0) never receive bonus slots; this method always returns 0 for
     * {@code spellLevel == 0}.</p>
     *
     * @param abilityScore casting ability score (e.g. Intelligence for Wizard), 1–30+
     * @param spellLevel   spell level for which bonus slots are being calculated, 0–9
     * @return number of bonus spell slots, or 0 if no bonus applies
     */
    public int getBonusSpellSlots(int abilityScore, int spellLevel) {
        if (spellLevel == 0) {
            return 0; // Cantrips never receive bonus slots
        }
        int abilityMod = abilityModifier(abilityScore);
        if (abilityMod < spellLevel) {
            return 0;
        }
        return 1 + (abilityMod - spellLevel) / 4;
    }

    /**
     * Returns the total spell slots per day (base + ability-score bonus) for the given
     * combination of class, class level, spell level, and casting ability score.
     *
     * <p>If the class cannot cast spells of the requested level ({@link #CANNOT_CAST}), this
     * method returns {@link #CANNOT_CAST} regardless of the ability score. If the base slots
     * are {@link #AT_WILL}, the method returns {@link #AT_WILL} (at-will spells are not
     * capped by slots).</p>
     *
     * @param className          canonical class name (case-insensitive)
     * @param classLevel         character level in the class, 1–20
     * @param spellLevel         spell level, 0–9
     * @param castingAbilityScore the relevant ability score (Int, Wis, or Cha depending on class)
     * @return total spell slots per day, {@link #CANNOT_CAST}, or {@link #AT_WILL}
     */
    public int getTotalSlots(String className, int classLevel, int spellLevel, int castingAbilityScore) {
        int base = getSpellSlotsPerDay(className, classLevel, spellLevel);
        if (base == CANNOT_CAST || base == AT_WILL) {
            return base;
        }
        int bonus = getBonusSpellSlots(castingAbilityScore, spellLevel);
        return base + bonus;
    }

    // =========================================================================
    // Internal helpers
    // =========================================================================

    private static int abilityModifier(int score) {
        // Use floorDiv to correctly floor negative half-values (e.g. score 9 → -1, not 0).
        return Math.floorDiv(score - 10, 2);
    }

    // =========================================================================
    // Table construction
    // =========================================================================

    private static void buildTables() {

        // ------------------------------------------------------------------
        // Non-casting classes — all CANNOT_CAST
        // ------------------------------------------------------------------
        int[][] noCasting = buildNoCastingTable();
        TABLES.put("barbarian", noCasting);
        TABLES.put("fighter", noCasting);
        TABLES.put("rogue", noCasting);
        TABLES.put("monk", noCasting);

        // ------------------------------------------------------------------
        // WIZARD — full 9-level prepared arcane caster
        //
        // Columns: [0-cantrip, 1st, 2nd, 3rd, 4th, 5th, 6th, 7th, 8th, 9th]
        // "--" in the design spec = CANNOT_CAST (-1)
        // ------------------------------------------------------------------
        int[][] wizard = {
            /* Lvl  1 */ { 3, 1,-1,-1,-1,-1,-1,-1,-1,-1 },
            /* Lvl  2 */ { 4, 2,-1,-1,-1,-1,-1,-1,-1,-1 },
            /* Lvl  3 */ { 4, 2, 1,-1,-1,-1,-1,-1,-1,-1 },
            /* Lvl  4 */ { 4, 3, 2,-1,-1,-1,-1,-1,-1,-1 },
            /* Lvl  5 */ { 4, 3, 2, 1,-1,-1,-1,-1,-1,-1 },
            /* Lvl  6 */ { 4, 3, 3, 2,-1,-1,-1,-1,-1,-1 },
            /* Lvl  7 */ { 4, 4, 3, 2, 1,-1,-1,-1,-1,-1 },
            /* Lvl  8 */ { 4, 4, 3, 3, 2,-1,-1,-1,-1,-1 },
            /* Lvl  9 */ { 4, 4, 4, 3, 2, 1,-1,-1,-1,-1 },
            /* Lvl 10 */ { 4, 4, 4, 3, 3, 2,-1,-1,-1,-1 },
            /* Lvl 11 */ { 4, 4, 4, 4, 3, 2, 1,-1,-1,-1 },
            /* Lvl 12 */ { 4, 4, 4, 4, 3, 3, 2,-1,-1,-1 },
            /* Lvl 13 */ { 4, 4, 4, 4, 4, 3, 2, 1,-1,-1 },
            /* Lvl 14 */ { 4, 4, 4, 4, 4, 3, 3, 2,-1,-1 },
            /* Lvl 15 */ { 4, 4, 4, 4, 4, 4, 3, 2, 1,-1 },
            /* Lvl 16 */ { 4, 4, 4, 4, 4, 4, 3, 3, 2,-1 },
            /* Lvl 17 */ { 4, 4, 4, 4, 4, 4, 4, 3, 2, 1 },
            /* Lvl 18 */ { 4, 4, 4, 4, 4, 4, 4, 3, 3, 2 },
            /* Lvl 19 */ { 4, 4, 4, 4, 4, 4, 4, 4, 3, 3 },
            /* Lvl 20 */ { 4, 4, 4, 4, 4, 4, 4, 4, 4, 4 }
        };
        TABLES.put("wizard", wizard);

        // ------------------------------------------------------------------
        // CLERIC — full 9-level prepared divine caster (same table as Wizard)
        // ------------------------------------------------------------------
        int[][] cleric = deepCopy(wizard);
        TABLES.put("cleric", cleric);

        // ------------------------------------------------------------------
        // DRUID — full 9-level prepared divine caster (same table as Wizard)
        // ------------------------------------------------------------------
        int[][] druid = deepCopy(wizard);
        TABLES.put("druid", druid);

        // ------------------------------------------------------------------
        // SORCERER — full 9-level spontaneous arcane caster
        //
        // Cantrips are at-will (AT_WILL = -2).
        // Columns: [0-cantrip(at-will), 1st, 2nd, 3rd, 4th, 5th, 6th, 7th, 8th, 9th]
        // ------------------------------------------------------------------
        int W = AT_WILL; // shorthand for readability
        int X = CANNOT_CAST;
        int[][] sorcerer = {
            /* Lvl  1 */ { W, 3, X, X, X, X, X, X, X, X },
            /* Lvl  2 */ { W, 4, X, X, X, X, X, X, X, X },
            /* Lvl  3 */ { W, 5, X, X, X, X, X, X, X, X },
            /* Lvl  4 */ { W, 6, 3, X, X, X, X, X, X, X },
            /* Lvl  5 */ { W, 6, 4, X, X, X, X, X, X, X },
            /* Lvl  6 */ { W, 6, 5, 3, X, X, X, X, X, X },
            /* Lvl  7 */ { W, 6, 6, 4, X, X, X, X, X, X },
            /* Lvl  8 */ { W, 6, 6, 5, 3, X, X, X, X, X },
            /* Lvl  9 */ { W, 6, 6, 6, 4, X, X, X, X, X },
            /* Lvl 10 */ { W, 6, 6, 6, 5, 3, X, X, X, X },
            /* Lvl 11 */ { W, 6, 6, 6, 6, 4, X, X, X, X },
            /* Lvl 12 */ { W, 6, 6, 6, 6, 5, 3, X, X, X },
            /* Lvl 13 */ { W, 6, 6, 6, 6, 6, 4, X, X, X },
            /* Lvl 14 */ { W, 6, 6, 6, 6, 6, 5, 3, X, X },
            /* Lvl 15 */ { W, 6, 6, 6, 6, 6, 6, 4, X, X },
            /* Lvl 16 */ { W, 6, 6, 6, 6, 6, 6, 5, 3, X },
            /* Lvl 17 */ { W, 6, 6, 6, 6, 6, 6, 6, 4, X },
            /* Lvl 18 */ { W, 6, 6, 6, 6, 6, 6, 6, 5, 3 },
            /* Lvl 19 */ { W, 6, 6, 6, 6, 6, 6, 6, 6, 4 },
            /* Lvl 20 */ { W, 6, 6, 6, 6, 6, 6, 6, 6, 6 }
        };
        TABLES.put("sorcerer", sorcerer);

        // ------------------------------------------------------------------
        // BARD — 6-level spontaneous arcane/divine caster (spells 0–6 only)
        //
        // Columns: [0-cantrip, 1st, 2nd, 3rd, 4th, 5th, 6th, (7-9 unused=X)]
        // ------------------------------------------------------------------
        int[][] bard = {
            /* Lvl  1 */ { 1, X, X, X, X, X, X, X, X, X },
            /* Lvl  2 */ { 2, X, X, X, X, X, X, X, X, X },
            /* Lvl  3 */ { 3, X, X, X, X, X, X, X, X, X },
            /* Lvl  4 */ { 3, 1, X, X, X, X, X, X, X, X },
            /* Lvl  5 */ { 4, 2, X, X, X, X, X, X, X, X },
            /* Lvl  6 */ { 4, 3, X, X, X, X, X, X, X, X },
            /* Lvl  7 */ { 4, 3, 1, X, X, X, X, X, X, X },
            /* Lvl  8 */ { 4, 4, 2, X, X, X, X, X, X, X },
            /* Lvl  9 */ { 5, 4, 3, X, X, X, X, X, X, X },
            /* Lvl 10 */ { 5, 4, 3, 1, X, X, X, X, X, X },
            /* Lvl 11 */ { 5, 4, 4, 2, X, X, X, X, X, X },
            /* Lvl 12 */ { 5, 5, 4, 3, X, X, X, X, X, X },
            /* Lvl 13 */ { 5, 5, 4, 3, 1, X, X, X, X, X },
            /* Lvl 14 */ { 5, 5, 4, 4, 2, X, X, X, X, X },
            /* Lvl 15 */ { 5, 5, 5, 4, 3, X, X, X, X, X },
            /* Lvl 16 */ { 5, 5, 5, 4, 3, 1, X, X, X, X },
            /* Lvl 17 */ { 5, 5, 5, 4, 4, 2, X, X, X, X },
            /* Lvl 18 */ { 5, 5, 5, 5, 4, 3, X, X, X, X },
            /* Lvl 19 */ { 5, 5, 5, 5, 5, 4, X, X, X, X },
            /* Lvl 20 */ { 5, 5, 5, 5, 5, 5, X, X, X, X }
        };
        TABLES.put("bard", bard);

        // ------------------------------------------------------------------
        // PALADIN — 4-level half-caster prepared divine (spells 1–4, starts lvl 4)
        //
        // No cantrips. Columns: [0-cantrip(X), 1st, 2nd, 3rd, 4th, (5-9 unused=X)]
        // Levels 1–3 have no spells; levels 4–20 have spells 1–4.
        // ------------------------------------------------------------------
        int[][] paladin = {
            /* Lvl  1 */ { X, X, X, X, X, X, X, X, X, X },
            /* Lvl  2 */ { X, X, X, X, X, X, X, X, X, X },
            /* Lvl  3 */ { X, X, X, X, X, X, X, X, X, X },
            /* Lvl  4 */ { X, 1, X, X, X, X, X, X, X, X },
            /* Lvl  5 */ { X, 1, X, X, X, X, X, X, X, X },
            /* Lvl  6 */ { X, 1, X, X, X, X, X, X, X, X },
            /* Lvl  7 */ { X, 1, 1, X, X, X, X, X, X, X },
            /* Lvl  8 */ { X, 2, 1, X, X, X, X, X, X, X },
            /* Lvl  9 */ { X, 2, 1, X, X, X, X, X, X, X },
            /* Lvl 10 */ { X, 2, 1, 1, X, X, X, X, X, X },
            /* Lvl 11 */ { X, 3, 2, 1, X, X, X, X, X, X },
            /* Lvl 12 */ { X, 3, 2, 1, X, X, X, X, X, X },
            /* Lvl 13 */ { X, 3, 2, 1, 1, X, X, X, X, X },
            /* Lvl 14 */ { X, 3, 3, 2, 1, X, X, X, X, X },
            /* Lvl 15 */ { X, 4, 3, 2, 1, X, X, X, X, X },
            /* Lvl 16 */ { X, 4, 3, 2, 1, X, X, X, X, X },
            /* Lvl 17 */ { X, 4, 3, 3, 2, X, X, X, X, X },
            /* Lvl 18 */ { X, 4, 4, 3, 2, X, X, X, X, X },
            /* Lvl 19 */ { X, 4, 4, 3, 3, X, X, X, X, X },
            /* Lvl 20 */ { X, 4, 4, 4, 3, X, X, X, X, X }
        };
        TABLES.put("paladin", paladin);

        // ------------------------------------------------------------------
        // RANGER — 4-level half-caster prepared divine (same table as Paladin)
        // ------------------------------------------------------------------
        int[][] ranger = deepCopy(paladin);
        TABLES.put("ranger", ranger);
    }

    // -------------------------------------------------------------------------
    // Utility: build a 20-row × 10-column all-CANNOT_CAST table
    // -------------------------------------------------------------------------
    private static int[][] buildNoCastingTable() {
        int[][] table = new int[20][10];
        for (int i = 0; i < 20; i++) {
            for (int j = 0; j < 10; j++) {
                table[i][j] = CANNOT_CAST;
            }
        }
        return table;
    }

    // -------------------------------------------------------------------------
    // Utility: deep-copy a 2-D int array
    // -------------------------------------------------------------------------
    private static int[][] deepCopy(int[][] src) {
        int[][] copy = new int[src.length][];
        for (int i = 0; i < src.length; i++) {
            copy[i] = src[i].clone();
        }
        return copy;
    }
}

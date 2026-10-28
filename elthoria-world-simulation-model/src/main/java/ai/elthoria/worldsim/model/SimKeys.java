package ai.elthoria.worldsim.model;

import java.util.List;

/**
 * Canonical map keys for agent traits/needs/resources/skills and goods markets.
 * Traits/needs/resources/skills are stored as Map&lt;String,Double&gt; on SimAgent so
 * policy-search gene fitness can address them by name (mirrors the TS vectors).
 */
public final class SimKeys {

    private SimKeys() {
    }

    /** Agent traits (12), all [0,1]. */
    public static final List<String> TRAITS = List.of(
            "ambition", "cowardice", "cruelty", "curiosity", "discipline", "dutyBias",
            "empathy", "jealousy", "opportunism", "piety", "pride", "romanticism");

    /** Agent needs (9), all [0,1]. */
    public static final List<String> NEEDS = List.of(
            "affection", "autonomy", "certainty", "legitimacy", "revenge",
            "security", "status", "stress", "wealth");

    /** Agent resources (4), all [0,1]. */
    public static final List<String> RESOURCES = List.of(
            "information", "influence", "money", "reputation");

    /** Agent skills (10), all [0,1]. */
    public static final List<String> SKILLS = List.of(
            "charisma", "commerce", "divinePower", "etiquette", "intelligence",
            "magic", "politics", "resilience", "stealth", "swordplay");

    /** Kingdom goods market keys (12), verbatim from the source sim (types.ts:683-695). */
    public static final List<String> GOODS = List.of(
            "grain", "livestock", "fish", "timber", "iron", "silver",
            "stone", "cloth", "medicine", "manaCrystals", "luxuryGoods", "books");
}

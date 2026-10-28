package ai.elthoria.util;

/** Shared stealth values for runtime decisions and DTO projections. */
public final class StealthRules {
    public static final int MOVING_INVIS_BONUS = 20;
    public static final int STATIONARY_INVIS_BONUS = 40;
    public static final int INVISIBLE_MIN_DC = 20;
    public static final int INVISIBLE_MISS_CHANCE = 50;

    private StealthRules() {}

    public static boolean isInvisible(String visibility) {
        return "invisible".equals(visibility) || "greater_invis".equals(visibility);
    }

    public static int invisibilityModifier(String visibility, boolean moving) {
        return isInvisible(visibility) ? (moving ? MOVING_INVIS_BONUS : STATIONARY_INVIS_BONUS) : 0;
    }

    public static int detectionDC(String visibility, int stealthCheck) {
        // "detected" is a legacy whole-NPC state; it never proves ongoing invisibility.
        if ("visible".equals(visibility) || "detected".equals(visibility)) return 0;
        return isInvisible(visibility) ? Math.max(stealthCheck, INVISIBLE_MIN_DC) : stealthCheck;
    }

    public static int missChance(String visibility) {
        return isInvisible(visibility) ? INVISIBLE_MISS_CHANCE : 0;
    }
}

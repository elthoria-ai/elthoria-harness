package ai.elthoria.rules;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A single, ordinary physical NPC melee attack supported by the lethal HP path.
 * Parsing is deliberately strict: iterative bonuses, riders and special attacks
 * must be handled by a different resolution path rather than partially parsed.
 */
public record NpcMeleeProfile(int attackBonus, int damageDice, int damageSides,
                              int damageBonus, int criticalRange, int criticalMultiplier) {

    private static final Pattern ATTACK_BONUS = Pattern.compile("[+-]?[0-9]{1,4}");
    private static final Pattern DAMAGE = Pattern.compile("([0-9]{1,2})d([0-9]{1,4})([+-][0-9]{1,5})?");
    private static final Pattern CRITICAL = Pattern.compile("(?:(20|19-20|18-20)(?:/x([2-4]))?|x([2-4]))");

    public NpcMeleeProfile {
        requireRange("attack bonus", attackBonus, -1_000, 1_000);
        requireRange("damage dice", damageDice, 1, 20);
        requireRange("damage sides", damageSides, 2, 1_000);
        requireRange("damage bonus", damageBonus, -10_000, 10_000);
        requireRange("critical range", criticalRange, 18, 20);
        requireRange("critical multiplier", criticalMultiplier, 2, 4);
        if (damageDice + damageBonus < 1) {
            throw new IllegalArgumentException("Damage may require unsupported minimum nonlethal damage");
        }
    }

    public static NpcMeleeProfile parse(String attackBonus, String damage, String critical,
                                      String type, String special) {
        if (special != null && !special.isBlank()) {
            throw new IllegalArgumentException("Special melee attacks are not supported");
        }
        String physicalType = type == null ? "" : type.trim().toLowerCase(Locale.ROOT);
        if (!physicalType.isEmpty() && !physicalType.equals("bludgeoning")
                && !physicalType.equals("piercing") && !physicalType.equals("slashing")
                && !physicalType.equals("melee")) {
            throw new IllegalArgumentException("Only ordinary physical melee damage is supported");
        }

        String scalarBonus = attackBonus == null ? "" : attackBonus.trim();
        if (!ATTACK_BONUS.matcher(scalarBonus).matches()) {
            throw new IllegalArgumentException("Expected a single scalar attack bonus");
        }
        Matcher damageMatcher = DAMAGE.matcher(damage == null ? "" : damage.trim());
        if (!damageMatcher.matches()) {
            throw new IllegalArgumentException("Expected damage in NdS[+/-K] form");
        }

        int range = 20;
        int multiplier = 2;
        String criticalValue = critical == null ? "" : critical.trim();
        if (!criticalValue.isEmpty()) {
            Matcher criticalMatcher = CRITICAL.matcher(criticalValue);
            if (!criticalMatcher.matches()) {
                throw new IllegalArgumentException("Unsupported critical range or multiplier");
            }
            if (criticalMatcher.group(1) != null) {
                range = switch (criticalMatcher.group(1)) {
                    case "18-20" -> 18;
                    case "19-20" -> 19;
                    default -> 20;
                };
            }
            String explicitMultiplier = criticalMatcher.group(2) != null
                    ? criticalMatcher.group(2) : criticalMatcher.group(3);
            if (explicitMultiplier != null) {
                multiplier = Integer.parseInt(explicitMultiplier);
            }
        }

        return new NpcMeleeProfile(Integer.parseInt(scalarBonus),
                Integer.parseInt(damageMatcher.group(1)), Integer.parseInt(damageMatcher.group(2)),
                damageMatcher.group(3) == null ? 0 : Integer.parseInt(damageMatcher.group(3)),
                range, multiplier);
    }

    private static void requireRange(String name, int value, int minimum, int maximum) {
        if (value < minimum || value > maximum) {
            throw new IllegalArgumentException(name + " must be between " + minimum + " and " + maximum);
        }
    }
}

package ai.elthoria.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A fully accounted-for routine of ordinary physical melee strikes.
 * The source is mandatory: persisted definitions alone cannot establish that an
 * import retained every iterative bonus, damage term or critical multiplier.
 */
public record NpcMeleeRoutine(List<Strike> strikes) {

    private static final int MAX_TEXT_LENGTH = 2_000;
    private static final int MAX_STRIKES = 20;
    private static final String NAME_WORD = "[A-Za-z]++(?:[-'][A-Za-z]++)*+";
    private static final String NAME = NAME_WORD + "(?: " + NAME_WORD + ")*+";
    private static final String BONUS = "[+-]?[0-9]{1,4}";
    private static final String BONUSES = BONUS + "(?:/" + BONUS + "){0,19}";
    private static final Pattern BONUS_LIST = Pattern.compile(BONUSES);
    private static final Pattern COUNTED_NAME = Pattern.compile("(?:([0-9]{1,2}) )?(" + NAME + ")");
    private static final Pattern RESERVED_NAME_WORD = Pattern.compile("\\b(?:and|or|plus)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern GROUP = Pattern.compile(
            "(?<name>(?:[0-9]{1,2} )?" + NAME + ") (?<bonuses>" + BONUSES + ") \\("
                    + "(?<damage>[0-9]{1,2}d[0-9]{1,4}(?:[+-][0-9]{1,5})?)"
                    + "(?:/(?<critical>(?:20|19-20|18-20)(?:/x[2-4])?|x[2-4]))?\\)");
    private static final Pattern SEPARATOR = Pattern.compile("(?: and |, and |, ?)");

    public NpcMeleeRoutine {
        if (strikes == null || strikes.isEmpty() || strikes.size() > MAX_STRIKES) {
            throw new IllegalArgumentException("Expected between 1 and 20 melee strikes");
        }
        strikes = List.copyOf(strikes);
    }

    /** Optional critical, type and special fields follow NpcMeleeProfile's null/blank policy. */
    public record Definition(String name, String attackBonus, String damage,
                             String criticalRange, String type, String special) {
    }

    /** Names retain their spelling and plurality, but not a source multiplicity prefix. */
    public record Strike(String name, NpcMeleeProfile profile) {
        public Strike {
            requireText(name, "strike name");
            if (profile == null) {
                throw new IllegalArgumentException("A strike profile is required");
            }
        }
    }

    public static NpcMeleeRoutine parse(String raw, List<Definition> definitions) {
        requireText(raw, "raw melee source");
        if (definitions == null || definitions.isEmpty() || definitions.size() > MAX_STRIKES) {
            throw new IllegalArgumentException("Expected between 1 and 20 melee definitions");
        }
        // Bound every field before any regex matching or numeric parsing, including metadata
        // that the profile parser otherwise only trims or checks for blankness.
        for (Definition definition : definitions) {
            if (definition == null) {
                throw new IllegalArgumentException("Null melee definitions are not supported");
            }
            requireText(definition.name(), "definition name");
            requireText(definition.attackBonus(), "definition attack bonus");
            requireText(definition.damage(), "definition damage");
            requireBounded(definition.criticalRange(), "definition critical range");
            requireBounded(definition.type(), "definition type");
            requireBounded(definition.special(), "definition special");
        }

        List<Strike> strikes = new ArrayList<>();
        // JPA element collections can be bags. The retained raw source, not row iteration, owns order.
        List<Definition> unmatched = new ArrayList<>(definitions);
        Matcher group = GROUP.matcher(raw);
        Matcher separator = SEPARATOR.matcher(raw);
        int offset = 0;
        while (true) {
            group.region(offset, raw.length());
            if (!group.lookingAt() || unmatched.isEmpty()) {
                throw new IllegalArgumentException("Source must exactly account for the melee definitions");
            }
            CountedName rawName = parseName(group.group("name"));
            String[] rawBonuses = group.group("bonuses").split("/");
            if (rawName.count() > 1 && rawBonuses.length > 1) {
                throw new IllegalArgumentException("Iteratives cannot combine with multiplicity");
            }
            if (strikes.size() + rawName.count() * rawBonuses.length > MAX_STRIKES) {
                throw new IllegalArgumentException("A melee routine may contain at most 20 strikes");
            }
            List<NpcMeleeProfile> rawProfiles = new ArrayList<>();
            for (String bonus : rawBonuses) {
                rawProfiles.add(NpcMeleeProfile.parse(bonus, group.group("damage"), group.group("critical"), null, null));
            }
            int match = -1;
            for (int i = 0; i < unmatched.size(); i++) {
                Definition candidate = unmatched.get(i);
                if (matches(candidate, rawName, rawProfiles)) {
                    // Prefer an explicit count so a wildcard name remains available for later groups.
                    if (parseName(candidate.name()).explicitCount()) { match = i; break; }
                    if (match < 0) match = i;
                }
            }
            if (match < 0) throw new IllegalArgumentException("Source and stored melee profiles differ");
            unmatched.remove(match); // Consume exactly one definition per raw group, including duplicates.
            for (NpcMeleeProfile profile : rawProfiles) {
                for (int repetition = 0; repetition < rawName.count(); repetition++) {
                    strikes.add(new Strike(rawName.name(), profile));
                }
            }

            offset = group.end();
            if (offset == raw.length()) {
                break;
            }
            separator.region(offset, raw.length());
            if (!separator.lookingAt() || separator.end() == raw.length()) {
                throw new IllegalArgumentException("Unsupported text outside a melee group");
            }
            offset = separator.end();
        }
        if (!unmatched.isEmpty()) {
            throw new IllegalArgumentException("Every stored definition must occur in the source");
        }
        return new NpcMeleeRoutine(strikes);
    }

    private static boolean matches(Definition definition, CountedName rawName, List<NpcMeleeProfile> rawProfiles) {
        try {
            CountedName name = parseName(definition.name());
            if (!rawName.name().equals(name.name()) || (name.explicitCount() && rawName.count() != name.count())) return false;
            String bonuses = definition.attackBonus().trim();
            if (!BONUS_LIST.matcher(bonuses).matches()) return false;
            String[] parts = bonuses.split("/");
            if (parts.length != rawProfiles.size()) return false;
            for (int i = 0; i < parts.length; i++) {
                NpcMeleeProfile profile = NpcMeleeProfile.parse(parts[i], definition.damage(), definition.criticalRange(),
                        definition.type(), definition.special());
                if (!profile.equals(rawProfiles.get(i))) return false;
            }
            return true;
        } catch (IllegalArgumentException invalidDefinition) {
            return false; // It remains unmatched, so the whole routine fails before any caller can roll.
        }
    }

    private static CountedName parseName(String value) {
        Matcher matcher = COUNTED_NAME.matcher(value);
        if (!matcher.matches() || RESERVED_NAME_WORD.matcher(value).find()) {
            throw new IllegalArgumentException("Expected an ordinary melee name with an optional count");
        }
        int count = matcher.group(1) == null ? 1 : Integer.parseInt(matcher.group(1));
        if (count < 1 || count > MAX_STRIKES) {
            throw new IllegalArgumentException("Melee multiplicity must be between 1 and 20");
        }
        return new CountedName(matcher.group(2), count, matcher.group(1) != null);
    }

    private static void requireText(String value, String field) {
        requireBounded(value, field);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
    }

    private static void requireBounded(String value, String field) {
        if (value != null && value.length() > MAX_TEXT_LENGTH) {
            throw new IllegalArgumentException(field + " is too long");
        }
    }

    private record CountedName(String name, int count, boolean explicitCount) {
    }
}

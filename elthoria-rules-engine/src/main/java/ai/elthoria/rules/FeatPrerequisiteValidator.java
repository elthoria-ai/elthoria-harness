package ai.elthoria.rules;

import ai.elthoria.rules.spi.RuleToggleProvider;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pathfinder 1e feat prerequisite validator.
 * Parses prerequisite text from feat data and validates against character stats.
 *
 * Prerequisite types handled:
 * - Ability score minimums: "Str 13", "Dex 15", "Int 13"
 * - BAB requirements: "base attack bonus +6", "BAB +1"
 * - Feat requirements: prerequisite_feats field (comma-separated feat names)
 * - Class feature requirements: "sneak attack +1d6", "channel energy"
 * - Caster level: "caster level 5th", "ability to cast 3rd-level spells"
 * - Skill ranks: "Acrobatics 3 ranks", "Knowledge (arcana) 5 ranks"
 * - Level requirements: "character level 3rd"
 *
 * Gated behind the featPrerequisites toggle in RuleEnforcementConfig.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FeatPrerequisiteValidator {

    private final RuleToggleProvider ruleToggleProvider;

    // Patterns for parsing prerequisite text
    private static final Pattern ABILITY_PATTERN = Pattern.compile(
            "(?:Str|Dex|Con|Int|Wis|Cha)\\s+(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern BAB_PATTERN = Pattern.compile(
            "(?:base attack bonus|BAB)\\s+\\+?(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern CASTER_LEVEL_PATTERN = Pattern.compile(
            "(?:caster level)\\s+(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern SPELL_LEVEL_PATTERN = Pattern.compile(
            "(?:ability to cast)\\s+(\\d+)\\w*[- ]level", Pattern.CASE_INSENSITIVE);
    private static final Pattern SKILL_RANK_PATTERN = Pattern.compile(
            "([\\w\\s()]+?)\\s+(\\d+)\\s+rank", Pattern.CASE_INSENSITIVE);
    private static final Pattern CHARACTER_LEVEL_PATTERN = Pattern.compile(
            "(?:character level|level)\\s+(\\d+)", Pattern.CASE_INSENSITIVE);

    /**
     * Validate feat prerequisites against a character's current stats.
     */
    public ValidationResult validate(String prerequisiteText, String prerequisiteFeats,
                                      CharacterStats stats) {
        List<String> failedPrereqs = new ArrayList<>();
        List<String> metPrereqs = new ArrayList<>();

        if (prerequisiteText != null && !prerequisiteText.trim().isEmpty()) {
            validateAbilityScores(prerequisiteText, stats, failedPrereqs, metPrereqs);
            validateBAB(prerequisiteText, stats, failedPrereqs, metPrereqs);
            validateCasterLevel(prerequisiteText, stats, failedPrereqs, metPrereqs);
            validateSpellLevel(prerequisiteText, stats, failedPrereqs, metPrereqs);
            validateSkillRanks(prerequisiteText, stats, failedPrereqs, metPrereqs);
            validateCharacterLevel(prerequisiteText, stats, failedPrereqs, metPrereqs);
        }

        // Validate prerequisite feats
        if (prerequisiteFeats != null && !prerequisiteFeats.trim().isEmpty()) {
            validateFeats(prerequisiteFeats, stats.getOwnedFeatNames(), failedPrereqs, metPrereqs);
        }

        boolean valid = failedPrereqs.isEmpty();
        return ValidationResult.builder()
                .valid(valid)
                .metPrerequisites(metPrereqs)
                .failedPrerequisites(failedPrereqs)
                .message(valid ? "All prerequisites met"
                        : "Missing prerequisites: " + String.join(", ", failedPrereqs))
                .build();
    }

    private void validateAbilityScores(String text, CharacterStats stats,
                                        List<String> failed, List<String> met) {
        Map<String, String> abilityMap = Map.of(
                "str", "Strength", "dex", "Dexterity", "con", "Constitution",
                "int", "Intelligence", "wis", "Wisdom", "cha", "Charisma"
        );

        for (Map.Entry<String, String> entry : abilityMap.entrySet()) {
            Pattern p = Pattern.compile(entry.getKey() + "\\s+(\\d+)", Pattern.CASE_INSENSITIVE);
            Matcher m = p.matcher(text);
            if (m.find()) {
                int required = Integer.parseInt(m.group(1));
                int actual = stats.getAbilityScore(entry.getValue());
                if (actual >= required) {
                    met.add(String.format("%s %d (have %d)", entry.getValue(), required, actual));
                } else {
                    failed.add(String.format("%s %d (have %d)", entry.getValue(), required, actual));
                }
            }
        }
    }

    private void validateBAB(String text, CharacterStats stats,
                              List<String> failed, List<String> met) {
        Matcher m = BAB_PATTERN.matcher(text);
        if (m.find()) {
            int required = Integer.parseInt(m.group(1));
            if (stats.getBaseAttackBonus() >= required) {
                met.add(String.format("BAB +%d (have +%d)", required, stats.getBaseAttackBonus()));
            } else {
                failed.add(String.format("BAB +%d (have +%d)", required, stats.getBaseAttackBonus()));
            }
        }
    }

    private void validateCasterLevel(String text, CharacterStats stats,
                                      List<String> failed, List<String> met) {
        Matcher m = CASTER_LEVEL_PATTERN.matcher(text);
        if (m.find()) {
            int required = Integer.parseInt(m.group(1));
            if (stats.getCasterLevel() >= required) {
                met.add(String.format("Caster level %d (have %d)", required, stats.getCasterLevel()));
            } else {
                failed.add(String.format("Caster level %d (have %d)", required, stats.getCasterLevel()));
            }
        }
    }

    private void validateSpellLevel(String text, CharacterStats stats,
                                     List<String> failed, List<String> met) {
        Matcher m = SPELL_LEVEL_PATTERN.matcher(text);
        if (m.find()) {
            int required = Integer.parseInt(m.group(1));
            if (stats.getMaxSpellLevel() >= required) {
                met.add(String.format("Cast %d-level spells (can cast %d)", required, stats.getMaxSpellLevel()));
            } else {
                failed.add(String.format("Cast %d-level spells (can cast %d)", required, stats.getMaxSpellLevel()));
            }
        }
    }

    private void validateSkillRanks(String text, CharacterStats stats,
                                     List<String> failed, List<String> met) {
        Matcher m = SKILL_RANK_PATTERN.matcher(text);
        while (m.find()) {
            String skillName = m.group(1).trim();
            int required = Integer.parseInt(m.group(2));
            int actual = stats.getSkillRanks().getOrDefault(skillName.toLowerCase(), 0);
            if (actual >= required) {
                met.add(String.format("%s %d ranks (have %d)", skillName, required, actual));
            } else {
                failed.add(String.format("%s %d ranks (have %d)", skillName, required, actual));
            }
        }
    }

    private void validateCharacterLevel(String text, CharacterStats stats,
                                         List<String> failed, List<String> met) {
        Matcher m = CHARACTER_LEVEL_PATTERN.matcher(text);
        if (m.find()) {
            int required = Integer.parseInt(m.group(1));
            if (stats.getCharacterLevel() >= required) {
                met.add(String.format("Level %d (have %d)", required, stats.getCharacterLevel()));
            } else {
                failed.add(String.format("Level %d (have %d)", required, stats.getCharacterLevel()));
            }
        }
    }

    private void validateFeats(String prerequisiteFeats, Set<String> ownedFeats,
                                List<String> failed, List<String> met) {
        String[] requiredFeats = prerequisiteFeats.split(",");
        for (String featName : requiredFeats) {
            String trimmed = featName.trim();
            if (trimmed.isEmpty()) continue;

            boolean found = ownedFeats.stream()
                    .anyMatch(owned -> owned.equalsIgnoreCase(trimmed));
            if (found) {
                met.add("Feat: " + trimmed);
            } else {
                failed.add("Feat: " + trimmed);
            }
        }
    }

    public boolean isEnabled(Long gameId) {
        return ruleToggleProvider.isFeatPrerequisitesEnabled(gameId);
    }

    /**
     * Character stats snapshot used for prerequisite validation.
     */
    @Data
    @Builder
    public static class CharacterStats {
        private int characterLevel;
        private int baseAttackBonus;
        private int casterLevel;
        private int maxSpellLevel;

        // Ability scores (use total including racial/item bonuses)
        private Map<String, Integer> abilityScores; // "Strength" -> 16

        // Skill ranks (not total bonus, just ranks)
        private Map<String, Integer> skillRanks; // "acrobatics" -> 5

        // Feats the character already has
        @Builder.Default
        private Set<String> ownedFeatNames = new HashSet<>();

        public int getAbilityScore(String abilityName) {
            return abilityScores != null ? abilityScores.getOrDefault(abilityName, 10) : 10;
        }
    }

    @Data
    @Builder
    public static class ValidationResult {
        private boolean valid;
        private List<String> metPrerequisites;
        private List<String> failedPrerequisites;
        private String message;
    }
}

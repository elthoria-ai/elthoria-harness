package ai.elthoria.contenttooling.csv;

import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.*;
import ai.elthoria.models.csv.CSVFeat;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
public class FeatTransformer {
    // Common patterns for bonus detection in text
    private static final Pattern BONUS_PATTERN = Pattern.compile("(?i)(\\+|-)(\\d+)\\s+(\\w+)\\s+(?:bonus|penalty)\\s+(?:to|on)\\s+([\\w\\s]+)");
    private static final Pattern ABILITY_BONUS_PATTERN = Pattern.compile("(?i)(strength|dexterity|constitution|intelligence|wisdom|charisma)\\s+(?:bonus|modifier)");
    private static final Pattern SAVE_BONUS_PATTERN = Pattern.compile("(?i)(\\+|-)(\\d+)\\s+(?:on|to)\\s+(fortitude|reflex|will)\\s+saves?");
    private static final Pattern SKILL_BONUS_PATTERN = Pattern.compile("(?i)(\\+|-)(\\d+)\\s+(?:on|to)\\s+([\\w\\s]+)\\s+(?:checks?|skill)");

    public Feat transform(CSVFeat csvFeat) {
        try {
            Feat feat = Feat.builder()
                    .id(csvFeat.getId())
                    .name(csvFeat.getName())
                    .type(determineFeatType(csvFeat.getType()))
                    .description(csvFeat.getDescription())
                    .prerequisites(csvFeat.getPrerequisites())
                    .prerequisiteFeats(csvFeat.getPrerequisiteFeats())
                    .benefit(csvFeat.getBenefit())
                    .normal(csvFeat.getNormal())
                    .special(csvFeat.getSpecial())
                    .source(csvFeat.getSource())
                    .fulltext(csvFeat.getFulltext())
                    .teamwork(csvFeat.getTeamwork() == 1)
                    .critical(csvFeat.getCritical() == 1)
                    .grit(csvFeat.getGrit() == 1)
                    .style(csvFeat.getStyle() == 1)
                    .performance(csvFeat.getPerformance() == 1)
                    .racial(csvFeat.getRacial() == 1)
                    .companionFamiliar(csvFeat.getCompanionFamiliar() == 1)
                    .raceName(csvFeat.getRaceName())
                    .note(csvFeat.getNote())
                    .goal(csvFeat.getGoal())
                    .completionBenefit(csvFeat.getCompletionBenefit())
                    .multiples(csvFeat.getMultiples() == 1)
                    .suggestedTraits(csvFeat.getSuggestedTraits())
                    .prerequisiteSkills(csvFeat.getPrerequisiteSkills())
                    .panache(csvFeat.getPanache() == 1)
                    .betrayal(csvFeat.getBetrayal() == 1)
                    .targeting(csvFeat.getTargeting() == 1)
                    .esoteric(csvFeat.getEsoteric() == 1)
                    .stare(csvFeat.getStare() == 1)
                    .weaponMastery(csvFeat.getWeaponMastery() == 1)
                    .itemMastery(csvFeat.getItemMastery() == 1)
                    .armorMastery(csvFeat.getArmorMastery() == 1)
                    .shieldMastery(csvFeat.getShieldMastery() == 1)
                    .bloodHex(csvFeat.getBloodHex() == 1)
                    .trick(csvFeat.getTrick() == 1)
                    .bonuses(new HashSet<>())
                    .build();

            // Extract bonuses from text descriptions
            extractBonuses(feat);

            return feat;
        } catch (Exception e) {
            log.error("Error transforming feat: {} - {}", csvFeat.getName(), e.getMessage());
            throw new FeatTransformationException("Failed to transform feat: " + csvFeat.getName(), e);
        }
    }

    private Feat.FeatType determineFeatType(String type) {
        if (type == null) {
            return Feat.FeatType.GENERAL;
        }

        switch (type.toUpperCase()) {
            case "COMBAT":
                return Feat.FeatType.COMBAT;
            case "SKILL":
                return Feat.FeatType.SKILL;
            case "MAGIC":
                return Feat.FeatType.MAGIC;
            case "UTILITY":
                return Feat.FeatType.UTILITY;
            default:
                return Feat.FeatType.GENERAL;
        }
    }

    private void extractBonuses(Feat feat) {
        // Combine all text fields that might contain bonus information
        String[] textFields = {
                feat.getBenefit(),
                feat.getSpecial(),
                feat.getCompletionBenefit(),
                feat.getDescription()
        };

        for (String text : textFields) {
            if (text == null || text.isEmpty()) continue;

            // Extract standard bonuses
            extractStandardBonuses(feat, text);

            // Extract save bonuses
            extractSaveBonuses(feat, text);

            // Extract skill bonuses
            extractSkillBonuses(feat, text);

            // Extract special case bonuses
            extractSpecialCaseBonuses(feat, text);
        }
    }

    private void extractStandardBonuses(Feat feat, String text) {
        Matcher matcher = BONUS_PATTERN.matcher(text);
        while (matcher.find()) {
            String sign = matcher.group(1);
            int amount = Integer.parseInt(matcher.group(2)) * (sign.equals("-") ? -1 : 1);
            String bonusType = matcher.group(3).toUpperCase();
            String target = matcher.group(4).toUpperCase();

            UnifiedBonusType bonusTypeEnum = mapToBonusType(bonusType, target);
            if (bonusTypeEnum != UnifiedBonusType.NONE) {
                feat.addBonus(UnifiedBonus.builder()
                        .bonusType(bonusTypeEnum)
                        .amount(amount)
                        .source(BonusSourceType.FEAT)
                        .feat(feat)
                        .build());
            }
        }
    }

    private void extractSaveBonuses(Feat feat, String text) {
        Matcher matcher = SAVE_BONUS_PATTERN.matcher(text);
        while (matcher.find()) {
            String sign = matcher.group(1);
            int amount = Integer.parseInt(matcher.group(2)) * (sign.equals("-") ? -1 : 1);
            String saveType = matcher.group(3).toUpperCase();

            UnifiedBonusType bonusType;
            switch (saveType) {
                case "FORTITUDE":
                    bonusType = UnifiedBonusType.FORTITUDE_SAVE;
                    break;
                case "REFLEX":
                    bonusType = UnifiedBonusType.REFLEX_SAVE;
                    break;
                case "WILL":
                    bonusType = UnifiedBonusType.WILL_SAVE;
                    break;
                default:
                    continue;
            }

            feat.addBonus(UnifiedBonus.builder()
                    .bonusType(bonusType)
                    .amount(amount)
                    .source(BonusSourceType.FEAT)
                    .feat(feat)
                    .build());
        }
    }

    private void extractSkillBonuses(Feat feat, String text) {
        Matcher matcher = SKILL_BONUS_PATTERN.matcher(text);
        while (matcher.find()) {
            String sign = matcher.group(1);
            int amount = Integer.parseInt(matcher.group(2)) * (sign.equals("-") ? -1 : 1);
            String skillName = matcher.group(3).trim().toUpperCase();

            // TODO: Map skill names to appropriate bonus types
            // This would need a comprehensive mapping of skill names to bonus types
            // For now, we'll log it for future implementation
            log.info("Found skill bonus for {} of amount {}", skillName, amount);
        }
    }

    private void extractSpecialCaseBonuses(Feat feat, String text) {
        // Extract weapon-specific bonuses
        if (feat.isWeaponMastery()) {
            if (text.toLowerCase().contains("attack")) {
                feat.addBonus(UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ATTACK)
                        .amount(1)
                        .source(BonusSourceType.FEAT)
                        .feat(feat)
                        .build());
            }
            if (text.toLowerCase().contains("damage")) {
                feat.addBonus(UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.DAMAGE_BONUS)
                        .amount(2)
                        .source(BonusSourceType.FEAT)
                        .feat(feat)
                        .build());
            }
        }

        // Combat maneuver bonuses
        if (text.toLowerCase().contains("combat maneuver")) {
            if (text.toLowerCase().contains("disarm")) {
                feat.addBonus(UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.DISARM)
                        .amount(2)
                        .source(BonusSourceType.FEAT)
                        .feat(feat)
                        .build());
            }
            // Add other combat maneuver checks as needed
        }

        // Handle specific cases based on feat name
        switch (feat.getName().toUpperCase()) {
            case "WEAPON FOCUS":
                feat.addBonus(UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ATTACK)
                        .amount(1)
                        .source(BonusSourceType.FEAT)
                        .feat(feat)
                        .build());
                break;
            case "WEAPON SPECIALIZATION":
                feat.addBonus(UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.DAMAGE_BONUS)
                        .amount(2)
                        .source(BonusSourceType.FEAT)
                        .feat(feat)
                        .build());
                break;
            // Add more specific feat cases as needed
        }
    }

    private UnifiedBonusType mapToBonusType(String bonusType, String target) {
        // This would need to be expanded based on your game's specific bonus types
        switch (bonusType) {
            case "DODGE":
                return UnifiedBonusType.DODGE;
            case "ARMOR":
                return UnifiedBonusType.ARMOR;
            case "NATURAL":
                return UnifiedBonusType.NATURAL;
            case "ATTACK":
                return UnifiedBonusType.ATTACK;
            case "DAMAGE":
                return UnifiedBonusType.DAMAGE_BONUS;
            // Add more mappings as needed
            default:
                log.warn("Unknown bonus type: {} for target: {}", bonusType, target);
                return UnifiedBonusType.NONE;
        }
    }

    public static class FeatTransformationException extends RuntimeException {
        public FeatTransformationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
package ai.elthoria.rules;

import ai.elthoria.rules.spi.RuleToggleProvider;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Pathfinder 1e metamagic feat engine.
 * Computes adjusted spell levels and modified slot consumption when metamagic feats are applied.
 *
 * Gated behind the metamagic toggle in RuleEnforcementConfig.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MetamagicEngine {

    private final RuleToggleProvider ruleToggleProvider;

    /**
     * All standard PF1e metamagic feats with their spell level adjustments.
     */
    public enum MetamagicFeat {
        EMPOWER("Empower Spell", 2, "All variable numeric effects increased by half"),
        ENLARGE("Enlarge Spell", 1, "Double spell's range"),
        EXTEND("Extend Spell", 1, "Double spell's duration"),
        HEIGHTEN("Heighten Spell", 0, "Cast spell as a higher-level spell (variable adjustment)"),
        MAXIMIZE("Maximize Spell", 3, "All variable numeric effects maximized"),
        QUICKEN("Quicken Spell", 4, "Cast as a swift action"),
        SILENT("Silent Spell", 1, "Cast without verbal component"),
        STILL("Still Spell", 1, "Cast without somatic component"),
        WIDEN("Widen Spell", 3, "Double spell's area"),
        BOUNCING("Bouncing Spell", 1, "If spell fails to affect target, redirect to new target next round"),
        DAZING("Dazing Spell", 3, "Targets that take damage are dazed for rounds equal to spell level"),
        DISRUPTIVE("Disruptive Spell", 1, "Target must make concentration check to cast spells for 1 round"),
        ECTOPLASMIC("Ectoplasmic Spell", 1, "Spell can affect incorporeal and ethereal creatures"),
        ELEMENTAL("Elemental Spell", 1, "Change spell's energy type (acid, cold, electricity, fire)"),
        FOCUSED("Focused Spell", 1, "+2 to DC for one target of a multi-target spell"),
        INTENSIFIED("Intensified Spell", 1, "Increase maximum damage dice by 5 levels"),
        LINGERING("Lingering Spell", 1, "Instantaneous area effect persists at half effect for 1 round"),
        MERCIFUL("Merciful Spell", 0, "Spell deals nonlethal damage instead of lethal"),
        PERSISTENT("Persistent Spell", 2, "Targets that save must save again on their next turn"),
        REACH("Reach Spell", 1, "Increase spell's range by one step (touch -> close -> medium -> long)"),
        SELECTIVE("Selective Spell", 1, "Exclude CHA mod targets from area spell"),
        SICKENING("Sickening Spell", 2, "Targets that take damage are sickened for rounds equal to spell level"),
        THUNDERING("Thundering Spell", 2, "Targets that take damage are deafened for rounds equal to spell level"),
        TOPPLING("Toppling Spell", 1, "Force spells can trip targets");

        private final String name;
        private final int levelAdjustment;
        private final String description;

        MetamagicFeat(String name, int levelAdjustment, String description) {
            this.name = name;
            this.levelAdjustment = levelAdjustment;
            this.description = description;
        }

        public String getDisplayName() { return name; }
        public int getLevelAdjustment() { return levelAdjustment; }
        public String getDescription() { return description; }
    }

    /**
     * Calculate the effective spell level after applying metamagic feats.
     * For Heighten, pass the desired heightened level as heightenToLevel.
     */
    public MetamagicResult calculateAdjustedSpell(int baseSpellLevel,
                                                   List<MetamagicFeat> appliedFeats,
                                                   int heightenToLevel) {
        int totalAdjustment = 0;
        List<String> appliedEffects = new ArrayList<>();

        for (MetamagicFeat feat : appliedFeats) {
            if (feat == MetamagicFeat.HEIGHTEN) {
                int heightenAdjust = Math.max(0, heightenToLevel - baseSpellLevel);
                totalAdjustment += heightenAdjust;
                appliedEffects.add(String.format("%s (+%d)", feat.getDisplayName(), heightenAdjust));
            } else {
                totalAdjustment += feat.getLevelAdjustment();
                if (feat.getLevelAdjustment() > 0) {
                    appliedEffects.add(String.format("%s (+%d)", feat.getDisplayName(), feat.getLevelAdjustment()));
                } else {
                    appliedEffects.add(feat.getDisplayName());
                }
            }
        }

        int adjustedLevel = baseSpellLevel + totalAdjustment;
        boolean valid = adjustedLevel <= 9; // Max spell level is 9

        return MetamagicResult.builder()
                .baseSpellLevel(baseSpellLevel)
                .totalLevelAdjustment(totalAdjustment)
                .adjustedSpellLevel(adjustedLevel)
                .requiredSlotLevel(adjustedLevel)
                .valid(valid)
                .appliedEffects(appliedEffects)
                .errorMessage(valid ? null : String.format(
                        "Adjusted spell level %d exceeds maximum of 9 (base %d + %d adjustment)",
                        adjustedLevel, baseSpellLevel, totalAdjustment))
                .build();
    }

    /**
     * Check if a caster has a slot available for a metamagicked spell.
     * For prepared casters: need a slot of the adjusted level.
     * For spontaneous casters: use higher slot but casting time increases to full-round action.
     */
    public SlotCheckResult checkSlotAvailability(int adjustedLevel, boolean isSpontaneous,
                                                  Map<Integer, Integer> availableSlots) {
        boolean hasSlot = availableSlots.getOrDefault(adjustedLevel, 0) > 0;

        String note = null;
        if (isSpontaneous && adjustedLevel > 0) {
            note = "Spontaneous metamagic: casting time increases to full-round action (or 1 round longer if already full-round)";
        }

        return SlotCheckResult.builder()
                .requiredSlotLevel(adjustedLevel)
                .slotAvailable(hasSlot)
                .slotsRemaining(availableSlots.getOrDefault(adjustedLevel, 0))
                .isSpontaneous(isSpontaneous)
                .note(note)
                .build();
    }

    /**
     * Get a list of all available metamagic feats with their descriptions.
     */
    public List<MetamagicFeatInfo> getAllMetamagicFeats() {
        List<MetamagicFeatInfo> feats = new ArrayList<>();
        for (MetamagicFeat feat : MetamagicFeat.values()) {
            feats.add(MetamagicFeatInfo.builder()
                    .name(feat.getDisplayName())
                    .key(feat.name())
                    .levelAdjustment(feat.getLevelAdjustment())
                    .description(feat.getDescription())
                    .build());
        }
        return feats;
    }

    public boolean isEnabled(Long gameId) {
        return ruleToggleProvider.isMetamagicEnabled(gameId);
    }

    @Data
    @Builder
    public static class MetamagicResult {
        private int baseSpellLevel;
        private int totalLevelAdjustment;
        private int adjustedSpellLevel;
        private int requiredSlotLevel;
        private boolean valid;
        private List<String> appliedEffects;
        private String errorMessage;
    }

    @Data
    @Builder
    public static class SlotCheckResult {
        private int requiredSlotLevel;
        private boolean slotAvailable;
        private int slotsRemaining;
        private boolean isSpontaneous;
        private String note;
    }

    @Data
    @Builder
    public static class MetamagicFeatInfo {
        private String name;
        private String key;
        private int levelAdjustment;
        private String description;
    }
}

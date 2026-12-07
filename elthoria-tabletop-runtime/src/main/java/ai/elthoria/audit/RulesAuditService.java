package ai.elthoria.audit;

import ai.elthoria.models.*;
import ai.elthoria.models.bonusapplication.UnifiedBonusApplication;
import ai.elthoria.models.items.SavingThrowProgression;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.repositories.CharacterSkillRepository;
import ai.elthoria.services.CharacterService;
import ai.elthoria.util.RPGClassUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class RulesAuditService {

    @Autowired
    private CharacterService characterService;

    @Autowired
    private CharacterRepository characterRepository;

    @Autowired
    private CharacterSkillRepository characterSkillRepository;

    /**
     * Run a full Pathfinder 1e rules audit on a single character.
     */
    @Transactional(readOnly = true)
    public RulesAuditResultDTO auditCharacter(Long characterId) {
        RPGCharacter character = characterService.getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));
        return runAudit(character);
    }

    /**
     * Run a rules audit on all characters in a game.
     */
    @Transactional(readOnly = true)
    public List<RulesAuditResultDTO> auditGame(Long gameId) {
        List<RPGCharacter> characters = characterService.getAllCharactersByGameId(gameId);
        return characters.stream()
                .map(this::runAudit)
                .collect(Collectors.toList());
    }

    /**
     * Auto-repair safe data integrity issues and return fresh audit results.
     * Only repairs mechanical issues: negative ranks clamped to 0, over-level ranks clamped to level.
     */
    @Transactional
    public RulesAuditResultDTO repairCharacter(Long characterId) {
        RPGCharacter character = characterService.getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        int level = character.getLevel();

        if (character.getCharacterSkills() != null) {
            for (CharacterSkill skill : character.getCharacterSkills()) {
                boolean changed = false;

                if (skill.getRanks() < 0) {
                    skill.setRanks(0);
                    changed = true;
                }

                if (level > 0 && skill.getRanks() > level) {
                    skill.setRanks(level);
                    changed = true;
                }

                if (changed) {
                    characterSkillRepository.save(skill);
                }
            }
        }

        return runAudit(character);
    }

    // ── Core Audit Runner ──────────────────────────────────────────

    private RulesAuditResultDTO runAudit(RPGCharacter character) {
        List<AuditFinding> findings = new ArrayList<>();

        // ERROR checks (data integrity)
        checkMissingStatBlock(character, findings);
        checkAbilityScores(character, findings);
        checkNegativeSkillRanks(character, findings);
        checkSkillRanksPerSkillCap(character, findings);
        checkTotalSkillPoints(character, findings);
        checkDuplicateSkills(character, findings);

        // WARNING checks (rules violations)
        checkFeatCount(character, findings);
        checkBABCap(character, findings);
        checkSaveProgressions(character, findings);
        checkBonusStacking(character, findings);
        checkHitPoints(character, findings);

        // INFO checks (suggestions)
        checkUnspentSkillPoints(character, findings);
        checkClassSkillsUntrained(character, findings);

        String classDesc = character.getCharacterClasses() != null
                ? character.getCharacterClasses().stream()
                    .map(cc -> cc.getRpgClass().getName() + " " + cc.getLevel())
                    .collect(Collectors.joining(" / "))
                : "None";

        return RulesAuditResultDTO.fromFindings(
                character.getId(),
                character.getName(),
                character.getLevel(),
                classDesc,
                findings
        );
    }

    // ── ERROR Checks ───────────────────────────────────────────────

    private void checkMissingStatBlock(RPGCharacter character, List<AuditFinding> findings) {
        if (character.getStatBlock() == null) {
            findings.add(AuditFinding.error(FindingCategory.STATS, "MISSING_STAT_BLOCK",
                    "Character has no stat block",
                    "Ability scores, saves, and HP cannot be calculated without a stat block"));
        }
    }

    private void checkAbilityScores(RPGCharacter character, List<AuditFinding> findings) {
        if (character.getStatBlock() == null || character.getStatBlock().getAbilities() == null) {
            return;
        }

        for (AbilityType type : new AbilityType[]{
                AbilityType.STRENGTH, AbilityType.DEXTERITY, AbilityType.CONSTITUTION,
                AbilityType.INTELLIGENCE, AbilityType.WISDOM, AbilityType.CHARISMA}) {
            int score = character.getStatBlock().getAbilityScore(type);
            if (score <= 0) {
                AuditFinding finding = AuditFinding.error(FindingCategory.STATS, "INVALID_ABILITY_SCORE",
                        type.name() + " score is " + score,
                        "Ability scores must be greater than 0. A score of 0 means the character is incapacitated or dead.");
                finding.setSubjectName(type.name());
                findings.add(finding);
            }
        }
    }

    private void checkNegativeSkillRanks(RPGCharacter character, List<AuditFinding> findings) {
        if (character.getCharacterSkills() == null) return;

        for (CharacterSkill skill : character.getCharacterSkills()) {
            if (skill.getRanks() < 0) {
                AuditFinding finding = AuditFinding.error(FindingCategory.SKILLS, "NEGATIVE_SKILL_RANKS",
                        getSkillDisplayName(skill.getSkillType()) + " has " + skill.getRanks() + " ranks",
                        "Skill ranks cannot be negative");
                finding.setRepairAvailable(true);
                finding.setRepairDescription("Clamp ranks to 0");
                finding.setSubjectId(skill.getId());
                finding.setSubjectName(getSkillDisplayName(skill.getSkillType()));
                findings.add(finding);
            }
        }
    }

    private void checkSkillRanksPerSkillCap(RPGCharacter character, List<AuditFinding> findings) {
        if (character.getCharacterSkills() == null) return;

        int level = character.getLevel();
        if (level <= 0) return;

        for (CharacterSkill skill : character.getCharacterSkills()) {
            if (skill.getRanks() > level) {
                AuditFinding finding = AuditFinding.error(FindingCategory.SKILLS, "SKILL_RANKS_EXCEED_LEVEL",
                        getSkillDisplayName(skill.getSkillType()) + ": " + skill.getRanks() + " ranks exceeds character level " + level,
                        "PF1e rule: Max ranks per skill = character level");
                finding.setRepairAvailable(true);
                finding.setRepairDescription("Clamp ranks to " + level);
                finding.setSubjectId(skill.getId());
                finding.setSubjectName(getSkillDisplayName(skill.getSkillType()));
                findings.add(finding);
            }
        }
    }

    private void checkTotalSkillPoints(RPGCharacter character, List<AuditFinding> findings) {
        if (character.getCharacterSkills() == null || character.getCharacterClasses() == null) return;

        int available = calculateTotalSkillPoints(character);
        int spent = character.getCharacterSkills().stream()
                .mapToInt(CharacterSkill::getRanks)
                .sum();

        if (available > 0 && spent > available) {
            findings.add(AuditFinding.error(FindingCategory.SKILLS, "TOTAL_RANKS_EXCEED_AVAILABLE",
                    "Spent " + spent + " skill ranks but only " + available + " available",
                    "Total skill points = sum of (class base + INT mod, min 1) x class level for each class"));
        }
    }

    private void checkDuplicateSkills(RPGCharacter character, List<AuditFinding> findings) {
        if (character.getCharacterSkills() == null) return;

        Map<SkillType, Long> counts = character.getCharacterSkills().stream()
                .collect(Collectors.groupingBy(CharacterSkill::getSkillType, Collectors.counting()));

        counts.entrySet().stream()
                .filter(e -> e.getValue() > 1)
                .forEach(e -> findings.add(AuditFinding.error(FindingCategory.SKILLS, "DUPLICATE_SKILL_ENTRY",
                        getSkillDisplayName(e.getKey()) + " appears " + e.getValue() + " times",
                        "Each skill type should only appear once per character")));
    }

    // ── WARNING Checks ─────────────────────────────────────────────

    private void checkFeatCount(RPGCharacter character, List<AuditFinding> findings) {
        if (character.getCharacterFeats() == null) return;

        int level = character.getLevel();
        if (level <= 0) return;

        // PF1e: feats at levels 1, 3, 5, 7, 9, 11, 13, 15, 17, 19 (odd levels)
        int expectedBaseFeats = (level + 1) / 2;

        // Count actual feats (distinct feat IDs)
        long actualFeats = character.getCharacterFeats().stream()
                .map(cf -> cf.getFeat().getId())
                .distinct()
                .count();

        if (actualFeats > expectedBaseFeats) {
            findings.add(AuditFinding.warning(FindingCategory.FEATS, "EXCESS_FEATS",
                    "Character has " + actualFeats + " feats but PF1e grants " + expectedBaseFeats + " base feats at level " + level,
                    "Expected feats at odd levels: 1, 3, 5, 7... Note: bonus feats from class/race are not counted in base allotment"));
        }
    }

    private void checkBABCap(RPGCharacter character, List<AuditFinding> findings) {
        if (character.getCharacterClasses() == null || character.getCharacterClasses().isEmpty()) return;

        int bab = RPGClassUtils.calculateTotalBAB(character);
        if (bab > 20) {
            findings.add(AuditFinding.warning(FindingCategory.COMBAT, "BAB_EXCEEDS_CAP",
                    "Base Attack Bonus is +" + bab + ", PF1e cap is +20",
                    "BAB should not exceed +20 in standard PF1e play"));
        }
    }

    private void checkSaveProgressions(RPGCharacter character, List<AuditFinding> findings) {
        if (character.getStatBlock() == null || character.getCharacterClasses() == null
                || character.getCharacterClasses().isEmpty()) return;

        int expectedFort = 0, expectedRef = 0, expectedWill = 0;

        for (CharacterClass cc : character.getCharacterClasses()) {
            RPGClass rpgClass = cc.getRpgClass();
            int classLevel = cc.getLevel();

            expectedFort += calculateSaveBase(rpgClass.getFortitudeSaveProgression(), classLevel);
            expectedRef += calculateSaveBase(rpgClass.getReflexSaveProgression(), classLevel);
            expectedWill += calculateSaveBase(rpgClass.getWillSaveProgression(), classLevel);
        }

        StatBlock sb = character.getStatBlock();

        if (Math.abs(sb.getFortitudeSave() - expectedFort) > 1) {
            findings.add(AuditFinding.warning(FindingCategory.SAVES, "SAVE_BASE_MISMATCH",
                    "Fortitude base save is " + sb.getFortitudeSave() + ", expected " + expectedFort + " from class progression",
                    "GOOD: 2 + level/2, POOR: level/3"));
        }
        if (Math.abs(sb.getReflexSave() - expectedRef) > 1) {
            findings.add(AuditFinding.warning(FindingCategory.SAVES, "SAVE_BASE_MISMATCH",
                    "Reflex base save is " + sb.getReflexSave() + ", expected " + expectedRef + " from class progression",
                    "GOOD: 2 + level/2, POOR: level/3"));
        }
        if (Math.abs(sb.getWillSave() - expectedWill) > 1) {
            findings.add(AuditFinding.warning(FindingCategory.SAVES, "SAVE_BASE_MISMATCH",
                    "Will base save is " + sb.getWillSave() + ", expected " + expectedWill + " from class progression",
                    "GOOD: 2 + level/2, POOR: level/3"));
        }
    }

    private void checkBonusStacking(RPGCharacter character, List<AuditFinding> findings) {
        if (character.getStatBlock() == null || character.getStatBlock().getBonusApplications() == null) return;

        Map<String, List<UnifiedBonusApplication>> grouped = character.getStatBlock().getBonusApplications().stream()
                .filter(UnifiedBonusApplication::isActive)
                .filter(app -> app.getUnifiedBonus() != null)
                .collect(Collectors.groupingBy(app -> {
                    UnifiedBonus bonus = app.getUnifiedBonus();
                    BonusCategory category = BonusCategory.getCategory(
                            bonus.getDerivedReferenceBonusType(),
                            bonus.getBonusType());
                    return bonus.getBonusType().name() + "|" + category.name();
                }));

        for (Map.Entry<String, List<UnifiedBonusApplication>> entry : grouped.entrySet()) {
            List<UnifiedBonusApplication> apps = entry.getValue();
            if (apps.size() <= 1) continue;

            String[] parts = entry.getKey().split("\\|");
            String bonusTypeName = parts[0];
            String categoryName = parts.length > 1 ? parts[1] : "UNTYPED";

            try {
                BonusCategory category = BonusCategory.valueOf(categoryName);
                if (!category.isStackable()) {
                    findings.add(AuditFinding.warning(FindingCategory.BONUSES, "BONUS_STACKING_VIOLATION",
                            apps.size() + " active " + categoryName + " bonuses for " + bonusTypeName,
                            "Non-stackable bonus type: only the highest should apply. Sources: " +
                                    apps.stream()
                                            .map(a -> describeBonus(a.getUnifiedBonus()))
                                            .collect(Collectors.joining(", "))));
                }
            } catch (IllegalArgumentException ignored) {
                // Unknown category, skip
            }
        }
    }

    private void checkHitPoints(RPGCharacter character, List<AuditFinding> findings) {
        if (character.getStatBlock() == null) return;

        int level = character.getLevel();
        if (level <= 0) return;

        int storedHP = character.getStatBlock().getHitPoints();

        if (storedHP < level) {
            findings.add(AuditFinding.warning(FindingCategory.HP, "HP_TOO_LOW",
                    "Hit points base is " + storedHP + " for a level " + level + " character",
                    "Minimum expected: " + level + " (1 HP per level). Stored HP may be missing hit dice data."));
        }

        if (character.getStatBlock().getHitDice() != null && !character.getStatBlock().getHitDice().isEmpty()) {
            int maxPossible = character.getStatBlock().getHitDice().stream()
                    .filter(hd -> hd.getDice() != null && hd.getDice().getType() != null)
                    .mapToInt(hd -> hd.getAmount() * hd.getDice().getType().getSides())
                    .sum();
            if (maxPossible > 0 && storedHP > maxPossible) {
                findings.add(AuditFinding.warning(FindingCategory.HP, "HP_EXCEEDS_MAX",
                        "Hit points base is " + storedHP + " but max possible from hit dice is " + maxPossible,
                        "Hit points should not exceed the maximum possible from rolling all maximum values on hit dice"));
            }
        }
    }

    // ── INFO Checks ────────────────────────────────────────────────

    private void checkUnspentSkillPoints(RPGCharacter character, List<AuditFinding> findings) {
        if (character.getCharacterSkills() == null || character.getCharacterClasses() == null) return;

        int available = calculateTotalSkillPoints(character);
        int spent = character.getCharacterSkills().stream()
                .mapToInt(CharacterSkill::getRanks)
                .sum();

        int remaining = available - spent;
        if (remaining > 0) {
            findings.add(AuditFinding.info(FindingCategory.SKILLS, "UNSPENT_SKILL_POINTS",
                    remaining + " skill point" + (remaining != 1 ? "s" : "") + " remaining",
                    "Available: " + available + ", Spent: " + spent));
        }
    }

    private void checkClassSkillsUntrained(RPGCharacter character, List<AuditFinding> findings) {
        if (character.getCharacterClasses() == null || character.getCharacterSkills() == null) return;

        Set<SkillType> classSkills = character.getCharacterClasses().stream()
                .filter(cc -> cc.getRpgClass().getClassSkillTypes() != null)
                .flatMap(cc -> cc.getRpgClass().getClassSkillTypes().stream())
                .collect(Collectors.toSet());

        Set<SkillType> trainedSkills = character.getCharacterSkills().stream()
                .filter(s -> s.getRanks() > 0)
                .map(CharacterSkill::getSkillType)
                .collect(Collectors.toSet());

        Set<SkillType> untrained = classSkills.stream()
                .filter(sk -> !trainedSkills.contains(sk))
                .collect(Collectors.toSet());

        if (!untrained.isEmpty()) {
            String skillNames = untrained.stream()
                    .map(this::getSkillDisplayName)
                    .sorted()
                    .collect(Collectors.joining(", "));
            findings.add(AuditFinding.info(FindingCategory.SKILLS, "CLASS_SKILLS_UNTRAINED",
                    untrained.size() + " class skill" + (untrained.size() != 1 ? "s" : "") + " with 0 ranks",
                    "Untrained class skills miss the +3 class skill bonus: " + skillNames));
        }
    }

    // ── Utility Methods ────────────────────────────────────────────

    private int calculateTotalSkillPoints(RPGCharacter character) {
        int intMod = character.getStatBlock() != null ? character.getIntelligenceModifier() : 0;
        int total = 0;
        for (CharacterClass cc : character.getCharacterClasses()) {
            int base = cc.getRpgClass().getSkillPointsPerLevel();
            if (base == 0) {
                base = cc.getRpgClass().getSkillPoints();
            }
            if (base == 0) {
                base = 2;
            }
            int perLevel = Math.max(base + intMod, 1);
            total += perLevel * cc.getLevel();
        }

        if (character.getRace() != null && character.getRace().getBonusSkillPointsPerLevel() > 0) {
            total += character.getRace().getBonusSkillPointsPerLevel() * character.getLevel();
        }

        return total;
    }

    private int calculateSaveBase(SavingThrowProgression progression, int level) {
        if (progression == null) return 0;
        switch (progression) {
            case GOOD:
                return 2 + (level / 2);
            case POOR:
                return level / 3;
            default:
                return 0;
        }
    }

    private String getSkillDisplayName(SkillType skillType) {
        if (skillType == null) return "Unknown";
        String name = skillType.name();
        if (name.startsWith("KNOWLEDGE_")) {
            String sub = name.substring("KNOWLEDGE_".length());
            return "Knowledge (" + capitalize(sub) + ")";
        }
        return Arrays.stream(name.split("_"))
                .map(this::capitalize)
                .collect(Collectors.joining(" "));
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1).toLowerCase();
    }

    private String describeBonus(UnifiedBonus bonus) {
        if (bonus == null) return "unknown";
        String source;
        if (bonus.getFeat() != null) source = "Feat: " + bonus.getFeat().getName();
        else if (bonus.getItem() != null) source = "Item: " + bonus.getItem().getName();
        else if (bonus.getBuff() != null) source = "Buff: " + bonus.getBuff().getName();
        else if (bonus.getClassFeature() != null) source = "Class Feature: " + bonus.getClassFeature().getName();
        else source = "Source #" + bonus.getSourceId();
        return source + " (+" + bonus.getAmount() + ")";
    }
}

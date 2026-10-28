package ai.elthoria.character.verification;

import ai.elthoria.contracts.character.CharacterActiveFeatures;
import ai.elthoria.contracts.character.CharacterArmorClass;
import ai.elthoria.contracts.character.CharacterExpectedAttack;
import ai.elthoria.contracts.character.CharacterExpectedValues;
import ai.elthoria.contracts.character.CharacterFeatureToggle;
import ai.elthoria.contracts.character.CharacterSaves;
import ai.elthoria.contracts.character.CharacterSpellStats;
import ai.elthoria.contracts.character.CharacterVerificationState;
import ai.elthoria.models.AbilityType;
import ai.elthoria.models.AttackBonuses;
import ai.elthoria.models.CalculatedBonus;
import ai.elthoria.models.CasterType;
import ai.elthoria.models.CharacterBuff;
import ai.elthoria.models.CharacterClass;
import ai.elthoria.models.CharacterFeat;
import ai.elthoria.models.CharacterSkill;
import ai.elthoria.models.ClassFeature;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.RPGClass;
import ai.elthoria.models.SkillType;
import ai.elthoria.models.UnifiedBonusType;
import ai.elthoria.models.spells.SpellCalculator;
import ai.elthoria.models.spells.SpellDC;
import ai.elthoria.models.spells.SpellStatistics;
import ai.elthoria.util.BonusCalculator;
import ai.elthoria.util.BonusQuery;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Objects;

/**
 * Pure, provider-neutral derivation of the state used to verify a character.
 */
public final class CharacterStateCalculator {

    private static final Comparator<CharacterFeatureToggle> FEATURE_ORDER =
            Comparator.comparingLong(CharacterFeatureToggle::id)
                    .thenComparing(CharacterFeatureToggle::enabled);

    public CharacterVerificationState calculate(RPGCharacter character, String description) {
        return calculate(character, null, description);
    }

    /**
     * Derives verification state using requested feature flags without mutating the source
     * character or any association stored in its managed collections.
     */
    public CharacterVerificationState calculate(
            RPGCharacter character,
            CharacterActiveFeatures requestedFeatures,
            String description) {
        Objects.requireNonNull(character, "character must not be null");
        Objects.requireNonNull(character.getStatBlock(), "character.statBlock must not be null");

        RPGCharacter calculationCharacter = requestedFeatures == null
                ? sanitizedCharacter(character)
                : detachedCharacterWithFeatureState(character, requestedFeatures);
        BonusCalculator calculator = new BonusCalculator(calculationCharacter);
        CharacterExpectedValues expectedValues = calculateExpectedValues(calculationCharacter, calculator);

        return new CharacterVerificationState(
                String.valueOf(character.getId()),
                description,
                activeFeatures(calculationCharacter),
                expectedValues);
    }

    private static RPGCharacter sanitizedCharacter(RPGCharacter character) {
        Set<CharacterBuff> buffs = new LinkedHashSet<>();
        boolean sanitize = character.getCharacterBuffs() == null;
        for (CharacterBuff characterBuff : safeIterable(character.getCharacterBuffs())) {
            if (characterBuff == null || characterBuff.getBuff() == null) {
                sanitize = true;
            } else {
                buffs.add(characterBuff);
            }
        }

        Set<CharacterFeat> feats = new LinkedHashSet<>();
        sanitize |= character.getCharacterFeats() == null;
        for (CharacterFeat characterFeat : safeIterable(character.getCharacterFeats())) {
            if (characterFeat == null || characterFeat.getFeat() == null) {
                sanitize = true;
            } else {
                feats.add(characterFeat);
            }
        }

        Set<CharacterClass> classes = new LinkedHashSet<>();
        sanitize |= character.getCharacterClasses() == null;
        for (CharacterClass characterClass : safeIterable(character.getCharacterClasses())) {
            if (characterClass == null || characterClass.getRpgClass() == null) {
                sanitize = true;
                continue;
            }

            RPGClass rpgClass = sanitizedRpgClass(characterClass.getRpgClass());
            if (rpgClass == characterClass.getRpgClass()) {
                classes.add(characterClass);
            } else {
                sanitize = true;
                classes.add(CharacterClass.builder()
                        .id(characterClass.getId())
                        .rpgClass(rpgClass)
                        .level(characterClass.getLevel())
                        .favoredClass(characterClass.isFavoredClass())
                        .favoredClassSkillPoints(characterClass.getFavoredClassSkillPoints())
                        .spellBook(characterClass.getSpellBook())
                        .spellSlotsUsed(characterClass.getSpellSlotsUsed())
                        .preparedSpellsUsed(characterClass.getPreparedSpellsUsed())
                        .build());
            }
        }

        if (!sanitize) {
            return character;
        }

        return RPGCharacter.builder()
                .id(character.getId())
                .game(character.getGame())
                .name(character.getName())
                .description(character.getDescription())
                .race(character.getRace())
                .characterClasses(classes)
                .characterFeats(feats)
                .characterSpells(character.getCharacterSpells())
                .defaultSettings(character.getDefaultSettings())
                .skillRanks(character.getSkillRanks() == null
                        ? new LinkedHashSet<>()
                        : character.getSkillRanks())
                .relationships(character.getRelationships())
                .statBlock(character.getStatBlock())
                .inventory(character.getInventory())
                .alignment(character.getAlignment())
                .characterBuffs(buffs)
                .rulesSnapshot(character.getRulesSnapshot())
                .preparedSpells(character.getPreparedSpells())
                .characterSkills(character.getCharacterSkills())
                .spellSlotUsages(character.getSpellSlotUsages())
                .spellBooks(character.getSpellBooks())
                .xp(character.getXp())
                .useDoubleWeaponsAsDual(character.isUseDoubleWeaponsAsDual())
                .profilePicture(character.getProfilePicture())
                .build();
    }

    private static RPGClass sanitizedRpgClass(RPGClass rpgClass) {
        if (rpgClass.getClassFeatures() != null
                && rpgClass.getClassFeatures().stream().allMatch(Objects::nonNull)) {
            return rpgClass;
        }

        Set<ClassFeature> classFeatures = new LinkedHashSet<>();
        for (ClassFeature feature : safeIterable(rpgClass.getClassFeatures())) {
            if (feature != null) {
                classFeatures.add(feature);
            }
        }

        return RPGClass.builder()
                .id(rpgClass.getId())
                .game(rpgClass.getGame())
                .name(rpgClass.getName())
                .description(rpgClass.getDescription())
                .role(rpgClass.getRole())
                .hitDice(rpgClass.getHitDice())
                .skillPoints(rpgClass.getSkillPoints())
                .spellcastingType(rpgClass.getSpellcastingType())
                .spellcastingAbility(rpgClass.getSpellcastingAbility())
                .casterAbility(rpgClass.getCasterAbility())
                .casterLevelOffset(rpgClass.getCasterLevelOffset())
                .baseAttackBonusProgression(rpgClass.getBaseAttackBonusProgression())
                .fortitudeSaveProgression(rpgClass.getFortitudeSaveProgression())
                .reflexSaveProgression(rpgClass.getReflexSaveProgression())
                .willSaveProgression(rpgClass.getWillSaveProgression())
                .proficiencies(rpgClass.getProficiencies())
                .startingEquipment(rpgClass.getStartingEquipment())
                .feats(rpgClass.getFeats())
                .classFeatures(classFeatures)
                .levelUpRequirements(rpgClass.getLevelUpRequirements())
                .availableFeats(rpgClass.getAvailableFeats())
                .skillPointsPerLevel(rpgClass.getSkillPointsPerLevel())
                .classSkillTypes(rpgClass.getClassSkillTypes())
                .armorProficiencies(rpgClass.getArmorProficiencies())
                .weaponProficiencies(rpgClass.getWeaponProficiencies())
                .casterType(rpgClass.getCasterType())
                .characterClasses(rpgClass.getCharacterClasses())
                .build();
    }

    private static RPGCharacter detachedCharacterWithFeatureState(
            RPGCharacter character,
            CharacterActiveFeatures requestedFeatures) {
        Set<CharacterBuff> buffs = new LinkedHashSet<>();
        for (CharacterBuff characterBuff : safeIterable(character.getCharacterBuffs())) {
            if (characterBuff == null || characterBuff.getBuff() == null) {
                continue;
            }
            buffs.add(CharacterBuff.builder()
                    .id(characterBuff.getId())
                    .character(characterBuff.getCharacter())
                    .buff(characterBuff.getBuff())
                    .enabled(requestedEnabled(
                            requestedFeatures.buffs(),
                            characterBuff.getBuff().getId(),
                            characterBuff.isEnabled()))
                    .build());
        }

        Set<CharacterFeat> feats = new LinkedHashSet<>();
        for (CharacterFeat characterFeat : safeIterable(character.getCharacterFeats())) {
            if (characterFeat == null || characterFeat.getFeat() == null) {
                continue;
            }
            feats.add(CharacterFeat.builder()
                    .id(characterFeat.getId())
                    .character(characterFeat.getCharacter())
                    .feat(characterFeat.getFeat())
                    .enabled(requestedEnabled(
                            requestedFeatures.feats(),
                            characterFeat.getFeat().getId(),
                            characterFeat.isEnabled()))
                    .build());
        }

        Set<CharacterClass> classes = new LinkedHashSet<>();
        for (CharacterClass characterClass : safeIterable(character.getCharacterClasses())) {
            if (characterClass == null || characterClass.getRpgClass() == null) {
                continue;
            }

            RPGClass rpgClass = detachedRpgClass(
                    characterClass.getRpgClass(),
                    requestedFeatures.classFeatures());
            classes.add(CharacterClass.builder()
                    .id(characterClass.getId())
                    .character(characterClass.getCharacter())
                    .rpgClass(rpgClass)
                    .level(characterClass.getLevel())
                    .favoredClass(characterClass.isFavoredClass())
                    .favoredClassSkillPoints(characterClass.getFavoredClassSkillPoints())
                    .spellBook(characterClass.getSpellBook())
                    .spellSlotsUsed(characterClass.getSpellSlotsUsed())
                    .preparedSpellsUsed(characterClass.getPreparedSpellsUsed())
                    .build());
        }

        return RPGCharacter.builder()
                .id(character.getId())
                .game(character.getGame())
                .name(character.getName())
                .description(character.getDescription())
                .race(character.getRace())
                .characterClasses(classes)
                .characterFeats(feats)
                .characterSpells(character.getCharacterSpells())
                .defaultSettings(character.getDefaultSettings())
                .skillRanks(character.getSkillRanks() == null
                        ? new LinkedHashSet<>()
                        : character.getSkillRanks())
                .relationships(character.getRelationships())
                .statBlock(character.getStatBlock())
                .inventory(character.getInventory())
                .alignment(character.getAlignment())
                .characterBuffs(buffs)
                .rulesSnapshot(character.getRulesSnapshot())
                .preparedSpells(character.getPreparedSpells())
                .characterSkills(character.getCharacterSkills())
                .spellSlotUsages(character.getSpellSlotUsages())
                .spellBooks(character.getSpellBooks())
                .xp(character.getXp())
                .useDoubleWeaponsAsDual(character.isUseDoubleWeaponsAsDual())
                .profilePicture(character.getProfilePicture())
                .build();
    }

    private static RPGClass detachedRpgClass(
            RPGClass rpgClass,
            List<CharacterFeatureToggle> requestedFeatures) {
        Set<ClassFeature> classFeatures = new LinkedHashSet<>();
        for (ClassFeature feature : safeIterable(rpgClass.getClassFeatures())) {
            if (feature == null) {
                continue;
            }
            classFeatures.add(ClassFeature.builder()
                    .id(feature.getId())
                    .name(feature.getName())
                    .description(feature.getDescription())
                    .level(feature.getLevel())
                    .enabled(requestedEnabled(
                            requestedFeatures,
                            feature.getId(),
                            feature.isEnabled()))
                    .fortitudeSave(feature.getFortitudeSave())
                    .reflexSave(feature.getReflexSave())
                    .willSave(feature.getWillSave())
                    .skillPoints(feature.getSkillPoints())
                    .bonusType(feature.getBonusType())
                    .abilityType(feature.getAbilityType())
                    .rpgClass(feature.getRpgClass())
                    .bonuses(feature.getBonuses())
                    .featureType(feature.getFeatureType())
                    .build());
        }

        return RPGClass.builder()
                .id(rpgClass.getId())
                .game(rpgClass.getGame())
                .name(rpgClass.getName())
                .description(rpgClass.getDescription())
                .role(rpgClass.getRole())
                .hitDice(rpgClass.getHitDice())
                .skillPoints(rpgClass.getSkillPoints())
                .spellcastingType(rpgClass.getSpellcastingType())
                .spellcastingAbility(rpgClass.getSpellcastingAbility())
                .casterAbility(rpgClass.getCasterAbility())
                .casterLevelOffset(rpgClass.getCasterLevelOffset())
                .baseAttackBonusProgression(rpgClass.getBaseAttackBonusProgression())
                .fortitudeSaveProgression(rpgClass.getFortitudeSaveProgression())
                .reflexSaveProgression(rpgClass.getReflexSaveProgression())
                .willSaveProgression(rpgClass.getWillSaveProgression())
                .proficiencies(rpgClass.getProficiencies())
                .startingEquipment(rpgClass.getStartingEquipment())
                .feats(rpgClass.getFeats())
                .classFeatures(classFeatures)
                .levelUpRequirements(rpgClass.getLevelUpRequirements())
                .availableFeats(rpgClass.getAvailableFeats())
                .skillPointsPerLevel(rpgClass.getSkillPointsPerLevel())
                .classSkillTypes(rpgClass.getClassSkillTypes())
                .armorProficiencies(rpgClass.getArmorProficiencies())
                .weaponProficiencies(rpgClass.getWeaponProficiencies())
                .casterType(rpgClass.getCasterType())
                .characterClasses(rpgClass.getCharacterClasses())
                .build();
    }

    private static boolean requestedEnabled(
            List<CharacterFeatureToggle> requestedFeatures,
            long featureId,
            boolean currentValue) {
        boolean enabled = currentValue;
        for (CharacterFeatureToggle requested : safeIterable(requestedFeatures)) {
            if (requested != null && requested.id() == featureId) {
                enabled = requested.enabled();
            }
        }
        return enabled;
    }

    private static CharacterActiveFeatures activeFeatures(RPGCharacter character) {
        List<CharacterFeatureToggle> buffs = new ArrayList<>();
        for (CharacterBuff characterBuff : safeIterable(character.getCharacterBuffs())) {
            if (characterBuff != null && characterBuff.getBuff() != null) {
                buffs.add(new CharacterFeatureToggle(
                        characterBuff.getBuff().getId(),
                        characterBuff.isEnabled()));
            }
        }

        List<CharacterFeatureToggle> feats = new ArrayList<>();
        for (CharacterFeat characterFeat : safeIterable(character.getCharacterFeats())) {
            if (characterFeat != null && characterFeat.getFeat() != null) {
                feats.add(new CharacterFeatureToggle(
                        characterFeat.getFeat().getId(),
                        characterFeat.isEnabled()));
            }
        }

        List<CharacterFeatureToggle> classFeatures = new ArrayList<>();
        for (CharacterClass characterClass : safeIterable(character.getCharacterClasses())) {
            if (characterClass == null || characterClass.getRpgClass() == null
                    || characterClass.getRpgClass().getClassFeatures() == null) {
                continue;
            }
            for (ClassFeature feature : characterClass.getRpgClass().getClassFeatures()) {
                if (feature != null) {
                    classFeatures.add(new CharacterFeatureToggle(feature.getId(), feature.isEnabled()));
                }
            }
        }

        return new CharacterActiveFeatures(
                immutableFeatureList(buffs),
                immutableFeatureList(feats),
                immutableFeatureList(classFeatures));
    }

    private static CharacterExpectedValues calculateExpectedValues(
            RPGCharacter character,
            BonusCalculator calculator) {
        Map<String, Integer> abilityScores = new LinkedHashMap<>();
        Map<String, Integer> abilityModifiers = new LinkedHashMap<>();
        for (AbilityType abilityType : AbilityType.values()) {
            if (abilityType == AbilityType.NONE
                    || abilityType == AbilityType.STRENGTH_OR_DEXTERITY) {
                continue;
            }
            abilityScores.put(abilityType.name(), calculator.calculateTotalAbilityScore(abilityType));
            abilityModifiers.put(abilityType.name(), calculator.calculateAbilityModifier(abilityType));
        }

        CharacterArmorClass armorClass = new CharacterArmorClass(
                fixed(calculator.calculateBonus(BonusQuery.builder()
                        .unifiedBonusType(UnifiedBonusType.ARMOR_CLASS)
                        .build())),
                fixed(calculator.calculateBonus(BonusQuery.builder()
                        .unifiedBonusType(UnifiedBonusType.TOUCH_ARMOR_CLASS)
                        .build())),
                fixed(calculator.calculateBonus(BonusQuery.builder()
                        .unifiedBonusType(UnifiedBonusType.FLAT_FOOTED_ARMOR_CLASS)
                        .build())));

        CharacterSaves saves = new CharacterSaves(
                fixed(calculator.calculateBonus(BonusQuery.builder()
                        .unifiedBonusType(UnifiedBonusType.FORTITUDE_SAVE)
                        .abilityType(AbilityType.CONSTITUTION)
                        .build())),
                fixed(calculator.calculateBonus(BonusQuery.builder()
                        .unifiedBonusType(UnifiedBonusType.REFLEX_SAVE)
                        .abilityType(AbilityType.DEXTERITY)
                        .build())),
                fixed(calculator.calculateBonus(BonusQuery.builder()
                        .unifiedBonusType(UnifiedBonusType.WILL_SAVE)
                        .abilityType(AbilityType.WISDOM)
                        .build())));

        return new CharacterExpectedValues(
                immutableMap(abilityScores),
                immutableMap(abilityModifiers),
                fixed(calculator.calculateMaxHP()),
                armorClass,
                saves,
                fixed(calculator.calculateInitiativeBonus()),
                fixed(calculator.calculateBonus(BonusQuery.builder()
                        .unifiedBonusType(UnifiedBonusType.SPEED)
                        .build())),
                fixed(calculator.calculateCMB(BonusQuery.builder()
                        .unifiedBonusType(UnifiedBonusType.CMB)
                        .build())),
                fixed(calculator.calculateCMD(BonusQuery.builder()
                        .unifiedBonusType(UnifiedBonusType.CMD)
                        .build())),
                attacks(calculator),
                spellStats(character, calculator),
                skills(character, calculator));
    }

    private static List<CharacterExpectedAttack> attacks(BonusCalculator calculator) {
        AttackBonuses actualAttacks = calculator.generateAttackRound();
        if (actualAttacks == null
                || actualAttacks.getAttackBonuses() == null
                || actualAttacks.getDamageBonuses() == null) {
            return List.of();
        }

        int attackCount = Math.min(
                actualAttacks.getAttackBonuses().size(),
                actualAttacks.getDamageBonuses().size());
        List<CharacterExpectedAttack> attacks = new ArrayList<>(attackCount);
        for (int index = 0; index < attackCount; index++) {
            CalculatedBonus attackBonus = actualAttacks.attackBonusAt(index);
            CalculatedBonus damageBonus = actualAttacks.damageBonusAt(index);
            attacks.add(new CharacterExpectedAttack(
                    actualAttacks.isOffHand(index) ? "off" : "main",
                    fixed(attackBonus),
                    fixed(damageBonus),
                    damageBonus.getFormattedBonus()));
        }
        return List.copyOf(attacks);
    }

    private static CharacterSpellStats spellStats(
            RPGCharacter character,
            BonusCalculator calculator) {
        if (!hasSpellcastingAbility(character)) {
            return null;
        }

        SpellStatistics statistics = new SpellCalculator(calculator).generateSpellStatistics();
        Map<Integer, Integer> spellDCs = new LinkedHashMap<>();
        if (statistics.getSpellDCs() != null) {
            List<Integer> levels = new ArrayList<>(statistics.getSpellDCs().keySet());
            levels.removeIf(Objects::isNull);
            Collections.sort(levels);
            for (Integer level : levels) {
                SpellDC spellDC = statistics.getSpellDCs().get(level);
                if (spellDC != null) {
                    spellDCs.put(level, fixed(spellDC.getBaseSpellDC())
                            + fixed(spellDC.getFocusBonus()));
                }
            }
        }

        return new CharacterSpellStats(
                fixed(statistics.getConcentrationCheck()),
                fixed(statistics.getCasterLevelSpellResistance()),
                fixed(statistics.getCasterLevelDispel()),
                fixed(statistics.getSpellResistance()),
                immutableMap(spellDCs));
    }

    private static boolean hasSpellcastingAbility(RPGCharacter character) {
        CharacterClass highestCaster = null;
        for (CharacterClass characterClass : safeIterable(character.getCharacterClasses())) {
            if (characterClass == null || characterClass.getRpgClass() == null
                    || characterClass.getRpgClass().getCasterType() == CasterType.NON_CASTER) {
                continue;
            }
            if (highestCaster == null
                    || characterClass.getLevel() > highestCaster.getLevel()
                    || (characterClass.getLevel() == highestCaster.getLevel()
                    && characterClass.getRpgClass().getId() > highestCaster.getRpgClass().getId())) {
                highestCaster = characterClass;
            }
        }

        if (highestCaster == null) {
            return false;
        }

        AbilityType spellcastingAbility = highestCaster.getRpgClass().getSpellcastingAbility();
        if (spellcastingAbility != null && spellcastingAbility != AbilityType.NONE) {
            return true;
        }
        AbilityType casterAbility = highestCaster.getRpgClass().getCasterAbility();
        return casterAbility != null && casterAbility != AbilityType.NONE;
    }

    private static Map<String, Integer> skills(
            RPGCharacter character,
            BonusCalculator calculator) {
        Map<SkillType, Integer> ranksBySkill = skillRanks(character);
        Map<String, Integer> skills = new LinkedHashMap<>();

        for (SkillType skillType : SkillType.values()) {
            int ranks = ranksBySkill.getOrDefault(skillType, 0);
            int miscBonus = fixed(calculator.calculateBonus(BonusQuery.builder()
                    .unifiedBonusType(UnifiedBonusType.SKILL_CHECK)
                    .abilityType(skillType.getKeyAbility())
                    .build()));
            int armorPenalty = skillType.hasArmorCheckPenalty()
                    ? fixed(calculator.calculateBonus(BonusQuery.builder()
                    .unifiedBonusType(UnifiedBonusType.ARMOR_CHECK_PENALTY)
                    .build()))
                    : 0;

            skills.put(skillType.name(), skillType.calculateBonus(
                    ranks,
                    calculator.calculateAbilityModifier(skillType.getKeyAbility()),
                    isClassSkill(character, skillType),
                    miscBonus,
                    armorPenalty));
        }

        return immutableMap(skills);
    }

    private static Map<SkillType, Integer> skillRanks(RPGCharacter character) {
        Map<SkillType, Integer> ranksBySkill = new EnumMap<>(SkillType.class);
        for (CharacterSkill characterSkill : safeIterable(character.getSkillRanks())) {
            if (characterSkill == null || characterSkill.getSkillType() == null) {
                continue;
            }

            SkillType skillType = characterSkill.getSkillType();
            if (ranksBySkill.containsKey(skillType)) {
                throw new IllegalArgumentException(
                        "Duplicate skill-rank rows for " + skillType.name());
            }
            ranksBySkill.put(skillType, characterSkill.getRanks());
        }
        return ranksBySkill;
    }

    private static boolean isClassSkill(RPGCharacter character, SkillType skillType) {
        for (CharacterClass characterClass : safeIterable(character.getCharacterClasses())) {
            if (characterClass == null || characterClass.getRpgClass() == null
                    || characterClass.getRpgClass().getClassSkillTypes() == null) {
                continue;
            }
            if (characterClass.getRpgClass().getClassSkillTypes().contains(skillType)) {
                return true;
            }
        }
        return false;
    }

    private static int fixed(CalculatedBonus bonus) {
        return (int) Objects.requireNonNull(bonus, "calculator returned null bonus").getFixedBonus();
    }

    private static List<CharacterFeatureToggle> immutableFeatureList(
            List<CharacterFeatureToggle> values) {
        values.sort(FEATURE_ORDER);
        return List.copyOf(values);
    }

    private static <T> Iterable<T> safeIterable(Iterable<T> values) {
        return values == null ? Collections.emptyList() : values;
    }

    private static <K, V> Map<K, V> immutableMap(Map<K, V> values) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }
}

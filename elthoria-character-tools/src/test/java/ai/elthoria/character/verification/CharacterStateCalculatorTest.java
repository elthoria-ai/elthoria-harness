package ai.elthoria.character.verification;

import ai.elthoria.contracts.character.CharacterActiveFeatures;
import ai.elthoria.contracts.character.CharacterExpectedAttack;
import ai.elthoria.contracts.character.CharacterExpectedValues;
import ai.elthoria.contracts.character.CharacterFeatureToggle;
import ai.elthoria.contracts.character.CharacterVerificationState;
import ai.elthoria.models.Ability;
import ai.elthoria.models.AbilityType;
import ai.elthoria.models.BaseAttackBonusProgression;
import ai.elthoria.models.Buff;
import ai.elthoria.models.CasterType;
import ai.elthoria.models.CharacterBuff;
import ai.elthoria.models.CharacterClass;
import ai.elthoria.models.CharacterFeat;
import ai.elthoria.models.CharacterSkill;
import ai.elthoria.models.ClassFeature;
import ai.elthoria.models.Feat;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.RPGClass;
import ai.elthoria.models.SkillType;
import ai.elthoria.models.StatBlock;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.UnifiedBonusType;
import ai.elthoria.models.items.Inventory;
import ai.elthoria.models.items.SavingThrowProgression;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CharacterStateCalculatorTest {

    private final CharacterStateCalculator calculator = new CharacterStateCalculator();

    @Test
    void mapsMetadataFeaturesAndAllRepresentativeExpectedValues() {
        RPGCharacter character = representativeCharacter();

        CharacterVerificationState state = calculator.calculate(character, "fixed verification description");

        assertEquals("73", state.characterIdentifier());
        assertEquals("fixed verification description", state.description());
        assertEquals(List.of("10:true", "30:false"),
                descriptors(state.activeFeatures().buffs()));
        assertEquals(List.of("20:false", "40:true"),
                descriptors(state.activeFeatures().feats()));
        assertEquals(List.of("12:true", "90:false"),
                descriptors(state.activeFeatures().classFeatures()));

        CharacterExpectedValues values = state.expectedValues();
        assertEquals(List.of("STRENGTH", "DEXTERITY", "CONSTITUTION",
                        "INTELLIGENCE", "WISDOM", "CHARISMA"),
                new ArrayList<>(values.abilityScores().keySet()));
        assertEquals(List.of("STRENGTH", "DEXTERITY", "CONSTITUTION",
                        "INTELLIGENCE", "WISDOM", "CHARISMA"),
                new ArrayList<>(values.abilityModifiers().keySet()));
        assertEquals(18, values.abilityScores().get("STRENGTH"));
        assertEquals(4, values.abilityModifiers().get("STRENGTH"));
        assertEquals(14, values.hp());
        assertEquals(12, values.armorClass().total());
        assertEquals(12, values.armorClass().touch());
        assertEquals(10, values.armorClass().flatFooted());
        assertEquals(4, values.saves().fortitude());
        assertEquals(2, values.saves().reflex());
        assertEquals(1, values.saves().will());
        assertEquals(2, values.initiative());
        assertEquals(30, values.speed());
        assertEquals(5, values.cmb());
        assertEquals(17, values.cmd());

        assertEquals(1, values.attacks().size());
        CharacterExpectedAttack attack = values.attacks().get(0);
        assertEquals("main", attack.hand());
        assertEquals(5, attack.attackBonus());
        assertEquals(4, attack.damageBonus());
        assertEquals("4", attack.damageDice());

        assertNull(values.spellStats(), "a NON_CASTER must not receive zero-filled spell stats");
        assertEquals(List.of("ACROBATICS", "APPRAISE", "BLUFF", "CLIMB", "CRAFT",
                        "DIPLOMACY", "DISABLE_DEVICE", "DISGUISE", "ESCAPE_ARTIST",
                        "FLY", "HANDLE_ANIMAL", "HEAL", "INTIMIDATE",
                        "KNOWLEDGE_ARCANA", "KNOWLEDGE_DUNGEONEERING",
                        "KNOWLEDGE_ENGINEERING", "KNOWLEDGE_GEOGRAPHY",
                        "KNOWLEDGE_HISTORY", "KNOWLEDGE_LOCAL", "KNOWLEDGE_NATURE",
                        "KNOWLEDGE_NOBILITY", "KNOWLEDGE_PLANES", "KNOWLEDGE_RELIGION",
                        "LINGUISTICS", "PERCEPTION", "PERFORM", "PROFESSION", "RIDE",
                        "SENSE_MOTIVE", "SLEIGHT_OF_HAND", "SPELLCRAFT", "STEALTH",
                        "SURVIVAL", "SWIM", "USE_MAGIC_DEVICE"),
                new ArrayList<>(values.skills().keySet()));
        assertEquals(3, values.skills().get("ACROBATICS"));
        assertEquals(0, values.skills().get("APPRAISE"));
        assertEquals(6, values.skills().get("PERCEPTION"));
    }

    @Test
    void nonCasterAndEmptyClassCharactersHaveNoSpellStats() {
        CharacterVerificationState nonCaster = calculator.calculate(
                representativeCharacter(), "non-caster");
        CharacterVerificationState noClasses = calculator.calculate(
                baseCharacter().build(), "empty class set");

        assertNull(nonCaster.expectedValues().spellStats());
        assertNull(noClasses.expectedValues().spellStats());
        assertNotNull(noClasses.expectedValues().abilityScores());
        assertTrue(noClasses.expectedValues().attacks().size() >= 1);
    }

    @Test
    void casterSpellDcsAreOrderedAndNestedSpellMapIsImmutable() {
        CharacterVerificationState state = calculator.calculate(casterCharacter(),
                "caster");

        assertNotNull(state.expectedValues().spellStats());
        assertEquals(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9),
                new ArrayList<>(state.expectedValues().spellStats().spellDCs().keySet()));
        assertThrows(UnsupportedOperationException.class,
                () -> state.expectedValues().spellStats().spellDCs().put(1, 99));
    }

    @Test
    void featureOrderingIsStableAcrossHashSetInsertionOrder() {
        RPGCharacter first = representativeCharacter();
        RPGCharacter second = representativeCharacter();
        first.setCharacterBuffs(new HashSet<>(List.of(
                CharacterBuff.builder().id(1L).buff(Buff.builder().id(30L).build())
                        .enabled(false).build(),
                CharacterBuff.builder().id(2L).buff(Buff.builder().id(10L).build())
                        .enabled(true).build())));
        second.setCharacterBuffs(new HashSet<>(List.of(
                CharacterBuff.builder().id(2L).buff(Buff.builder().id(10L).build())
                        .enabled(true).build(),
                CharacterBuff.builder().id(1L).buff(Buff.builder().id(30L).build())
                        .enabled(false).build())));

        assertEquals(calculator.calculate(first, "same"),
                calculator.calculate(second, "same"));
        assertEquals(List.of("10:true", "30:false"),
                descriptors(calculator.calculate(first, "same").activeFeatures().buffs()));
    }

    @Test
    void nullFeatureLinksAreIgnoredWithoutCreatingToggles() {
        RPGCharacter character = baseCharacter()
                .characterClasses(new HashSet<>())
                .characterBuffs(new HashSet<>(Set.of(
                        CharacterBuff.builder().id(1L).enabled(false).build())))
                .characterFeats(new HashSet<>(Set.of(
                        CharacterFeat.builder().id(2L).enabled(false).build())))
                .build();

        CharacterVerificationState state = calculator.calculate(character, "null links");

        assertTrue(state.activeFeatures().buffs().isEmpty());
        assertTrue(state.activeFeatures().feats().isEmpty());
        assertTrue(state.activeFeatures().classFeatures().isEmpty());
    }

    @Test
    void abilityAndSkillKeysFollowEnumOrder() {
        CharacterVerificationState state = calculator.calculate(representativeCharacter(),
                "ordered");

        assertEquals(Arrays.stream(AbilityType.values())
                        .filter(type -> type != AbilityType.NONE
                                && type != AbilityType.STRENGTH_OR_DEXTERITY)
                        .map(Enum::name)
                        .toList(),
                new ArrayList<>(state.expectedValues().abilityScores().keySet()));
        assertEquals(Arrays.stream(SkillType.values()).map(Enum::name).toList(),
                new ArrayList<>(state.expectedValues().skills().keySet()));
    }

    @Test
    void duplicateSkillRanksAreRejectedRatherThanSelectedArbitrarily() {
        RPGCharacter character = representativeCharacter();
        character.setSkillRanks(new HashSet<>(Set.of(
                CharacterSkill.builder().skillType(SkillType.PERCEPTION).ranks(1).build(),
                CharacterSkill.builder().skillType(SkillType.PERCEPTION).ranks(2).build())));

        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculate(character, "duplicate ranks"));
    }

    @Test
    void nestedReturnedCollectionsAreImmutable() {
        CharacterVerificationState state = calculator.calculate(representativeCharacter(),
                "immutable");
        CharacterExpectedValues values = state.expectedValues();

        assertThrows(UnsupportedOperationException.class,
                () -> state.activeFeatures().buffs().add(null));
        assertThrows(UnsupportedOperationException.class,
                () -> state.activeFeatures().feats().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> state.activeFeatures().classFeatures().remove(0));
        assertThrows(UnsupportedOperationException.class,
                () -> values.abilityScores().put("EXTRA", 1));
        assertThrows(UnsupportedOperationException.class,
                () -> values.abilityModifiers().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> values.attacks().add(new CharacterExpectedAttack(
                        "off", 0, 0, "0")));
        assertThrows(UnsupportedOperationException.class,
                () -> values.skills().put("EXTRA", 1));
    }

    @Test
    void repeatedCallsWithFixedOnlyFixtureAreEqual() {
        RPGCharacter character = representativeCharacter();

        CharacterVerificationState first = calculator.calculate(character, "fixed");
        CharacterVerificationState second = calculator.calculate(character, "fixed");

        assertEquals(first, second);
    }

    @Test
    void calculatorDoesNotMutateFeatureFlagsRelationshipsOrCollections() {
        RPGCharacter character = representativeCharacter();
        Set<CharacterBuff> buffsBefore = new HashSet<>(character.getCharacterBuffs());
        Set<CharacterFeat> featsBefore = new HashSet<>(character.getCharacterFeats());
        Set<CharacterClass> classesBefore = new HashSet<>(character.getCharacterClasses());
        Set<CharacterSkill> skillsBefore = new HashSet<>(character.getSkillRanks());
        List<String> relationshipsBefore = new ArrayList<>(character.getRelationships());
        List<Integer> totalScoresBefore = character.getStatBlock().getAbilities().stream()
                .map(Ability::getTotalScore)
                .toList();
        CharacterBuff buff = character.getCharacterBuffs().stream()
                .filter(candidate -> candidate.getBuff() != null
                        && candidate.getBuff().getId() == 30L)
                .findFirst()
                .orElseThrow();
        CharacterFeat feat = character.getCharacterFeats().stream()
                .filter(candidate -> candidate.getFeat() != null
                        && candidate.getFeat().getId() == 40L)
                .findFirst()
                .orElseThrow();
        CharacterClass characterClass = character.getCharacterClasses().iterator().next();
        ClassFeature classFeature = characterClass.getRpgClass().getClassFeatures().stream()
                .filter(candidate -> candidate.getId() == 90L)
                .findFirst()
                .orElseThrow();

        calculator.calculate(character, "no mutation");

        assertEquals(buffsBefore, character.getCharacterBuffs());
        assertEquals(featsBefore, character.getCharacterFeats());
        assertEquals(classesBefore, character.getCharacterClasses());
        assertEquals(skillsBefore, character.getSkillRanks());
        assertEquals(relationshipsBefore, character.getRelationships());
        assertEquals(totalScoresBefore, character.getStatBlock().getAbilities().stream()
                .map(Ability::getTotalScore).toList());
        assertFalse(buff.isEnabled());
        assertTrue(feat.isEnabled());
        assertNull(characterClass.getCharacter());
        assertSame(characterClass.getRpgClass(), character.getCharacterClasses().iterator()
                .next().getRpgClass());
        assertFalse(classFeature.isEnabled());
        assertNull(classFeature.getRpgClass());
    }

    @Test
    void requestedFeatureStateUsesDetachedAssociationsWithoutBreakingSourceSets() {
        RPGCharacter character = representativeCharacter();
        Set<CharacterBuff> buffsBefore = new HashSet<>(character.getCharacterBuffs());
        Set<CharacterFeat> featsBefore = new HashSet<>(character.getCharacterFeats());
        Set<CharacterClass> classesBefore = new HashSet<>(character.getCharacterClasses());
        CharacterBuff disabledBuff = character.getCharacterBuffs().stream()
                .filter(candidate -> candidate.getBuff() != null
                        && candidate.getBuff().getId() == 30L)
                .findFirst()
                .orElseThrow();
        CharacterFeat enabledFeat = character.getCharacterFeats().stream()
                .filter(candidate -> candidate.getFeat() != null
                        && candidate.getFeat().getId() == 40L)
                .findFirst()
                .orElseThrow();
        CharacterClass sourceClass = character.getCharacterClasses().iterator().next();
        ClassFeature disabledClassFeature = sourceClass.getRpgClass().getClassFeatures().stream()
                .filter(candidate -> candidate.getId() == 90L)
                .findFirst()
                .orElseThrow();
        disabledBuff.getBuff().addEffect(UnifiedBonusType.SPEED, 10);
        enabledFeat.getFeat().getBonuses().add(UnifiedBonus.builder()
                .bonusType(UnifiedBonusType.SPEED)
                .amount(20)
                .feat(enabledFeat.getFeat())
                .build());
        UnifiedBonus classFeatureSpeed = UnifiedBonus.builder()
                .bonusType(UnifiedBonusType.SPEED)
                .amount(30)
                .classFeature(disabledClassFeature)
                .build();
        disabledClassFeature.getBonuses().add(classFeatureSpeed);
        int buffHashBefore = disabledBuff.hashCode();
        int featHashBefore = enabledFeat.hashCode();
        int classFeatureHashBefore = disabledClassFeature.hashCode();
        CharacterVerificationState baseline = calculator.calculate(character, "baseline");

        CharacterVerificationState state = calculator.calculate(
                character,
                new CharacterActiveFeatures(
                        List.of(
                                new CharacterFeatureToggle(30L, false),
                                new CharacterFeatureToggle(30L, true),
                                new CharacterFeatureToggle(10L, false),
                                new CharacterFeatureToggle(999L, true)),
                        List.of(
                                new CharacterFeatureToggle(20L, true),
                                new CharacterFeatureToggle(40L, true),
                                new CharacterFeatureToggle(40L, false)),
                        List.of(
                                new CharacterFeatureToggle(12L, false),
                                new CharacterFeatureToggle(90L, false),
                                new CharacterFeatureToggle(90L, true))),
                "detached feature state");

        assertEquals(List.of("10:false", "30:true"),
                descriptors(state.activeFeatures().buffs()));
        assertEquals(List.of("20:true", "40:false"),
                descriptors(state.activeFeatures().feats()));
        assertEquals(List.of("12:false", "90:true"),
                descriptors(state.activeFeatures().classFeatures()));
        assertEquals(50, baseline.expectedValues().speed());
        assertEquals(70, state.expectedValues().speed());
        assertEquals(buffsBefore, character.getCharacterBuffs());
        assertEquals(featsBefore, character.getCharacterFeats());
        assertEquals(classesBefore, character.getCharacterClasses());
        assertTrue(character.getCharacterBuffs().contains(disabledBuff));
        assertTrue(character.getCharacterFeats().contains(enabledFeat));
        assertTrue(character.getCharacterClasses().contains(sourceClass));
        assertTrue(sourceClass.getRpgClass().getClassFeatures().contains(disabledClassFeature));
        assertFalse(disabledBuff.isEnabled());
        assertTrue(enabledFeat.isEnabled());
        assertFalse(disabledClassFeature.isEnabled());
        assertEquals(buffHashBefore, disabledBuff.hashCode());
        assertEquals(featHashBefore, enabledFeat.hashCode());
        assertEquals(classFeatureHashBefore, disabledClassFeature.hashCode());
        assertSame(disabledClassFeature, classFeatureSpeed.getClassFeature());
    }

    @Test
    void nullRequestedFeatureListsPreserveTheCurrentFeatureState() {
        RPGCharacter character = representativeCharacter();

        CharacterVerificationState baseline = calculator.calculate(character, "same");
        CharacterVerificationState withNullLists = calculator.calculate(
                character,
                new CharacterActiveFeatures(null, null, null),
                "same");

        assertEquals(baseline, withNullLists);
    }

    @Test
    void nullCharacterIsRejectedBeforeAnyDomainAccess() {
        assertThrows(NullPointerException.class,
                () -> calculator.calculate(null, "null character"));
    }

    @Test
    void descriptionArgumentIsPreservedIncludingNull() {
        CharacterVerificationState state = calculator.calculate(representativeCharacter(), null);

        assertNull(state.description());
    }

    private static List<String> descriptors(
            List<ai.elthoria.contracts.character.CharacterFeatureToggle> toggles) {
        return toggles.stream()
                .map(toggle -> toggle.id() + ":" + toggle.enabled())
                .toList();
    }

    private static RPGCharacter representativeCharacter() {
        RPGClass fighter = RPGClass.builder()
                .name("Fighter")
                .casterType(CasterType.NON_CASTER)
                .baseAttackBonusProgression(BaseAttackBonusProgression.FULL)
                .fortitudeSaveProgression(SavingThrowProgression.GOOD)
                .reflexSaveProgression(SavingThrowProgression.POOR)
                .willSaveProgression(SavingThrowProgression.POOR)
                .classSkillTypes(new LinkedHashSet<>(List.of(SkillType.PERCEPTION)))
                .classFeatures(new HashSet<>(List.of(
                        ClassFeature.builder().id(90L).enabled(false).build(),
                        ClassFeature.builder().id(12L).enabled(true).build())))
                .build();

        CharacterClass fighterLevel = CharacterClass.builder()
                .id(7L)
                .level(1)
                .rpgClass(fighter)
                .build();

        RPGCharacter character = baseCharacter()
                .id(73L)
                .characterClasses(new LinkedHashSet<>(List.of(fighterLevel)))
                .characterBuffs(new HashSet<>(List.of(
                        CharacterBuff.builder().id(1L).buff(Buff.builder().id(30L).build())
                                .enabled(false).build(),
                        CharacterBuff.builder().id(2L).buff(Buff.builder().id(10L).build())
                                .enabled(true).build(),
                        CharacterBuff.builder().id(3L).enabled(false).build())))
                .characterFeats(new HashSet<>(List.of(
                        CharacterFeat.builder().id(1L).feat(Feat.builder().id(40L).build())
                                .enabled(true).build(),
                        CharacterFeat.builder().id(2L).feat(Feat.builder().id(20L).build())
                                .enabled(false).build(),
                        CharacterFeat.builder().id(3L).enabled(false).build())))
                .skillRanks(new HashSet<>(List.of(
                        CharacterSkill.builder().skillType(SkillType.PERCEPTION).ranks(2).build(),
                        CharacterSkill.builder().skillType(SkillType.ACROBATICS).ranks(1).build())))
                .build();

        return character;
    }

    private static RPGCharacter casterCharacter() {
        RPGClass wizard = RPGClass.builder()
                .name("Wizard")
                .casterType(CasterType.PREPARED)
                .spellcastingAbility(AbilityType.INTELLIGENCE)
                .casterAbility(AbilityType.INTELLIGENCE)
                .baseAttackBonusProgression(BaseAttackBonusProgression.POOR)
                .fortitudeSaveProgression(SavingThrowProgression.POOR)
                .reflexSaveProgression(SavingThrowProgression.POOR)
                .willSaveProgression(SavingThrowProgression.GOOD)
                .classFeatures(new HashSet<>())
                .build();
        CharacterClass wizardLevel = CharacterClass.builder()
                .level(1)
                .rpgClass(wizard)
                .build();
        return baseCharacter()
                .id(88L)
                .characterClasses(new HashSet<>(Set.of(wizardLevel)))
                .build();
    }

    private static RPGCharacter.RPGCharacterBuilder baseCharacter() {
        List<Ability> abilities = List.of(
                Ability.builder().type(AbilityType.STRENGTH).baseScore(18).build(),
                Ability.builder().type(AbilityType.DEXTERITY).baseScore(14).build(),
                Ability.builder().type(AbilityType.CONSTITUTION).baseScore(14).build(),
                Ability.builder().type(AbilityType.INTELLIGENCE).baseScore(10).build(),
                Ability.builder().type(AbilityType.WISDOM).baseScore(12).build(),
                Ability.builder().type(AbilityType.CHARISMA).baseScore(8).build());

        StatBlock statBlock = StatBlock.builder()
                .abilities(abilities)
                .bonusApplications(new HashSet<>())
                .hitPoints(12)
                .baseSpeed(30)
                .hitDice(new ArrayList<>())
                .build();

        return RPGCharacter.builder()
                .name("Boundary Tester")
                .description("domain description")
                .statBlock(statBlock)
                .inventory(Inventory.builder().items(new HashSet<>()).build())
                .characterClasses(new HashSet<>())
                .characterBuffs(new HashSet<>())
                .characterFeats(new HashSet<>())
                .characterSkills(new HashSet<>())
                .skillRanks(new HashSet<>())
                .relationships(new ArrayList<>())
                .spellBooks(new HashSet<>());
    }
}

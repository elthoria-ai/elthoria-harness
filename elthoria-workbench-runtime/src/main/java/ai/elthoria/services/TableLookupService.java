package ai.elthoria.services;

import ai.elthoria.worldsim.engine.content.NeutralOracleTables;
import org.springframework.stereotype.Service;

import java.util.Random;

@Service
public class TableLookupService {

    private final DiceRollerService diceRollerService;
    private volatile Random seededRandom;

    public TableLookupService(DiceRollerService diceRollerService) {
        this.diceRollerService = diceRollerService;
    }

    public int lookupChaosFactor() {
        int roll = rollDie(NeutralOracleTables.CHAOS_FACTOR_TABLE.length);
        return NeutralOracleTables.CHAOS_FACTOR_TABLE[roll - 1];
    }

    public String lookupEventFocus() {
        int roll = rollDie(NeutralOracleTables.EVENT_FOCUS_TABLE.length);
        return NeutralOracleTables.EVENT_FOCUS_TABLE[roll - 1];
    }

    public String lookupAction() {
        int roll = rollDie(NeutralOracleTables.ACTION_TABLE.length);
        return NeutralOracleTables.ACTION_TABLE[roll - 1];
    }

    public String lookupSubject() {
        int roll = rollDie(NeutralOracleTables.SUBJECT_TABLE.length);
        return NeutralOracleTables.SUBJECT_TABLE[roll - 1];
    }

    public String lookupRandomEvent() {
        int roll = rollDie(NeutralOracleTables.RANDOM_EVENTS_TABLE.length);
        return NeutralOracleTables.RANDOM_EVENTS_TABLE[roll - 1];
    }

    public String lookupSceneAlteration() {
        int roll = rollDie(NeutralOracleTables.SCENE_ALTERATION_TABLE.length);
        return NeutralOracleTables.SCENE_ALTERATION_TABLE[roll - 1];
    }

    public String lookupMeaning() {
        int roll = rollDie(NeutralOracleTables.MEANING_TABLE.length);
        return NeutralOracleTables.MEANING_TABLE[roll - 1];
    }

    public String lookupAction2() {
        int roll = rollDie(NeutralOracleTables.ACTIONS_2.length);
        return NeutralOracleTables.ACTIONS_2[roll - 1];
    }

    public String lookupArmyDescriptor() {
        int roll = rollDie(NeutralOracleTables.ARMY_DESCRIPTORS.length);
        return NeutralOracleTables.ARMY_DESCRIPTORS[roll - 1];
    }

    public String lookupCavernDescriptor() {
        int roll = rollDie(NeutralOracleTables.CAVERN_DESCRIPTORS.length);
        return NeutralOracleTables.CAVERN_DESCRIPTORS[roll - 1];
    }

    public String lookupCharacterActionsCombat() {
        int roll = rollDie(NeutralOracleTables.CHARACTER_ACTIONS_COMBAT.length);
        return NeutralOracleTables.CHARACTER_ACTIONS_COMBAT[roll - 1];
    }

    public String lookupCharacterActionsGeneral() {
        int roll = rollDie(NeutralOracleTables.CHARACTER_ACTIONS_GENERAL.length);
        return NeutralOracleTables.CHARACTER_ACTIONS_GENERAL[roll - 1];
    }

    public String lookupCharacterAppearance() {
        int roll = rollDie(NeutralOracleTables.CHARACTER_APPEARANCE.length);
        return NeutralOracleTables.CHARACTER_APPEARANCE[roll - 1];
    }

    public String lookupCharacterBackground() {
        int roll = rollDie(NeutralOracleTables.CHARACTER_BACKGROUND.length);
        return NeutralOracleTables.CHARACTER_BACKGROUND[roll - 1];
    }

    public String lookupCharacterConversations() {
        int roll = rollDie(NeutralOracleTables.CHARACTER_CONVERSATIONS.length);
        return NeutralOracleTables.CHARACTER_CONVERSATIONS[roll - 1];
    }

    public String lookupCharacterDescriptors() {
        int roll = rollDie(NeutralOracleTables.CHARACTER_DESCRIPTORS.length);
        return NeutralOracleTables.CHARACTER_DESCRIPTORS[roll - 1];
    }

    public String lookupCharacterIdentity() {
        int roll = rollDie(NeutralOracleTables.CHARACTER_IDENTITY.length);
        return NeutralOracleTables.CHARACTER_IDENTITY[roll - 1];
    }

    public String lookupCharacterMotivations() {
        int roll = rollDie(NeutralOracleTables.CHARACTER_MOTIVATIONS.length);
        return NeutralOracleTables.CHARACTER_MOTIVATIONS[roll - 1];
    }

    public String lookupCharacterPersonality() {
        int roll = rollDie(NeutralOracleTables.CHARACTER_PERSONALITY.length);
        return NeutralOracleTables.CHARACTER_PERSONALITY[roll - 1];
    }

    public String lookupCharacterSkills() {
        int roll = rollDie(NeutralOracleTables.CHARACTER_SKILLS.length);
        return NeutralOracleTables.CHARACTER_SKILLS[roll - 1];
    }

    public String lookupCharacterTraitsFlaws() {
        int roll = rollDie(NeutralOracleTables.CHARACTER_TRAITS_FLAWS.length);
        return NeutralOracleTables.CHARACTER_TRAITS_FLAWS[roll - 1];
    }

    public String lookupCityDescriptors() {
        int roll = rollDie(NeutralOracleTables.CITY_DESCRIPTORS.length);
        return NeutralOracleTables.CITY_DESCRIPTORS[roll - 1];
    }

    public String lookupCivilizationDescriptors() {
        int roll = rollDie(NeutralOracleTables.CIVILIZATION_DESCRIPTORS.length);
        return NeutralOracleTables.CIVILIZATION_DESCRIPTORS[roll - 1];
    }

    public String lookupCreatureDescriptors() {
        int roll = rollDie(NeutralOracleTables.CREATURE_DESCRIPTORS.length);
        return NeutralOracleTables.CREATURE_DESCRIPTORS[roll - 1];
    }

    public String lookupCrypticMessage() {
        int roll = rollDie(NeutralOracleTables.CRYPTIC_MESSAGE.length);
        return NeutralOracleTables.CRYPTIC_MESSAGE[roll - 1];
    }

    public String lookupCurses() {
        int roll = rollDie(NeutralOracleTables.CURSES.length);
        return NeutralOracleTables.CURSES[roll - 1];
    }

    public String lookupDescriptions() {
        int roll = rollDie(NeutralOracleTables.DESCRIPTIONS.length);
        return NeutralOracleTables.DESCRIPTIONS[roll - 1];
    }

    public String lookupDescriptions2() {
        int roll = rollDie(NeutralOracleTables.DESCRIPTIONS_2.length);
        return NeutralOracleTables.DESCRIPTIONS_2[roll - 1];
    }

    public String lookupDomicileDescriptors() {
        int roll = rollDie(NeutralOracleTables.DOMICILE_DESCRIPTORS.length);
        return NeutralOracleTables.DOMICILE_DESCRIPTORS[roll - 1];
    }

    public String lookupDungeonDescriptors() {
        int roll = rollDie(NeutralOracleTables.DUNGEON_DESCRIPTORS.length);
        return NeutralOracleTables.DUNGEON_DESCRIPTORS[roll - 1];
    }

    public String lookupDungeonTraps() {
        int roll = rollDie(NeutralOracleTables.DUNGEON_TRAPS.length);
        return NeutralOracleTables.DUNGEON_TRAPS[roll - 1];
    }

    public String lookupForestDescriptors() {
        int roll = rollDie(NeutralOracleTables.FOREST_DESCRIPTORS.length);
        return NeutralOracleTables.FOREST_DESCRIPTORS[roll - 1];
    }

    public String lookupGods() {
        int roll = rollDie(NeutralOracleTables.GODS.length);
        return NeutralOracleTables.GODS[roll - 1];
    }

    public String lookupLegends() {
        int roll = rollDie(NeutralOracleTables.LEGENDS.length);
        return NeutralOracleTables.LEGENDS[roll - 1];
    }

    public String lookupLocations() {
        int roll = rollDie(NeutralOracleTables.LOCATIONS.length);
        return NeutralOracleTables.LOCATIONS[roll - 1];
    }

    public String lookupMagicItemDescriptors() {
        int roll = rollDie(NeutralOracleTables.MAGIC_ITEM_DESCRIPTORS.length);
        return NeutralOracleTables.MAGIC_ITEM_DESCRIPTORS[roll - 1];
    }

    public String lookupMutationDescriptors() {
        int roll = rollDie(NeutralOracleTables.MUTATION_DESCRIPTORS.length);
        return NeutralOracleTables.MUTATION_DESCRIPTORS[roll - 1];
    }

    public String lookupNames() {
        int roll = rollDie(NeutralOracleTables.NAMES.length);
        return NeutralOracleTables.NAMES[roll - 1];
    }

    public String lookupNobleHouse() {
        int roll = rollDie(NeutralOracleTables.NOBLE_HOUSE.length);
        return NeutralOracleTables.NOBLE_HOUSE[roll - 1];
    }

    public String lookupObjects() {
        int roll = rollDie(NeutralOracleTables.OBJECTS.length);
        return NeutralOracleTables.OBJECTS[roll - 1];
    }

    public String lookupPlotTwists() {
        int roll = rollDie(NeutralOracleTables.PLOT_TWISTS.length);
        return NeutralOracleTables.PLOT_TWISTS[roll - 1];
    }

    public String lookupPowers() {
        int roll = rollDie(NeutralOracleTables.POWERS.length);
        return NeutralOracleTables.POWERS[roll - 1];
    }

    public String lookupScavengingResults() {
        int roll = rollDie(NeutralOracleTables.SCAVENGING_RESULTS.length);
        return NeutralOracleTables.SCAVENGING_RESULTS[roll - 1];
    }

    public String lookupSmells() {
        int roll = rollDie(NeutralOracleTables.SMELLS.length);
        return NeutralOracleTables.SMELLS[roll - 1];
    }

    public String lookupSounds() {
        int roll = rollDie(NeutralOracleTables.SOUNDS.length);
        return NeutralOracleTables.SOUNDS[roll - 1];
    }

    public String lookupSpellEffects() {
        int roll = rollDie(NeutralOracleTables.SPELL_EFFECTS.length);
        return NeutralOracleTables.SPELL_EFFECTS[roll - 1];
    }

    public String lookupStarshipDescriptors() {
        int roll = rollDie(NeutralOracleTables.STARSHIP_DESCRIPTORS.length);
        return NeutralOracleTables.STARSHIP_DESCRIPTORS[roll - 1];
    }

    public String lookupTerrainDescriptors() {
        int roll = rollDie(NeutralOracleTables.TERRAIN_DESCRIPTORS.length);
        return NeutralOracleTables.TERRAIN_DESCRIPTORS[roll - 1];
    }

    public String lookupUndeadDescriptors() {
        int roll = rollDie(NeutralOracleTables.UNDEAD_DESCRIPTORS.length);
        return NeutralOracleTables.UNDEAD_DESCRIPTORS[roll - 1];
    }

    public String lookupVisionsDreams() {
        int roll = rollDie(NeutralOracleTables.VISIONS_DREAMS.length);
        return NeutralOracleTables.VISIONS_DREAMS[roll - 1];
    }

    /**
     * Seed only this lookup facade. The shared {@link DiceRollerService} remains unchanged, while
     * repeated calls on two equally seeded services produce the same bounded table sequence.
     */
    public void setRandomSeed(long seed) {
        seededRandom = new Random(seed);
    }

    private int rollDie(int sides) {
        Random random = seededRandom;
        return random == null ? diceRollerService.rollDie(sides) : random.nextInt(sides) + 1;
    }
}
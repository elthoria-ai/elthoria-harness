package ai.elthoria.scene;

import ai.elthoria.constants.MythicGMETables;
import ai.elthoria.models.dto.InvestigationResult;
import ai.elthoria.models.dto.NPCGenerationResult;
import ai.elthoria.models.dto.SceneFinishResult;
import ai.elthoria.models.dto.SceneStartResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Framework-neutral Mythic scene and NPC generation runtime.
 *
 * <p>The runtime owns table selection, seeded randomness, scene descriptors,
 * investigation outcomes, and NPC generation. Hosts can wrap these policies
 * with Spring, HTTP, persistence, or other transport concerns.</p>
 */
public final class MythicSceneRuntime {

    private Random random;

    public MythicSceneRuntime() {
        this.random = new Random();
    }

    public void setRandomSeed(long seed) {
        this.random = new Random(seed);
    }

    public List<String> rollDescriptors(String tableType, int n) {
        String[] table = getTable(tableType);
        List<String> descriptors = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            descriptors.add(table[random.nextInt(table.length)]);
        }
        return descriptors;
    }

    public SceneStartResult startScene() {
        rollD100();
        rollD100();
        return new SceneStartResult(
                rollDescriptors("locations", 4),
                rollDescriptors("smells", 3),
                rollDescriptors("sounds", 5),
                rollDescriptors("terrainDescriptors", 5),
                rollDescriptors("dungeonDescriptors", 5),
                rollDescriptors("scavengingResults", 5));
    }

    public NPCGenerationResult generateNPC() {
        return new NPCGenerationResult(
                rollDescriptors("characterAppearance", 5),
                rollDescriptors("characterIdentity", 5),
                rollDescriptors("characterMotivations", 5),
                rollDescriptors("characterDescriptors", 5),
                rollDescriptors("characterBackground", 5),
                rollDescriptors("characterTraitsFlaws", 5),
                rollDescriptors("characterSkills", 5),
                rollDescriptors("characterConversations", 10));
    }

    public SceneFinishResult finishScene(int d20Result, int threshold) {
        boolean interruptionFate = random.nextBoolean();
        boolean investigationSuccess = d20Result >= threshold;
        InvestigationResult investigationResult = null;
        if (investigationSuccess) {
            String trigger = new String[]{"sound", "smell", "sight"}[random.nextInt(3)];
            switch (trigger) {
                case "sound":
                    investigationResult = new InvestigationResult(trigger, rollDescriptors("sounds", 5));
                    break;
                case "smell":
                    investigationResult = new InvestigationResult(trigger, rollDescriptors("smells", 3));
                    break;
                case "sight":
                    investigationResult = new InvestigationResult(trigger, rollDescriptors("terrainDescriptors", 5));
                    break;
                default:
                    throw new IllegalStateException("Unsupported investigation trigger: " + trigger);
            }
        }
        return new SceneFinishResult(interruptionFate, investigationSuccess, investigationResult);
    }

    private int rollD100() {
        return random.nextInt(100) + 1;
    }

    private String[] getTable(String tableType) {
        switch (tableType) {
            case "actions": return MythicGMETables.ACTIONS;
            case "actions2": return MythicGMETables.ACTIONS_2;
            case "armyDescriptors": return MythicGMETables.ARMY_DESCRIPTORS;
            case "cavernDescriptors": return MythicGMETables.CAVERN_DESCRIPTORS;
            case "characterActionsCombat": return MythicGMETables.CHARACTER_ACTIONS_COMBAT;
            case "characterActionsGeneral": return MythicGMETables.CHARACTER_ACTIONS_GENERAL;
            case "characterAppearance": return MythicGMETables.CHARACTER_APPEARANCE;
            case "characterBackground": return MythicGMETables.CHARACTER_BACKGROUND;
            case "characterConversations": return MythicGMETables.CHARACTER_CONVERSATIONS;
            case "characterDescriptors": return MythicGMETables.CHARACTER_DESCRIPTORS;
            case "characterIdentity": return MythicGMETables.CHARACTER_IDENTITY;
            case "characterMotivations": return MythicGMETables.CHARACTER_MOTIVATIONS;
            case "characterPersonality": return MythicGMETables.CHARACTER_PERSONALITY;
            case "characters": return MythicGMETables.CHARACTERS;
            case "characterSkills": return MythicGMETables.CHARACTER_SKILLS;
            case "characterTraitsFlaws": return MythicGMETables.CHARACTER_TRAITS_FLAWS;
            case "cityDescriptors": return MythicGMETables.CITY_DESCRIPTORS;
            case "civilizationDescriptors": return MythicGMETables.CIVILIZATION_DESCRIPTORS;
            case "creatureDescriptors": return MythicGMETables.CREATURE_DESCRIPTORS;
            case "crypticMessage": return MythicGMETables.CRYPTIC_MESSAGE;
            case "curses": return MythicGMETables.CURSES;
            case "descriptions": return MythicGMETables.DESCRIPTIONS;
            case "descriptions2": return MythicGMETables.DESCRIPTIONS_2;
            case "domicileDescriptors": return MythicGMETables.DOMICILE_DESCRIPTORS;
            case "dungeonDescriptors": return MythicGMETables.DUNGEON_DESCRIPTORS;
            case "dungeonTraps": return MythicGMETables.DUNGEON_TRAPS;
            case "forestDescriptors": return MythicGMETables.FOREST_DESCRIPTORS;
            case "gods": return MythicGMETables.GODS;
            case "legends": return MythicGMETables.LEGENDS;
            case "locations": return MythicGMETables.LOCATIONS;
            case "magicItemDescriptors": return MythicGMETables.MAGIC_ITEM_DESCRIPTORS;
            case "mutationDescriptors": return MythicGMETables.MUTATION_DESCRIPTORS;
            case "names": return MythicGMETables.NAMES;
            case "nobleHouse": return MythicGMETables.NOBLE_HOUSE;
            case "objects": return MythicGMETables.OBJECTS;
            case "plotTwists": return MythicGMETables.PLOT_TWISTS;
            case "powers": return MythicGMETables.POWERS;
            case "scavengingResults": return MythicGMETables.SCAVENGING_RESULTS;
            case "smells": return MythicGMETables.SMELLS;
            case "sounds": return MythicGMETables.SOUNDS;
            case "spellEffects": return MythicGMETables.SPELL_EFFECTS;
            case "starshipDescriptors": return MythicGMETables.STARSHIP_DESCRIPTORS;
            case "terrainDescriptors": return MythicGMETables.TERRAIN_DESCRIPTORS;
            case "undeadDescriptors": return MythicGMETables.UNDEAD_DESCRIPTORS;
            case "visionsDreams": return MythicGMETables.VISIONS_DREAMS;
            default: throw new IllegalArgumentException("Invalid table type: " + tableType);
        }
    }
}

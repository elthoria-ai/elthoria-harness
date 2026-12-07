package ai.elthoria.controllers;


import ai.elthoria.services.DiceRollerService;
import ai.elthoria.services.TableLookupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@RestController
@RequestMapping("/api/dice")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class DiceRollerController {

    @Autowired
    private DiceRollerService diceRollerService;

    @Autowired
    private TableLookupService tableLookupService;

    @GetMapping("/roll/{sides}")
    public ResponseEntity<Integer> rollDie(@PathVariable int sides) {
        return ResponseEntity.ok(diceRollerService.rollDie(sides));
    }

    @GetMapping("/chaosFactor")
    public ResponseEntity<Integer> lookupChaosFactor() {
        return ResponseEntity.ok(tableLookupService.lookupChaosFactor());
    }

    @GetMapping("/eventMeaning")
    public ResponseEntity<String> lookupEventMeaning() {
        return ResponseEntity.ok(tableLookupService.lookupMeaning());
    }

    /**
     * Roll on a specific table by name
     * @param tableName The table name (e.g., CHARACTER_APPEARANCE, TERRAIN_DESCRIPTORS)
     * @return The roll result
     */
    @GetMapping("/table/{tableName}")
    public ResponseEntity<String> rollTable(@PathVariable String tableName) {
        String result = lookupByTableName(tableName.toUpperCase());
        if (result == null) {
            return ResponseEntity.badRequest().body("Unknown table: " + tableName);
        }
        return ResponseEntity.ok(result);
    }

    /**
     * Roll on multiple tables at once (batch request)
     * @param request List of table names to roll on
     * @return Map of table name to result
     */
    @PostMapping("/tables/batch")
    public ResponseEntity<Map<String, String>> rollMultipleTables(@RequestBody List<String> tableNames) {
        Map<String, String> results = new LinkedHashMap<>();
        for (String tableName : tableNames) {
            String result = lookupByTableName(tableName.toUpperCase());
            if (result != null) {
                results.put(tableName.toUpperCase(), result);
            }
        }
        return ResponseEntity.ok(results);
    }

    /**
     * Roll multiple random tables from specified categories
     * @param categories List of categories (CHARACTER, LOCATION, CREATURE, SENSORY, STORY, CORE)
     * @param count Number of rolls per category (default 2)
     * @return Map of table name to result
     */
    @PostMapping("/tables/random-by-category")
    public ResponseEntity<Map<String, String>> rollRandomFromCategories(
            @RequestBody List<String> categories,
            @RequestParam(defaultValue = "2") int count) {
        Map<String, String> results = new LinkedHashMap<>();
        Random random = new Random();

        for (String category : categories) {
            List<String> tablesInCategory = getTablesForCategory(category.toUpperCase());
            for (int i = 0; i < Math.min(count, tablesInCategory.size()); i++) {
                String tableName = tablesInCategory.get(random.nextInt(tablesInCategory.size()));
                String result = lookupByTableName(tableName);
                if (result != null) {
                    // Use a unique key in case we roll the same table twice
                    String key = tableName + (i > 0 ? "_" + (i + 1) : "");
                    results.put(key, result);
                }
            }
        }
        return ResponseEntity.ok(results);
    }

    /**
     * Get a complete set of pre-rolled tables for exploration generation
     * @param count Number of rolls per category type
     */
    @GetMapping("/tables/exploration-set")
    public ResponseEntity<Map<String, Object>> getExplorationTableSet(
            @RequestParam(defaultValue = "2") int characterRolls,
            @RequestParam(defaultValue = "3") int locationRolls,
            @RequestParam(defaultValue = "2") int sensoryRolls,
            @RequestParam(defaultValue = "1") int creatureRolls,
            @RequestParam(defaultValue = "1") int storyRolls) {

        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, String>> rolls = new ArrayList<>();

        // Character rolls
        for (int i = 0; i < characterRolls; i++) {
            rolls.add(createRoll("CHARACTER_APPEARANCE", tableLookupService.lookupCharacterAppearance()));
            rolls.add(createRoll("CHARACTER_PERSONALITY", tableLookupService.lookupCharacterPersonality()));
        }

        // Location rolls
        for (int i = 0; i < locationRolls; i++) {
            rolls.add(createRoll("TERRAIN_DESCRIPTORS", tableLookupService.lookupTerrainDescriptors()));
            rolls.add(createRoll("DUNGEON_DESCRIPTORS", tableLookupService.lookupDungeonDescriptors()));
        }

        // Sensory rolls
        for (int i = 0; i < sensoryRolls; i++) {
            rolls.add(createRoll("SOUNDS", tableLookupService.lookupSounds()));
            rolls.add(createRoll("SMELLS", tableLookupService.lookupSmells()));
        }

        // Creature rolls
        for (int i = 0; i < creatureRolls; i++) {
            rolls.add(createRoll("CREATURE_DESCRIPTORS", tableLookupService.lookupCreatureDescriptors()));
        }

        // Story rolls
        for (int i = 0; i < storyRolls; i++) {
            rolls.add(createRoll("PLOT_TWISTS", tableLookupService.lookupPlotTwists()));
        }

        result.put("rolls", rolls);
        result.put("totalRolls", rolls.size());

        return ResponseEntity.ok(result);
    }

    private Map<String, String> createRoll(String tableName, String result) {
        Map<String, String> roll = new LinkedHashMap<>();
        roll.put("table", tableName);
        roll.put("result", result);
        return roll;
    }

    private String lookupByTableName(String tableName) {
        return switch (tableName) {
            case "CHARACTER_APPEARANCE" -> tableLookupService.lookupCharacterAppearance();
            case "CHARACTER_PERSONALITY" -> tableLookupService.lookupCharacterPersonality();
            case "CHARACTER_BACKGROUND" -> tableLookupService.lookupCharacterBackground();
            case "CHARACTER_MOTIVATIONS" -> tableLookupService.lookupCharacterMotivations();
            case "CHARACTER_TRAITS_FLAWS" -> tableLookupService.lookupCharacterTraitsFlaws();
            case "CHARACTER_IDENTITY" -> tableLookupService.lookupCharacterIdentity();
            case "CHARACTER_SKILLS" -> tableLookupService.lookupCharacterSkills();
            case "CHARACTER_CONVERSATIONS" -> tableLookupService.lookupCharacterConversations();
            case "CHARACTER_DESCRIPTORS" -> tableLookupService.lookupCharacterDescriptors();
            case "CHARACTER_ACTIONS_COMBAT" -> tableLookupService.lookupCharacterActionsCombat();
            case "CHARACTER_ACTIONS_GENERAL" -> tableLookupService.lookupCharacterActionsGeneral();
            case "TERRAIN_DESCRIPTORS" -> tableLookupService.lookupTerrainDescriptors();
            case "FOREST_DESCRIPTORS" -> tableLookupService.lookupForestDescriptors();
            case "CAVERN_DESCRIPTORS" -> tableLookupService.lookupCavernDescriptor();
            case "DUNGEON_DESCRIPTORS" -> tableLookupService.lookupDungeonDescriptors();
            case "CITY_DESCRIPTORS" -> tableLookupService.lookupCityDescriptors();
            case "DOMICILE_DESCRIPTORS" -> tableLookupService.lookupDomicileDescriptors();
            case "CIVILIZATION_DESCRIPTORS" -> tableLookupService.lookupCivilizationDescriptors();
            case "LOCATIONS" -> tableLookupService.lookupLocations();
            case "CREATURE_DESCRIPTORS" -> tableLookupService.lookupCreatureDescriptors();
            case "UNDEAD_DESCRIPTORS" -> tableLookupService.lookupUndeadDescriptors();
            case "MUTATION_DESCRIPTORS" -> tableLookupService.lookupMutationDescriptors();
            case "MAGIC_ITEM_DESCRIPTORS" -> tableLookupService.lookupMagicItemDescriptors();
            case "OBJECTS" -> tableLookupService.lookupObjects();
            case "SMELLS" -> tableLookupService.lookupSmells();
            case "SOUNDS" -> tableLookupService.lookupSounds();
            case "DESCRIPTIONS" -> tableLookupService.lookupDescriptions();
            case "DESCRIPTIONS_2" -> tableLookupService.lookupDescriptions2();
            case "PLOT_TWISTS" -> tableLookupService.lookupPlotTwists();
            case "CRYPTIC_MESSAGE" -> tableLookupService.lookupCrypticMessage();
            case "VISIONS_DREAMS" -> tableLookupService.lookupVisionsDreams();
            case "LEGENDS" -> tableLookupService.lookupLegends();
            case "ARMY_DESCRIPTORS" -> tableLookupService.lookupArmyDescriptor();
            case "NOBLE_HOUSE" -> tableLookupService.lookupNobleHouse();
            case "GODS" -> tableLookupService.lookupGods();
            case "POWERS" -> tableLookupService.lookupPowers();
            case "CURSES" -> tableLookupService.lookupCurses();
            case "SPELL_EFFECTS" -> tableLookupService.lookupSpellEffects();
            case "DUNGEON_TRAPS" -> tableLookupService.lookupDungeonTraps();
            case "SCAVENGING_RESULTS" -> tableLookupService.lookupScavengingResults();
            case "STARSHIP_DESCRIPTORS" -> tableLookupService.lookupStarshipDescriptors();
            case "NAMES" -> tableLookupService.lookupNames();
            case "ACTION" -> tableLookupService.lookupAction();
            case "ACTION_2" -> tableLookupService.lookupAction2();
            case "SUBJECT" -> tableLookupService.lookupSubject();
            case "MEANING" -> tableLookupService.lookupMeaning();
            case "EVENT_FOCUS" -> tableLookupService.lookupEventFocus();
            case "RANDOM_EVENT" -> tableLookupService.lookupRandomEvent();
            case "SCENE_ALTERATION" -> tableLookupService.lookupSceneAlteration();
            default -> null;
        };
    }

    private List<String> getTablesForCategory(String category) {
        return switch (category) {
            case "CHARACTER" -> List.of(
                "CHARACTER_APPEARANCE", "CHARACTER_PERSONALITY", "CHARACTER_BACKGROUND",
                "CHARACTER_MOTIVATIONS", "CHARACTER_TRAITS_FLAWS", "CHARACTER_IDENTITY",
                "CHARACTER_SKILLS", "CHARACTER_DESCRIPTORS"
            );
            case "LOCATION" -> List.of(
                "TERRAIN_DESCRIPTORS", "FOREST_DESCRIPTORS", "CAVERN_DESCRIPTORS",
                "DUNGEON_DESCRIPTORS", "CITY_DESCRIPTORS", "DOMICILE_DESCRIPTORS",
                "CIVILIZATION_DESCRIPTORS", "LOCATIONS"
            );
            case "CREATURE" -> List.of(
                "CREATURE_DESCRIPTORS", "UNDEAD_DESCRIPTORS", "MUTATION_DESCRIPTORS"
            );
            case "OBJECT" -> List.of(
                "MAGIC_ITEM_DESCRIPTORS", "OBJECTS"
            );
            case "SENSORY" -> List.of(
                "SMELLS", "SOUNDS", "DESCRIPTIONS", "DESCRIPTIONS_2"
            );
            case "STORY" -> List.of(
                "PLOT_TWISTS", "CRYPTIC_MESSAGE", "VISIONS_DREAMS", "LEGENDS"
            );
            case "CORE" -> List.of(
                "ACTION", "ACTION_2", "SUBJECT", "MEANING", "EVENT_FOCUS", "RANDOM_EVENT", "SCENE_ALTERATION"
            );
            default -> List.of();
        };
    }
}

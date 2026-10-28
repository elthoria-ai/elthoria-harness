package ai.elthoria.worldsim.engine.content;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NeutralOracleTablesTest {

    @Test
    void everyCompatibilityArrayResolvesToTheSameNeutralEntries() {
        assertArrayEquals(new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9}, NeutralOracleTables.CHAOS_FACTOR_TABLE);
        for (Map.Entry<String, String[]> table : compatibilityTables().entrySet()) {
            assertArrayEquals(table.getValue(),
                    NeutralOracleTables.entries(table.getKey()).toArray(String[]::new),
                    table.getKey());
        }
    }

    @Test
    void preservesTableIdInsertionOrder() {
        assertEquals(List.of(
                "event_focus", "event_focus_table", "action", "action_table", "subject", "subject_table",
                "random_event", "random_events", "random_events_table", "scene_alteration",
                "scene_alteration_table", "meaning", "meaning_table", "actions", "actions_2", "actions_2_table",
                "locations", "location_descriptors", "domicile_descriptors", "city_descriptors", "forest_descriptors",
                "cavern_descriptors", "terrain_descriptors", "dungeon_descriptors", "dungeon_traps", "smells",
                "descriptions", "descriptions_2", "sounds", "character_actions_combat", "character_actions_general",
                "character_conversations", "character_motivations", "character_appearance", "character_background",
                "character_descriptors", "character_identity", "character_personality", "character_skills",
                "character_traits_flaws", "characters", "creature_descriptors", "undead_descriptors",
                "mutation_descriptors", "plot_twists", "cryptic_message", "visions_dreams", "legends", "curses",
                "magic_item_descriptors", "spell_effects", "powers", "objects", "scavenging_results", "names",
                "army_descriptors", "civilization_descriptors", "gods", "noble_house", "starship_descriptors"),
                new ArrayList<>(NeutralOracleTables.tableIds()));
    }

    @Test
    void normalizesDisplayResourceAndSuffixFormsAndBlankInputs() {
        List<String> expected = NeutralOracleTables.entries("event_focus");

        assertEquals(expected, NeutralOracleTables.entries(" Event Focus "));
        assertEquals(expected, NeutralOracleTables.entries("event-focus"));
        assertEquals(expected, NeutralOracleTables.entries("resource\\tables\\event_focus_table.json"));
        assertEquals(expected, NeutralOracleTables.entries("event_focus_table"));
        assertTrue(NeutralOracleTables.entries(null).isEmpty());
        assertTrue(NeutralOracleTables.entries("  ").isEmpty());
    }

    @Test
    void selectsSpecificTagFallbacksAndHandlesNullTags() {
        assertEquals(NeutralOracleTables.CREATURE_DESCRIPTOR_VALUES,
                NeutralOracleTables.entriesForTag("creature"));
        assertEquals(NeutralOracleTables.OBJECT_VALUES,
                NeutralOracleTables.entriesForTag("Item"));
        assertEquals(NeutralOracleTables.CHARACTER_DESCRIPTOR_VALUES,
                NeutralOracleTables.entriesForTag("character"));
        assertEquals(NeutralOracleTables.ACTION_DESCRIPTORS,
                NeutralOracleTables.entriesForTag(null));
        assertEquals(NeutralOracleTables.ACTION_DESCRIPTORS,
                NeutralOracleTables.entriesForTag("  "));
    }

    @Test
    void rollsOnlyNeutralValuesAndHonorsRequestedCount() {
        List<String> values = NeutralOracleTables.roll("objects", 5, new Random(17));

        assertFalse(values.isEmpty());
        assertEquals(5, values.size());
        assertTrue(values.stream().noneMatch(value -> value.toLowerCase().contains("mythic")));
    }

    private static Map<String, String[]> compatibilityTables() {
        Map<String, String[]> tables = new LinkedHashMap<>();
        tables.put("event_focus", NeutralOracleTables.EVENT_FOCUS_TABLE);
        tables.put("action", NeutralOracleTables.ACTION_TABLE);
        tables.put("subject", NeutralOracleTables.SUBJECT_TABLE);
        tables.put("random_events", NeutralOracleTables.RANDOM_EVENTS_TABLE);
        tables.put("scene_alteration", NeutralOracleTables.SCENE_ALTERATION_TABLE);
        tables.put("meaning", NeutralOracleTables.MEANING_TABLE);
        tables.put("actions_2", NeutralOracleTables.ACTIONS_2);
        tables.put("army_descriptors", NeutralOracleTables.ARMY_DESCRIPTORS);
        tables.put("cavern_descriptors", NeutralOracleTables.CAVERN_DESCRIPTORS);
        tables.put("character_actions_combat", NeutralOracleTables.CHARACTER_ACTIONS_COMBAT);
        tables.put("character_actions_general", NeutralOracleTables.CHARACTER_ACTIONS_GENERAL);
        tables.put("character_appearance", NeutralOracleTables.CHARACTER_APPEARANCE);
        tables.put("character_background", NeutralOracleTables.CHARACTER_BACKGROUND);
        tables.put("character_conversations", NeutralOracleTables.CHARACTER_CONVERSATIONS);
        tables.put("character_descriptors", NeutralOracleTables.CHARACTER_DESCRIPTORS);
        tables.put("character_identity", NeutralOracleTables.CHARACTER_IDENTITY);
        tables.put("character_motivations", NeutralOracleTables.CHARACTER_MOTIVATIONS);
        tables.put("character_personality", NeutralOracleTables.CHARACTER_PERSONALITY);
        tables.put("character_skills", NeutralOracleTables.CHARACTER_SKILLS);
        tables.put("character_traits_flaws", NeutralOracleTables.CHARACTER_TRAITS_FLAWS);
        tables.put("city_descriptors", NeutralOracleTables.CITY_DESCRIPTORS);
        tables.put("civilization_descriptors", NeutralOracleTables.CIVILIZATION_DESCRIPTORS);
        tables.put("creature_descriptors", NeutralOracleTables.CREATURE_DESCRIPTORS);
        tables.put("cryptic_message", NeutralOracleTables.CRYPTIC_MESSAGE);
        tables.put("curses", NeutralOracleTables.CURSES);
        tables.put("descriptions", NeutralOracleTables.DESCRIPTIONS);
        tables.put("descriptions_2", NeutralOracleTables.DESCRIPTIONS_2);
        tables.put("domicile_descriptors", NeutralOracleTables.DOMICILE_DESCRIPTORS);
        tables.put("dungeon_descriptors", NeutralOracleTables.DUNGEON_DESCRIPTORS);
        tables.put("dungeon_traps", NeutralOracleTables.DUNGEON_TRAPS);
        tables.put("forest_descriptors", NeutralOracleTables.FOREST_DESCRIPTORS);
        tables.put("gods", NeutralOracleTables.GODS);
        tables.put("legends", NeutralOracleTables.LEGENDS);
        tables.put("locations", NeutralOracleTables.LOCATIONS);
        tables.put("magic_item_descriptors", NeutralOracleTables.MAGIC_ITEM_DESCRIPTORS);
        tables.put("mutation_descriptors", NeutralOracleTables.MUTATION_DESCRIPTORS);
        tables.put("names", NeutralOracleTables.NAMES);
        tables.put("noble_house", NeutralOracleTables.NOBLE_HOUSE);
        tables.put("objects", NeutralOracleTables.OBJECTS);
        tables.put("plot_twists", NeutralOracleTables.PLOT_TWISTS);
        tables.put("powers", NeutralOracleTables.POWERS);
        tables.put("scavenging_results", NeutralOracleTables.SCAVENGING_RESULTS);
        tables.put("smells", NeutralOracleTables.SMELLS);
        tables.put("sounds", NeutralOracleTables.SOUNDS);
        tables.put("spell_effects", NeutralOracleTables.SPELL_EFFECTS);
        tables.put("starship_descriptors", NeutralOracleTables.STARSHIP_DESCRIPTORS);
        tables.put("terrain_descriptors", NeutralOracleTables.TERRAIN_DESCRIPTORS);
        tables.put("undead_descriptors", NeutralOracleTables.UNDEAD_DESCRIPTORS);
        tables.put("visions_dreams", NeutralOracleTables.VISIONS_DREAMS);
        return tables;
    }
}

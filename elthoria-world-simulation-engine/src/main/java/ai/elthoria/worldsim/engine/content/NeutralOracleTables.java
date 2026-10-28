package ai.elthoria.worldsim.engine.content;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.random.RandomGenerator;

/**
 * Small provider-neutral oracle defaults used when a campaign has not supplied tables.
 *
 * <p>These values are intentionally independent, generic seed content. Imported Markdown/CSV
 * tables and inline table snapshots remain the authoritative customization path.</p>
 */
public final class NeutralOracleTables {

    public static final List<String> EVENT_FOCUS = List.of(
            "A nearby settlement", "A trusted ally", "A rival group", "A useful resource",
            "A difficult route", "An unresolved question");
    public static final List<String> ACTION = List.of(
            "changes", "reveals", "blocks", "offers", "moves", "withholds");
    public static final List<String> SUBJECT = List.of(
            "a letter", "a meeting", "a boundary", "a promise", "a supply", "a rumor");
    public static final List<String> RANDOM_EVENTS = List.of(
            "An unexpected visitor arrives", "A route becomes unsafe",
            "A useful resource is found", "A message is misunderstood");
    public static final List<String> SCENE_ALTERATION = List.of(
            "The weather shifts", "A bystander interrupts", "The route changes",
            "A useful clue appears");
    public static final List<String> MEANING = List.of(
            "a chance meeting", "a sudden delay", "a quiet offer", "a difficult choice");
    public static final List<String> ACTIONS_2_VALUES = List.of(
            "approaches", "retreats", "waits", "seeks", "guards", "shares");

    public static final List<String> LOCATION_DESCRIPTORS = List.of(
            "a narrow road", "a quiet courtyard", "a weathered bridge", "a shared workshop");
    public static final List<String> TERRAIN_DESCRIPTOR_VALUES = List.of(
            "open ground", "uneven stone", "low brush", "a sheltered rise");
    public static final List<String> DUNGEON_DESCRIPTOR_VALUES = List.of(
            "a worn passage", "a simple chamber", "a blocked stair", "a marked doorway");
    public static final List<String> SENSORY_DESCRIPTORS = List.of(
            "rain", "woodsmoke", "fresh earth", "spiced tea");
    public static final List<String> SOUND_DESCRIPTORS = List.of(
            "distant voices", "running water", "creaking timber", "wind through leaves");
    public static final List<String> CHARACTER_DESCRIPTOR_VALUES = List.of(
            "careful", "curious", "reserved", "helpful");
    public static final List<String> CREATURE_DESCRIPTOR_VALUES = List.of(
            "alert", "solitary", "restless", "well-adapted");
    public static final List<String> STORY_DESCRIPTORS = List.of(
            "A promise needs testing", "A hidden cost becomes clear",
            "A small choice opens a new path", "An old disagreement returns");
    public static final List<String> OBJECT_DESCRIPTORS = List.of(
            "carefully made", "well-balanced", "marked by use", "unfamiliar");
    public static final List<String> OBJECT_VALUES = List.of(
            "a map", "a tool", "a token", "a bundle", "a key");
    public static final List<String> NAME_VALUES = List.of("Arin", "Bela", "Caro", "Daro");
    public static final List<String> WORLD_DESCRIPTORS = List.of(
            "a local custom", "a shared tradition", "a public duty", "a private hope");
    public static final List<String> ACTION_DESCRIPTORS = List.of(
            "a careful exchange", "a firm refusal", "a timely request", "a measured response");

    /** Compatibility-shaped arrays for the generic dice lookup facade. */
    public static final int[] CHAOS_FACTOR_TABLE = {1, 2, 3, 4, 5, 6, 7, 8, 9};
    public static final String[] EVENT_FOCUS_TABLE = array(EVENT_FOCUS);
    public static final String[] ACTION_TABLE = array(ACTION);
    public static final String[] SUBJECT_TABLE = array(SUBJECT);
    public static final String[] RANDOM_EVENTS_TABLE = array(RANDOM_EVENTS);
    public static final String[] SCENE_ALTERATION_TABLE = array(SCENE_ALTERATION);
    public static final String[] MEANING_TABLE = array(MEANING);
    public static final String[] ACTIONS_2 = array(ACTIONS_2_VALUES);
    public static final String[] ARMY_DESCRIPTORS = array(WORLD_DESCRIPTORS);
    public static final String[] CAVERN_DESCRIPTORS = array(LOCATION_DESCRIPTORS);
    public static final String[] CHARACTER_ACTIONS_COMBAT = array(ACTION_DESCRIPTORS);
    public static final String[] CHARACTER_ACTIONS_GENERAL = array(ACTION_DESCRIPTORS);
    public static final String[] CHARACTER_APPEARANCE = array(CHARACTER_DESCRIPTOR_VALUES);
    public static final String[] CHARACTER_BACKGROUND = array(CHARACTER_DESCRIPTOR_VALUES);
    public static final String[] CHARACTER_CONVERSATIONS = array(ACTION_DESCRIPTORS);
    public static final String[] CHARACTER_DESCRIPTORS = array(CHARACTER_DESCRIPTOR_VALUES);
    public static final String[] CHARACTER_IDENTITY = array(CHARACTER_DESCRIPTOR_VALUES);
    public static final String[] CHARACTER_MOTIVATIONS = array(ACTION_DESCRIPTORS);
    public static final String[] CHARACTER_PERSONALITY = array(CHARACTER_DESCRIPTOR_VALUES);
    public static final String[] CHARACTER_SKILLS = array(CHARACTER_DESCRIPTOR_VALUES);
    public static final String[] CHARACTER_TRAITS_FLAWS = array(CHARACTER_DESCRIPTOR_VALUES);
    public static final String[] CITY_DESCRIPTORS = array(LOCATION_DESCRIPTORS);
    public static final String[] CIVILIZATION_DESCRIPTORS = array(WORLD_DESCRIPTORS);
    public static final String[] CREATURE_DESCRIPTORS = array(CREATURE_DESCRIPTOR_VALUES);
    public static final String[] CRYPTIC_MESSAGE = array(STORY_DESCRIPTORS);
    public static final String[] CURSES = array(STORY_DESCRIPTORS);
    public static final String[] DESCRIPTIONS = array(SENSORY_DESCRIPTORS);
    public static final String[] DESCRIPTIONS_2 = array(SENSORY_DESCRIPTORS);
    public static final String[] DOMICILE_DESCRIPTORS = array(LOCATION_DESCRIPTORS);
    public static final String[] DUNGEON_DESCRIPTORS = array(DUNGEON_DESCRIPTOR_VALUES);
    public static final String[] DUNGEON_TRAPS = array(DUNGEON_DESCRIPTOR_VALUES);
    public static final String[] FOREST_DESCRIPTORS = array(LOCATION_DESCRIPTORS);
    public static final String[] GODS = array(WORLD_DESCRIPTORS);
    public static final String[] LEGENDS = array(STORY_DESCRIPTORS);
    public static final String[] LOCATIONS = array(LOCATION_DESCRIPTORS);
    public static final String[] MAGIC_ITEM_DESCRIPTORS = array(OBJECT_DESCRIPTORS);
    public static final String[] MUTATION_DESCRIPTORS = array(CREATURE_DESCRIPTOR_VALUES);
    public static final String[] NAMES = array(NAME_VALUES);
    public static final String[] NOBLE_HOUSE = array(WORLD_DESCRIPTORS);
    public static final String[] OBJECTS = array(OBJECT_VALUES);
    public static final String[] PLOT_TWISTS = array(STORY_DESCRIPTORS);
    public static final String[] POWERS = array(OBJECT_DESCRIPTORS);
    public static final String[] SCAVENGING_RESULTS = array(OBJECT_VALUES);
    public static final String[] SMELLS = array(SENSORY_DESCRIPTORS);
    public static final String[] SOUNDS = array(SOUND_DESCRIPTORS);
    public static final String[] SPELL_EFFECTS = array(OBJECT_DESCRIPTORS);
    public static final String[] STARSHIP_DESCRIPTORS = array(WORLD_DESCRIPTORS);
    public static final String[] TERRAIN_DESCRIPTORS = array(TERRAIN_DESCRIPTOR_VALUES);
    public static final String[] UNDEAD_DESCRIPTORS = array(CREATURE_DESCRIPTOR_VALUES);
    public static final String[] VISIONS_DREAMS = array(STORY_DESCRIPTORS);

    private static final Map<String, List<String>> TABLES = createTables();

    private NeutralOracleTables() {
    }

    /**
     * Look up a neutral table by display label, resource filename, or the legacy {@code _table}
     * alias. Labels normalize case, spaces, and hyphens; resource paths use their filename and a
     * trailing {@code .json} is ignored.
     */
    public static List<String> entries(String tableName) {
        if (tableName == null || tableName.isBlank()) {
            return List.of();
        }
        return TABLES.getOrDefault(normalize(tableName), List.of());
    }

    /** Return a deterministic-size copy of a table roll using the caller's random source. */
    public static List<String> roll(String tableName, int count, RandomGenerator random) {
        if (count < 0) {
            throw new IllegalArgumentException("Roll count cannot be negative.");
        }
        List<String> values = entries(tableName);
        if (count == 0) {
            return List.of();
        }
        if (values.isEmpty()) {
            throw new IllegalArgumentException("Neutral table not found: " + tableName);
        }
        List<String> results = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            results.add(values.get(random.nextInt(values.size())));
        }
        return List.copyOf(results);
    }

    /** One neutral value for a deterministic or host-side random roll. */
    public static String pick(String tableName, RandomGenerator random) {
        List<String> values = entries(tableName);
        if (values.isEmpty()) {
            throw new IllegalArgumentException("Neutral table not found: " + tableName);
        }
        return values.get(random.nextInt(values.size()));
    }

    /** Fallback values for tag-driven procedural generation when no imported table matches. */
    public static List<String> entriesForTag(String tag) {
        String normalized = normalize(tag);
        if (normalized.contains("creature")) {
            return CREATURE_DESCRIPTOR_VALUES;
        }
        if (normalized.contains("character")) {
            return CHARACTER_DESCRIPTOR_VALUES;
        }
        if (normalized.contains("item") || normalized.contains("object")) {
            return OBJECT_VALUES;
        }
        if (normalized.contains("location")) {
            return LOCATION_DESCRIPTORS;
        }
        if (normalized.contains("sensory")) {
            return SENSORY_DESCRIPTORS;
        }
        if (normalized.contains("story")) {
            return STORY_DESCRIPTORS;
        }
        return ACTION_DESCRIPTORS;
    }

    /** Return aliases in their stable declaration order for compatibility callers. */
    public static Collection<String> tableIds() {
        return List.copyOf(TABLES.keySet());
    }

    private static Map<String, List<String>> createTables() {
        Map<String, List<String>> tables = new LinkedHashMap<>();
        alias(tables, EVENT_FOCUS, "event_focus", "event_focus_table");
        alias(tables, ACTION, "action", "action_table");
        alias(tables, SUBJECT, "subject", "subject_table");
        alias(tables, RANDOM_EVENTS, "random_event", "random_events", "random_events_table");
        alias(tables, SCENE_ALTERATION, "scene_alteration", "scene_alteration_table");
        alias(tables, MEANING, "meaning", "meaning_table");
        alias(tables, ACTIONS_2_VALUES, "actions", "actions_2", "actions_2_table");

        alias(tables, LOCATION_DESCRIPTORS, "locations", "location_descriptors", "domicile_descriptors",
                "city_descriptors", "forest_descriptors", "cavern_descriptors");
        alias(tables, TERRAIN_DESCRIPTOR_VALUES, "terrain_descriptors");
        alias(tables, DUNGEON_DESCRIPTOR_VALUES, "dungeon_descriptors", "dungeon_traps");
        alias(tables, SENSORY_DESCRIPTORS, "smells", "descriptions", "descriptions_2");
        alias(tables, SOUND_DESCRIPTORS, "sounds");
        alias(tables, ACTION_DESCRIPTORS, "character_actions_combat", "character_actions_general",
                "character_conversations", "character_motivations");
        alias(tables, CHARACTER_DESCRIPTOR_VALUES, "character_appearance", "character_background",
                "character_descriptors", "character_identity", "character_personality",
                "character_skills", "character_traits_flaws", "characters");
        alias(tables, CREATURE_DESCRIPTOR_VALUES, "creature_descriptors", "undead_descriptors",
                "mutation_descriptors");
        alias(tables, STORY_DESCRIPTORS, "plot_twists", "cryptic_message", "visions_dreams", "legends",
                "curses");
        alias(tables, OBJECT_DESCRIPTORS, "magic_item_descriptors", "spell_effects", "powers");
        alias(tables, OBJECT_VALUES, "objects", "scavenging_results");
        alias(tables, NAME_VALUES, "names");
        alias(tables, WORLD_DESCRIPTORS, "army_descriptors", "civilization_descriptors", "gods",
                "noble_house", "starship_descriptors");
        return Collections.unmodifiableMap(new LinkedHashMap<>(tables));
    }

    private static void alias(Map<String, List<String>> tables, List<String> values, String... names) {
        for (String name : names) {
            tables.put(normalize(name), values);
        }
    }

    private static String[] array(List<String> values) {
        return values.toArray(String[]::new);
    }

    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        int slash = Math.max(normalized.lastIndexOf('/'), normalized.lastIndexOf('\\'));
        if (slash >= 0) {
            normalized = normalized.substring(slash + 1);
        }
        if (normalized.endsWith(".json")) {
            normalized = normalized.substring(0, normalized.length() - ".json".length());
        }
        return normalized.replace('-', '_').replace(' ', '_');
    }
}

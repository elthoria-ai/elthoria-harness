package ai.elthoria.contenttooling;


import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Provides functionality to convert category keys with ordinals into generic categories.
 */
public class CategoryConverter {

    // Define the pattern to match ordinals from 1st to 20th and first to twentieth
    private static final Pattern ORDINAL_PATTERN = Pattern.compile(
            "^(\\d{1,2}(?:st|nd|rd|th)|first|second|third|fourth|fifth|sixth|seventh|" +
                    "eighth|ninth|tenth|eleventh|twelfth|thirteenth|fourteenth|fifteenth|" +
                    "sixteenth|seventeenth|eighteenth|nineteenth|twentieth)\\s+(.*)$",
            Pattern.CASE_INSENSITIVE
    );

    // Map to convert ordinal strings to their numerical values
    private static final Map<String, Integer> ORDINAL_MAP = createOrdinalMap();

    /**
     * Initializes the ordinal mapping for both numeric and word-based ordinals.
     *
     * @return A map of ordinal strings to their corresponding integer values.
     */
    private static Map<String, Integer> createOrdinalMap() {
        Map<String, Integer> map = new HashMap<>();
        // Numeric ordinals
        map.put("1st", 1);
        map.put("2nd", 2);
        map.put("3rd", 3);
        map.put("4th", 4);
        map.put("5th", 5);
        map.put("6th", 6);
        map.put("7th", 7);
        map.put("8th", 8);
        map.put("9th", 9);
        map.put("10th", 10);
        map.put("11th", 11);
        map.put("12th", 12);
        map.put("13th", 13);
        map.put("14th", 14);
        map.put("15th", 15);
        map.put("16th", 16);
        map.put("17th", 17);
        map.put("18th", 18);
        map.put("19th", 19);
        map.put("20th", 20);
        // Word-based ordinals
        map.put("first", 1);
        map.put("second", 2);
        map.put("third", 3);
        map.put("fourth", 4);
        map.put("fifth", 5);
        map.put("sixth", 6);
        map.put("seventh", 7);
        map.put("eighth", 8);
        map.put("ninth", 9);
        map.put("tenth", 10);
        map.put("eleventh", 11);
        map.put("twelfth", 12);
        map.put("thirteenth", 13);
        map.put("fourteenth", 14);
        map.put("fifteenth", 15);
        map.put("sixteenth", 16);
        map.put("seventeenth", 17);
        map.put("eighteenth", 18);
        map.put("nineteenth", 19);
        map.put("twentieth", 20);
        return map;
    }

    /**
     * Parses a key to extract the base name and number if it starts with an ordinal.
     *
     * @param key The key to parse.
     * @return An Optional containing ParsedCategory if pattern matches, otherwise empty.
     */
    public static Optional<ParsedCategory> parseCategory(String key) {
        Matcher matcher = ORDINAL_PATTERN.matcher(key);
        if (matcher.matches()) {
            String ordinal = matcher.group(1).toLowerCase();
            String baseName = matcher.group(2).trim();
            Integer number = ORDINAL_MAP.get(ordinal);
            if (number != null) {
                return Optional.of(new ParsedCategory(baseName, number));
            }
        }
        return Optional.empty();
    }

    /**
     * Converts an input map with keys containing ordinals into a generic category map.
     * It aggregates numerical values based on the base names.
     *
     * @param inputMap The input map with potentially ordinal-based keys.
     * @return A generic map with base names as keys and aggregated numerical values.
     */
    public static Map<String, Integer> convertMap(Map<String, Integer> inputMap) {
        Map<String, Integer> genericMap = new HashMap<>();

        for (Map.Entry<String, Integer> entry : inputMap.entrySet()) {
            String key = entry.getKey();
            int value = entry.getValue();
            Optional<ParsedCategory> parsed = parseCategory(key);
            if (parsed.isPresent()) {
                ParsedCategory category = parsed.get();
                // Aggregate the counts based on base name
                // Here, decide whether to sum the numbers or count occurrences
                // For this implementation, we'll sum the numerical values multiplied by their counts
                genericMap.merge(category.getBaseName(), category.getNumber() * value, Integer::sum);
            } else {
                // If there's no ordinal, treat the entire key as the base name
                genericMap.merge(key, value, Integer::sum);
            }
        }

        return genericMap;
    }
}

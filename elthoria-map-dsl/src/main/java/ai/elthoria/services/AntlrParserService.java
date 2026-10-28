package ai.elthoria.services;

import org.antlr.v4.runtime.ANTLRInputStream;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.ParseTreeWalker;
import ai.elthoria.grammar.TTRPGMapLexer;
import ai.elthoria.grammar.TTRPGMapParser;
import ai.elthoria.grammar.TTRPGMapBaseListener;
import ai.elthoria.models.dto.ParsedAntlrData;
import ai.elthoria.models.dto.ParsedAntlrData.EntityStatBlock;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AntlrParserService {

    public ParsedAntlrData parseAntlrText(String antlrText) {
        ParsedAntlrData result = new ParsedAntlrData();

        if (antlrText == null || antlrText.trim().isEmpty()) {
            return result;
        }

        // Pre-process the text to normalize common AI format deviations
        String normalizedText = preprocessAntlrText(antlrText);

        try {
            // Create ANTLR input stream
            ANTLRInputStream input = new ANTLRInputStream(normalizedText);

            // Create lexer
            TTRPGMapLexer lexer = new TTRPGMapLexer(input);
            CommonTokenStream tokens = new CommonTokenStream(lexer);

            // Create parser
            TTRPGMapParser parser = new TTRPGMapParser(tokens);

            // Parse starting from the dungeon rule
            ParseTree tree = parser.dungeon();

            // Create listener to extract data
            TTRPGMapDataExtractor extractor = new TTRPGMapDataExtractor(result);

            // Walk the tree
            ParseTreeWalker walker = new ParseTreeWalker();
            walker.walk(extractor, tree);

            // After parsing, link entities to stat blocks
            extractor.linkEntitiesToStatBlocks();

        } catch (Exception e) {
            // Log error but return partial result
            System.err.println("Error parsing ANTLR text: " + e.getMessage());
            e.printStackTrace();
        }

        // Fallback: if ANTLR parsing produced empty/incomplete results,
        // use regex-based section extraction to recover what we can
        fallbackSectionParse(normalizedText, result);

        return result;
    }

    /**
     * Pre-process AI-generated ANTLR text to normalize common format deviations.
     * AI models often produce slight variations that break the strict ANTLR grammar.
     */
    private String preprocessAntlrText(String text) {
        // Normalize section headers: "## Traps" -> "## TRAPS", "##TRAPS" -> "## TRAPS"
        text = text.replaceAll("(?m)^##\\s*HEADER\\b", "## HEADER");
        text = text.replaceAll("(?mi)^##\\s*grid_definition\\b", "## GRID_DEFINITION");
        text = text.replaceAll("(?mi)^##\\s*grid\\b", "## GRID");
        text = text.replaceAll("(?mi)^##\\s*entity_stats\\b", "## ENTITY_STATS");
        text = text.replaceAll("(?mi)^##\\s*entities\\b", "## ENTITIES");
        text = text.replaceAll("(?mi)^##\\s*traps\\b", "## TRAPS");
        text = text.replaceAll("(?mi)^##\\s*puzzles\\b", "## PUZZLES");
        text = text.replaceAll("(?mi)^##\\s*loot\\b", "## LOOT");
        text = text.replaceAll("(?mi)^##\\s*npcs\\b", "## NPCS");
        text = text.replaceAll("(?mi)^##\\s*obstacles\\b", "## OBSTACLES");
        text = text.replaceAll("(?mi)^##\\s*rooms\\b", "## ROOMS");
        text = text.replaceAll("(?mi)^##\\s*passages\\b", "## PASSAGES");
        text = text.replaceAll("(?mi)^##\\s*markers\\b", "## MARKERS");
        text = text.replaceAll("(?mi)^##\\s*terrain_types\\b", "## TERRAIN_TYPES");
        text = text.replaceAll("(?mi)^##\\s*terrain_map\\b", "## TERRAIN_MAP");
        text = text.replaceAll("(?mi)^##\\s*encounters\\b", "## ENCOUNTERS");
        text = text.replaceAll("(?mi)^##\\s*party\\b", "## PARTY");
        text = text.replaceAll("(?mi)^##\\s*story\\b", "## STORY");
        text = text.replaceAll("(?mi)^##\\s*legends\\b", "## LEGENDS");
        text = text.replaceAll("(?mi)^##\\s*quests\\b", "## QUESTS");

        // Strip markdown code fences that AI often wraps output in
        text = text.replaceAll("(?m)^```[a-zA-Z]*\\s*$", "");
        text = text.replaceAll("(?m)^```\\s*$", "");

        // Ensure text ends with newline (ANTLR grammar requires it)
        if (!text.endsWith("\n")) {
            text = text + "\n";
        }

        return text;
    }

    /**
     * Regex-based fallback parser that extracts section content when ANTLR parsing
     * fails or produces incomplete results. This ensures AI-generated content is
     * never silently discarded.
     */
    private void fallbackSectionParse(String text, ParsedAntlrData result) {
        // Split text into sections by ## headers
        Pattern sectionPattern = Pattern.compile("(?m)^##\\s+(\\w+)\\s*$");
        Matcher sectionMatcher = sectionPattern.matcher(text);

        List<int[]> sectionBounds = new ArrayList<>();
        List<String> sectionNames = new ArrayList<>();

        while (sectionMatcher.find()) {
            sectionBounds.add(new int[]{sectionMatcher.start(), sectionMatcher.end()});
            sectionNames.add(sectionMatcher.group(1).toUpperCase());
        }

        for (int i = 0; i < sectionNames.size(); i++) {
            int contentStart = sectionBounds.get(i)[1];
            int contentEnd = (i + 1 < sectionBounds.size()) ? sectionBounds.get(i + 1)[0] : text.length();
            String sectionContent = text.substring(contentStart, contentEnd).trim();
            String sectionName = sectionNames.get(i);

            if (sectionContent.isEmpty()) continue;

            String[] lines = sectionContent.split("\\r?\\n");

            switch (sectionName) {
                case "TRAPS":
                    fallbackParseTraps(lines, result);
                    break;
                case "LOOT":
                    fallbackParseLoot(lines, result);
                    break;
                case "PUZZLES":
                    fallbackParsePuzzles(lines, result);
                    break;
                case "ENTITY_STATS":
                    fallbackParseEntityStats(lines, result);
                    break;
                case "ENTITIES":
                    fallbackParseEntities(lines, result);
                    break;
                case "ROOMS":
                    fallbackParseRooms(lines, result);
                    break;
                case "PASSAGES":
                    fallbackParsePassages(lines, result);
                    break;
                case "HEADER":
                    fallbackParseHeader(lines, result);
                    break;
            }
        }
    }

    private void fallbackParseTraps(String[] lines, ParsedAntlrData result) {
        int autoKey = result.getTraps().size();
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;

            String[] parts = line.split(":\\s*", 2);
            if (parts.length == 2 && !parts[0].trim().isEmpty()) {
                String key = parts[0].trim();
                if (!result.getTraps().containsKey(key)) {
                    result.getTraps().put(key, parts[1].trim());
                }
            } else if (!result.getTraps().containsValue(line)) {
                // Store raw text with auto-generated key
                result.getTraps().put("trap_" + (++autoKey), line);
            }
        }
    }

    private void fallbackParseLoot(String[] lines, ParsedAntlrData result) {
        int autoKey = result.getLoot().size();
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;

            // Try structured format: id: x,y "description" contents=[...]
            Pattern lootPattern = Pattern.compile("([a-zA-Z0-9_]+):\\s*\\(?(\\d+),\\s*(\\d+)\\)?\\s*-?\\s*\"([^\"]+)\"");
            Matcher matcher = lootPattern.matcher(line);

            if (matcher.find()) {
                String lootId = matcher.group(1);
                if (!result.getLoot().containsKey(lootId)) {
                    Map<String, Object> lootData = new HashMap<>();
                    lootData.put("x", Integer.parseInt(matcher.group(2)));
                    lootData.put("y", Integer.parseInt(matcher.group(3)));
                    lootData.put("description", matcher.group(4));

                    // Parse contents if present
                    Pattern contentsPattern = Pattern.compile("contents=\\[([^\\]]+)\\]");
                    Matcher contentsMatcher = contentsPattern.matcher(line);
                    if (contentsMatcher.find()) {
                        List<String> contents = new ArrayList<>();
                        Pattern itemPattern = Pattern.compile("\"([^\"]+)\"");
                        Matcher itemMatcher = itemPattern.matcher(contentsMatcher.group(1));
                        while (itemMatcher.find()) {
                            contents.add(itemMatcher.group(1));
                        }
                        lootData.put("contents", contents);
                    }
                    result.getLoot().put(lootId, lootData);
                }
            } else {
                // Try simpler format: key: description
                String[] parts = line.split(":\\s*", 2);
                if (parts.length == 2 && !parts[0].trim().isEmpty()) {
                    String key = parts[0].trim();
                    if (!result.getLoot().containsKey(key)) {
                        Map<String, Object> lootData = new HashMap<>();
                        lootData.put("description", parts[1].trim());
                        lootData.put("rawText", line);
                        result.getLoot().put(key, lootData);
                    }
                } else {
                    // Store entire line as raw loot data
                    String key = "loot_" + (++autoKey);
                    Map<String, Object> lootData = new HashMap<>();
                    lootData.put("description", line);
                    lootData.put("rawText", line);
                    result.getLoot().put(key, lootData);
                }
            }
        }
    }

    private void fallbackParsePuzzles(String[] lines, ParsedAntlrData result) {
        int autoKey = result.getPuzzles().size();
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;

            String[] parts = line.split(":\\s*", 2);
            if (parts.length == 2 && !parts[0].trim().isEmpty()) {
                String key = parts[0].trim();
                if (!result.getPuzzles().containsKey(key)) {
                    result.getPuzzles().put(key, parts[1].trim());
                }
            } else if (!result.getPuzzles().containsValue(line)) {
                result.getPuzzles().put("puzzle_" + (++autoKey), line);
            }
        }
    }

    private void fallbackParseEntityStats(String[] lines, ParsedAntlrData result) {
        // Full regex for standard format
        Pattern fullStatPattern = Pattern.compile(
            "([a-zA-Z0-9_]+):\\s*\"([^\"]+)\"\\s*cr=([\\d./]+)\\s*hp=(\\d+)\\s*ac=(\\d+)\\s*" +
            "size=(\\w+)\\s*type=(\\w+)\\s*alignment=(\\w+)\\s*(.*)"
        );
        // Simpler pattern: id: "name" with some key=value pairs
        Pattern simpleStatPattern = Pattern.compile(
            "([a-zA-Z0-9_]+):\\s*\"([^\"]+)\"\\s*(.*)"
        );

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;

            // Skip if already parsed by ANTLR
            Matcher fullMatcher = fullStatPattern.matcher(line);
            if (fullMatcher.find()) {
                String id = fullMatcher.group(1);
                if (!result.getEntityStats().containsKey(id)) {
                    EntityStatBlock stat = new EntityStatBlock();
                    stat.setId(id);
                    stat.setName(fullMatcher.group(2));
                    stat.setCr(fullMatcher.group(3));
                    try { stat.setHp(Integer.parseInt(fullMatcher.group(4))); } catch (NumberFormatException ignored) {}
                    try { stat.setAc(Integer.parseInt(fullMatcher.group(5))); } catch (NumberFormatException ignored) {}
                    stat.setSize(fullMatcher.group(6));
                    stat.setType(fullMatcher.group(7));
                    stat.setAlignment(fullMatcher.group(8));
                    result.getEntityStats().put(id, stat);
                }
                continue;
            }

            // Try simpler pattern and extract whatever key=value pairs exist
            Matcher simpleMatcher = simpleStatPattern.matcher(line);
            if (simpleMatcher.find()) {
                String id = simpleMatcher.group(1);
                if (!result.getEntityStats().containsKey(id)) {
                    EntityStatBlock stat = new EntityStatBlock();
                    stat.setId(id);
                    stat.setName(simpleMatcher.group(2));

                    String props = simpleMatcher.group(3);
                    if (props != null && !props.isEmpty()) {
                        extractKeyValueIntoStat(props, stat);
                    }

                    result.getEntityStats().put(id, stat);
                    System.out.println("Parsed entity stat (fallback simple): " + id + " = " + stat.getName());
                }
            }
        }
    }

    /**
     * Extract key=value pairs from a property string into an EntityStatBlock.
     * Tolerant of missing fields - extracts whatever is available.
     */
    private void extractKeyValueIntoStat(String props, EntityStatBlock stat) {
        // cr=
        Matcher crMatcher = Pattern.compile("cr=([\\d./]+)").matcher(props);
        if (crMatcher.find()) stat.setCr(crMatcher.group(1));

        // hp=
        Matcher hpMatcher = Pattern.compile("hp=(\\d+)").matcher(props);
        if (hpMatcher.find()) {
            try { stat.setHp(Integer.parseInt(hpMatcher.group(1))); } catch (NumberFormatException ignored) {}
        }

        // ac=
        Matcher acMatcher = Pattern.compile("ac=(\\d+)").matcher(props);
        if (acMatcher.find()) {
            try { stat.setAc(Integer.parseInt(acMatcher.group(1))); } catch (NumberFormatException ignored) {}
        }

        // size=
        Matcher sizeMatcher = Pattern.compile("size=(\\w+)").matcher(props);
        if (sizeMatcher.find()) stat.setSize(sizeMatcher.group(1));

        // type=
        Matcher typeMatcher = Pattern.compile("type=(\\w+)").matcher(props);
        if (typeMatcher.find()) stat.setType(typeMatcher.group(1));

        // alignment=
        Matcher alignMatcher = Pattern.compile("alignment=(\\w+)").matcher(props);
        if (alignMatcher.find()) stat.setAlignment(alignMatcher.group(1));

        // speed=
        Matcher speedMatcher = Pattern.compile("speed=([\\w,\\s]+?)(?=\\s+\\w+=|$)").matcher(props);
        if (speedMatcher.find()) stat.setSpeed(speedMatcher.group(1).trim());

        // abilities=[...]
        Matcher abilitiesMatcher = Pattern.compile("abilities=\\[([^\\]]+)\\]").matcher(props);
        if (abilitiesMatcher.find()) {
            Map<String, Integer> abilities = new HashMap<>();
            for (String pair : abilitiesMatcher.group(1).split(",")) {
                String[] kv = pair.trim().split("=");
                if (kv.length == 2) {
                    try { abilities.put(kv[0].trim(), Integer.parseInt(kv[1].trim())); } catch (NumberFormatException ignored) {}
                }
            }
            if (!abilities.isEmpty()) stat.setAbilities(abilities);
        }

        // saves=[...]
        Matcher savesMatcher = Pattern.compile("saves=\\[([^\\]]+)\\]").matcher(props);
        if (savesMatcher.find()) {
            Map<String, Integer> saves = new HashMap<>();
            Pattern savePattern = Pattern.compile("(\\w+)([+-])(\\d+)");
            Matcher sm = savePattern.matcher(savesMatcher.group(1));
            while (sm.find()) {
                int val = Integer.parseInt(sm.group(3));
                if (sm.group(2).equals("-")) val = -val;
                saves.put(sm.group(1), val);
            }
            if (!saves.isEmpty()) stat.setSaves(saves);
        }

        // actions=[...] or attacks=[...]
        for (String arrayKey : new String[]{"actions", "attacks", "traits", "skills"}) {
            Matcher arrayMatcher = Pattern.compile(arrayKey + "=\\[([^\\]]+)\\]").matcher(props);
            if (arrayMatcher.find()) {
                List<String> items = new ArrayList<>();
                Pattern itemPattern = Pattern.compile("\"([^\"]+)\"");
                Matcher im = itemPattern.matcher(arrayMatcher.group(1));
                while (im.find()) {
                    items.add(im.group(1));
                }
                if (!items.isEmpty()) {
                    switch (arrayKey) {
                        case "actions": stat.setActions(items); break;
                        case "attacks": stat.setAttacks(items); break;
                        case "traits": stat.setTraits(items); break;
                        case "skills": stat.setSkills(items); break;
                    }
                }
            }
        }
    }

    private void fallbackParseEntities(String[] lines, ParsedAntlrData result) {
        Pattern entityPattern = Pattern.compile("([a-zA-Z0-9_]+):\\s*(\\d+),\\s*(\\d+)(?:\\s+(.+))?");
        int autoKey = result.getEntities().size();

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;

            Matcher matcher = entityPattern.matcher(line);
            if (matcher.find()) {
                String entityId = matcher.group(1);
                if (!result.getEntities().containsKey(entityId)) {
                    Map<String, Object> entityData = new HashMap<>();
                    entityData.put("position", matcher.group(2) + "," + matcher.group(3));
                    entityData.put("x", Integer.parseInt(matcher.group(2)));
                    entityData.put("y", Integer.parseInt(matcher.group(3)));
                    entityData.put("id", entityId);

                    String properties = matcher.group(4);
                    if (properties != null && !properties.isEmpty()) {
                        // Extract stat= reference
                        Matcher statMatcher = Pattern.compile("stat=(\\w+)").matcher(properties);
                        if (statMatcher.find()) {
                            entityData.put("statBlockId", statMatcher.group(1));
                            entityData.put("type", statMatcher.group(1));
                        }
                        // Extract name="..."
                        Matcher nameMatcher = Pattern.compile("name=\"([^\"]+)\"").matcher(properties);
                        if (nameMatcher.find()) {
                            entityData.put("name", nameMatcher.group(1));
                        }
                        // Extract attitude=
                        Matcher attMatcher = Pattern.compile("attitude=(\\w+)").matcher(properties);
                        if (attMatcher.find()) {
                            entityData.put("attitude", attMatcher.group(1));
                        }
                    }

                    result.getEntities().put(entityId, entityData);
                }
            }
        }
    }

    private void fallbackParseRooms(String[] lines, ParsedAntlrData result) {
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;

            String[] parts = line.split(":\\s*", 2);
            if (parts.length == 2 && !parts[0].trim().isEmpty()) {
                String key = parts[0].trim();
                if (!result.getRooms().containsKey(key)) {
                    Map<String, Object> roomData = new HashMap<>();
                    roomData.put("definition", parts[1].trim());
                    result.getRooms().put(key, roomData);
                }
            }
        }
    }

    private void fallbackParsePassages(String[] lines, ParsedAntlrData result) {
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;

            String[] parts = line.split(":\\s*", 2);
            if (parts.length == 2 && !parts[0].trim().isEmpty()) {
                String key = parts[0].trim();
                if (!result.getPassages().containsKey(key)) {
                    Map<String, Object> passageData = new HashMap<>();
                    passageData.put("definition", parts[1].trim());
                    result.getPassages().put(key, passageData);
                }
            }
        }
    }

    private void fallbackParseHeader(String[] lines, ParsedAntlrData result) {
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;

            String[] parts = line.split(":\\s*", 2);
            if (parts.length == 2 && !parts[0].trim().isEmpty()) {
                String key = parts[0].trim();
                if (!result.getHeader().containsKey(key)) {
                    result.getHeader().put(key, parts[1].trim());
                }
            }
        }
    }

    // Inner class to extract data from the parse tree
    private static class TTRPGMapDataExtractor extends TTRPGMapBaseListener {
        private final ParsedAntlrData data;
        private Map<String, Object> currentEntity = null;
        private String currentEntityId = null;
        private EntityStatBlock currentEntityStat = null;
        private String currentEntityStatId = null;
        private boolean inParty = false;
        
        // Pattern for parsing entity stat lines
        private final Pattern statPattern = Pattern.compile(
            "([a-zA-Z0-9_]+):\\s*\"([^\"]+)\"\\s*cr=([\\d./]+)\\s*hp=(\\d+)\\s*ac=(\\d+)\\s*" +
            "size=(\\w+)\\s*type=(\\w+)\\s*alignment=(\\w+)\\s*(.*)"
        );

        public TTRPGMapDataExtractor(ParsedAntlrData data) {
            this.data = data;
        }

        /**
         * Link entities to their stat blocks after parsing is complete.
         * This handles cases where entity IDs don't exactly match stat block IDs.
         */
        public void linkEntitiesToStatBlocks() {
            for (Map.Entry<String, Object> entry : data.getEntities().entrySet()) {
                String entityId = entry.getKey();
                @SuppressWarnings("unchecked")
                Map<String, Object> entityData = (Map<String, Object>) entry.getValue();

                // First, try direct match with entity ID
                EntityStatBlock directMatch = data.getEntityStats().get(entityId);
                if (directMatch != null) {
                    entityData.put("statBlockId", entityId);
                    entityData.put("name", directMatch.getName());
                    continue;
                }

                // Second, check if entity has a statBlockId from stat= reference
                String existingStatBlockId = (String) entityData.get("statBlockId");
                if (existingStatBlockId != null) {
                    EntityStatBlock refMatch = data.getEntityStats().get(existingStatBlockId);
                    if (refMatch != null) {
                        entityData.put("name", refMatch.getName());
                        System.out.println("Linked entity " + entityId + " to stat block " + existingStatBlockId + " via stat= reference (" + refMatch.getName() + ")");
                        continue;
                    }
                }

                // Third, try to find stat block by matching the type/name
                String entityType = (String) entityData.get("type");
                if (entityType != null) {
                    // Try direct lookup by type as stat ID
                    EntityStatBlock typeMatch = data.getEntityStats().get(entityType);
                    if (typeMatch != null) {
                        entityData.put("statBlockId", entityType);
                        entityData.put("name", typeMatch.getName());
                        continue;
                    }

                    // Find a stat block with matching name
                    for (Map.Entry<String, EntityStatBlock> statEntry : data.getEntityStats().entrySet()) {
                        EntityStatBlock statBlock = statEntry.getValue();
                        if (entityType.equals(statBlock.getName())) {
                            entityData.put("statBlockId", statEntry.getKey());
                            entityData.put("name", statBlock.getName());
                            System.out.println("Linked entity " + entityId + " to stat block " + statEntry.getKey() + " (" + statBlock.getName() + ")");
                            break;
                        }
                    }
                }

                // Fourth, try prefix matching (entity_1 -> entity_stat)
                if (!entityData.containsKey("statBlockId") || entityData.get("statBlockId") == null) {
                    // Try stripping trailing _N suffix and adding _stat
                    String baseId = entityId.replaceAll("_\\d+$", "");
                    String possibleStatId = baseId + "_stat";
                    EntityStatBlock prefixMatch = data.getEntityStats().get(possibleStatId);
                    if (prefixMatch != null) {
                        entityData.put("statBlockId", possibleStatId);
                        entityData.put("name", prefixMatch.getName());
                        System.out.println("Linked entity " + entityId + " to stat block " + possibleStatId + " via prefix match (" + prefixMatch.getName() + ")");
                    }
                }
            }
        }

        @Override
        public void enterHeader(TTRPGMapParser.HeaderContext ctx) {
            // Header data will be populated from header lines
        }

        @Override
        public void enterHeaderLine(TTRPGMapParser.HeaderLineContext ctx) {
            String line = ctx.TEXT().getText();
            String[] parts = line.split(":\\s*", 2);
            if (parts.length == 2) {
                data.getHeader().put(parts[0].trim(), parts[1].trim());
            }
        }

        @Override
        public void enterParty(TTRPGMapParser.PartyContext ctx) {
            inParty = true;
            data.setParty(new HashMap<>());
        }

        @Override
        public void exitParty(TTRPGMapParser.PartyContext ctx) {
            inParty = false;
        }

        @Override
        public void enterPartyLine(TTRPGMapParser.PartyLineContext ctx) {
            if (inParty && data.getParty() != null) {
                String line = ctx.getText();
                // Parse party configuration
                if (line.contains("level=")) {
                    String level = extractValue(line, "level=");
                    data.getParty().put("level", level);
                }
                if (line.contains("size=")) {
                    String size = extractValue(line, "size=");
                    data.getParty().put("size", size);
                }
                if (line.contains("difficulty=")) {
                    String difficulty = extractValue(line, "difficulty=");
                    data.getParty().put("difficulty", difficulty);
                }
                if (line.contains("rest_status=")) {
                    String restStatus = extractValue(line, "rest_status=");
                    data.getParty().put("rest_status", restStatus);
                }
                if (line.contains("position=")) {
                    String position = extractValue(line, "position=");
                    data.getParty().put("position", position);
                }
            }
        }

        @Override
        public void enterEntityStats(TTRPGMapParser.EntityStatsContext ctx) {
            // Entity stats section started
        }

        @Override
        public void enterEntityStatLine(TTRPGMapParser.EntityStatLineContext ctx) {
            // Parse the full stat line using regex for more robust parsing
            String fullLine = ctx.getText().trim();
            Matcher matcher = statPattern.matcher(fullLine);

            if (matcher.find()) {
                currentEntityStatId = matcher.group(1);
                currentEntityStat = new EntityStatBlock();

                currentEntityStat.setId(currentEntityStatId);
                currentEntityStat.setName(matcher.group(2));
                currentEntityStat.setCr(matcher.group(3));
                try { currentEntityStat.setHp(Integer.parseInt(matcher.group(4))); } catch (NumberFormatException ignored) {}
                try { currentEntityStat.setAc(Integer.parseInt(matcher.group(5))); } catch (NumberFormatException ignored) {}
                currentEntityStat.setSize(matcher.group(6));
                currentEntityStat.setType(matcher.group(7));
                currentEntityStat.setAlignment(matcher.group(8));

                // Parse additional properties
                String additionalProps = matcher.group(9);
                if (additionalProps != null && !additionalProps.isEmpty()) {
                    parseEntityStatAdditionalProps(additionalProps, currentEntityStat);
                }

                // Store the stat block
                data.getEntityStats().put(currentEntityStatId, currentEntityStat);
                System.out.println("Parsed entity stat: " + currentEntityStatId + " = " + currentEntityStat.getName());
            } else {
                // Fallback: try simpler pattern - id: "name" with optional key=value pairs
                Pattern simplePattern = Pattern.compile("([a-zA-Z0-9_]+):\\s*\"([^\"]+)\"\\s*(.*)");
                Matcher simpleMatcher = simplePattern.matcher(fullLine);
                if (simpleMatcher.find()) {
                    currentEntityStatId = simpleMatcher.group(1);
                    currentEntityStat = new EntityStatBlock();
                    currentEntityStat.setId(currentEntityStatId);
                    currentEntityStat.setName(simpleMatcher.group(2));

                    // Extract whatever key=value pairs are available
                    String props = simpleMatcher.group(3);
                    if (props != null && !props.isEmpty()) {
                        // cr=
                        Matcher crM = Pattern.compile("cr=([\\d./]+)").matcher(props);
                        if (crM.find()) currentEntityStat.setCr(crM.group(1));
                        // hp=
                        Matcher hpM = Pattern.compile("hp=(\\d+)").matcher(props);
                        if (hpM.find()) { try { currentEntityStat.setHp(Integer.parseInt(hpM.group(1))); } catch (NumberFormatException ignored) {} }
                        // ac=
                        Matcher acM = Pattern.compile("ac=(\\d+)").matcher(props);
                        if (acM.find()) { try { currentEntityStat.setAc(Integer.parseInt(acM.group(1))); } catch (NumberFormatException ignored) {} }
                        // size=
                        Matcher sizeM = Pattern.compile("size=(\\w+)").matcher(props);
                        if (sizeM.find()) currentEntityStat.setSize(sizeM.group(1));
                        // type=
                        Matcher typeM = Pattern.compile("type=(\\w+)").matcher(props);
                        if (typeM.find()) currentEntityStat.setType(typeM.group(1));
                        // alignment=
                        Matcher alignM = Pattern.compile("alignment=(\\w+)").matcher(props);
                        if (alignM.find()) currentEntityStat.setAlignment(alignM.group(1));

                        parseEntityStatAdditionalProps(props, currentEntityStat);
                    }

                    data.getEntityStats().put(currentEntityStatId, currentEntityStat);
                    System.out.println("Parsed entity stat (lenient): " + currentEntityStatId + " = " + currentEntityStat.getName());
                }
            }

            currentEntityStatId = null;
            currentEntityStat = null;
        }

        private void parseEntityStatAdditionalProps(String propsText, EntityStatBlock stat) {
            // Parse abilities: abilities=[STR=17,DEX=16,CON=17,INT=13,WIS=13,CHA=15]
            Pattern abilitiesPattern = Pattern.compile("abilities=\\[([^\\]]+)\\]");
            Matcher abilitiesMatcher = abilitiesPattern.matcher(propsText);
            if (abilitiesMatcher.find()) {
                String abilitiesStr = abilitiesMatcher.group(1);
                Map<String, Integer> abilities = new HashMap<>();
                String[] abilityPairs = abilitiesStr.split(",");
                for (String pair : abilityPairs) {
                    String[] parts = pair.split("=");
                    if (parts.length == 2) {
                        abilities.put(parts[0].trim(), Integer.parseInt(parts[1].trim()));
                    }
                }
                stat.setAbilities(abilities);
            }
            
            // Parse saves: saves=[fort+3,ref+1,will+1]
            Pattern savesPattern = Pattern.compile("saves=\\[([^\\]]+)\\]");
            Matcher savesMatcher = savesPattern.matcher(propsText);
            if (savesMatcher.find()) {
                String savesStr = savesMatcher.group(1);
                Map<String, Integer> saves = new HashMap<>();
                String[] savePairs = savesStr.split(",");
                for (String pair : savePairs) {
                    Pattern savePattern = Pattern.compile("(\\w+)([+-])(\\d+)");
                    Matcher sm = savePattern.matcher(pair.trim());
                    if (sm.find()) {
                        String saveName = sm.group(1);
                        int value = Integer.parseInt(sm.group(3));
                        if (sm.group(2).equals("-")) {
                            value = -value;
                        }
                        saves.put(saveName, value);
                    }
                }
                stat.setSaves(saves);
            }
            
            // Parse speed: speed=30ft
            Pattern speedPattern = Pattern.compile("speed=([\\w,\\s]+?)(?=\\s+\\w+=|$)");
            Matcher speedMatcher = speedPattern.matcher(propsText);
            if (speedMatcher.find()) {
                stat.setSpeed(speedMatcher.group(1).trim());
            }
            
            // Parse attacks: attacks=["Spear +10 (1d8+12)","Spear +10 (1d8+11)"]
            Pattern attacksPattern = Pattern.compile("attacks=\\[([^\\]]+)\\]");
            Matcher attacksMatcher = attacksPattern.matcher(propsText);
            if (attacksMatcher.find()) {
                String attacksStr = attacksMatcher.group(1);
                List<String> attacks = new ArrayList<>();
                Pattern attackPattern = Pattern.compile("\"([^\"]+)\"");
                Matcher am = attackPattern.matcher(attacksStr);
                while (am.find()) {
                    attacks.add(am.group(1));
                }
                stat.setAttacks(attacks);
            }
            
            // Parse skills if present
            Pattern skillsPattern = Pattern.compile("skills=\\[([^\\]]+)\\]");
            Matcher skillsMatcher = skillsPattern.matcher(propsText);
            if (skillsMatcher.find()) {
                String skillsStr = skillsMatcher.group(1);
                List<String> skills = new ArrayList<>();
                String[] skillPairs = skillsStr.split(",");
                for (String skill : skillPairs) {
                    skills.add(skill.trim());
                }
                stat.setSkills(skills);
            }
            
            // Parse traits if present
            Pattern traitsPattern = Pattern.compile("traits=\\[([^\\]]+)\\]");
            Matcher traitsMatcher = traitsPattern.matcher(propsText);
            if (traitsMatcher.find()) {
                String traitsStr = traitsMatcher.group(1);
                List<String> traits = new ArrayList<>();
                Pattern traitPattern = Pattern.compile("\"([^\"]+)\"");
                Matcher tm = traitPattern.matcher(traitsStr);
                while (tm.find()) {
                    traits.add(tm.group(1));
                }
                stat.setTraits(traits);
            }

            // Parse actions if present (generator uses actions= instead of attacks=)
            Pattern actionsPattern = Pattern.compile("actions=\\[([^\\]]+)\\]");
            Matcher actionsMatcher = actionsPattern.matcher(propsText);
            if (actionsMatcher.find()) {
                String actionsStr = actionsMatcher.group(1);
                List<String> actions = new ArrayList<>();
                Pattern actionPattern = Pattern.compile("\"([^\"]+)\"");
                Matcher acm = actionPattern.matcher(actionsStr);
                while (acm.find()) {
                    actions.add(acm.group(1));
                }
                stat.setActions(actions);
                // Also populate attacks if not already set
                if (stat.getAttacks() == null || stat.getAttacks().isEmpty()) {
                    stat.setAttacks(actions);
                }
            }
        }

        @Override
        public void enterEntities(TTRPGMapParser.EntitiesContext ctx) {
            // Entities section started
        }

        @Override
        public void enterEntityLine(TTRPGMapParser.EntityLineContext ctx) {
            // Try structured parsing via ANTLR tree nodes first
            TTRPGMapParser.EntityPlacementDetailedContext detailed = ctx.entityPlacementDetailed();
            if (detailed != null) {
                parseDetailedEntity(detailed);
                return;
            }

            TTRPGMapParser.EntityPlacementSimpleContext simple = ctx.entityPlacementSimple();
            if (simple != null) {
                parseSimpleEntity(simple);
                return;
            }

            // Fallback: regex-based parsing for unrecognized formats
            // (ctx.getText() strips whitespace from hidden channel, so regex may fail on properties)
            String line = ctx.getText().trim();
            Pattern entityPattern = Pattern.compile("([a-zA-Z0-9_]+):\\s*(\\d+),(\\d+)(?:\\s+(.+))?");
            Matcher matcher = entityPattern.matcher(line);

            if (matcher.find()) {
                String entityId = matcher.group(1);
                String x = matcher.group(2);
                String y = matcher.group(3);
                String properties = matcher.group(4);

                Map<String, Object> entityData = new HashMap<>();
                entityData.put("position", x + "," + y);
                entityData.put("x", Integer.parseInt(x));
                entityData.put("y", Integer.parseInt(y));
                entityData.put("id", entityId);

                // Parse properties if present
                if (properties != null && !properties.isEmpty()) {
                    // Look for type="..." pattern
                    Pattern typePattern = Pattern.compile("type=\"([^\"]+)\"");
                    Matcher typeMatcher = typePattern.matcher(properties);
                    if (typeMatcher.find()) {
                        entityData.put("type", typeMatcher.group(1));
                    }
                }

                data.getEntities().put(entityId, entityData);
                System.out.println("Parsed entity (fallback): " + entityId + " at (" + x + "," + y + ")" +
                    (entityData.containsKey("type") ? " type=" + entityData.get("type") : ""));
            }
        }

        private void parseSimpleEntity(TTRPGMapParser.EntityPlacementSimpleContext ctx) {
            String entityId = ctx.entityId().getText();
            String x = ctx.position().NUM(0).getText();
            String y = ctx.position().NUM(1).getText();

            Map<String, Object> entityData = new HashMap<>();
            entityData.put("position", x + "," + y);
            entityData.put("x", Integer.parseInt(x));
            entityData.put("y", Integer.parseInt(y));
            entityData.put("id", entityId);

            data.getEntities().put(entityId, entityData);
            System.out.println("Parsed entity (simple): " + entityId + " at (" + x + "," + y + ")");
        }

        private void parseDetailedEntity(TTRPGMapParser.EntityPlacementDetailedContext ctx) {
            String entityId = ctx.entityId().getText();
            String x = ctx.position().NUM(0).getText();
            String y = ctx.position().NUM(1).getText();

            Map<String, Object> entityData = new HashMap<>();
            entityData.put("position", x + "," + y);
            entityData.put("x", Integer.parseInt(x));
            entityData.put("y", Integer.parseInt(y));
            entityData.put("id", entityId);

            // Extract stat reference from entityRef
            TTRPGMapParser.EntityRefContext ref = ctx.entityRef();
            if (ref != null) {
                if (ref.STAT_LITERAL() != null && ref.entityStatId() != null) {
                    String statBlockId = ref.entityStatId().getText();
                    entityData.put("statBlockId", statBlockId);
                    entityData.put("type", statBlockId);
                } else if (ref.CR_LITERAL() != null && ref.crValue() != null) {
                    entityData.put("cr", ref.crValue().getText());
                }
            }

            // Extract instance properties (attitude, name, hp, etc.)
            TTRPGMapParser.EntityInstancePropsContext propsCtx = ctx.entityInstanceProps();
            if (propsCtx != null) {
                for (TTRPGMapParser.EntityInstancePropContext propCtx : propsCtx.entityInstanceProp()) {
                    if (propCtx.ATTITUDE_LITERAL() != null && propCtx.attitude() != null) {
                        entityData.put("attitude", propCtx.attitude().getText());
                    } else if (propCtx.NAME_LITERAL() != null && propCtx.STRING() != null) {
                        entityData.put("name", removeQuotes(propCtx.STRING().getText()));
                    } else if (propCtx.HP_LITERAL() != null && propCtx.NUMBER() != null) {
                        entityData.put("hp", Integer.parseInt(propCtx.NUMBER().getText()));
                    } else if (propCtx.STATUS_LITERAL() != null && propCtx.entityStatus() != null) {
                        entityData.put("status", propCtx.entityStatus().getText());
                    } else if (propCtx.FACTION_LITERAL() != null && propCtx.STRING() != null) {
                        entityData.put("faction", removeQuotes(propCtx.STRING().getText()));
                    } else if (propCtx.propName() != null && propCtx.propValue() != null) {
                        entityData.put(propCtx.propName().getText(), propCtx.propValue().getText());
                    }
                }
            }

            data.getEntities().put(entityId, entityData);
            System.out.println("Parsed entity (detailed): " + entityId + " at (" + x + "," + y + ")" +
                (entityData.containsKey("statBlockId") ? " statBlockId=" + entityData.get("statBlockId") : "") +
                (entityData.containsKey("attitude") ? " attitude=" + entityData.get("attitude") : ""));
        }

        @Override
        public void enterTraps(TTRPGMapParser.TrapsContext ctx) {
            // Traps section
        }

        @Override
        public void enterTrapLine(TTRPGMapParser.TrapLineContext ctx) {
            String line = ctx.getText();
            String[] parts = line.split(":\\s*", 2);
            if (parts.length == 2 && !parts[0].trim().isEmpty()) {
                data.getTraps().put(parts[0].trim(), parts[1].trim());
            } else if (!line.trim().isEmpty()) {
                // Store raw text with auto-generated key when no colon format found
                data.getTraps().put("trap_" + (data.getTraps().size() + 1), line.trim());
            }
        }

        @Override
        public void enterLoot(TTRPGMapParser.LootContext ctx) {
            // Loot section
        }

        @Override
        public void enterLootLine(TTRPGMapParser.LootLineContext ctx) {
            String line = ctx.getText();

            // Parse loot line - supports multiple formats:
            // Format 1: loot_1: 19,13 "Treasure Cache" contents=["287 gp"]
            // Format 2: loot_1: (19,13) - "Treasure Cache"
            // Format 3: loot_1: 19,13 - "Treasure Cache"
            Pattern lootPattern = Pattern.compile("([a-zA-Z0-9_]+):\\s*\\(?(\\d+),\\s*(\\d+)\\)?\\s*-?\\s*\"([^\"]+)\"");
            Matcher matcher = lootPattern.matcher(line);

            if (matcher.find()) {
                String lootId = matcher.group(1);
                String x = matcher.group(2);
                String y = matcher.group(3);
                String description = matcher.group(4);

                Map<String, Object> lootData = new HashMap<>();
                lootData.put("x", Integer.parseInt(x));
                lootData.put("y", Integer.parseInt(y));
                lootData.put("description", description);

                // Parse contents=["item1", "item2"] if present
                Pattern contentsPattern = Pattern.compile("contents=\\[([^\\]]+)\\]");
                Matcher contentsMatcher = contentsPattern.matcher(line);
                if (contentsMatcher.find()) {
                    String contentsStr = contentsMatcher.group(1);
                    List<String> contents = new ArrayList<>();
                    Pattern itemPattern = Pattern.compile("\"([^\"]+)\"");
                    Matcher itemMatcher = itemPattern.matcher(contentsStr);
                    while (itemMatcher.find()) {
                        contents.add(itemMatcher.group(1));
                    }
                    lootData.put("contents", contents);
                }

                data.getLoot().put(lootId, lootData);
            } else if (!line.trim().isEmpty()) {
                // Fallback: store raw text when structured format doesn't match
                String[] parts = line.split(":\\s*", 2);
                if (parts.length == 2 && !parts[0].trim().isEmpty()) {
                    Map<String, Object> lootData = new HashMap<>();
                    lootData.put("description", parts[1].trim());
                    lootData.put("rawText", line.trim());
                    data.getLoot().put(parts[0].trim(), lootData);
                } else {
                    Map<String, Object> lootData = new HashMap<>();
                    lootData.put("description", line.trim());
                    lootData.put("rawText", line.trim());
                    data.getLoot().put("loot_" + (data.getLoot().size() + 1), lootData);
                }
            }
        }

        @Override
        public void enterPuzzles(TTRPGMapParser.PuzzlesContext ctx) {
            // Puzzles section
        }

        @Override
        public void enterPuzzleLine(TTRPGMapParser.PuzzleLineContext ctx) {
            String line = ctx.getText();
            String[] parts = line.split(":\\s*", 2);
            if (parts.length == 2 && !parts[0].trim().isEmpty()) {
                data.getPuzzles().put(parts[0].trim(), parts[1].trim());
            } else if (!line.trim().isEmpty()) {
                // Store raw text with auto-generated key when no colon format found
                data.getPuzzles().put("puzzle_" + (data.getPuzzles().size() + 1), line.trim());
            }
        }

        @Override
        public void enterRooms(TTRPGMapParser.RoomsContext ctx) {
            // Rooms section
        }

        @Override
        public void enterRoomLine(TTRPGMapParser.RoomLineContext ctx) {
            String line = ctx.getText();
            String[] parts = line.split(":\\s*", 2);
            if (parts.length == 2) {
                Map<String, Object> roomData = parseRoomData(parts[1].trim());
                data.getRooms().put(parts[0].trim(), roomData);
            }
        }

        @Override
        public void enterPassages(TTRPGMapParser.PassagesContext ctx) {
            // Passages section
        }

        @Override
        public void enterPassageLine(TTRPGMapParser.PassageLineContext ctx) {
            String line = ctx.getText();
            String[] parts = line.split(":\\s*", 2);
            if (parts.length == 2) {
                Map<String, Object> passageData = parsePassageData(parts[1].trim());
                data.getPassages().put(parts[0].trim(), passageData);
            }
        }

        @Override
        public void enterTerrain(TTRPGMapParser.TerrainContext ctx) {
            // Terrain section - populate terrain legend
        }

        @Override
        public void enterTerrainLine(TTRPGMapParser.TerrainLineContext ctx) {
            String terrainId = ctx.TERRAINID().getText();
            String symbol = removeQuotes(ctx.terrainDef().symbol().getText());
            String name = removeQuotes(ctx.terrainDef().name().getText());
            
            // Store in terrain legend
            data.getTerrainLegend().put(symbol, name);
        }

        @Override
        public void enterMarkers(TTRPGMapParser.MarkersContext ctx) {
            // Markers section
        }

        @Override
        public void enterLine(TTRPGMapParser.LineContext ctx) {
            // Handle generic lines in markers section
            if (ctx.getParent() instanceof TTRPGMapParser.MarkersContext) {
                String line = ctx.getText();
                String[] parts = line.split(":\\s*", 2);
                if (parts.length == 2) {
                    data.getMarkers().put(parts[0].trim(), parts[1].trim());
                }
            }
        }

        // Helper methods
        private String extractValue(String text, String key) {
            int index = text.indexOf(key);
            if (index >= 0) {
                int start = index + key.length();
                int end = text.indexOf(' ', start);
                if (end < 0) end = text.length();
                return text.substring(start, end).trim();
            }
            return "";
        }

        private String removeQuotes(String str) {
            if (str.startsWith("\"") && str.endsWith("\"")) {
                return str.substring(1, str.length() - 1);
            }
            return str;
        }

        private Map<String, Object> parseRoomData(String roomDef) {
            Map<String, Object> room = new HashMap<>();
            
            // Parse room definition (e.g., "top-left: (0, 0), bottom-right: (5, 5)")
            if (roomDef.contains("top-left:") && roomDef.contains("bottom-right:")) {
                String[] parts = roomDef.split(",\\s*bottom-right:");
                if (parts.length == 2) {
                    String topLeft = parts[0].replace("top-left:", "").trim();
                    String bottomRight = parts[1].trim();
                    room.put("top-left", topLeft);
                    room.put("bottom-right", bottomRight);
                }
            } else {
                room.put("definition", roomDef);
            }
            
            return room;
        }

        private Map<String, Object> parsePassageData(String passageDef) {
            Map<String, Object> passage = new HashMap<>();
            
            // Parse passage definition
            if (passageDef.contains("position:")) {
                String position = extractValue(passageDef, "position:");
                passage.put("position", position);
            }
            if (passageDef.contains("type:")) {
                String type = extractValue(passageDef, "type:");
                passage.put("type", type);
            }
            if (passageDef.contains("connects:")) {
                String connects = extractValue(passageDef, "connects:");
                passage.put("connects", connects);
            }
            
            // If no structured data, just store the definition
            if (passage.isEmpty()) {
                passage.put("definition", passageDef);
            }
            
            return passage;
        }
    }
}

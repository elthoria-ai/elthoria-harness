package ai.elthoria.services;

import ai.elthoria.grid.model.*;
import org.antlr.v4.runtime.misc.Interval;
import ai.elthoria.grammar.TTRPGMapParser;
import ai.elthoria.grid.model.*;


import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ANTLR Visitor class to convert parse tree into Grid objects
 */
public class TTRPGMapVisitor {
    private Grid grid;
    private int width = 20; // Default width
    private int height = 20; // Default height
    private Map<String, String> metadata = new HashMap<>();

    private final Map<String, String> entityStatsMap = new HashMap<>();

    private String originalInput; // Store the original input text

    private final Pattern corridorPositionsPattern = Pattern.compile("-\\s*corridor_positions:\\s*(.+)");

    // Regular expressions for parsing different elements
    private final Pattern headerPattern = Pattern.compile("(Title|Author|Date|Campaign|Revision):\\s*(.+)");
    private final Pattern dimensionPattern = Pattern.compile("(Width|Height|width|height)[=:\\s]+(\\d+)");
    private final Pattern typePattern = Pattern.compile("Type:\\s*([\\w-]+)");
    private final Pattern seedPattern = Pattern.compile("Seed:\\s*(\\d+)");
    private final Pattern algorithmPattern = Pattern.compile("Algorithm:\\s*([\\w_]+)");
    private final Pattern terrainLegendPattern = Pattern.compile("TerrainLegend:");
    private final Pattern terrainItemPattern = Pattern.compile("-\\s*([.#~^,_]):\\s*([\\w\\s]+)");
    private final Pattern entrancePattern = Pattern.compile("Entrance:\\s*\\((\\d+),\\s*(\\d+)\\)");
    private final Pattern exitPattern = Pattern.compile("Exit:\\s*\\((\\d+),\\s*(\\d+)\\)");
    private final Pattern trapPattern = Pattern.compile("(\\w+):\\s*(\\w+)\\s+at\\s+\\((\\d+),\\s*(\\d+)\\)");
    private final Pattern puzzlePattern = Pattern.compile("(\\w+):\\s*(\\w+)\\s+at\\s+\\((\\d+),\\s*(\\d+)\\)");
    private final Pattern lootPattern = Pattern.compile("(\\w+):\\s*at\\s+\\((\\d+),\\s*(\\d+)\\)");
    private final Pattern entityPattern = Pattern.compile("(\\w+):\\s*(\\d+)\\s*,\\s*(\\d+)(?:\\s+(.+))?");    private final Pattern obstaclePattern = Pattern.compile("(\\w+):\\s*([\\w\\s]+)\\s+at\\s+\\((\\d+),\\s*(\\d+)\\)");
    private final Pattern roomPattern = Pattern.compile("(\\w+):\\s*(.+)");
    private final Pattern passagePattern = Pattern.compile("(\\w+):\\s*([\\w_]+)");
    private final Pattern propertyPattern = Pattern.compile("-\\s*([^:]+):\\s*(.+)");
    private final Pattern connectsPattern = Pattern.compile("-\\s*connects:\\s*from:\\s*\\((\\d+),\\s*(\\d+)\\)\\s*to:\\s*\\((\\d+),\\s*(\\d+)\\)");
    private final Pattern statusPattern = Pattern.compile("-\\s*status:\\s*(\\w+)");
    private final Pattern bidirectionalPattern = Pattern.compile("-\\s*bidirectional:\\s*(\\w+)");

    // New patterns for terrain, biome, and room templates
    private final Pattern terrainLinePattern = Pattern.compile("(\\w+):\\s*'(.)'\\s*\"([^\"]+)\"\\s*walkable=(true|false)\\s*transparent=(true|false)(.*)");
    private final Pattern terrainPropPattern = Pattern.compile("(\\w+)=(\"[^\"]*\"|[^,\\s]+)");
    private final Pattern terrainMapPattern = Pattern.compile("(\\d+),\\s*(\\d+):\\s*(\\w+)");
    private final Pattern biomeTypePattern = Pattern.compile("type=\\s*\"([^\"]+)\"");
    private final Pattern biomePropPattern = Pattern.compile("(\\w+)=(\"[^\"]*\"|[^,\\s]+)");
    private final Pattern roomTemplatePattern = Pattern.compile("(\\w+):\\s*\"([^\"]+)\"\\s*(.*)");
    private final Pattern templatePropPattern = Pattern.compile("(\\w+)=(\"[^\"]*\"|[^,\\s]+)");


    public void setOriginalInput(String input) {
        this.originalInput = input;
    }
    public Grid visitDungeon(TTRPGMapParser.DungeonContext ctx) {
        // Create grid with default dimensions initially
        grid = new Grid(width, height);

        try {
            // First pass: process grid definition to get correct dimensions
            for (TTRPGMapParser.SectionContext section : ctx.section()) {
                if (section.gridDef() != null) {
                    processGridDef(section.gridDef());
                    // Recreate grid with updated dimensions
                    grid = new Grid(width, height);
                    break;
                }
            }

            // Second pass: process ENTITY_STATS before other sections that might need it.
            for (TTRPGMapParser.SectionContext section : ctx.section()) {
                if (section.entityStats() != null) {
                    processEntityStats(section.entityStats());
                }
            }

            // Final pass: process everything else
            for (TTRPGMapParser.SectionContext section : ctx.section()) {
                if (section.header() != null) {
                    processHeader(section.header());
                } else if (section.grid() != null) {
                    processGrid(section.grid());
                } else if (section.entities() != null) {
                    // Now this will be called after entity stats are already mapped
                    processEntities(section.entities());
                } else if (section.traps() != null) {
                    processTraps(section.traps());
                } else if (section.puzzles() != null) {
                    processPuzzles(section.puzzles());
                } else if (section.loot() != null) {
                    processLoot(section.loot());
                } else if (section.obstacles() != null) {
                    processObstacles(section.obstacles());
                } else if (section.rooms() != null) {
                    processRooms(section.rooms());
                } else if (section.passages() != null) {
                    processPassages(section.passages());
                } else if (section.terrain() != null) {
                    processTerrain(section.terrain());
                } else if (section.terrainMap() != null) {
                    processTerrainMap(section.terrainMap());
                } else if (section.biome() != null) {
                    processBiome(section.biome());
                } else if (section.roomTemplate() != null) {
                    processRoomTemplate(section.roomTemplate());
                }
            }

            System.out.println("Grid processing complete: " + width + "x" + height);
        } catch (Exception e) {
            System.err.println("Error in TTRPGMapVisitor: " + e.getMessage());
            e.printStackTrace();
        }

        return grid;
    }

    private void processEntityStats(TTRPGMapParser.EntityStatsContext ctx) {
        System.out.println("=== processEntityStats CALLED ===");
        if (ctx == null) {
            System.out.println("ERROR: entityStats context is NULL!");
            return;
        }

        int count = 0;

        // Try ANTLR-parsed entity stat lines first — extract from parse tree directly
        // (getText() strips whitespace since WS is on hidden channel, breaking regex parsing)
        if (ctx.entityStatLine() != null && !ctx.entityStatLine().isEmpty()) {
            System.out.println("Processing " + ctx.entityStatLine().size() + " entity stat lines from ANTLR parse tree");

            for (TTRPGMapParser.EntityStatLineContext lineCtx : ctx.entityStatLine()) {
                try {
                    Map<String, Object> fullStats = extractEntityStatFromTree(lineCtx);
                    if (fullStats != null) {
                        String statId = (String) fullStats.remove("_statId");
                        storeEntityStats(statId, fullStats);
                        count++;
                    } else {
                        System.out.println("WARNING: Could not extract entity stat from ANTLR tree, trying raw text");
                        // Fallback: get original text with whitespace preserved from input stream
                        String line = getOriginalText(lineCtx);
                        System.out.println("DEBUG processEntityStats (ANTLR fallback): line: " + line);
                        Map<String, Object> parsed = parseEntityStatLine(line);
                        if (parsed != null) {
                            String statId = (String) parsed.remove("_statId");
                            storeEntityStats(statId, parsed);
                            count++;
                        }
                    }
                } catch (Exception e) {
                    System.out.println("ERROR extracting entity stat from tree: " + e.getMessage());
                    // Fallback to raw text
                    String line = getOriginalText(lineCtx);
                    Map<String, Object> parsed = parseEntityStatLine(line);
                    if (parsed != null) {
                        String statId = (String) parsed.remove("_statId");
                        storeEntityStats(statId, parsed);
                        count++;
                    }
                }
            }
        } else {
            // Fallback: parse raw text if ANTLR didn't recognize the format
            System.out.println("ANTLR entityStatLine is empty, falling back to manual parsing from original input");

            if (originalInput == null || originalInput.isEmpty()) {
                System.out.println("ERROR: originalInput is not available!");
                return;
            }

            String statsSection = extractSection(originalInput, "## ENTITY_STATS", "## ENTITIES", "## TRAPS", "## LOOT", "## ROOMS");
            System.out.println("Extracted ENTITY_STATS section: " + statsSection);

            String[] lines = statsSection.split("\\r?\\n");
            System.out.println("Found " + lines.length + " lines in ENTITY_STATS section");

            for (String line : lines) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("##")) continue;

                System.out.println("DEBUG processEntityStats (RAW): Parsing line: " + line);
                Map<String, Object> fullStats = parseEntityStatLine(line);
                if (fullStats != null) {
                    String statId = (String) fullStats.remove("_statId");
                    storeEntityStats(statId, fullStats);
                    count++;
                } else {
                    System.out.println("WARNING: Could not parse entity stat line: " + line);
                }
            }
        }

        System.out.println("Processed " + count + " entity stat blocks with full details.");
    }

    /**
     * Parse a single entity stat line using flexible key=value matching.
     * Handles lines like:
     *   entity_1: "Goblin Warrior" cr=1/4 hp=7 ac=15 size=Small type=humanoid alignment=ce
     *   entity_2: "Orc" cr=1 hp=15 ac=13
     * Returns null if line doesn't match at all. Fields are optional except id and name.
     */
    private Map<String, Object> parseEntityStatLine(String line) {
        // Match: id: "name" followed by optional key=value pairs
        Pattern headerPattern = Pattern.compile("^([a-zA-Z0-9_]+):\\s*\"([^\"]+)\"\\s*(.*)");
        Matcher headerMatcher = headerPattern.matcher(line);
        if (!headerMatcher.find()) return null;

        String statId = headerMatcher.group(1);
        String entityName = headerMatcher.group(2);
        String rest = headerMatcher.group(3);

        Map<String, Object> fullStats = new HashMap<>();
        fullStats.put("_statId", statId);
        fullStats.put("name", entityName);

        // Parse each key=value pair from the remaining text
        // Handles: cr=1/4 hp=7 ac=15 size=Small type=humanoid alignment=ce
        // Also handles: abilities=[...] saves=[...] attacks=[...] etc.
        Pattern kvPattern = Pattern.compile("(\\w+)=(?:(\\[[^\\]]*\\])|\"([^\"]*)\"|([^\\s]+))");
        Matcher kvMatcher = kvPattern.matcher(rest);

        String additionalArrayProps = "";
        while (kvMatcher.find()) {
            String key = kvMatcher.group(1);
            String arrayVal = kvMatcher.group(2);  // [...] value
            String quotedVal = kvMatcher.group(3);  // "..." value
            String simpleVal = kvMatcher.group(4);  // simple value

            if (arrayVal != null) {
                // Array values like abilities=[STR=17,DEX=16] — delegate to existing parser
                additionalArrayProps += key + "=" + arrayVal + " ";
            } else {
                String value = quotedVal != null ? quotedVal : simpleVal;
                switch (key) {
                    case "cr":
                        fullStats.put("cr", value);
                        break;
                    case "hp":
                        try { fullStats.put("hp", Integer.parseInt(value)); }
                        catch (NumberFormatException e) { fullStats.put("hp", value); }
                        break;
                    case "ac":
                        try { fullStats.put("ac", Integer.parseInt(value)); }
                        catch (NumberFormatException e) { fullStats.put("ac", value); }
                        break;
                    case "size":
                        fullStats.put("size", value);
                        break;
                    case "type":
                        fullStats.put("type", value);
                        break;
                    case "alignment":
                        fullStats.put("alignment", value);
                        break;
                    case "speed":
                        fullStats.put("speed", value);
                        break;
                    default:
                        fullStats.put(key, value);
                        break;
                }
            }
        }

        // Parse array properties (abilities, saves, attacks, skills, traits, actions)
        if (!additionalArrayProps.isEmpty()) {
            parseEntityStatAdditionalProps(additionalArrayProps.trim(), fullStats);
        }

        return fullStats;
    }

    /**
     * Store parsed entity stats into the grid's entityStatsDetails and entityStatsMap.
     */
    private void storeEntityStats(String statId, Map<String, Object> fullStats) {
        String entityName = (String) fullStats.get("name");
        this.entityStatsMap.put(statId, entityName);

        if (grid.getProperty("entityStatsDetails") == null) {
            grid.setProperty("entityStatsDetails", new HashMap<String, Map<String, Object>>());
        }
        @SuppressWarnings("unchecked")
        Map<String, Map<String, Object>> statsDetails =
                (Map<String, Map<String, Object>>) grid.getProperty("entityStatsDetails");
        statsDetails.put(statId, fullStats);

        System.out.println("Added stat block for " + statId + ": " + entityName +
                " (cr=" + fullStats.get("cr") + " hp=" + fullStats.get("hp") + " ac=" + fullStats.get("ac") + ")");
    }

    /**
     * Extract entity stat data directly from the ANTLR parse tree.
     * This avoids getText() which strips whitespace (WS is on hidden channel).
     * Same approach used by processEntities after commit 1141a287.
     */
    private Map<String, Object> extractEntityStatFromTree(TTRPGMapParser.EntityStatLineContext lineCtx) {
        TTRPGMapParser.EntityStatIdContext idCtx = lineCtx.entityStatId();
        TTRPGMapParser.EntityStatDefContext defCtx = lineCtx.entityStatDef();

        if (idCtx == null || defCtx == null) return null;

        String statId = idCtx.getText();
        Map<String, Object> fullStats = new HashMap<>();
        fullStats.put("_statId", statId);

        // Entity name — STRING token includes quotes, strip them
        if (defCtx.entityName() != null) {
            String rawName = defCtx.entityName().getText();
            // Strip surrounding quotes
            if (rawName.startsWith("\"") && rawName.endsWith("\"")) {
                rawName = rawName.substring(1, rawName.length() - 1);
            }
            fullStats.put("name", rawName);
        }

        // CR — challengeRating → crValue (NUMBER or FRACTION)
        if (defCtx.challengeRating() != null && defCtx.challengeRating().crValue() != null) {
            fullStats.put("cr", defCtx.challengeRating().crValue().getText());
        }

        // HP — hitPoints → NUMBER
        if (defCtx.hitPoints() != null && defCtx.hitPoints().NUMBER() != null) {
            try {
                fullStats.put("hp", Integer.parseInt(defCtx.hitPoints().NUMBER().getText()));
            } catch (NumberFormatException e) {
                fullStats.put("hp", defCtx.hitPoints().NUMBER().getText());
            }
        }

        // AC — armorClass → NUMBER
        if (defCtx.armorClass() != null && defCtx.armorClass().NUMBER() != null) {
            try {
                fullStats.put("ac", Integer.parseInt(defCtx.armorClass().NUMBER().getText()));
            } catch (NumberFormatException e) {
                fullStats.put("ac", defCtx.armorClass().NUMBER().getText());
            }
        }

        // Size — creatureSize → sizeValue
        if (defCtx.creatureSize() != null && defCtx.creatureSize().sizeValue() != null) {
            fullStats.put("size", defCtx.creatureSize().sizeValue().getText());
        }

        // Type — creatureType → typeValue
        if (defCtx.creatureType() != null && defCtx.creatureType().typeValue() != null) {
            fullStats.put("type", defCtx.creatureType().typeValue().getText());
        }

        // Alignment — creatureAlignment → alignmentValue
        if (defCtx.creatureAlignment() != null && defCtx.creatureAlignment().alignmentValue() != null) {
            fullStats.put("alignment", defCtx.creatureAlignment().alignmentValue().getText());
        }

        // Extended properties (abilities, saves, speed, traits, actions, etc.)
        // First try: get from ANTLR parse tree (works when commas separate extended props)
        TTRPGMapParser.EntityStatPropsContext propsCtx = defCtx.entityStatProps();
        if (propsCtx != null) {
            String propsText = getOriginalText(propsCtx);
            System.out.println("DEBUG extractEntityStatFromTree: extended props from tree: " + propsText);
            if (propsText != null && !propsText.isEmpty()) {
                parseEntityStatAdditionalProps(propsText, fullStats);
            }
        } else {
            // Fallback: if ANTLR couldn't parse extended props, try to extract from
            // the full line text after the alignment field.
            // This handles cases where commas are missing between extended properties.
            String fullLineText = getOriginalText(lineCtx);
            if (fullLineText != null && !fullLineText.isEmpty()) {
                // Find content after the alignment value
                int alignIdx = fullLineText.indexOf("alignment=");
                if (alignIdx >= 0) {
                    // Skip past the alignment value (find next space after alignment=value)
                    int afterAlign = fullLineText.indexOf(' ', alignIdx + 10);
                    if (afterAlign >= 0 && afterAlign < fullLineText.length()) {
                        String extPropsText = fullLineText.substring(afterAlign).trim();
                        if (!extPropsText.isEmpty()) {
                            System.out.println("DEBUG extractEntityStatFromTree: extended props from fallback: " + extPropsText);
                            parseEntityStatAdditionalProps(extPropsText, fullStats);
                        }
                    }
                }
            }
        }

        System.out.println("DEBUG extractEntityStatFromTree: extracted " + statId + " with fields: " + fullStats.keySet());
        return fullStats;
    }

    /**
     * Get the original text from the input stream for a parse tree context,
     * preserving whitespace that getText() strips.
     */
    private String getOriginalText(org.antlr.v4.runtime.ParserRuleContext ctx) {
        if (ctx == null || ctx.start == null || ctx.stop == null) return "";
        return ctx.start.getInputStream().getText(
                new Interval(ctx.start.getStartIndex(), ctx.stop.getStopIndex()));
    }

    private void parseEntityStatAdditionalProps(String propsText, Map<String, Object> stats) {
        System.out.println("DEBUG parseEntityStatAdditionalProps input: " + propsText);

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
                    // Store as UPPERCASE keys for frontend compatibility
                    abilities.put(parts[0].trim().toUpperCase(), Integer.parseInt(parts[1].trim()));
                }
            }
            stats.put("abilities", abilities);
            System.out.println("DEBUG parsed abilities: " + abilities);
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
            stats.put("saves", saves);
        }

        // Parse speed: speed=30ft
        Pattern speedPattern = Pattern.compile("speed=([\\w]+(?:\\s*ft\\.?)?)");
        Matcher speedMatcher = speedPattern.matcher(propsText);
        if (speedMatcher.find()) {
            stats.put("speed", speedMatcher.group(1).trim());
            System.out.println("DEBUG parsed speed: " + speedMatcher.group(1).trim());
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
            stats.put("attacks", attacks);
            System.out.println("DEBUG parsed attacks: " + attacks);
        }

        // Parse actions: actions=["Attack: +7 to hit, 1d6+3 slashing"] (alternative to attacks)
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
            stats.put("actions", actions);
            // Also put as attacks if attacks weren't already parsed
            if (!stats.containsKey("attacks")) {
                stats.put("attacks", actions);
            }
            System.out.println("DEBUG parsed actions: " + actions);
        }

        // Parse combatGear: combatGear=["potion of cure light wounds","holy water"]
        Pattern combatGearPattern = Pattern.compile("combatGear=\\[([^\\]]+)\\]");
        Matcher combatGearMatcher = combatGearPattern.matcher(propsText);
        if (combatGearMatcher.find()) {
            String gearStr = combatGearMatcher.group(1);
            List<String> combatGear = new ArrayList<>();
            Pattern gearItemPattern = Pattern.compile("\"([^\"]+)\"");
            Matcher gm = gearItemPattern.matcher(gearStr);
            while (gm.find()) {
                combatGear.add(gm.group(1));
            }
            stats.put("combatGear", combatGear);
            System.out.println("Parsed combatGear: " + combatGear);
        }

        // Parse otherGear: otherGear=["leather armor","light wooden shield","3 gp"]
        Pattern otherGearPattern = Pattern.compile("otherGear=\\[([^\\]]+)\\]");
        Matcher otherGearMatcher = otherGearPattern.matcher(propsText);
        if (otherGearMatcher.find()) {
            String gearStr = otherGearMatcher.group(1);
            List<String> otherGear = new ArrayList<>();
            Pattern gearItemPattern = Pattern.compile("\"([^\"]+)\"");
            Matcher gm = gearItemPattern.matcher(gearStr);
            while (gm.find()) {
                otherGear.add(gm.group(1));
            }
            stats.put("otherGear", otherGear);
            System.out.println("Parsed otherGear: " + otherGear);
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
            stats.put("skills", skills);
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
            stats.put("traits", traits);
            System.out.println("DEBUG parsed traits: " + traits);
        } else {
            System.out.println("DEBUG traits regex did NOT match in propsText");
        }
    }

    // ... (rest of the file remains unchanged - processHeader, processGridDef, etc.)
    
    private void processHeader(TTRPGMapParser.HeaderContext ctx) {
        for (TTRPGMapParser.HeaderLineContext line : ctx.headerLine()) {
            String text = getOriginalText(line).trim();
            Matcher matcher = headerPattern.matcher(text);
            if (matcher.find()) {
                String key = matcher.group(1);
                String value = matcher.group(2);
                metadata.put(key, value);
            }
        }

        System.out.println("Processed header metadata: " + metadata);
    }

    private void processGridDef(TTRPGMapParser.GridDefContext ctx) {
        if (ctx == null || ctx.gridDefLine() == null) {
            System.err.println("Grid definition is null or has no lines");
            return;
        }

        boolean inTerrainLegend = false;

        for (TTRPGMapParser.GridDefLineContext line : ctx.gridDefLine()) {
            String text = getOriginalText(line).trim();

            if (terrainLegendPattern.matcher(text).find()) {
                inTerrainLegend = true;
                continue;
            }

            if (inTerrainLegend) {
                Matcher terrainMatcher = terrainItemPattern.matcher(text);
                if (terrainMatcher.find()) {
                    // Process terrain legend item
                    char symbol = terrainMatcher.group(1).charAt(0);
                    String description = terrainMatcher.group(2);
                    // Just logging it for now
                    System.out.println("Terrain symbol '" + symbol + "' represents " + description);
                }
            } else {
                // Process width/height and other grid properties
                Matcher widthMatcher = dimensionPattern.matcher(text);
                if (widthMatcher.find() && "width".equalsIgnoreCase(widthMatcher.group(1))) {
                    try {
                        width = Integer.parseInt(widthMatcher.group(2));
                    } catch (NumberFormatException e) {
                        System.err.println("Invalid width value: " + widthMatcher.group(2));
                    }
                }

                Matcher heightMatcher = dimensionPattern.matcher(text);
                if (heightMatcher.find() && "height".equalsIgnoreCase(heightMatcher.group(1))) {
                    try {
                        height = Integer.parseInt(heightMatcher.group(2));
                    } catch (NumberFormatException e) {
                        System.err.println("Invalid height value: " + heightMatcher.group(2));
                    }
                }

                Matcher typeMatcher = typePattern.matcher(text);
                if (typeMatcher.find()) {
                    metadata.put("Type", typeMatcher.group(1));
                }

                Matcher seedMatcher = seedPattern.matcher(text);
                if (seedMatcher.find()) {
                    metadata.put("Seed", seedMatcher.group(1));
                }

                Matcher algoMatcher = algorithmPattern.matcher(text);
                if (algoMatcher.find()) {
                    metadata.put("Algorithm", algoMatcher.group(1));
                }
            }
        }

        System.out.println("Grid dimensions set to: " + width + "x" + height);
    }

    private void processGrid(TTRPGMapParser.GridContext ctx) {
        int y = 0;

        for (TTRPGMapParser.GridLineContext lineCtx : ctx.gridLine()) {
            String line = getOriginalText(lineCtx).trim();

            // Skip entrance/exit lines
            if (line.contains("Entrance:") || line.contains("Exit:")) {
                Matcher entranceMatcher = entrancePattern.matcher(line);
                if (entranceMatcher.find()) {
                    int x = Integer.parseInt(entranceMatcher.group(1));
                    int entranceY = Integer.parseInt(entranceMatcher.group(2));
                    grid.setEntrancePosition(new Position(x, entranceY));
                    System.out.println("Entrance position set to: (" + x + "," + entranceY + ")");
                }

                Matcher exitMatcher = exitPattern.matcher(line);
                if (exitMatcher.find()) {
                    int x = Integer.parseInt(exitMatcher.group(1));
                    int exitY = Integer.parseInt(exitMatcher.group(2));
                    grid.setExitPosition(new Position(x, exitY));
                    System.out.println("Exit position set to: (" + x + "," + exitY + ")");
                }
                continue;
            }

            // Skip if exceeding defined height
            if (y >= height) {
                System.out.println("Warning: Grid has more rows than defined height. Ignoring excess rows.");
                break;
            }

            // Skip empty lines or non-grid content
            if (line.isEmpty() || line.contains(":")) {
                continue;
            }

            // Process grid row
            for (int x = 0; x < Math.min(line.length(), width); x++) {
                char cellType = line.charAt(x);

                // Entity/loot/trap chars in the grid text are placeholders — the actual data
                // comes from ## ENTITIES, ## LOOT, ## TRAPS sections.  Store base terrain
                // (floor) instead so the cells array contains only terrain data.
                // convertGridToDTO will overlay the proper symbols from the collections.
                char baseTerrain = cellType;
                if (cellType == 'E' || cellType == 'Q') {
                    baseTerrain = '.'; // Entity placeholder → floor
                } else if (cellType == 'L') {
                    baseTerrain = '.'; // Loot placeholder → floor
                } else if (cellType == 'T') {
                    baseTerrain = '.'; // Trap placeholder → floor
                } else if (cellType == 'P') {
                    baseTerrain = '.'; // Puzzle placeholder → floor
                }

                grid.setCellType(x, y, baseTerrain);

                // Process special cell types
                if (cellType == 'F') {
                    String obstacleId = "F" + x + "-" + y;
                    Position position = new Position(x, y);
                    List<Position> positions = new ArrayList<>();
                    positions.add(position);
                    Obstacle obstacle = new Obstacle(obstacleId, "furniture", positions);
                    grid.addObstacle(obstacleId, obstacle);
                }
            }
            y++;
        }

        System.out.println("Processed " + y + " grid rows");
    }

    private void processTraps(TTRPGMapParser.TrapsContext ctx) {
        int count = 0;
        Trap currentTrap = null;
        Position currentPos = null;

        for (TTRPGMapParser.TrapLineContext lineCtx : ctx.trapLine()) {
            String line = getOriginalText(lineCtx).trim();
            if (line.isEmpty()) continue;

            // Check if this is a property line (starts with "- ")
            if (line.startsWith("- ") && currentTrap != null) {
                parsePropertyLine(line, currentTrap);
                continue;
            }

            // Try to match as a trap header line
            Matcher matcher = trapPattern.matcher(line);
            if (matcher.find()) {
                String trapId = matcher.group(1);
                String trapType = matcher.group(2);
                int x = Integer.parseInt(matcher.group(3));
                int y = Integer.parseInt(matcher.group(4));

                currentTrap = new Trap(trapId, trapType, "A " + trapType.replace('_', ' ') + " trap");
                currentPos = new Position(x, y);
                grid.addTrap(currentPos, currentTrap);
                count++;
            }
        }

        System.out.println("Added " + count + " traps to the grid");
    }

    /**
     * Parse a property line like "- description: \"Some text\"" or "- difficulty: 15"
     * and apply it to a Trap.
     */
    private void parsePropertyLine(String line, Trap trap) {
        String propContent = line.substring(2).trim(); // Remove "- "
        int colonIdx = propContent.indexOf(':');
        if (colonIdx <= 0) return;

        String key = propContent.substring(0, colonIdx).trim();
        String value = propContent.substring(colonIdx + 1).trim();
        // Strip surrounding quotes
        if (value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1);
        }

        if (key.equals("description")) {
            trap.setDescription(value);
        } else {
            trap.addProperty(key, value);
        }
    }

    private void processPuzzles(TTRPGMapParser.PuzzlesContext ctx) {
        int count = 0;
        Puzzle currentPuzzle = null;

        for (TTRPGMapParser.PuzzleLineContext lineCtx : ctx.puzzleLine()) {
            String line = getOriginalText(lineCtx).trim();
            if (line.isEmpty()) continue;

            // Check if this is a property line (starts with "- ")
            if (line.startsWith("- ") && currentPuzzle != null) {
                parsePropertyLine(line, currentPuzzle);
                continue;
            }

            // Try to match as a puzzle header line
            Matcher matcher = puzzlePattern.matcher(line);
            if (matcher.find()) {
                String puzzleId = matcher.group(1);
                String puzzleType = matcher.group(2);
                int x = Integer.parseInt(matcher.group(3));
                int y = Integer.parseInt(matcher.group(4));

                currentPuzzle = new Puzzle(puzzleId, puzzleType, "A " + puzzleType.replace('_', ' ') + " puzzle");
                grid.addPuzzle(new Position(x, y), currentPuzzle);
                count++;
            }
        }

        System.out.println("Added " + count + " puzzles to the grid");
    }

    /**
     * Parse a property line and apply it to a Puzzle.
     */
    private void parsePropertyLine(String line, Puzzle puzzle) {
        String propContent = line.substring(2).trim();
        int colonIdx = propContent.indexOf(':');
        if (colonIdx <= 0) return;

        String key = propContent.substring(0, colonIdx).trim();
        String value = propContent.substring(colonIdx + 1).trim();
        if (value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1);
        }

        if (key.equals("description")) {
            puzzle.setDescription(value);
        } else {
            puzzle.addProperty(key, value);
        }
    }

    private void processLoot(TTRPGMapParser.LootContext ctx) {
        // Supports TWO formats:
        //
        // Format 1 (formatter round-trip):
        //   loot_1: at (19,13)
        //   - description: "Treasure Cache"
        //   - items: ["287 gp", "healing potion"]
        //
        // Format 2 (AI-generated inline key=value):
        //   loot1: 2,2 container="crate" contents="resource node: dragonbone resin, 18 gold" dc=10
        //
        // Also supports:
        //   loot_1: 19,13 "Treasure Cache" contents=["287 gp"]
        //   loot_1: 19,13 - "Treasure Cache"

        // Matches: id: [at] [(]x,y[)] [rest of line...]
        Pattern lootHeaderPattern = Pattern.compile("(\\w+):\\s*(?:at\\s+)?\\(?(\\d+),\\s*(\\d+)\\)?(.*)");
        // For inline key=value pairs after coordinates
        Pattern containerPattern = Pattern.compile("container=\"([^\"]+)\"");
        Pattern contentsQuotedPattern = Pattern.compile("contents=\"([^\"]+)\"");
        Pattern contentsBracketPattern = Pattern.compile("contents=\\[([^\\]]+)\\]");
        Pattern dcPattern = Pattern.compile("dc=(\\d+)");
        // For bare quoted description: loot1: 2,2 "Treasure Cache"
        Pattern bareDescPattern = Pattern.compile("^\\s*-?\\s*\"([^\"]+)\"");

        int count = 0;
        LootContainer currentLoot = null;

        for (TTRPGMapParser.LootLineContext lineCtx : ctx.lootLine()) {
            String line = getOriginalText(lineCtx).trim();
            if (line.isEmpty()) continue;

            // Check if this is a property line (starts with "- ")
            if (line.startsWith("- ") && currentLoot != null) {
                parseLootPropertyLine(line, currentLoot);
                continue;
            }

            Matcher matcher = lootHeaderPattern.matcher(line);

            if (matcher.find()) {
                String lootId = matcher.group(1);
                int x = Integer.parseInt(matcher.group(2));
                int y = Integer.parseInt(matcher.group(3));
                String rest = matcher.group(4) != null ? matcher.group(4).trim() : "";

                String description = "Loot Container";

                // Try container="..." (AI format)
                Matcher containerMatcher = containerPattern.matcher(rest);
                if (containerMatcher.find()) {
                    description = containerMatcher.group(1);
                } else {
                    // Try bare quoted description: "Treasure Cache"
                    Matcher bareMatcher = bareDescPattern.matcher(rest);
                    if (bareMatcher.find()) {
                        description = bareMatcher.group(1);
                    }
                }

                currentLoot = new LootContainer(lootId, description);

                // Parse contents="item1, item2" (AI format - comma-separated in quotes)
                Matcher contentsQuotedMatcher = contentsQuotedPattern.matcher(rest);
                if (contentsQuotedMatcher.find()) {
                    String contentsStr = contentsQuotedMatcher.group(1);
                    // Split by comma, but respect items that contain colons (like "resource node: dragonbone resin")
                    // Simple split: items separated by ", " where the next item doesn't start with a space
                    String[] items = contentsStr.split(",\\s*(?=[a-zA-Z0-9])");
                    for (String item : items) {
                        String trimmed = item.trim();
                        if (!trimmed.isEmpty()) {
                            currentLoot.addItem(trimmed);
                        }
                    }
                } else {
                    // Try contents=["item1", "item2"] (bracket format)
                    Matcher contentsBracketMatcher = contentsBracketPattern.matcher(rest);
                    if (contentsBracketMatcher.find()) {
                        String contentsStr = contentsBracketMatcher.group(1);
                        Pattern itemPattern = Pattern.compile("\"([^\"]+)\"");
                        Matcher itemMatcher = itemPattern.matcher(contentsStr);
                        while (itemMatcher.find()) {
                            currentLoot.addItem(itemMatcher.group(1));
                        }
                    }
                }

                // Parse dc=N
                Matcher dcMatcher = dcPattern.matcher(rest);
                if (dcMatcher.find()) {
                    currentLoot.addProperty("dc", dcMatcher.group(1));
                }

                grid.addLoot(new Position(x, y), currentLoot);
                count++;
                System.out.println("Loot parsed: " + lootId + " at (" + x + "," + y + ") desc=\"" + description + "\" items=" + Arrays.toString(currentLoot.getItems()));
            }
        }
        System.out.println("Added " + count + " loot containers to the grid with descriptions.");
    }

    /**
     * Parse a property line and apply it to a LootContainer.
     * Handles special keys: description, items (array format)
     */
    private void parseLootPropertyLine(String line, LootContainer loot) {
        String propContent = line.substring(2).trim();
        int colonIdx = propContent.indexOf(':');
        if (colonIdx <= 0) return;

        String key = propContent.substring(0, colonIdx).trim();
        String value = propContent.substring(colonIdx + 1).trim();

        if (key.equals("description")) {
            if (value.startsWith("\"") && value.endsWith("\"")) {
                value = value.substring(1, value.length() - 1);
            }
            loot.setDescription(value);
        } else if (key.equals("items")) {
            // Parse array format: ["item1", "item2", "item3"]
            Pattern itemPattern = Pattern.compile("\"([^\"]+)\"");
            Matcher itemMatcher = itemPattern.matcher(value);
            while (itemMatcher.find()) {
                loot.addItem(itemMatcher.group(1));
            }
        } else {
            if (value.startsWith("\"") && value.endsWith("\"")) {
                value = value.substring(1, value.length() - 1);
            }
            loot.addProperty(key, value);
        }
    }


    private void processEntities(TTRPGMapParser.EntitiesContext ctx) {
        System.out.println("=== processEntities CALLED ===");
        if (ctx == null) {
            System.out.println("ERROR: entities context is NULL!");
            return;
        }

        int count = 0;

        // Try ANTLR-parsed entity lines first
        if (ctx.entityLine() != null && !ctx.entityLine().isEmpty()) {
            System.out.println("Processing " + ctx.entityLine().size() + " entity lines from ANTLR parse tree");

            for (TTRPGMapParser.EntityLineContext lineCtx : ctx.entityLine()) {
                String entityId = null;
                int x = -1, y = -1;
                String entityType = null;
                String statBlockId = null;
                String entityName = null;
                String attitude = null;
                String hpValue = null;
                String maxHpValue = null;
                String statusValue = null;

                // Use structured ANTLR tree nodes instead of regex (ctx.getText() strips whitespace)
                TTRPGMapParser.EntityPlacementDetailedContext detailed = lineCtx.entityPlacementDetailed();
                TTRPGMapParser.EntityPlacementSimpleContext simple = lineCtx.entityPlacementSimple();

                if (detailed != null) {
                    entityId = detailed.entityId().getText();
                    x = Integer.parseInt(detailed.position().NUM(0).getText());
                    y = Integer.parseInt(detailed.position().NUM(1).getText());
                    entityType = entityId;

                    // Extract stat reference from entityRef
                    TTRPGMapParser.EntityRefContext ref = detailed.entityRef();
                    if (ref != null) {
                        if (ref.STAT_LITERAL() != null && ref.entityStatId() != null) {
                            statBlockId = ref.entityStatId().getText();
                        } else if (ref.CR_LITERAL() != null && ref.crValue() != null) {
                            entityType = "cr_" + ref.crValue().getText();
                        }
                    }

                    // Extract instance properties
                    TTRPGMapParser.EntityInstancePropsContext propsCtx = detailed.entityInstanceProps();
                    if (propsCtx != null) {
                        for (TTRPGMapParser.EntityInstancePropContext propCtx : propsCtx.entityInstanceProp()) {
                            if (propCtx.ATTITUDE_LITERAL() != null && propCtx.attitude() != null) {
                                attitude = propCtx.attitude().getText();
                            } else if (propCtx.NAME_LITERAL() != null && propCtx.STRING() != null) {
                                entityName = propCtx.STRING().getText();
                                if (entityName.startsWith("\"") && entityName.endsWith("\"")) {
                                    entityName = entityName.substring(1, entityName.length() - 1);
                                }
                            } else if (propCtx.HP_LITERAL() != null && propCtx.NUMBER() != null) {
                                hpValue = propCtx.NUMBER().getText();
                            } else if (propCtx.MAX_HP_LITERAL() != null && propCtx.NUMBER() != null) {
                                maxHpValue = propCtx.NUMBER().getText();
                            } else if (propCtx.STATUS_LITERAL() != null && propCtx.entityStatus() != null) {
                                statusValue = propCtx.entityStatus().getText();
                            }
                        }
                    }

                    System.out.println("DEBUG processEntities (ANTLR tree): " + entityId + " at (" + x + "," + y + ")" +
                        " statBlockId=" + statBlockId + " attitude=" + attitude);

                } else if (simple != null) {
                    entityId = simple.entityId().getText();
                    x = Integer.parseInt(simple.position().NUM(0).getText());
                    y = Integer.parseInt(simple.position().NUM(1).getText());
                    entityType = entityId;

                    System.out.println("DEBUG processEntities (ANTLR simple): " + entityId + " at (" + x + "," + y + ")");

                } else {
                    // Fallback: regex on getOriginalText() for unrecognized formats
                    String line = getOriginalText(lineCtx).trim();
                    System.out.println("DEBUG processEntities (fallback regex): " + line);
                    Pattern entityPattern = Pattern.compile("([a-zA-Z0-9_]+):\\s*(\\d+)\\s*,\\s*(\\d+)(?:\\s+(.+))?");
                    Matcher matcher = entityPattern.matcher(line);
                    if (matcher.find()) {
                        entityId = matcher.group(1);
                        x = Integer.parseInt(matcher.group(2));
                        y = Integer.parseInt(matcher.group(3));
                        entityType = entityId;
                        String additionalProps = matcher.group(4);
                        if (additionalProps != null && !additionalProps.trim().isEmpty()) {
                            Pattern typePattern = Pattern.compile("type=\"([^\"]+)\"");
                            Matcher typeMatcher = typePattern.matcher(additionalProps);
                            if (typeMatcher.find()) {
                                entityType = typeMatcher.group(1);
                            }
                            Pattern statPattern = Pattern.compile("stat=([a-zA-Z0-9_]+)");
                            Matcher statMatcher = statPattern.matcher(additionalProps);
                            if (statMatcher.find()) {
                                statBlockId = statMatcher.group(1);
                            }
                            Pattern attitudePattern = Pattern.compile("attitude=(\\w+)");
                            Matcher attitudeMatcher = attitudePattern.matcher(additionalProps);
                            if (attitudeMatcher.find()) {
                                attitude = attitudeMatcher.group(1);
                            }
                        }
                    } else {
                        System.out.println("WARNING: Could not parse entity line: " + line);
                        continue;
                    }
                }

                if (entityId == null || x < 0 || y < 0) {
                    continue;
                }

                if (entityType == null) {
                    entityType = entityId;
                }

                // Detect player entities
                if (entityId.startsWith("player_") || entityId.startsWith("pc_")
                        || (statBlockId != null && statBlockId.startsWith("pc_"))
                        || (entityId.endsWith("_pc") || entityId.contains("_pc_"))
                        || ("friendly".equalsIgnoreCase(attitude) && statBlockId != null && statBlockId.startsWith("pc_"))) {
                    entityType = "player";
                }

                // Resolve name: parsed name > stat block name > entityId
                if (entityName == null && statBlockId != null && entityStatsMap.containsKey(statBlockId)) {
                    entityName = entityStatsMap.get(statBlockId);
                }
                if (entityName == null) {
                    entityName = entityType.equals("player") ? entityId : entityType;
                }

                // Create entity with correct type and name
                Entity entity = new Entity(entityId, entityType, entityName);
                Position entityPosition = new Position(x, y);
                entity.setPosition(entityPosition);

                // Store stat block reference if found, otherwise use entity ID
                if (statBlockId != null) {
                    entity.addProperty("statBlockId", statBlockId);
                } else {
                    entity.addProperty("statBlockId", entityId);
                }

                // Store additional parsed properties
                if (attitude != null) {
                    entity.addProperty("attitude", attitude);
                }
                if (hpValue != null) {
                    entity.addProperty("hp", hpValue);
                }
                if (maxHpValue != null) {
                    entity.addProperty("max_hp", maxHpValue);
                }
                if (statusValue != null) {
                    entity.addProperty("status", statusValue);
                }

                // Assign a meaningful symbol based on entity type.
                // We no longer read the grid cell here because processGrid() now
                // replaces entity placeholder chars (E/Q) with floor tiles.
                if ("player".equals(entityType)) {
                    entity.setSymbol('P'); // Player character
                } else if (entityType.startsWith("npc")) {
                    entity.setSymbol('N'); // NPC
                } else {
                    entity.setSymbol('E'); // Default enemy/entity
                }

                // Add to grid
                grid.addEntity(entityPosition, entity);

                count++;
                System.out.println(String.format("Added entity %s (%s) name='%s' at position (%d,%d) with symbol '%c', statBlockId=%s",
                        entityId, entityType, entityName, x, y, entity.getSymbol(), entity.getProperty("statBlockId")));
            }
        } else {
            // Fallback: parse raw text if ANTLR didn't recognize the format
            System.out.println("ANTLR entityLine is empty, falling back to manual parsing from original input");

            if (originalInput == null || originalInput.isEmpty()) {
                System.out.println("ERROR: originalInput is not available!");
                return;
            }

            // Extract the ENTITIES section from the original input
            String entitiesSection = extractSection(originalInput, "## ENTITIES", "## TRAPS", "## LOOT", "## ROOMS", "## PASSAGES");
            System.out.println("Extracted ENTITIES section: " + entitiesSection);

            String[] lines = entitiesSection.split("\\r?\\n");
            System.out.println("Found " + lines.length + " lines in ENTITIES section");

            for (String line : lines) {
                line = line.trim();

                // Skip empty lines and section headers
                if (line.isEmpty() || line.startsWith("##") || line.contains("ENTITIES")) {
                    System.out.println("DEBUG: Skipping line: '" + line + "'");
                    continue;
                }

                System.out.println("DEBUG processEntities (RAW): Parsing line: '" + line + "'");

                // Parse entity line: "entityId: x,y [optional properties]"
                Pattern entityPattern = Pattern.compile("([a-zA-Z0-9_]+):\\s*(\\d+)\\s*,\\s*(\\d+)(?:\\s+(.+))?");
                Matcher matcher = entityPattern.matcher(line);

                if (matcher.find()) {
                    System.out.println("DEBUG: Regex matched! Groups: id='" + matcher.group(1) + "' x='" + matcher.group(2) + "' y='" + matcher.group(3) + "' props='" + matcher.group(4) + "'");

                    String entityId = matcher.group(1);
                    int x = Integer.parseInt(matcher.group(2));
                    int y = Integer.parseInt(matcher.group(3));

                    // Parse additional properties if present
                    String entityType = entityId; // Default type is the ID
                    String statBlockId = null;
                    String additionalProps = matcher.group(4);

                    if (additionalProps != null && !additionalProps.trim().isEmpty()) {
                        // Look for type="..." pattern
                        Pattern typePattern = Pattern.compile("type=\"([^\"]+)\"");
                        Matcher typeMatcher = typePattern.matcher(additionalProps);
                        if (typeMatcher.find()) {
                            entityType = typeMatcher.group(1);
                        }

                        // Look for stat=... pattern
                        Pattern statPattern = Pattern.compile("stat=([a-zA-Z0-9_]+)");
                        Matcher statMatcher = statPattern.matcher(additionalProps);
                        if (statMatcher.find()) {
                            statBlockId = statMatcher.group(1);
                        }
                    }

                    // Parse name="..." and attitude from additional properties
                    String entityName = null;
                    String attitude = null;
                    if (additionalProps != null && !additionalProps.trim().isEmpty()) {
                        Pattern namePattern = Pattern.compile("name=\"([^\"]+)\"");
                        Matcher nameMatcher = namePattern.matcher(additionalProps);
                        if (nameMatcher.find()) {
                            entityName = nameMatcher.group(1);
                        }
                        Pattern attitudePattern = Pattern.compile("attitude=(\\w+)");
                        Matcher attitudeMatcher = attitudePattern.matcher(additionalProps);
                        if (attitudeMatcher.find()) {
                            attitude = attitudeMatcher.group(1);
                        }
                    }

                    // Detect player entities by: ID prefix, stat block prefix, or friendly attitude with pc stat ref
                    if (entityId.startsWith("player_") || entityId.startsWith("pc_")
                            || (statBlockId != null && statBlockId.startsWith("pc_"))
                            || (entityId.endsWith("_pc") || entityId.contains("_pc_"))
                            || ("friendly".equalsIgnoreCase(attitude) && statBlockId != null && statBlockId.startsWith("pc_"))) {
                        entityType = "player";
                    }

                    // Resolve name: parsed name > stat block name > entityId
                    if (entityName == null && statBlockId != null && entityStatsMap.containsKey(statBlockId)) {
                        entityName = entityStatsMap.get(statBlockId);
                    }
                    if (entityName == null) {
                        entityName = entityType.equals("player") ? entityId : entityType;
                    }

                    // Create entity with correct type and name
                    Entity entity = new Entity(entityId, entityType, entityName);
                    Position entityPosition = new Position(x, y);
                    entity.setPosition(entityPosition);

                    // Store stat block reference if found, otherwise use entity ID
                    if (statBlockId != null) {
                        entity.addProperty("statBlockId", statBlockId);
                    } else {
                        entity.addProperty("statBlockId", entityId);
                    }

                    // Store additional parsed properties
                    if (attitude != null) {
                        entity.addProperty("attitude", attitude);
                    }
                    if (additionalProps != null && !additionalProps.trim().isEmpty()) {
                        Pattern hpPattern = Pattern.compile("hp=(\\d+)");
                        Matcher hpMatcher = hpPattern.matcher(additionalProps);
                        if (hpMatcher.find()) {
                            entity.addProperty("hp", hpMatcher.group(1));
                        }
                        Pattern maxHpPattern = Pattern.compile("max_hp=(\\d+)");
                        Matcher maxHpMatcher = maxHpPattern.matcher(additionalProps);
                        if (maxHpMatcher.find()) {
                            entity.addProperty("max_hp", maxHpMatcher.group(1));
                        }
                        Pattern statusPattern = Pattern.compile("status=(\\w+)");
                        Matcher statusMatcher = statusPattern.matcher(additionalProps);
                        if (statusMatcher.find()) {
                            entity.addProperty("status", statusMatcher.group(1));
                        }
                    }

                    // Assign a meaningful symbol based on entity type
                    if ("player".equals(entityType)) {
                        entity.setSymbol('P');
                    } else if (entityType.startsWith("npc")) {
                        entity.setSymbol('N');
                    } else {
                        entity.setSymbol('E');
                    }

                    // Add to grid
                    grid.addEntity(entityPosition, entity);

                    count++;
                    System.out.println(String.format("Added entity %s (%s) name='%s' at position (%d,%d) with symbol '%c', statBlockId=%s",
                            entityId, entityType, entityName, x, y, entity.getSymbol(), entity.getProperty("statBlockId")));
                } else {
                    System.out.println("WARNING: Could not parse entity line: " + line);
                }
            }
        }

        System.out.println("Successfully added " + count + " entities to the grid");

        // Debug: print all entities
        System.out.println("All entities in grid:");
        grid.getEntities().forEach((pos, entity) -> {
            System.out.println(String.format("  %s at (%d,%d) symbol: '%c' statBlockId: %s",
                    entity.getId(), pos.getX(), pos.getY(), entity.getSymbol(), entity.getProperty("statBlockId")));
        });
    }


    /**
     * Extract a section from the original input text between start marker and the next section
     */
    private String extractSection(String input, String startMarker, String... endMarkers) {
        int startIdx = input.indexOf(startMarker);
        if (startIdx == -1) {
            return "";
        }

        // Move past the start marker line
        startIdx = input.indexOf('\n', startIdx);
        if (startIdx == -1) {
            return "";
        }
        startIdx++; // Move past the newline

        // Find the earliest end marker
        int endIdx = input.length();
        for (String endMarker : endMarkers) {
            int idx = input.indexOf(endMarker, startIdx);
            if (idx != -1 && idx < endIdx) {
                endIdx = idx;
            }
        }

        return input.substring(startIdx, endIdx).trim();
    }

    private void processObstacles(TTRPGMapParser.ObstaclesContext ctx) {
        int count = 0;

        // Group lines by obstacle
        List<List<String>> obstacleGroups = new ArrayList<>();
        List<String> currentGroup = null;

        for (TTRPGMapParser.ObstacleLineContext lineCtx : ctx.obstacleLine()) {
            String line = getOriginalText(lineCtx).trim();

            if (!line.startsWith("-")) {
                // Start a new group
                currentGroup = new ArrayList<>();
                currentGroup.add(line);
                obstacleGroups.add(currentGroup);
            } else if (currentGroup != null) {
                // Add to current group
                currentGroup.add(line);
            }
        }

        // Process each obstacle group
        for (List<String> obstacleGroup : obstacleGroups) {
            if (obstacleGroup.isEmpty()) continue;

            String obstacleLine = obstacleGroup.get(0);
            Matcher matcher = obstaclePattern.matcher(obstacleLine);

            if (matcher.find()) {
                String obstacleId = matcher.group(1);
                String obstacleType = matcher.group(2).trim();
                int x = Integer.parseInt(matcher.group(3)) - 1;
                int y = Integer.parseInt(matcher.group(4)) - 1;

                Position position = new Position(x, y);
                List<Position> positions = new ArrayList<>();
                positions.add(position);
                Obstacle obstacle = new Obstacle(obstacleId, obstacleType, positions);

                // Process properties
                for (int i = 1; i < obstacleGroup.size(); i++) {
                    String propLine = obstacleGroup.get(i);
                    Matcher propMatcher = propertyPattern.matcher(propLine);
                    if (propMatcher.find()) {
                        String key = propMatcher.group(1).trim();
                        String value = propMatcher.group(2).trim();
                        obstacle.addProperty(key, value);
                    }
                }

                grid.addObstacle(obstacleId, obstacle);

                // Mark the cell on the grid
                grid.setCellValue(position, 'F'); // Use 'F' for furniture/obstacle
                count++;
            }
        }

        System.out.println("Added " + count + " obstacles to the grid");
    }

    private void processRooms(TTRPGMapParser.RoomsContext ctx) {
        int count = 0;
        Room currentRoom = null;

        for (TTRPGMapParser.RoomLineContext lineCtx : ctx.roomLine()) {
            String line = getOriginalText(lineCtx).trim();
            if (line.isEmpty()) continue;

            // Check if this is a property line (starts with "- ")
            if (line.startsWith("- ") && currentRoom != null) {
                String propContent = line.substring(2).trim();
                int colonIdx = propContent.indexOf(':');
                if (colonIdx > 0) {
                    String key = propContent.substring(0, colonIdx).trim();
                    String value = propContent.substring(colonIdx + 1).trim();
                    if (value.startsWith("\"") && value.endsWith("\"")) {
                        value = value.substring(1, value.length() - 1);
                    }
                    // Handle center position
                    if (key.equals("center")) {
                        Matcher centerMatcher = Pattern.compile("\\(?(\\d+),\\s*(\\d+)\\)?").matcher(value);
                        if (centerMatcher.find()) {
                            currentRoom.setCenterPosition(new Position(
                                    Integer.parseInt(centerMatcher.group(1)),
                                    Integer.parseInt(centerMatcher.group(2))));
                        }
                    } else if (!key.equals("cells")) {
                        // Skip "cells" (computed) but add other properties
                        currentRoom.addProperty(key, value);
                    }
                }
                continue;
            }

            Matcher matcher = roomPattern.matcher(line);
            if (matcher.find()) {
                String roomId = matcher.group(1);
                String description = matcher.group(2).trim();

                currentRoom = new Room(roomId, description);
                grid.addRoom(currentRoom);
                count++;
            }
        }

        System.out.println("Added " + count + " rooms to the grid");
    }

    private void processPassages(TTRPGMapParser.PassagesContext ctx) {
        int count = 0;

        // Group lines by passage
        List<List<String>> passageGroups = new ArrayList<>();
        List<String> currentGroup = null;

        for (TTRPGMapParser.PassageLineContext lineCtx : ctx.passageLine()) {
            String line = getOriginalText(lineCtx).trim();

            if (!line.startsWith("-")) {
                // Start a new group
                currentGroup = new ArrayList<>();
                currentGroup.add(line);
                passageGroups.add(currentGroup);
            } else if (currentGroup != null) {
                // Add to current group
                currentGroup.add(line);
            }
        }

        // Process each passage group
        for (List<String> passageGroup : passageGroups) {
            if (passageGroup.isEmpty()) continue;

            String passageLine = passageGroup.get(0);
            Matcher matcher = passagePattern.matcher(passageLine);

            if (matcher.find()) {
                String passageId = matcher.group(1);
                String passageType = matcher.group(2);

                Passage passage = new Passage(passageId, passageType, "A " + passageType + " passage");
                List<Position> corridorPositions = new ArrayList<>();

                // Process properties
                for (int i = 1; i < passageGroup.size(); i++) {
                    String propLine = passageGroup.get(i);

                    if (propLine.contains("connects:")) {
                        Matcher connectsMatcher = connectsPattern.matcher(propLine);
                        if (connectsMatcher.find()) {
                            int fromX = Integer.parseInt(connectsMatcher.group(1));
                            int fromY = Integer.parseInt(connectsMatcher.group(2));
                            int toX = Integer.parseInt(connectsMatcher.group(3));
                            int toY = Integer.parseInt(connectsMatcher.group(4));

                            passage.setFromPosition(new Position(fromX, fromY));
                            passage.setToPosition(new Position(toX, toY));
                        }
                    } else if (propLine.contains("status:")) {
                        Matcher statusMatcher = statusPattern.matcher(propLine);
                        if (statusMatcher.find()) {
                            passage.setStatus(statusMatcher.group(1));
                        }
                    } else if (propLine.contains("bidirectional:")) {
                        Matcher bidirMatcher = bidirectionalPattern.matcher(propLine);
                        if (bidirMatcher.find()) {
                            String boolText = bidirMatcher.group(1);
                            boolean isBidirectional = "true".equalsIgnoreCase(boolText);
                            passage.setBidirectional(isBidirectional);
                        }
                    } else if (propLine.contains("corridor_positions:")) {
                        Matcher corridorPosMatcher = corridorPositionsPattern.matcher(propLine);
                        if (corridorPosMatcher.find()) {
                            String positionsText = corridorPosMatcher.group(1);
                            String[] positions = positionsText.split(",");

                            for (String posStr : positions) {
                                posStr = posStr.trim();
                                // Extract coordinates from position strings like (x,y)
                                if (posStr.startsWith("(") && posStr.endsWith(")")) {
                                    posStr = posStr.substring(1, posStr.length() - 1);
                                    String[] coords = posStr.split(",");
                                    if (coords.length == 2) {
                                        try {
                                            int x = Integer.parseInt(coords[0].trim());
                                            int y = Integer.parseInt(coords[1].trim());
                                            corridorPositions.add(new Position(x, y));
                                        } catch (NumberFormatException e) {
                                            System.err.println("Invalid corridor position: " + posStr);
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Matcher propMatcher = propertyPattern.matcher(propLine);
                        if (propMatcher.find()) {
                            String key = propMatcher.group(1).trim();
                            String value = propMatcher.group(2).trim();
                            passage.addProperty(key, value);
                        }
                    }
                }

                grid.addPassage(passage);

                // Add corridor positions if any were found
                if (!corridorPositions.isEmpty()) {
                    grid.addCorridorPositions(passageId, corridorPositions);
                }

                count++;
            }
        }

        System.out.println("Added " + count + " passages to the grid");
    }

    /**
     * Process terrain types section.
     */
    private void processTerrain(TTRPGMapParser.TerrainContext ctx) {
        int count = 0;
        Map<String, TerrainType> terrainTypes = new HashMap<>();

        for (TTRPGMapParser.TerrainLineContext lineCtx : ctx.terrainLine()) {
            String line = getOriginalText(lineCtx).trim();
            Matcher matcher = terrainLinePattern.matcher(line);

            if (matcher.find()) {
                String terrainId = matcher.group(1);
                char symbol = matcher.group(2).charAt(0);
                String name = matcher.group(3);
                boolean walkable = Boolean.parseBoolean(matcher.group(4));
                boolean transparent = Boolean.parseBoolean(matcher.group(5));

                // Create terrain type
                TerrainType terrain = new TerrainType(terrainId, symbol, name);
                terrain.setWalkable(walkable);
                terrain.setTransparent(transparent);

                // Process additional properties if present
                String propsStr = matcher.group(6);
                if (propsStr != null && !propsStr.trim().isEmpty()) {
                    Matcher propMatcher = terrainPropPattern.matcher(propsStr);
                    while (propMatcher.find()) {
                        String propName = propMatcher.group(1);
                        String propValue = propMatcher.group(2);

                        // Remove quotes if present
                        if (propValue.startsWith("\"") && propValue.endsWith("\"")) {
                            propValue = propValue.substring(1, propValue.length() - 1);
                        }

                        // Handle special properties
                        if ("liquid".equals(propName)) {
                            terrain.setLiquid(Boolean.parseBoolean(propValue));
                        } else if ("movement_cost".equals(propName)) {
                            try {
                                terrain.setMovementCost(Double.parseDouble(propValue));
                            } catch (NumberFormatException e) {
                                System.err.println("Invalid movement_cost value: " + propValue);
                            }
                        } else if ("color".equals(propName)) {
                            terrain.setColor(propValue);
                        } else if ("effect".equals(propName)) {
                            terrain.addEffect(propValue);
                        } else {
                            terrain.setProperty(propName, propValue);
                        }
                    }
                }

                terrainTypes.put(terrainId, terrain);
                count++;
            }
        }

        // Add terrain types to grid
        grid.setTerrainTypes(terrainTypes);
        System.out.println("Added " + count + " terrain types to the grid");
    }

    /**
     * Process terrain map section.
     */
    private void processTerrainMap(TTRPGMapParser.TerrainMapContext ctx) {
        int count = 0;
        Map<Position, String> terrainMap = new HashMap<>();

        for (TTRPGMapParser.TerrainMapLineContext lineCtx : ctx.terrainMapLine()) {
            String line = getOriginalText(lineCtx).trim();
            Matcher matcher = terrainMapPattern.matcher(line);

            if (matcher.find()) {
                int x = Integer.parseInt(matcher.group(1));
                int y = Integer.parseInt(matcher.group(2));
                String terrainId = matcher.group(3);

                Position position = new Position(x, y);
                terrainMap.put(position, terrainId);

                // If we have the terrain type, also update the grid cell symbol
                if (grid.getTerrainTypes() != null && grid.getTerrainTypes().containsKey(terrainId)) {
                    char symbol = grid.getTerrainTypes().get(terrainId).getSymbol();
                    grid.setCellType(x, y, symbol);
                }

                count++;
            }
        }

        // Add terrain map to grid
        grid.setTerrainMap(terrainMap);
        System.out.println("Added " + count + " terrain mappings to the grid");
    }

    /**
     * Process biome section.
     */
    private void processBiome(TTRPGMapParser.BiomeContext ctx) {
        String biomeType = null;
        Map<String, Object> biomeProperties = new HashMap<>();

        for (TTRPGMapParser.BiomeLineContext lineCtx : ctx.biomeLine()) {
            String line = getOriginalText(lineCtx).trim();

            // Process biome type
            Matcher typeMatcher = biomeTypePattern.matcher(line);
            if (typeMatcher.find()) {
                biomeType = typeMatcher.group(1);
                biomeProperties.put("type", biomeType);
            }

            // Process additional properties
            Matcher propMatcher = biomePropPattern.matcher(line);
            while (propMatcher.find()) {
                String propName = propMatcher.group(1);
                String propValue = propMatcher.group(2);

                // Skip type since we already processed it
                if ("type".equals(propName)) continue;

                // Remove quotes if present
                if (propValue.startsWith("\"") && propValue.endsWith("\"")) {
                    propValue = propValue.substring(1, propValue.length() - 1);
                }

                // Try to parse numbers and booleans
                if ("true".equalsIgnoreCase(propValue) || "false".equalsIgnoreCase(propValue)) {
                    biomeProperties.put(propName, Boolean.parseBoolean(propValue));
                } else {
                    try {
                        double num = Double.parseDouble(propValue);
                        biomeProperties.put(propName, num);
                    } catch (NumberFormatException e) {
                        // It's a string value
                        biomeProperties.put(propName, propValue);
                    }
                }
            }
        }

        if (biomeType != null) {
            // Store biome info in metadata for now
            metadata.put("BiomeType", biomeType);

            // Add to grid properties
            grid.setProperty("biome", biomeProperties);
            System.out.println("Set grid biome to: " + biomeType);
        }
    }

    /**
     * Process room template section.
     */
    private void processRoomTemplate(TTRPGMapParser.RoomTemplateContext ctx) {
        int count = 0;
        Map<String, RoomTemplate> templates = new HashMap<>();

        for (TTRPGMapParser.RoomTemplateLineContext lineCtx : ctx.roomTemplateLine()) {
            String line = getOriginalText(lineCtx).trim();
            Matcher matcher = roomTemplatePattern.matcher(line);

            if (matcher.find()) {
                String templateId = matcher.group(1);
                String templateName = matcher.group(2);
                String propsStr = matcher.group(3);

                RoomTemplate template = new RoomTemplate(templateId, templateName);

                // Process template properties
                if (propsStr != null && !propsStr.trim().isEmpty()) {
                    Matcher propMatcher = templatePropPattern.matcher(propsStr);
                    while (propMatcher.find()) {
                        String propName = propMatcher.group(1);
                        String propValue = propMatcher.group(2);

                        // Remove quotes if present
                        if (propValue.startsWith("\"") && propValue.endsWith("\"")) {
                            propValue = propValue.substring(1, propValue.length() - 1);
                        }

                        // Handle special properties
                        if ("description".equals(propName)) {
                            template.setDescription(propValue);
                        } else if ("default_floor".equals(propName)) {
                            template.setDefaultFloorTerrain(propValue);
                        } else {
                            // Add as custom property
                            template.addProperty(propName, propValue);
                        }
                    }
                }

                templates.put(templateId, template);
                count++;
            }
        }

        // Store room templates in grid
        grid.setProperty("roomTemplates", templates);
        System.out.println("Added " + count + " room templates to the grid");
    }

    /**
     * Get the collected metadata from parsing
     */
    public Map<String, String> getMetadata() {
        return metadata;
    }
}

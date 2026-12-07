package ai.elthoria.services;

import ai.elthoria.models.npc.Defense;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.models.npc.Statistics;
import ai.elthoria.repositories.NPCRepository;
import ai.elthoria.roller.TableRoller;
import ai.elthoria.roller.TableRollerEntry;
import ai.elthoria.roller.TableRollerRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Inspects and imports real-world solo RPG Obsidian vault formats directly into Elthoria's
 * structured tabletop database:
 * <ul>
 *   <li>Fantasy Statblocks ({@code ```statblock} YAML blocks) -&gt; {@link NPC} records.</li>
 *   <li>Markdown pipe roll tables ({@code | 1d6 | Result |}, {@code | 2d6 | Encounter |},
 *       {@code | d100 | Oracle |}) -&gt; weighted {@link TableRoller} tables.</li>
 *   <li>Vault inventory inspection covering Markdown notes, {@code [[wikilinks]]}, typed YAML
 *       frontmatter links, JSON Canvas ({@code .canvas}) boards, Excalidraw drawings, and
 *       Dataview blocks.</li>
 * </ul>
 */
@Service
public class ObsidianVaultImportService {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Set<String> SKIPPED_DIRS = Set.of(".obsidian", ".trash", ".git", "node_modules");
    private static final Pattern STATBLOCK_FENCE = Pattern.compile(
            "(?is)^[ \\t]*```[ \\t]*statblock\\b[^\\n]*\\R(.*?)^[ \\t]*```[ \\t]*(?:\\R|$)",
            Pattern.MULTILINE);
    private static final Pattern DATAVIEW_FENCE = Pattern.compile(
            "(?im)^[ \\t]*```[ \\t]*dataview(?:js)?\\b");
    private static final Pattern WIKILINK = Pattern.compile("!?\\[\\[([^\\]\\n]+)\\]\\]");
    private static final Pattern DIE_HEADER = Pattern.compile(
            "^(?:(\\d*)d(\\d+)|d(\\d+)|roll|dice)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern ROLL_RANGE = Pattern.compile(
            "^(\\d+)(?:\\s*[-–—]\\s*(\\d+))?\\s*$");
    private static final Pattern LEADING_INT = Pattern.compile("(\\d+)");
    private static final Pattern TABLE_SEPARATOR = Pattern.compile("^\\s*\\|?(?:\\s*:?-{2,}:?\\s*\\|)+\\s*:?-{2,}:?\\s*\\|?\\s*$");
    private static final int[] WEIGHTS_2D6 = {0, 0, 1, 2, 3, 4, 5, 6, 5, 4, 3, 2, 1};
    private static final int[] WEIGHTS_3D6 = {0, 0, 0, 1, 3, 6, 10, 15, 21, 25, 27, 27, 25, 21, 15, 10, 6, 3, 1};

    private final NPCService npcService;
    private final NPCRepository npcRepository;
    private final TableRollerRepository tableRollerRepository;

    public ObsidianVaultImportService(
            NPCService npcService,
            NPCRepository npcRepository,
            TableRollerRepository tableRollerRepository) {
        this.npcService = npcService;
        this.npcRepository = npcRepository;
        this.tableRollerRepository = tableRollerRepository;
    }

    public record ParsedStatblock(
            String name,
            String sourceFile,
            String size,
            String creatureType,
            String subType,
            String alignment,
            Integer ac,
            String acMods,
            String hp,
            String hitDice,
            String challengeRating,
            String speed,
            String senses,
            String sourceBook,
            Integer strength,
            Integer dexterity,
            Integer constitution,
            Integer intelligence,
            Integer wisdom,
            Integer charisma,
            String description,
            String specialAbilities) {
    }

    public record ParsedRollEntry(String rollRange, String value, int weight) {
    }

    public record ParsedRollTable(
            String name,
            String dieExpression,
            String sourceFile,
            List<ParsedRollEntry> entries,
            int totalWeight) {
    }

    /**
     * Performs a read-only dry-run inventory of a local Obsidian vault directory or single file.
     */
    public Map<String, Object> inspectVault(Path root) throws IOException {
        Path normalized = requireExistingPath(root);
        List<Path> files = collectVaultFiles(normalized);

        int markdownNotes = 0;
        int canvasBoards = 0;
        int canvasNodesTotal = 0;
        int canvasEdgesTotal = 0;
        int excalidrawNotes = 0;
        int dataviewBlocks = 0;
        int totalWikilinks = 0;
        Set<String> uniqueWikilinkTargets = new LinkedHashSet<>();
        List<Map<String, Object>> statblockSummaries = new ArrayList<>();
        List<Map<String, Object>> rollTableSummaries = new ArrayList<>();
        List<String> canvasFiles = new ArrayList<>();
        List<String> excalidrawFiles = new ArrayList<>();

        for (Path file : files) {
            String rel = relativeLabel(normalized, file);
            String lower = file.getFileName().toString().toLowerCase(Locale.ROOT);
            if (lower.endsWith(".canvas")) {
                canvasBoards++;
                canvasFiles.add(rel);
                try {
                    JsonNode rootNode = JSON.readTree(Files.readString(file, StandardCharsets.UTF_8));
                    if (rootNode.path("nodes").isArray()) {
                        canvasNodesTotal += rootNode.path("nodes").size();
                    }
                    if (rootNode.path("edges").isArray()) {
                        canvasEdgesTotal += rootNode.path("edges").size();
                    }
                } catch (Exception ignored) {
                    // Best-effort JSON Canvas count during inspection.
                }
                continue;
            }
            if (!lower.endsWith(".md") && !lower.endsWith(".markdown")) {
                continue;
            }
            markdownNotes++;
            String content = Files.readString(file, StandardCharsets.UTF_8);
            if (lower.endsWith(".excalidraw.md")
                    || content.contains("excalidraw-plugin:")
                    || content.contains("```compressed-json")) {
                excalidrawNotes++;
                excalidrawFiles.add(rel);
            }
            Matcher dvMatcher = DATAVIEW_FENCE.matcher(content);
            while (dvMatcher.find()) {
                dataviewBlocks++;
            }
            Matcher wlMatcher = WIKILINK.matcher(content);
            while (wlMatcher.find()) {
                totalWikilinks++;
                String target = wlMatcher.group(1).trim();
                int pipe = target.indexOf('|');
                if (pipe >= 0) {
                    target = target.substring(0, pipe).trim();
                }
                int hash = target.indexOf('#');
                if (hash >= 0) {
                    target = target.substring(0, hash).trim();
                }
                if (!target.isEmpty()) {
                    uniqueWikilinkTargets.add(target);
                }
            }
            for (ParsedStatblock sb : parseStatblocks(content, rel)) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("name", sb.name());
                item.put("cr", sb.challengeRating());
                item.put("ac", sb.ac());
                item.put("hp", sb.hp());
                item.put("source_file", sb.sourceFile());
                statblockSummaries.add(item);
            }
            for (ParsedRollTable table : parseRollTables(content, rel)) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("name", table.name());
                item.put("die", table.dieExpression());
                item.put("entry_count", table.entries().size());
                item.put("total_weight", table.totalWeight());
                item.put("source_file", table.sourceFile());
                rollTableSummaries.add(item);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("path", normalized.toString());
        result.put("markdown_notes", markdownNotes);
        result.put("canvas_boards", canvasBoards);
        result.put("canvas_nodes", canvasNodesTotal);
        result.put("canvas_edges", canvasEdgesTotal);
        result.put("excalidraw_notes", excalidrawNotes);
        result.put("dataview_query_blocks", dataviewBlocks);
        result.put("wikilinks_total", totalWikilinks);
        result.put("wikilinks_unique_targets", uniqueWikilinkTargets.size());
        result.put("statblocks_found", statblockSummaries.size());
        result.put("roll_tables_found", rollTableSummaries.size());
        result.put("canvas_files", canvasFiles);
        result.put("excalidraw_files", excalidrawFiles);
        result.put("statblocks", statblockSummaries);
        result.put("roll_tables", rollTableSummaries);
        return result;
    }

    /**
     * Scans a local Obsidian note or vault folder for Fantasy Statblocks {@code ```statblock} YAML
     * blocks and imports them into Elthoria's NPC database.
     */
    public Map<String, Object> importStatblocks(Path root, boolean dryRun, boolean overwriteExisting)
            throws IOException {
        Path normalized = requireExistingPath(root);
        List<Path> files = collectVaultFiles(normalized);
        List<ParsedStatblock> parsed = new ArrayList<>();
        for (Path file : files) {
            String lower = file.getFileName().toString().toLowerCase(Locale.ROOT);
            if (!lower.endsWith(".md") && !lower.endsWith(".markdown")) {
                continue;
            }
            String content = Files.readString(file, StandardCharsets.UTF_8);
            parsed.addAll(parseStatblocks(content, relativeLabel(normalized, file)));
        }

        List<Map<String, Object>> imported = new ArrayList<>();
        List<Map<String, Object>> skipped = new ArrayList<>();

        for (ParsedStatblock sb : parsed) {
            if (dryRun) {
                imported.add(statblockPreview(sb, null, "dry_run"));
                continue;
            }
            Optional<NPC> existingOpt = npcRepository.findFirstByName(sb.name());
            if (existingOpt.isPresent() && !overwriteExisting) {
                Map<String, Object> skip = new LinkedHashMap<>();
                skip.put("name", sb.name());
                skip.put("existing_npc_id", existingOpt.get().getId());
                skip.put("source_file", sb.sourceFile());
                skip.put("reason", "already_exists");
                skipped.add(skip);
                continue;
            }

            NPC saved;
            String action;
            if (existingOpt.isPresent()) {
                NPC existing = existingOpt.get();
                applyStatblock(existing, sb);
                saved = npcRepository.save(existing);
                action = "updated";
            } else {
                NPC created = new NPC();
                applyStatblock(created, sb);
                saved = npcService.createNPC(created);
                action = "created";
            }
            imported.add(statblockPreview(sb, saved.getId(), action));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("path", normalized.toString());
        result.put("dry_run", dryRun);
        result.put("statblocks_found", parsed.size());
        result.put("imported_count", imported.size());
        result.put("skipped_count", skipped.size());
        result.put("imported", imported);
        result.put("skipped", skipped);
        return result;
    }

    /**
     * Scans a local Obsidian note or vault folder for Markdown pipe roll tables and imports them
     * as weighted {@link TableRoller} custom tables.
     */
    public Map<String, Object> importRollTables(
            Path root, boolean dryRun, boolean overwriteExisting, String namePrefix) throws IOException {
        Path normalized = requireExistingPath(root);
        String prefix = namePrefix == null ? "" : namePrefix.trim();
        List<Path> files = collectVaultFiles(normalized);
        List<ParsedRollTable> parsed = new ArrayList<>();
        for (Path file : files) {
            String lower = file.getFileName().toString().toLowerCase(Locale.ROOT);
            if (!lower.endsWith(".md") && !lower.endsWith(".markdown")) {
                continue;
            }
            String content = Files.readString(file, StandardCharsets.UTF_8);
            parsed.addAll(parseRollTables(content, relativeLabel(normalized, file)));
        }

        List<Map<String, Object>> imported = new ArrayList<>();
        List<Map<String, Object>> skipped = new ArrayList<>();

        for (ParsedRollTable table : parsed) {
            String targetName = prefix.isEmpty() ? table.name() : prefix + " " + table.name();
            if (dryRun) {
                imported.add(rollTablePreview(targetName, table, null, "dry_run"));
                continue;
            }
            Optional<TableRoller> existingOpt = tableRollerRepository.findByName(targetName);
            if (existingOpt.isPresent() && !overwriteExisting) {
                Map<String, Object> skip = new LinkedHashMap<>();
                skip.put("name", targetName);
                skip.put("existing_table_id", existingOpt.get().getId());
                skip.put("source_file", table.sourceFile());
                skip.put("reason", "already_exists");
                skipped.add(skip);
                continue;
            }

            TableRoller entity;
            String action;
            if (existingOpt.isPresent()) {
                entity = existingOpt.get();
                entity.setDescription(buildTableDescription(table));
                if (entity.getEntries() == null) {
                    entity.setEntries(new ArrayList<>());
                } else {
                    entity.getEntries().clear();
                }
                action = "updated";
            } else {
                entity = TableRoller.builder()
                        .name(targetName)
                        .description(buildTableDescription(table))
                        .entries(new ArrayList<>())
                        .build();
                action = "created";
            }

            for (ParsedRollEntry parsedEntry : table.entries()) {
                entity.getEntries().add(TableRollerEntry.builder()
                        .entryValue(parsedEntry.value())
                        .weight(parsedEntry.weight())
                        .tableRoller(entity)
                        .build());
            }

            TableRoller saved = tableRollerRepository.save(entity);
            imported.add(rollTablePreview(targetName, table, saved.getId(), action));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("path", normalized.toString());
        result.put("dry_run", dryRun);
        result.put("tables_found", parsed.size());
        result.put("imported_count", imported.size());
        result.put("skipped_count", skipped.size());
        result.put("imported", imported);
        result.put("skipped", skipped);
        return result;
    }

    /**
     * Parses all Fantasy Statblocks {@code ```statblock} YAML blocks from a Markdown document.
     */
    public List<ParsedStatblock> parseStatblocks(String markdown, String sourceFile) {
        if (markdown == null || markdown.isBlank()) {
            return List.of();
        }
        List<ParsedStatblock> results = new ArrayList<>();
        Matcher matcher = STATBLOCK_FENCE.matcher(markdown.replace("\r\n", "\n"));
        while (matcher.find()) {
            String yamlBody = matcher.group(1);
            if (yamlBody == null || yamlBody.isBlank()) {
                continue;
            }
            ParsedStatblock parsed = parseSingleStatblockYaml(yamlBody, sourceFile);
            if (parsed != null) {
                results.add(parsed);
            }
        }
        return results;
    }

    @SuppressWarnings("unchecked")
    private ParsedStatblock parseSingleStatblockYaml(String yamlBody, String sourceFile) {
        try {
            Yaml yaml = new Yaml(new SafeConstructor());
            Object loaded = yaml.load(yamlBody);
            if (!(loaded instanceof Map<?, ?> rawMap)) {
                return null;
            }
            Map<String, Object> data = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
                if (entry.getKey() != null) {
                    data.put(entry.getKey().toString().trim().toLowerCase(Locale.ROOT), entry.getValue());
                }
            }
            String name = firstString(data, "name", "title");
            if (name.isEmpty()) {
                name = noteStem(sourceFile);
            }
            if (name.isEmpty()) {
                return null;
            }

            String size = firstString(data, "size");
            String creatureType = firstString(data, "type", "creature_type");
            String subType = firstString(data, "subtype", "sub_type");
            String alignment = firstString(data, "alignment");
            String cr = firstString(data, "cr", "challenge_rating", "challenge", "level");
            if (cr.isEmpty()) {
                cr = "0";
            }
            String rawAc = firstString(data, "ac", "armor_class");
            Integer ac = extractLeadingInt(rawAc);
            String acMods = extractAcNotes(rawAc);
            String hp = firstString(data, "hp", "hit_points");
            String hitDice = firstString(data, "hit_dice", "hd");
            String speed = formatScalarOrList(data.get("speed"));
            String senses = formatScalarOrList(data.get("senses"));
            String sourceBook = firstString(data, "source", "book");

            Integer[] abilities = extractAbilityScores(data);

            StringBuilder desc = new StringBuilder();
            String baseDesc = firstString(data, "desc", "description");
            if (!baseDesc.isEmpty()) {
                desc.append(baseDesc);
            }
            if (!speed.isEmpty()) {
                appendSection(desc, "Speed: " + speed);
            }
            String languages = formatScalarOrList(data.get("languages"));
            if (!languages.isEmpty()) {
                appendSection(desc, "Languages: " + languages);
            }
            appendNamedAbilities(desc, "Traits", data.get("traits"));
            appendNamedAbilities(desc, "Actions", data.get("actions"));
            appendNamedAbilities(desc, "Bonus Actions", data.get("bonus_actions"));
            appendNamedAbilities(desc, "Reactions", data.get("reactions"));
            appendNamedAbilities(desc, "Legendary Actions", data.get("legendary_actions"));

            StringBuilder special = new StringBuilder();
            appendNamedAbilities(special, "Traits", data.get("traits"));
            appendNamedAbilities(special, "Actions", data.get("actions"));

            return new ParsedStatblock(
                    name,
                    sourceFile == null ? "" : sourceFile,
                    size,
                    creatureType,
                    subType,
                    alignment,
                    ac,
                    acMods,
                    hp,
                    hitDice,
                    cr,
                    speed,
                    senses,
                    sourceBook,
                    abilities[0],
                    abilities[1],
                    abilities[2],
                    abilities[3],
                    abilities[4],
                    abilities[5],
                    desc.toString().trim(),
                    special.toString().trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    /**
     * Parses Markdown pipe roll tables (e.g. {@code | 1d6 | Encounter |} or
     * {@code | d100 | Result |}) outside fenced code blocks, computing exact integer weights
     * from dice ranges.
     */
    public List<ParsedRollTable> parseRollTables(String markdown, String sourceFile) {
        if (markdown == null || markdown.isBlank()) {
            return List.of();
        }
        String[] lines = markdown.replace("\r\n", "\n").split("\n", -1);
        List<ParsedRollTable> tables = new ArrayList<>();
        String currentHeading = "";
        boolean inFence = false;
        int tableIndex = 0;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String trimmed = line.trim();
            if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
                inFence = !inFence;
                continue;
            }
            if (inFence) {
                continue;
            }
            if (trimmed.startsWith("#")) {
                currentHeading = trimmed.replaceFirst("^#+\\s*", "").trim();
                continue;
            }
            if (i + 2 < lines.length && trimmed.contains("|") && TABLE_SEPARATOR.matcher(lines[i + 1]).matches()) {
                List<String> headers = splitPipeRow(trimmed);
                if (headers.size() < 2) {
                    continue;
                }
                String firstHeader = cleanCell(headers.get(0));
                Matcher dieMatcher = DIE_HEADER.matcher(firstHeader);
                if (!dieMatcher.matches()) {
                    continue;
                }
                String dieExpr = normalizeDieExpression(firstHeader);
                List<ParsedRollEntry> entries = new ArrayList<>();
                int totalWeight = 0;
                int rowIdx = i + 2;
                while (rowIdx < lines.length) {
                    String rowLine = lines[rowIdx].trim();
                    if (rowLine.isEmpty() || !rowLine.contains("|")) {
                        break;
                    }
                    List<String> cells = splitPipeRow(rowLine);
                    if (cells.size() >= 2) {
                        String rollCell = cleanCell(cells.get(0));
                        String value = joinResultCells(cells, headers);
                        int weight = computeRollWeight(dieExpr, rollCell);
                        if (!value.isEmpty() && weight > 0) {
                            entries.add(new ParsedRollEntry(rollCell, value, weight));
                            totalWeight += weight;
                        }
                    }
                    rowIdx++;
                }
                if (!entries.isEmpty()) {
                    tableIndex++;
                    String baseTitle = !currentHeading.isEmpty()
                            ? currentHeading
                            : (noteStem(sourceFile).isEmpty() ? "Obsidian Roll Table " + tableIndex : noteStem(sourceFile));
                    String finalName = tableIndex > 1 && currentHeading.isEmpty()
                            ? baseTitle + " (" + dieExpr + " #" + tableIndex + ")"
                            : baseTitle;
                    tables.add(new ParsedRollTable(
                            finalName,
                            dieExpr,
                            sourceFile == null ? "" : sourceFile,
                            entries,
                            totalWeight));
                }
                i = rowIdx - 1;
            }
        }
        return tables;
    }

    private static void applyStatblock(NPC npc, ParsedStatblock sb) {
        npc.setName(sb.name());
        npc.setChallengeRating(sb.challengeRating());
        if (!sb.size().isEmpty()) {
            npc.setSize(sb.size());
        }
        if (!sb.creatureType().isEmpty()) {
            npc.setCreatureType(sb.creatureType());
            npc.setType(sb.creatureType());
        }
        if (!sb.subType().isEmpty()) {
            npc.setSubType(sb.subType());
        }
        if (!sb.alignment().isEmpty()) {
            npc.setAlignment(sb.alignment());
        }
        if (!sb.senses().isEmpty()) {
            npc.setSenses(sb.senses());
        }
        if (!sb.sourceBook().isEmpty()) {
            npc.setMonsterSource(sb.sourceBook());
        }
        if (!sb.specialAbilities().isEmpty()) {
            npc.setSpecialAbilities(truncate(sb.specialAbilities(), 250));
        }
        if (!sb.description().isEmpty()) {
            npc.setDescription(sb.description());
        }
        if (!sb.sourceFile().isEmpty()) {
            npc.setNote("Imported from Obsidian statblock: " + sb.sourceFile());
        }

        if (sb.ac() != null || !sb.hp().isEmpty() || !sb.hitDice().isEmpty()) {
            Defense defense = Defense.builder()
                    .ac(sb.ac() != null ? sb.ac() : 10)
                    .acMods(sb.acMods() != null ? sb.acMods() : "")
                    .hp(!sb.hp().isEmpty() ? sb.hp() : "10")
                    .hitDice(sb.hitDice() != null ? sb.hitDice() : "")
                    .build();
            npc.setDefense(defense);
        }

        if (sb.strength() != null || sb.dexterity() != null || sb.constitution() != null
                || sb.intelligence() != null || sb.wisdom() != null || sb.charisma() != null) {
            Statistics stats = Statistics.builder()
                    .strength(sb.strength() != null ? sb.strength() : 10)
                    .dexterity(sb.dexterity() != null ? sb.dexterity() : 10)
                    .constitution(sb.constitution() != null ? sb.constitution() : 10)
                    .intelligence(sb.intelligence() != null ? sb.intelligence() : 10)
                    .wisdom(sb.wisdom() != null ? sb.wisdom() : 10)
                    .charisma(sb.charisma() != null ? sb.charisma() : 10)
                    .build();
            npc.setStatistics(stats);
        }
    }

    private static int computeRollWeight(String dieExpr, String rollCell) {
        Matcher m = ROLL_RANGE.matcher(rollCell);
        if (!m.matches()) {
            return 1;
        }
        int start = Integer.parseInt(m.group(1));
        int end = m.group(2) != null ? Integer.parseInt(m.group(2)) : start;
        String lowerDie = dieExpr.toLowerCase(Locale.ROOT);
        if ((lowerDie.equals("d100") || lowerDie.equals("1d100")) && end == 0 && start > 0) {
            end = 100;
        }
        if (end < start) {
            int tmp = start;
            start = end;
            end = tmp;
        }
        if (lowerDie.equals("2d6") && start >= 2 && end <= 12) {
            int sum = 0;
            for (int face = start; face <= end; face++) {
                sum += WEIGHTS_2D6[face];
            }
            return Math.max(1, sum);
        }
        if (lowerDie.equals("3d6") && start >= 3 && end <= 18) {
            int sum = 0;
            for (int face = start; face <= end; face++) {
                sum += WEIGHTS_3D6[face];
            }
            return Math.max(1, sum);
        }
        return Math.max(1, end - start + 1);
    }

    private static List<String> splitPipeRow(String row) {
        String trimmed = row.trim();
        if (trimmed.startsWith("|")) {
            trimmed = trimmed.substring(1);
        }
        if (trimmed.endsWith("|")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        String[] parts = trimmed.split("\\|", -1);
        List<String> cells = new ArrayList<>(parts.length);
        for (String part : parts) {
            cells.add(part.trim());
        }
        return cells;
    }

    private static String joinResultCells(List<String> cells, List<String> headers) {
        if (cells.size() == 2) {
            return cleanCell(cells.get(1));
        }
        StringBuilder out = new StringBuilder();
        for (int i = 1; i < cells.size(); i++) {
            String value = cleanCell(cells.get(i));
            if (value.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(" — ");
            }
            if (i < headers.size() && i > 1) {
                String header = cleanCell(headers.get(i));
                if (!header.isEmpty()) {
                    out.append(header).append(": ");
                }
            }
            out.append(value);
        }
        return out.toString().trim();
    }

    private static String cleanCell(String cell) {
        if (cell == null) {
            return "";
        }
        return cell.trim().replaceAll("^\\*\\*(.+)\\*\\*$", "$1").trim();
    }

    private static String normalizeDieExpression(String header) {
        String lower = header.trim().toLowerCase(Locale.ROOT);
        if (lower.startsWith("d") && lower.length() > 1 && Character.isDigit(lower.charAt(1))) {
            return "1" + lower;
        }
        return lower;
    }

    private static Integer[] extractAbilityScores(Map<String, Object> data) {
        Integer[] scores = new Integer[6];
        Object statsObj = data.get("stats");
        if (statsObj instanceof List<?> list && list.size() >= 6) {
            for (int i = 0; i < 6; i++) {
                scores[i] = toInteger(list.get(i));
            }
            return scores;
        }
        if (statsObj instanceof Map<?, ?> map) {
            Map<String, Object> normalized = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() != null) {
                    normalized.put(entry.getKey().toString().trim().toLowerCase(Locale.ROOT), entry.getValue());
                }
            }
            scores[0] = firstInt(normalized, "str", "strength");
            scores[1] = firstInt(normalized, "dex", "dexterity");
            scores[2] = firstInt(normalized, "con", "constitution");
            scores[3] = firstInt(normalized, "int", "intelligence");
            scores[4] = firstInt(normalized, "wis", "wisdom");
            scores[5] = firstInt(normalized, "cha", "charisma");
            return scores;
        }
        scores[0] = firstInt(data, "str", "strength");
        scores[1] = firstInt(data, "dex", "dexterity");
        scores[2] = firstInt(data, "con", "constitution");
        scores[3] = firstInt(data, "int", "intelligence");
        scores[4] = firstInt(data, "wis", "wisdom");
        scores[5] = firstInt(data, "cha", "charisma");
        return scores;
    }

    private static void appendNamedAbilities(StringBuilder out, String heading, Object rawList) {
        if (!(rawList instanceof List<?> items) || items.isEmpty()) {
            return;
        }
        List<String> lines = new ArrayList<>();
        for (Object item : items) {
            if (item instanceof Map<?, ?> map) {
                String name = map.get("name") != null ? map.get("name").toString().trim() : "";
                String desc = map.get("desc") != null ? map.get("desc").toString().trim()
                        : (map.get("description") != null ? map.get("description").toString().trim() : "");
                if (!name.isEmpty() && !desc.isEmpty()) {
                    lines.add(name + ": " + desc);
                } else if (!name.isEmpty()) {
                    lines.add(name);
                } else if (!desc.isEmpty()) {
                    lines.add(desc);
                }
            } else if (item != null && !item.toString().isBlank()) {
                lines.add(item.toString().trim());
            }
        }
        if (!lines.isEmpty()) {
            appendSection(out, heading + ": " + String.join(" | ", lines));
        }
    }

    private static void appendSection(StringBuilder out, String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        if (out.length() > 0) {
            out.append("\n");
        }
        out.append(text);
    }

    private static String formatScalarOrList(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof List<?> list) {
            List<String> parts = new ArrayList<>();
            for (Object item : list) {
                if (item != null && !item.toString().isBlank()) {
                    parts.add(item.toString().trim());
                }
            }
            return String.join(", ", parts);
        }
        return value.toString().trim();
    }

    private static String firstString(Map<String, Object> data, String... keys) {
        for (String key : keys) {
            Object value = data.get(key);
            if (value != null && !value.toString().isBlank()) {
                return value.toString().trim();
            }
        }
        return "";
    }

    private static Integer firstInt(Map<String, Object> data, String... keys) {
        for (String key : keys) {
            Integer value = toInteger(data.get(key));
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static Integer toInteger(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value != null) {
            return extractLeadingInt(value.toString());
        }
        return null;
    }

    private static Integer extractLeadingInt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        Matcher matcher = LEADING_INT.matcher(raw);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : null;
    }

    private static String extractAcNotes(String rawAc) {
        if (rawAc == null) {
            return "";
        }
        int open = rawAc.indexOf('(');
        int close = rawAc.lastIndexOf(')');
        if (open >= 0 && close > open) {
            return rawAc.substring(open + 1, close).trim();
        }
        return "";
    }

    private static String buildTableDescription(ParsedRollTable table) {
        return "Imported from Obsidian (" + table.dieExpression() + ")"
                + (table.sourceFile().isEmpty() ? "" : " — " + table.sourceFile());
    }

    private static Map<String, Object> statblockPreview(ParsedStatblock sb, Long npcId, String status) {
        Map<String, Object> row = new LinkedHashMap<>();
        if (npcId != null) {
            row.put("npc_id", npcId);
        }
        row.put("name", sb.name());
        row.put("cr", sb.challengeRating());
        row.put("ac", sb.ac());
        row.put("hp", sb.hp());
        row.put("creature_type", sb.creatureType());
        row.put("source_file", sb.sourceFile());
        row.put("status", status);
        return row;
    }

    private static Map<String, Object> rollTablePreview(
            String targetName, ParsedRollTable table, Long tableId, String status) {
        Map<String, Object> row = new LinkedHashMap<>();
        if (tableId != null) {
            row.put("table_id", tableId);
        }
        row.put("name", targetName);
        row.put("die", table.dieExpression());
        row.put("entry_count", table.entries().size());
        row.put("total_weight", table.totalWeight());
        row.put("source_file", table.sourceFile());
        row.put("status", status);
        return row;
    }

    private static Path requireExistingPath(Path path) throws IOException {
        if (path == null) {
            throw new IllegalArgumentException("path is required");
        }
        Path normalized = path.toAbsolutePath().normalize();
        if (!Files.exists(normalized)) {
            throw new IOException("Obsidian path does not exist: " + normalized);
        }
        return normalized;
    }

    private static List<Path> collectVaultFiles(Path root) throws IOException {
        if (Files.isRegularFile(root)) {
            return List.of(root);
        }
        List<Path> collected = new ArrayList<>();
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                if (!dir.equals(root)) {
                    String name = dir.getFileName().toString();
                    if (SKIPPED_DIRS.contains(name)) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                String lower = file.getFileName().toString().toLowerCase(Locale.ROOT);
                if (lower.endsWith(".md") || lower.endsWith(".markdown") || lower.endsWith(".canvas")) {
                    collected.add(file);
                }
                return FileVisitResult.CONTINUE;
            }
        });
        collected.sort(Path::compareTo);
        return collected;
    }

    private static String relativeLabel(Path root, Path file) {
        if (Files.isRegularFile(root)) {
            return file.getFileName().toString();
        }
        return root.relativize(file).toString().replace('\\', '/');
    }

    private static String noteStem(String rawPath) {
        if (rawPath == null || rawPath.isBlank()) {
            return "";
        }
        String normalized = rawPath.replace('\\', '/').trim();
        int slash = normalized.lastIndexOf('/');
        String base = slash >= 0 ? normalized.substring(slash + 1) : normalized;
        String lower = base.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".excalidraw.md")) {
            return base.substring(0, base.length() - ".excalidraw.md".length());
        }
        if (lower.endsWith(".markdown")) {
            return base.substring(0, base.length() - ".markdown".length());
        }
        if (lower.endsWith(".md")) {
            return base.substring(0, base.length() - ".md".length());
        }
        return base;
    }

    private static String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value == null ? "" : value;
        }
        return value.substring(0, maxLength - 3) + "...";
    }
}

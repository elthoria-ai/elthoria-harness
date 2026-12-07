package ai.elthoria.roller;

import ai.elthoria.contenttooling.table.WeightedEntry;
import ai.elthoria.contenttooling.table.WeightedTable;
import ai.elthoria.contenttooling.table.WeightedTableParser;
import ai.elthoria.contenttooling.table.WeightedTableRoller;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Random;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;

@Service
public class TableRollerService {

    private final TableRollerRepository tableRollerRepository;
    private final WeightedTableParser weightedTableParser;
    private final WeightedTableRoller weightedTableRoller;
    private final RandomGenerator defaultRandom;

    public TableRollerService(
            TableRollerRepository tableRollerRepository,
            WeightedTableParser weightedTableParser,
            WeightedTableRoller weightedTableRoller,
            RandomGenerator defaultRandom
    ) {
        this.tableRollerRepository = tableRollerRepository;
        this.weightedTableParser = weightedTableParser;
        this.weightedTableRoller = weightedTableRoller;
        this.defaultRandom = defaultRandom;
    }

    public TableRollerEntry roll(TableRoller tableRoller) {
        return roll(tableRoller, defaultRandom);
    }

    public TableRollerEntry roll(TableRoller tableRoller, RandomGenerator random) {
        List<TableRollerEntry> entries = tableRoller.getEntries();
        if (entries == null || entries.isEmpty()) {
            return null;
        }
        OptionalInt selectedIndex = weightedTableRoller.selectIndex(snapshot(entries), random);
        return selectedIndex.isPresent() ? entries.get(selectedIndex.getAsInt()) : null;
    }

    /**
     * Roll on a table multiple times
     */
    public List<String> rollMultiple(TableRoller tableRoller, int count) {
        return rollMultiple(tableRoller, count, defaultRandom);
    }

    public List<String> rollMultiple(TableRoller tableRoller, int count, RandomGenerator random) {
        List<String> results = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            TableRollerEntry entry = roll(tableRoller, random);
            if (entry != null) {
                results.add(entry.getEntryValue());
            }
        }
        return results;
    }

    /**
     * Parse a markdown table and create a TableRoller with entries.
     *
     * Supports formats:
     * - Simple markdown tables: | value | or | weight | value |
     * - Dice roll ranges: | 1-5 | Result | or | d20 | Result |
     * - Plain lists with | separators
     */
    @Transactional
    public TableRoller importFromMarkdown(String name, String description, String markdownContent) {
        TableRoller table = TableRoller.builder()
                .name(name)
                .description(description)
                .entries(new ArrayList<>())
                .build();

        List<TableRollerEntry> entries = toEntries(weightedTableParser.parseMarkdown(markdownContent), table);
        table.getEntries().addAll(entries);

        return tableRollerRepository.save(table);
    }

    /**
     * Parse a CSV table and create a TableRoller with entries.
     *
     * Expected formats:
     * - Single column: value (weight defaults to 1)
     * - Two columns: weight,value or value,weight
     * - With header row (auto-detected)
     */
    @Transactional
    public TableRoller importFromCsv(String name, String description, String csvContent) {
        TableRoller table = TableRoller.builder()
                .name(name)
                .description(description)
                .entries(new ArrayList<>())
                .build();

        List<TableRollerEntry> entries = toEntries(weightedTableParser.parseCsv(csvContent), table);
        table.getEntries().addAll(entries);

        return tableRollerRepository.save(table);
    }

    /**
     * Get all custom tables
     */
    public List<TableRoller> getAllTables() {
        return tableRollerRepository.findAll();
    }

    /**
     * Get table by name
     */
    public Optional<TableRoller> getTableByName(String name) {
        return tableRollerRepository.findByName(name);
    }

    /**
     * Delete a custom table
     */
    @Transactional
    public void deleteTable(Long id) {
        tableRollerRepository.deleteById(id);
    }

    /**
     * Check if table exists by name
     */
    public boolean tableExists(String name) {
        return tableRollerRepository.existsByName(name);
    }

    /**
     * Find custom tables by tag.
     */
    public List<TableRoller> getTablesByTag(String tag) {
        return tableRollerRepository.findByTag(tag);
    }

    /**
     * Find custom tables matching any of the given tags.
     */
    public List<TableRoller> getTablesByTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) return new ArrayList<>();
        return tableRollerRepository.findByTagIn(tags);
    }

    /**
     * Get all distinct tags across custom tables.
     */
    public List<String> getAllTags() {
        return tableRollerRepository.findAllTags();
    }

    /**
     * Roll on a random custom table matching the given tag.
     * Returns null if no tables match the tag.
     */
    public TableRollerEntry rollOnRandomTableByTag(String tag, Random random) {
        List<TableRoller> tables = tableRollerRepository.findByTag(tag);
        if (tables.isEmpty()) return null;
        TableRoller table = tables.get(random.nextInt(tables.size()));
        return roll(table, random);
    }

    private static WeightedTable<Integer> snapshot(List<TableRollerEntry> entries) {
        return new WeightedTable<>(IntStream.range(0, entries.size())
                .mapToObj(index -> new WeightedEntry<>(index, entries.get(index).getWeight()))
                .toList());
    }

    private static List<TableRollerEntry> toEntries(
            WeightedTable<String> parsed,
            TableRoller table
    ) {
        return parsed.entries().stream()
                .map(entry -> TableRollerEntry.builder()
                        .weight(entry.weight())
                        .entryValue(entry.value())
                        .tableRoller(table)
                        .build())
                .toList();
    }
}

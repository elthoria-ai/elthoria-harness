package ai.elthoria.roller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/roller")
@CrossOrigin(origins = "*", maxAge = 3600)
public class TableRollerController {

    @Autowired
    private TableRollerService tableRollerService;

    @Autowired
    private TableRollerRepository tableRollerRepository;

    /**
     * Get all custom tables
     */
    @GetMapping
    public ResponseEntity<List<TableRollerDTO>> getAllTables() {
        List<TableRoller> tables = tableRollerService.getAllTables();
        List<TableRollerDTO> dtos = tables.stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    /**
     * Get list of custom table names (for dropdown)
     */
    @GetMapping("/names")
    public ResponseEntity<List<String>> getTableNames() {
        List<String> names = tableRollerService.getAllTables().stream()
                .map(TableRoller::getName)
                .sorted()
                .collect(Collectors.toList());
        return ResponseEntity.ok(names);
    }

    /**
     * Get a single table by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<TableRollerDTO> getTableRoller(@PathVariable Long id) {
        return tableRollerRepository.findById(id)
                .map(this::toDTO)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get a table by name
     */
    @GetMapping("/by-name/{name}")
    public ResponseEntity<TableRollerDTO> getTableByName(@PathVariable String name) {
        return tableRollerService.getTableByName(name)
                .map(this::toDTO)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get entries for a table by name (for compatibility with mythic table format)
     */
    @GetMapping("/entries/{name}")
    public ResponseEntity<List<String>> getTableEntries(@PathVariable String name) {
        return tableRollerService.getTableByName(name)
                .map(table -> table.getEntries().stream()
                        .map(TableRollerEntry::getEntryValue)
                        .collect(Collectors.toList()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Roll on a table by ID
     */
    @PostMapping("/{id}/roll")
    public ResponseEntity<TableRollerEntry> roll(@PathVariable Long id) {
        return tableRollerRepository.findById(id)
                .map(tableRollerService::roll)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Roll on a table by name (multiple rolls supported)
     */
    @GetMapping("/roll/{name}")
    public ResponseEntity<List<String>> rollByName(
            @PathVariable String name,
            @RequestParam(defaultValue = "1") int count) {
        return tableRollerService.getTableByName(name)
                .map(table -> tableRollerService.rollMultiple(table, count))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Import a table from markdown
     */
    @PostMapping("/import/markdown")
    public ResponseEntity<?> importFromMarkdown(@RequestBody TableImportRequest request) {
        try {
            // Check if table with same name already exists
            if (tableRollerService.tableExists(request.getName())) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "A table with this name already exists"));
            }

            TableRoller table = tableRollerService.importFromMarkdown(
                    request.getName(),
                    request.getDescription(),
                    request.getContent()
            );
            if (request.getTags() != null) {
                table.setTags(new HashSet<>(request.getTags()));
                table = tableRollerRepository.save(table);
            }

            return ResponseEntity.status(HttpStatus.CREATED).body(toDTO(table));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Failed to import markdown: " + e.getMessage()));
        }
    }

    /**
     * Import a table from CSV
     */
    @PostMapping("/import/csv")
    public ResponseEntity<?> importFromCsv(@RequestBody TableImportRequest request) {
        try {
            // Check if table with same name already exists
            if (tableRollerService.tableExists(request.getName())) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "A table with this name already exists"));
            }

            TableRoller table = tableRollerService.importFromCsv(
                    request.getName(),
                    request.getDescription(),
                    request.getContent()
            );
            if (request.getTags() != null) {
                table.setTags(new HashSet<>(request.getTags()));
                table = tableRollerRepository.save(table);
            }

            return ResponseEntity.status(HttpStatus.CREATED).body(toDTO(table));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Failed to import CSV: " + e.getMessage()));
        }
    }

    /**
     * Create a table manually
     */
    @PostMapping
    public ResponseEntity<?> createTable(@RequestBody TableRollerDTO dto) {
        try {
            if (tableRollerService.tableExists(dto.getName())) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "A table with this name already exists"));
            }

            TableRoller table = TableRoller.builder()
                    .name(dto.getName())
                    .description(dto.getDescription())
                    .tags(dto.getTags() != null ? new HashSet<>(dto.getTags()) : new HashSet<>())
                    .build();

            if (dto.getEntries() != null) {
                for (TableRollerEntryDTO entryDto : dto.getEntries()) {
                    TableRollerEntry entry = TableRollerEntry.builder()
                            .weight(entryDto.getWeight())
                            .entryValue(entryDto.getEntryValue())
                            .tableRoller(table)
                            .build();
                    table.getEntries().add(entry);
                }
            }

            TableRoller saved = tableRollerRepository.save(table);
            return ResponseEntity.status(HttpStatus.CREATED).body(toDTO(saved));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Failed to create table: " + e.getMessage()));
        }
    }

    /**
     * Update a table
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateTable(@PathVariable Long id, @RequestBody TableRollerDTO dto) {
        return tableRollerRepository.findById(id)
                .map(existing -> {
                    existing.setName(dto.getName());
                    existing.setDescription(dto.getDescription());
                    existing.setTags(dto.getTags() != null ? new HashSet<>(dto.getTags()) : new HashSet<>());

                    // Clear and replace entries
                    existing.getEntries().clear();
                    if (dto.getEntries() != null) {
                        for (TableRollerEntryDTO entryDto : dto.getEntries()) {
                            TableRollerEntry entry = TableRollerEntry.builder()
                                    .weight(entryDto.getWeight())
                                    .entryValue(entryDto.getEntryValue())
                                    .tableRoller(existing)
                                    .build();
                            existing.getEntries().add(entry);
                        }
                    }

                    TableRoller saved = tableRollerRepository.save(existing);
                    return ResponseEntity.ok(toDTO(saved));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Delete a table
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTable(@PathVariable Long id) {
        if (!tableRollerRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        tableRollerService.deleteTable(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Get all available tags across custom tables
     */
    @GetMapping("/tags")
    public ResponseEntity<List<String>> getAllTags() {
        return ResponseEntity.ok(tableRollerRepository.findAllTags());
    }

    /**
     * Get tables filtered by tag
     */
    @GetMapping("/by-tag/{tag}")
    public ResponseEntity<List<TableRollerDTO>> getTablesByTag(@PathVariable String tag) {
        List<TableRollerDTO> dtos = tableRollerRepository.findByTag(tag).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    /**
     * Convert entity to DTO
     */
    private TableRollerDTO toDTO(TableRoller table) {
        TableRollerDTO dto = new TableRollerDTO();
        dto.setId(table.getId());
        dto.setName(table.getName());
        dto.setDescription(table.getDescription());
        dto.setTags(table.getTags() != null ? new ArrayList<>(table.getTags()) : new ArrayList<>());

        if (table.getEntries() != null) {
            dto.setEntries(table.getEntries().stream()
                    .map(entry -> {
                        TableRollerEntryDTO entryDto = new TableRollerEntryDTO();
                        entryDto.setId(entry.getId());
                        entryDto.setWeight(entry.getWeight());
                        entryDto.setEntryValue(entry.getEntryValue());
                        return entryDto;
                    })
                    .collect(Collectors.toList()));
        }

        return dto;
    }

    /**
     * DTO for table import requests
     */
    public static class TableImportRequest {
        private String name;
        private String description;
        private String content;
        private List<String> tags;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }

        public List<String> getTags() { return tags; }
        public void setTags(List<String> tags) { this.tags = tags; }
    }

    /**
     * DTO for TableRoller
     */
    public static class TableRollerDTO {
        private Long id;
        private String name;
        private String description;
        private List<String> tags;
        private List<TableRollerEntryDTO> entries;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public List<String> getTags() { return tags; }
        public void setTags(List<String> tags) { this.tags = tags; }

        public List<TableRollerEntryDTO> getEntries() { return entries; }
        public void setEntries(List<TableRollerEntryDTO> entries) { this.entries = entries; }
    }

    /**
     * DTO for TableRollerEntry
     */
    public static class TableRollerEntryDTO {
        private Long id;
        private int weight;
        private String entryValue;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public int getWeight() { return weight; }
        public void setWeight(int weight) { this.weight = weight; }

        public String getEntryValue() { return entryValue; }
        public void setEntryValue(String entryValue) { this.entryValue = entryValue; }
    }
}

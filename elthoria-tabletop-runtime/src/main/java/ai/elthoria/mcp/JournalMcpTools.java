package ai.elthoria.mcp;

import ai.elthoria.contracts.game.GameDraft;
import ai.elthoria.application.port.GameLifecyclePort;
import ai.elthoria.models.Act;
import ai.elthoria.models.Game;
import ai.elthoria.models.JournalEntry;
import ai.elthoria.repositories.ActRepository;
import ai.elthoria.repositories.GameRepository;
import ai.elthoria.repositories.JournalEntryRepository;
import ai.elthoria.services.JournalEntryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

import static ai.elthoria.mcp.McpToolRegistry.*;

/**
 * MCP Tools for Game and Journal Management.
 *
 * Provides tools for:
 * - Creating games without a UI, getting a game, and listing all games
 * - Creating, reading, updating, and deleting journal entries
 * - Searching journal entries by title/content
 * - Listing journal entries by act, type, character, or NPC
 */
@Component
public class JournalMcpTools {

    @Autowired
    private JournalEntryService journalEntryService;

    @Autowired
    private JournalEntryRepository journalEntryRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private GameLifecyclePort gameLifecyclePort;

    @Autowired
    private ActRepository actRepository;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                listGamesTool(),
                createGameTool(),
                getGameTool(),
                getGameJournalEntriesTool(),
                createJournalEntryTool(),
                getJournalEntryTool(),
                listJournalEntriesTool(),
                updateJournalEntryTool(),
                deleteJournalEntryTool(),
                searchJournalEntriesTool()
        );
    }

    // ===== Game Tools =====

    private McpServerFeatures.SyncToolSpecification listGamesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {},
                "required": []
            }
            """;

        Tool tool = new Tool("list_games", "List all games/campaigns ordered by last played date. Returns game ID, name, description, game system, and timestamps.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        List<Game> games = gameRepository.findAllByOrderByLastPlayedAtDesc();
                        List<Map<String, Object>> result = games.stream()
                                .map(this::gameToMap)
                                .collect(Collectors.toList());
                        return successResult(Map.of(
                                "games", result,
                                "count", result.size()
                        ), objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to list games: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification createGameTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "name": {"type": "string", "minLength": 1, "description": "Campaign name"},
                    "description": {"type": "string", "description": "Optional campaign description"},
                    "game_system": {"type": "string", "description": "Optional user-chosen rules system label"}
                },
                "required": ["name"]
            }
            """;
        Tool tool = new Tool("create_game",
                "Create an empty game/campaign without a UI or bundled content. Returns its id; "
                        + "pass that id as campaign_id to gameplay tools. Does not select an active campaign.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                String name = getRequiredString(args, "name").trim();
                if (name.isEmpty()) {
                    return errorResult("Campaign name must not be blank");
                }
                return successResult(gameLifecyclePort.create(new GameDraft(
                        name, getOptionalString(args, "description"), null,
                        getOptionalString(args, "game_system"), null)), objectMapper);
            } catch (Exception e) {
                return errorResult("Failed to create game: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification getGameTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "game_id": {
                        "type": "integer",
                        "description": "The ID of the game to retrieve"
                    }
                },
                "required": ["game_id"]
            }
            """;

        Tool tool = new Tool("get_game", "Get details of a specific game/campaign by ID, including its acts and their journal entry counts.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long gameId = getRequiredLong(args, "game_id");
                        Optional<Game> gameOpt = gameRepository.findById(gameId);
                        if (gameOpt.isEmpty()) {
                            return errorResult("Game not found with ID: " + gameId);
                        }

                        Game game = gameOpt.get();
                        Map<String, Object> result = gameToMap(game);

                        // Include acts with journal entry counts
                        List<Act> acts = actRepository.findAllByGameIdOrderByOrderInCampaign(gameId);
                        List<Map<String, Object>> actList = acts.stream().map(act -> {
                            Map<String, Object> actMap = new LinkedHashMap<>();
                            actMap.put("id", act.getId());
                            actMap.put("name", act.getName());
                            actMap.put("description", act.getDescription());
                            actMap.put("orderInCampaign", act.getOrderInCampaign());
                            List<JournalEntry> entries = journalEntryService.getJournalEntriesForAct(act.getId());
                            actMap.put("journalEntryCount", entries.size());
                            return actMap;
                        }).collect(Collectors.toList());

                        result.put("acts", actList);
                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to get game: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getGameJournalEntriesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "game_id": {
                        "type": "integer",
                        "description": "The ID of the game whose journal entries to retrieve"
                    },
                    "entry_type": {
                        "type": "string",
                        "description": "Optional filter by entry type: GENERAL, CHARACTER_BACKGROUND, NPC_BACKGROUND, SESSION_NOTES, QUEST, NPC_NOTES, LOCATION"
                    }
                },
                "required": ["game_id"]
            }
            """;

        Tool tool = new Tool("get_game_journal_entries", "Get all journal entries across all acts of a game. Optionally filter by entry type.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long gameId = getRequiredLong(args, "game_id");
                        String entryTypeStr = getOptionalString(args, "entry_type");

                        // Get all act IDs for the game
                        List<Act> acts = actRepository.findAllByGameId(gameId);
                        if (acts.isEmpty()) {
                            return successResult(Map.of(
                                    "entries", List.of(),
                                    "count", 0,
                                    "message", "No acts found for game ID: " + gameId
                            ), objectMapper);
                        }

                        List<Long> actIds = acts.stream().map(Act::getId).collect(Collectors.toList());
                        List<JournalEntry> entries = journalEntryRepository.findByActIdIn(actIds);

                        // Filter by type if specified
                        if (entryTypeStr != null && !entryTypeStr.isEmpty()) {
                            try {
                                JournalEntry.EntryType entryType = JournalEntry.EntryType.valueOf(entryTypeStr.toUpperCase());
                                entries = entries.stream()
                                        .filter(e -> e.getEntryType() == entryType)
                                        .collect(Collectors.toList());
                            } catch (IllegalArgumentException e) {
                                return errorResult("Invalid entry type: " + entryTypeStr +
                                        ". Valid types: GENERAL, CHARACTER_BACKGROUND, NPC_BACKGROUND, SESSION_NOTES, QUEST, NPC_NOTES, LOCATION");
                            }
                        }

                        List<Map<String, Object>> result = entries.stream()
                                .map(this::journalEntryToMap)
                                .collect(Collectors.toList());

                        return successResult(Map.of(
                                "entries", result,
                                "count", result.size()
                        ), objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to get game journal entries: " + e.getMessage());
                    }
                }
        );
    }

    // ===== Journal Entry CRUD Tools =====

    private McpServerFeatures.SyncToolSpecification createJournalEntryTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "game_id": {
                        "type": "integer",
                        "description": "The ID of the game/campaign to associate this entry with"
                    },
                    "act_id": {
                        "type": "integer",
                        "description": "Optional act ID to associate this entry with"
                    },
                    "title": {
                        "type": "string",
                        "description": "The title of the journal entry"
                    },
                    "content": {
                        "type": "string",
                        "description": "The content/body of the journal entry"
                    },
                    "entry_type": {
                        "type": "string",
                        "description": "The type of entry: GENERAL (default), SESSION_NOTES, QUEST, NPC_NOTES, LOCATION, CHARACTER_BACKGROUND, NPC_BACKGROUND, PLOT"
                    },
                    "character_id": {
                        "type": "integer",
                        "description": "Optional character ID for CHARACTER_BACKGROUND entries"
                    },
                    "npc_id": {
                        "type": "integer",
                        "description": "Optional NPC ID for NPC_BACKGROUND or NPC_NOTES entries"
                    },
                    "location_id": {
                        "type": "integer",
                        "description": "Optional location ID for LOCATION entries"
                    }
                },
                "required": ["title", "content"]
            }
            """;

        Tool tool = new Tool("create_journal_entry", "Create a new journal entry. Can be associated with a game, act, character, NPC, or location. Entry types: GENERAL, SESSION_NOTES, QUEST, NPC_NOTES, LOCATION, CHARACTER_BACKGROUND, NPC_BACKGROUND, PLOT.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String title = getRequiredString(args, "title");
                        String content = getRequiredString(args, "content");
                        Long gameId = getOptionalLong(args, "game_id");
                        Long actId = getOptionalLong(args, "act_id");
                        String entryTypeStr = getOptionalString(args, "entry_type");
                        Long characterId = getOptionalLong(args, "character_id");
                        Long npcId = getOptionalLong(args, "npc_id");
                        Long locationId = getOptionalLong(args, "location_id");

                        JournalEntry.EntryType entryType = JournalEntry.EntryType.GENERAL;
                        if (entryTypeStr != null && !entryTypeStr.isEmpty()) {
                            try {
                                entryType = JournalEntry.EntryType.valueOf(entryTypeStr.toUpperCase());
                            } catch (IllegalArgumentException e) {
                                return errorResult("Invalid entry type: " + entryTypeStr +
                                        ". Valid types: GENERAL, CHARACTER_BACKGROUND, NPC_BACKGROUND, SESSION_NOTES, QUEST, NPC_NOTES, LOCATION, PLOT");
                            }
                        }

                        // For character/NPC background, use the upsert service methods
                        if (entryType == JournalEntry.EntryType.CHARACTER_BACKGROUND && characterId != null) {
                            JournalEntry entry = journalEntryService.saveCharacterBackground(characterId, title, content);
                            return successResult(journalEntryToMap(entry), objectMapper);
                        }
                        if (entryType == JournalEntry.EntryType.NPC_BACKGROUND && npcId != null) {
                            JournalEntry entry = journalEntryService.saveNpcBackground(npcId, title, content);
                            return successResult(journalEntryToMap(entry), objectMapper);
                        }

                        // Build the journal entry
                        JournalEntry entry = JournalEntry.builder()
                                .title(title)
                                .content(content)
                                .gameId(gameId)
                                .actId(actId)
                                .entryType(entryType)
                                .characterId(characterId)
                                .npcId(npcId)
                                .locationId(locationId)
                                .build();

                        JournalEntry saved = journalEntryRepository.save(entry);
                        return successResult(journalEntryToMap(saved), objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to create journal entry: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getJournalEntryTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "entry_id": {
                        "type": "integer",
                        "description": "The ID of the journal entry to retrieve"
                    }
                },
                "required": ["entry_id"]
            }
            """;

        Tool tool = new Tool("get_journal_entry", "Get a specific journal entry by its ID.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long entryId = getRequiredLong(args, "entry_id");
                        Optional<JournalEntry> entryOpt = journalEntryService.getJournalEntryById(entryId);
                        if (entryOpt.isEmpty()) {
                            return errorResult("Journal entry not found with ID: " + entryId);
                        }
                        return successResult(journalEntryToMap(entryOpt.get()), objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to get journal entry: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification listJournalEntriesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "game_id": {
                        "type": "integer",
                        "description": "Filter entries by game/campaign ID"
                    },
                    "act_id": {
                        "type": "integer",
                        "description": "Filter entries by act ID"
                    },
                    "character_id": {
                        "type": "integer",
                        "description": "Filter entries by character ID"
                    },
                    "npc_id": {
                        "type": "integer",
                        "description": "Filter entries by NPC ID"
                    },
                    "entry_type": {
                        "type": "string",
                        "description": "Filter by entry type: GENERAL, CHARACTER_BACKGROUND, NPC_BACKGROUND, SESSION_NOTES, QUEST, NPC_NOTES, LOCATION, PLOT"
                    }
                },
                "required": []
            }
            """;

        Tool tool = new Tool("list_journal_entries", "List journal entries with optional filters. Filter by game, act, character, NPC, or entry type. If no filters are provided, lists all entries.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long gameId = getOptionalLong(args, "game_id");
                        Long actId = getOptionalLong(args, "act_id");
                        Long characterId = getOptionalLong(args, "character_id");
                        Long npcId = getOptionalLong(args, "npc_id");
                        String entryTypeStr = getOptionalString(args, "entry_type");

                        List<JournalEntry> entries;

                        if (gameId != null) {
                            if (entryTypeStr != null && !entryTypeStr.isEmpty()) {
                                JournalEntry.EntryType entryType = JournalEntry.EntryType.valueOf(entryTypeStr.toUpperCase());
                                entries = journalEntryRepository.findByGameIdAndEntryTypeOrderByCreatedAtDesc(gameId, entryType);
                            } else {
                                entries = journalEntryService.getJournalEntriesForGame(gameId);
                            }
                        } else if (actId != null) {
                            if (entryTypeStr != null && !entryTypeStr.isEmpty()) {
                                JournalEntry.EntryType entryType = JournalEntry.EntryType.valueOf(entryTypeStr.toUpperCase());
                                entries = journalEntryRepository.findByActIdAndEntryTypeOrderByCreatedAtDesc(actId, entryType);
                            } else {
                                entries = journalEntryService.getJournalEntriesForAct(actId);
                            }
                        } else if (characterId != null) {
                            entries = journalEntryService.getJournalEntriesForCharacter(characterId);
                        } else if (npcId != null) {
                            entries = journalEntryService.getJournalEntriesForNpc(npcId);
                        } else if (entryTypeStr != null && !entryTypeStr.isEmpty()) {
                            try {
                                JournalEntry.EntryType entryType = JournalEntry.EntryType.valueOf(entryTypeStr.toUpperCase());
                                entries = journalEntryService.getEntriesByType(entryType);
                            } catch (IllegalArgumentException e) {
                                return errorResult("Invalid entry type: " + entryTypeStr);
                            }
                        } else {
                            // No filters: return all entries
                            entries = journalEntryRepository.findAll();
                            entries.sort((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()));
                        }

                        List<Map<String, Object>> result = entries.stream()
                                .map(this::journalEntryToMap)
                                .collect(Collectors.toList());

                        return successResult(Map.of(
                                "entries", result,
                                "count", result.size()
                        ), objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to list journal entries: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification updateJournalEntryTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "entry_id": {
                        "type": "integer",
                        "description": "The ID of the journal entry to update"
                    },
                    "title": {
                        "type": "string",
                        "description": "New title for the journal entry (optional, keeps existing if not provided)"
                    },
                    "content": {
                        "type": "string",
                        "description": "New content for the journal entry (optional, keeps existing if not provided)"
                    },
                    "entry_type": {
                        "type": "string",
                        "description": "New entry type (optional): GENERAL, SESSION_NOTES, QUEST, NPC_NOTES, LOCATION, CHARACTER_BACKGROUND, NPC_BACKGROUND"
                    }
                },
                "required": ["entry_id"]
            }
            """;

        Tool tool = new Tool("update_journal_entry", "Update an existing journal entry. Only provided fields will be changed.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long entryId = getRequiredLong(args, "entry_id");
                        String title = getOptionalString(args, "title");
                        String content = getOptionalString(args, "content");
                        String entryTypeStr = getOptionalString(args, "entry_type");

                        Optional<JournalEntry> existingOpt = journalEntryService.getJournalEntryById(entryId);
                        if (existingOpt.isEmpty()) {
                            return errorResult("Journal entry not found with ID: " + entryId);
                        }

                        JournalEntry existing = existingOpt.get();

                        if (title != null) {
                            existing.setTitle(title);
                        }
                        if (content != null) {
                            existing.setContent(content);
                        }
                        if (entryTypeStr != null && !entryTypeStr.isEmpty()) {
                            try {
                                existing.setEntryType(JournalEntry.EntryType.valueOf(entryTypeStr.toUpperCase()));
                            } catch (IllegalArgumentException e) {
                                return errorResult("Invalid entry type: " + entryTypeStr);
                            }
                        }

                        JournalEntry updated = journalEntryRepository.save(existing);
                        return successResult(journalEntryToMap(updated), objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to update journal entry: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification deleteJournalEntryTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "entry_id": {
                        "type": "integer",
                        "description": "The ID of the journal entry to delete"
                    }
                },
                "required": ["entry_id"]
            }
            """;

        Tool tool = new Tool("delete_journal_entry", "Delete a journal entry by its ID.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long entryId = getRequiredLong(args, "entry_id");

                        Optional<JournalEntry> existingOpt = journalEntryService.getJournalEntryById(entryId);
                        if (existingOpt.isEmpty()) {
                            return errorResult("Journal entry not found with ID: " + entryId);
                        }

                        JournalEntry entry = existingOpt.get();
                        String deletedTitle = entry.getTitle();
                        journalEntryService.deleteJournalEntry(entryId);

                        return successResult(Map.of(
                                "deleted", true,
                                "id", entryId,
                                "title", deletedTitle,
                                "message", "Journal entry '" + deletedTitle + "' deleted successfully"
                        ), objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to delete journal entry: " + e.getMessage());
                    }
                }
        );
    }

    // ===== Search Tool =====

    private McpServerFeatures.SyncToolSpecification searchJournalEntriesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "Search term to find in journal entry titles and content"
                    },
                    "game_id": {
                        "type": "integer",
                        "description": "Optional: scope search to a specific game's journal entries"
                    },
                    "act_id": {
                        "type": "integer",
                        "description": "Optional: scope search to a specific act's journal entries"
                    },
                    "entry_type": {
                        "type": "string",
                        "description": "Optional: filter results by entry type: GENERAL, CHARACTER_BACKGROUND, NPC_BACKGROUND, SESSION_NOTES, QUEST, NPC_NOTES, LOCATION"
                    }
                },
                "required": ["query"]
            }
            """;

        Tool tool = new Tool("search_journal", "Search journal entries by title or content. Optionally scope to a specific game or act, and filter by entry type.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String query = getRequiredString(args, "query");
                        Long gameId = getOptionalLong(args, "game_id");
                        Long actId = getOptionalLong(args, "act_id");
                        String entryTypeStr = getOptionalString(args, "entry_type");

                        List<JournalEntry> entries;

                        if (actId != null) {
                            // Search within a specific act
                            entries = journalEntryRepository.searchByActIdAndTitleOrContent(actId, query);
                        } else if (gameId != null) {
                            // Search within a game (across all its acts)
                            List<Act> acts = actRepository.findAllByGameId(gameId);
                            if (acts.isEmpty()) {
                                return successResult(Map.of(
                                        "entries", List.of(),
                                        "count", 0,
                                        "query", query,
                                        "message", "No acts found for game ID: " + gameId
                                ), objectMapper);
                            }
                            List<Long> actIds = acts.stream().map(Act::getId).collect(Collectors.toList());
                            entries = journalEntryRepository.searchByActIdsAndTitleOrContent(actIds, query);
                        } else {
                            // Global search
                            entries = journalEntryRepository.searchByTitleOrContent(query);
                        }

                        // Filter by entry type if specified
                        if (entryTypeStr != null && !entryTypeStr.isEmpty()) {
                            try {
                                JournalEntry.EntryType entryType = JournalEntry.EntryType.valueOf(entryTypeStr.toUpperCase());
                                entries = entries.stream()
                                        .filter(e -> e.getEntryType() == entryType)
                                        .collect(Collectors.toList());
                            } catch (IllegalArgumentException e) {
                                return errorResult("Invalid entry type: " + entryTypeStr);
                            }
                        }

                        List<Map<String, Object>> result = entries.stream()
                                .map(this::journalEntryToMap)
                                .collect(Collectors.toList());

                        return successResult(Map.of(
                                "entries", result,
                                "count", result.size(),
                                "query", query
                        ), objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to search journal entries: " + e.getMessage());
                    }
                }
        );
    }

    // ===== Helper Methods =====

    private Map<String, Object> gameToMap(Game game) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", game.getId());
        map.put("name", game.getName());
        map.put("description", game.getDescription());
        map.put("gameSystem", game.getGameSystem());
        map.put("createdAt", game.getCreatedAt() != null ? game.getCreatedAt().toString() : null);
        map.put("lastPlayedAt", game.getLastPlayedAt() != null ? game.getLastPlayedAt().toString() : null);
        map.put("imageUrl", game.getImageUrl());
        return map;
    }

    private Map<String, Object> journalEntryToMap(JournalEntry entry) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", entry.getId());
        map.put("title", entry.getTitle());
        map.put("content", entry.getContent());
        map.put("entryType", entry.getEntryType() != null ? entry.getEntryType().name() : "GENERAL");
        map.put("gameId", entry.getGameId());
        map.put("actId", entry.getActId());
        map.put("characterId", entry.getCharacterId());
        map.put("npcId", entry.getNpcId());
        map.put("locationId", entry.getLocationId());
        map.put("createdAt", entry.getCreatedAt() != null ? entry.getCreatedAt().toString() : null);
        map.put("updatedAt", entry.getUpdatedAt() != null ? entry.getUpdatedAt().toString() : null);
        return map;
    }
}

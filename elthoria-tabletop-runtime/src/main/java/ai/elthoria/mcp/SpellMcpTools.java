package ai.elthoria.mcp;

import ai.elthoria.models.*;
import ai.elthoria.models.dto.PreparedSpellDTO;
import ai.elthoria.models.dto.RPGCharacterDTO;
import ai.elthoria.models.dto.SpellBookDTO;
import ai.elthoria.models.dto.SpellDTO;
import ai.elthoria.models.spells.SpellSchool;
import ai.elthoria.repositories.CharacterSpellRepository;
import ai.elthoria.repositories.SpellRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import ai.elthoria.models.*;
import ai.elthoria.services.CharacterService;
import ai.elthoria.services.PreparedSpellService;
import ai.elthoria.services.SpellBookService;
import ai.elthoria.services.SpellService;
import ai.elthoria.services.SpellSlotUsageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * MCP Tools for Spell Management.
 *
 * Provides tools for:
 * - Searching spells
 * - Managing spell books
 * - Preparing/casting spells
 * - Spell slot tracking
 */
@Component
public class SpellMcpTools {

    @Autowired
    private SpellService spellService;

    @Autowired
    private SpellBookService spellBookService;

    @Autowired
    private PreparedSpellService preparedSpellService;

    @Autowired
    private SpellSlotUsageService spellSlotUsageService;

    @Autowired
    private CharacterService characterService;

    @Autowired
    private SpellRepository spellRepository;

    @Autowired
    private CharacterSpellRepository characterSpellRepository;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                searchSpellsTool(),
                getSpellTool(),
                editSpellTool(),
                listSpellBonusesTool(),
                getCharacterSpellsTool(),
                learnSpellTool(),
                forgetSpellTool(),
                prepareSpellTool(),
                unprepareSpellTool(),
                getPreparedSpellsTool(),
                getSpellSlotsTool()
        );
    }

    private McpServerFeatures.SyncToolSpecification searchSpellsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "Search query (spell name)"
                    },
                    "level": {
                        "type": "integer",
                        "description": "Filter by spell level (0-9)"
                    },
                    "school": {
                        "type": "string",
                        "description": "Filter by school (e.g., EVOCATION, ABJURATION)"
                    },
                    "class_name": {
                        "type": "string",
                        "description": "Filter by class that can cast the spell"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "search_spells",
                "Search for spells by name, level, school, or class",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String query = McpToolRegistry.getOptionalString(args, "query");
                        Integer level = McpToolRegistry.getOptionalInt(args, "level");
                        String school = McpToolRegistry.getOptionalString(args, "school");
                        String className = McpToolRegistry.getOptionalString(args, "class_name");

                        List<Spell> allSpells = spellService.getAllSpells();

                        // Filter based on criteria
                        List<Spell> filtered = allSpells.stream()
                                .filter(s -> query == null || s.getName().toLowerCase().contains(query.toLowerCase()))
                                .filter(s -> level == null || s.getLevel() == level)
                                .filter(s -> school == null || (s.getSchool() != null && s.getSchool().name().equalsIgnoreCase(school)))
                                .filter(s -> className == null || spellAvailableToClass(s, className))
                                .limit(50)  // Limit results
                                .toList();

                        // Convert to DTOs
                        List<SpellDTO> results = filtered.stream()
                                .map(s -> s.mapToDTO(true))
                                .toList();

                        return McpToolRegistry.successResult(results, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getSpellTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "spell_id": {
                        "type": "integer",
                        "description": "Spell ID"
                    }
                },
                "required": ["spell_id"]
            }
            """;

        Tool tool = new Tool(
                "get_spell",
                "Get detailed information about a specific spell",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long spellId = McpToolRegistry.getRequiredLong(args, "spell_id");

                        Spell spell = spellRepository.findById(spellId)
                                .orElseThrow(() -> new RuntimeException("Spell not found: " + spellId));

                        return McpToolRegistry.successResult(spell.mapToDTO(true), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification editSpellTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "spell_id": {
                        "type": "integer",
                        "description": "Spell ID to edit"
                    },
                    "name": {
                        "type": "string",
                        "description": "New spell name"
                    },
                    "school": {
                        "type": "string",
                        "enum": ["ABJURATION", "CONJURATION", "DIVINATION", "ENCHANTMENT", "EVOCATION", "ILLUSION", "NECROMANCY", "TRANSMUTATION", "UNIVERSAL"],
                        "description": "New spell school"
                    },
                    "level": {
                        "type": "integer",
                        "description": "New spell level (0-9)"
                    },
                    "casting_time": {
                        "type": "string",
                        "description": "New casting time (e.g., '1 standard action', '1 round')"
                    },
                    "range": {
                        "type": "string",
                        "description": "New range (e.g., 'touch', 'close (25 ft + 5 ft/2 levels)', 'long (400 ft + 40 ft/level)')"
                    },
                    "duration": {
                        "type": "string",
                        "description": "New duration (e.g., 'instantaneous', '1 round/level', 'concentration')"
                    },
                    "target": {
                        "type": "string",
                        "description": "New target specification"
                    },
                    "saving_throw": {
                        "type": "string",
                        "description": "New saving throw (e.g., 'Reflex half', 'Will negates', 'none')"
                    },
                    "spell_resistance": {
                        "type": "string",
                        "description": "New spell resistance (e.g., 'yes', 'no')"
                    },
                    "description": {
                        "type": "string",
                        "description": "New spell description"
                    },
                    "area": {
                        "type": "string",
                        "description": "New area of effect"
                    },
                    "effect": {
                        "type": "string",
                        "description": "New effect description"
                    }
                },
                "required": ["spell_id"]
            }
            """;

        Tool tool = new Tool(
                "edit_spell",
                "Edit an existing spell's properties (name, school, level, casting time, range, duration, etc.)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long spellId = McpToolRegistry.getRequiredLong(args, "spell_id");

                        Spell existingSpell = spellRepository.findById(spellId)
                                .orElseThrow(() -> new RuntimeException("Spell not found: " + spellId));

                        // Update fields if provided
                        String name = McpToolRegistry.getOptionalString(args, "name");
                        String schoolStr = McpToolRegistry.getOptionalString(args, "school");
                        Integer level = McpToolRegistry.getOptionalInt(args, "level");
                        String castingTime = McpToolRegistry.getOptionalString(args, "casting_time");
                        String range = McpToolRegistry.getOptionalString(args, "range");
                        String duration = McpToolRegistry.getOptionalString(args, "duration");
                        String target = McpToolRegistry.getOptionalString(args, "target");
                        String savingThrow = McpToolRegistry.getOptionalString(args, "saving_throw");
                        String spellResistance = McpToolRegistry.getOptionalString(args, "spell_resistance");
                        String description = McpToolRegistry.getOptionalString(args, "description");
                        String area = McpToolRegistry.getOptionalString(args, "area");
                        String effect = McpToolRegistry.getOptionalString(args, "effect");

                        if (name != null) existingSpell.setName(name);
                        if (schoolStr != null) existingSpell.setSchool(SpellSchool.valueOf(schoolStr));
                        if (level != null) existingSpell.setLevel(level);
                        if (castingTime != null) existingSpell.setCastingTime(castingTime);
                        if (range != null) existingSpell.setRange(range);
                        if (duration != null) existingSpell.setDuration(duration);
                        if (target != null) existingSpell.setTarget(target);
                        if (savingThrow != null) existingSpell.setSavingThrow(savingThrow);
                        if (spellResistance != null) existingSpell.setSpellResistance(spellResistance);
                        if (description != null) existingSpell.setDescription(description);
                        if (area != null) existingSpell.setArea(area);
                        if (effect != null) existingSpell.setEffect(effect);

                        Spell savedSpell = spellService.updateSpell(spellId, existingSpell);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("updated", true);
                        result.put("spell_id", savedSpell.getId());
                        result.put("spell_name", savedSpell.getName());
                        result.put("school", savedSpell.getSchool() != null ? savedSpell.getSchool().name() : null);
                        result.put("level", savedSpell.getLevel());
                        result.put("casting_time", savedSpell.getCastingTime());
                        result.put("range", savedSpell.getRange());
                        result.put("duration", savedSpell.getDuration());

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification listSpellBonusesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "spell_id": {
                        "type": "integer",
                        "description": "Spell ID to get bonuses for"
                    }
                },
                "required": ["spell_id"]
            }
            """;

        Tool tool = new Tool(
                "list_spell_bonuses",
                "List all bonuses provided by a spell",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long spellId = McpToolRegistry.getRequiredLong(args, "spell_id");

                        Spell spell = spellRepository.findById(spellId)
                                .orElseThrow(() -> new RuntimeException("Spell not found: " + spellId));

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("spell_id", spell.getId());
                        result.put("spell_name", spell.getName());

                        List<Map<String, Object>> bonusList = new ArrayList<>();
                        if (spell.getBonuses() != null) {
                            for (UnifiedBonus bonus : spell.getBonuses()) {
                                Map<String, Object> bonusInfo = new LinkedHashMap<>();
                                bonusInfo.put("id", bonus.getId());
                                bonusInfo.put("bonus_type", bonus.getBonusType() != null ? bonus.getBonusType().name() : null);
                                bonusInfo.put("amount", bonus.getAmount());
                                bonusInfo.put("ability_type", bonus.getDirectAbilityType() != null ? bonus.getDirectAbilityType().name() : null);
                                bonusInfo.put("source", bonus.getSource());
                                bonusList.add(bonusInfo);
                            }
                        }
                        result.put("bonuses", bonusList);
                        result.put("bonus_count", bonusList.size());

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getCharacterSpellsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    }
                },
                "required": ["character_id"]
            }
            """;

        Tool tool = new Tool(
                "get_character_spells",
                "Get all spells known by a character",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("character_name", character.getName());

                        List<SpellDTO> spells = new ArrayList<>();
                        if (character.getCharacterSpells() != null) {
                            for (CharacterSpell cs : character.getCharacterSpells()) {
                                if (cs.getSpell() != null) {
                                    spells.add(cs.getSpell().mapToDTO(true));
                                }
                            }
                        }
                        result.put("spells", spells);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification learnSpellTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "spell_id": {
                        "type": "integer",
                        "description": "Spell ID to learn"
                    },
                    "character_class_id": {
                        "type": "integer",
                        "description": "Character class ID (optional, will use first spellcasting class if not specified)"
                    }
                },
                "required": ["character_id", "spell_id"]
            }
            """;

        Tool tool = new Tool(
                "learn_spell",
                "Add a spell to a character's known spells",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                        Long spellId = McpToolRegistry.getRequiredLong(args, "spell_id");
                        Long characterClassId = McpToolRegistry.getOptionalLong(args, "character_class_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));
                        Spell spell = spellRepository.findById(spellId)
                                .orElseThrow(() -> new RuntimeException("Spell not found: " + spellId));

                        // Find appropriate character class
                        CharacterClass targetClass = null;
                        if (characterClassId != null) {
                            for (CharacterClass cc : character.getCharacterClasses()) {
                                if (cc.getId() == characterClassId) {
                                    targetClass = cc;
                                    break;
                                }
                            }
                            if (targetClass == null) {
                                return McpToolRegistry.errorResult("Character class not found: " + characterClassId);
                            }
                        } else {
                            // Find first spellcasting class
                            for (CharacterClass cc : character.getCharacterClasses()) {
                                if (cc.getRpgClass() != null &&
                                    cc.getRpgClass().getCasterType() != null &&
                                    cc.getRpgClass().getCasterType() != CasterType.NON_CASTER) {
                                    targetClass = cc;
                                    break;
                                }
                            }
                            if (targetClass == null) {
                                return McpToolRegistry.errorResult("No spellcasting class found for character");
                            }
                        }

                        // Check if already known
                        for (CharacterSpell cs : character.getCharacterSpells()) {
                            if (cs.getSpell() != null && cs.getSpell().getId() == spellId.longValue()) {
                                return McpToolRegistry.errorResult("Character already knows this spell");
                            }
                        }

                        // Create and save the character spell
                        CharacterSpell characterSpell = CharacterSpell.builder()
                                .character(character)
                                .spell(spell)
                                .characterClass(targetClass)
                                .prepared(false)
                                .used(false)
                                .slotLevel(spell.getLevel())
                                .build();

                        characterSpell = characterSpellRepository.save(characterSpell);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("learned", true);
                        result.put("character_id", characterId);
                        result.put("spell_id", spellId);
                        result.put("spell_name", spell.getName());
                        result.put("character_spell_id", characterSpell.getId());

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification forgetSpellTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "spell_id": {
                        "type": "integer",
                        "description": "Spell ID to forget"
                    }
                },
                "required": ["character_id", "spell_id"]
            }
            """;

        Tool tool = new Tool(
                "forget_spell",
                "Remove a spell from a character's known spells",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                        Long spellId = McpToolRegistry.getRequiredLong(args, "spell_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        // Find the character spell
                        CharacterSpell toRemove = null;
                        for (CharacterSpell cs : character.getCharacterSpells()) {
                            if (cs.getSpell() != null && cs.getSpell().getId() == spellId.longValue()) {
                                toRemove = cs;
                                break;
                            }
                        }

                        if (toRemove == null) {
                            return McpToolRegistry.errorResult("Character does not know this spell");
                        }

                        characterSpellRepository.delete(toRemove);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("forgotten", true);
                        result.put("character_id", characterId);
                        result.put("spell_id", spellId);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification prepareSpellTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "spell_id": {
                        "type": "integer",
                        "description": "Spell ID to prepare"
                    },
                    "spellbook_id": {
                        "type": "integer",
                        "description": "Spellbook ID (optional, will use first spellbook if not specified)"
                    }
                },
                "required": ["character_id", "spell_id"]
            }
            """;

        Tool tool = new Tool(
                "prepare_spell",
                "Prepare a spell for a character (for prepared casters)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                        Long spellId = McpToolRegistry.getRequiredLong(args, "spell_id");
                        Long spellbookId = McpToolRegistry.getOptionalLong(args, "spellbook_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));
                        Spell spell = spellRepository.findById(spellId)
                                .orElseThrow(() -> new RuntimeException("Spell not found: " + spellId));

                        // If no spellbook specified, find the first one from character classes
                        if (spellbookId == null) {
                            for (CharacterClass cc : character.getCharacterClasses()) {
                                if (cc.getSpellBook() != null) {
                                    spellbookId = cc.getSpellBook().getId();
                                    break;
                                }
                            }
                        }

                        if (spellbookId == null) {
                            return McpToolRegistry.errorResult("No spellbook found for character");
                        }

                        // Create PreparedSpellDTO with nested DTOs containing just IDs
                        // The service extracts IDs from the nested DTOs
                        RPGCharacterDTO characterDto = RPGCharacterDTO.builder().id(characterId).build();
                        SpellBookDTO spellBookDto = SpellBookDTO.builder().id(spellbookId).build();
                        SpellDTO spellDto = SpellDTO.builder().id(spellId).build();

                        PreparedSpellDTO dto = PreparedSpellDTO.builder()
                                .character(characterDto)
                                .spellBook(spellBookDto)
                                .spell(spellDto)
                                .prepared(true)
                                .build();

                        PreparedSpellDTO result = preparedSpellService.prepareSpell(dto);

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("prepared", true);
                        response.put("character_id", characterId);
                        response.put("spell_id", spellId);
                        response.put("spell_name", spell.getName());
                        response.put("prepared_spell_id", result.getId());

                        return McpToolRegistry.successResult(response, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification unprepareSpellTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "prepared_spell_id": {
                        "type": "integer",
                        "description": "Prepared Spell ID to unprepare"
                    }
                },
                "required": ["prepared_spell_id"]
            }
            """;

        Tool tool = new Tool(
                "unprepare_spell",
                "Remove a spell from a character's prepared list",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long preparedSpellId = McpToolRegistry.getRequiredLong(args, "prepared_spell_id");

                        // Use the long id signature
                        preparedSpellService.unprepareSpell(preparedSpellId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("unprepared", true);
                        result.put("prepared_spell_id", preparedSpellId);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getPreparedSpellsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "spellbook_id": {
                        "type": "integer",
                        "description": "Spellbook ID (optional, will use first spellbook if not specified)"
                    }
                },
                "required": ["character_id"]
            }
            """;

        Tool tool = new Tool(
                "get_prepared_spells",
                "Get all prepared spells for a character",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                        Long spellbookId = McpToolRegistry.getOptionalLong(args, "spellbook_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        // If no spellbook specified, find the first one from character classes
                        if (spellbookId == null) {
                            for (CharacterClass cc : character.getCharacterClasses()) {
                                if (cc.getSpellBook() != null) {
                                    spellbookId = cc.getSpellBook().getId();
                                    break;
                                }
                            }
                        }

                        if (spellbookId == null) {
                            return McpToolRegistry.successResult(Map.of(
                                    "character_id", characterId,
                                    "prepared_spells", List.of(),
                                    "message", "No spellbook found"
                            ), objectMapper);
                        }

                        // Use the long, long signature
                        List<PreparedSpellDTO> prepared = preparedSpellService.getPreparedSpells(characterId, spellbookId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("spellbook_id", spellbookId);
                        result.put("prepared_spells", prepared);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getSpellSlotsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    }
                },
                "required": ["character_id"]
            }
            """;

        Tool tool = new Tool(
                "get_spell_slots",
                "Get available spell slots for a character by level",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        // Get spell slots from spellbook
                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);

                        // Find the character's spellbook(s)
                        Map<Integer, Map<String, Integer>> slotsByLevel = new LinkedHashMap<>();
                        for (CharacterClass cc : character.getCharacterClasses()) {
                            if (cc.getSpellBook() != null) {
                                SpellBook book = cc.getSpellBook();
                                // Get usage data via service
                                var usageDTO = spellSlotUsageService.getUsage(characterId, book.getId());
                                Map<Integer, Integer> usedSlots = usageDTO.getUsedSlots() != null ?
                                    usageDTO.getUsedSlots() : new HashMap<>();

                                for (int level = 0; level <= 9; level++) {
                                    int slotsForLevel = calculateSlotsForLevel(cc.getRpgClass(), cc.getLevel(), level);
                                    if (slotsForLevel > 0) {
                                        int used = usedSlots.getOrDefault(level, 0);
                                        Map<String, Integer> slotInfo = new LinkedHashMap<>();
                                        slotInfo.put("total", slotsForLevel);
                                        slotInfo.put("used", used);
                                        slotInfo.put("remaining", slotsForLevel - used);
                                        slotsByLevel.put(level, slotInfo);
                                    }
                                }
                            }
                        }
                        result.put("slots", slotsByLevel);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // Helper methods

    private boolean spellAvailableToClass(Spell spell, String className) {
        // Check spell levels for class availability
        if (spell.getSpellLevels() == null) return false;
        return spell.getSpellLevels().stream()
                .anyMatch(sl -> sl.getRpgClass() != null &&
                         sl.getRpgClass().getName().equalsIgnoreCase(className));
    }

    private int calculateSlotsForLevel(RPGClass rpgClass, int classLevel, int spellLevel) {
        // Simplified spell slot calculation
        // In reality, this would use spell slot progression tables
        if (rpgClass.getCasterType() == null || rpgClass.getCasterType() == CasterType.NON_CASTER) {
            return 0;
        }

        // Prepared caster progression (wizard, cleric, etc.)
        if (rpgClass.getCasterType() == CasterType.PREPARED) {
            if (spellLevel == 0) return classLevel >= 1 ? 4 : 0;
            if (spellLevel > (classLevel + 1) / 2) return 0;
            return Math.max(1, 4 - spellLevel + (classLevel / 4));
        }

        // Spontaneous caster (sorcerer, bard)
        if (rpgClass.getCasterType() == CasterType.SPONTANEOUS) {
            if (spellLevel == 0) return classLevel >= 1 ? 6 : 0;
            if (spellLevel > (classLevel + 1) / 2) return 0;
            return Math.max(1, 4 - spellLevel + (classLevel / 3));
        }

        return 0;
    }
}

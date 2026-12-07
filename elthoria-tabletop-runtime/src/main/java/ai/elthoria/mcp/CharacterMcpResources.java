package ai.elthoria.mcp;

import ai.elthoria.models.AbilityType;
import ai.elthoria.models.CharacterClass;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.UnifiedBonusType;
import ai.elthoria.models.dto.BonusDetailsDTO;
import ai.elthoria.models.dto.SavingThrowsDTO;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.services.BonusCalculatorService;
import ai.elthoria.services.CharacterService;
import ai.elthoria.util.BonusCalculator;
import ai.elthoria.util.BonusQuery;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.*;
import ai.elthoria.models.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * MCP Resources for Character data.
 *
 * Provides read-only access to:
 * - campaign://characters - All characters in current campaign
 * - campaign://characters/{id} - Specific character details
 * - campaign://characters/{id}/stats - Calculated character stats
 */
@Component
public class CharacterMcpResources {

    @Autowired
    private CharacterService characterService;

    @Autowired
    private CharacterRepository characterRepository;

    @Autowired
    private BonusCalculatorService bonusCalculatorService;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncResourceSpecification> getResourceSpecifications() {
        return List.of(
                listCharactersResource(),
                characterDetailsResource(),
                characterStatsResource()
        );
    }

    private McpServerFeatures.SyncResourceSpecification listCharactersResource() {
        Resource resource = new Resource(
                "campaign://characters",
                "Campaign Characters",
                "List all characters in the current campaign",
                "application/json",
                null
        );

        return new McpServerFeatures.SyncResourceSpecification(
                resource,
                (exchange, request) -> {
                    try {
                        // Get all characters from the repository
                        List<RPGCharacter> characters = new ArrayList<>();
                        characterRepository.findAll().forEach(characters::add);

                        List<Map<String, Object>> summaries = characters.stream()
                                .map(this::createCharacterSummary)
                                .collect(Collectors.toList());

                        String json = objectMapper.writeValueAsString(summaries);
                        return new ReadResourceResult(List.of(new TextResourceContents(
                                "campaign://characters",
                                "application/json",
                                json
                        )));
                    } catch (Exception e) {
                        return new ReadResourceResult(List.of(new TextResourceContents(
                                "campaign://characters",
                                "text/plain",
                                "Error: " + e.getMessage()
                        )));
                    }
                }
        );
    }

    private McpServerFeatures.SyncResourceSpecification characterDetailsResource() {
        Resource resource = new Resource(
                "campaign://characters/{id}",
                "Character Details",
                "Get detailed information about a specific character",
                "application/json",
                null
        );

        return new McpServerFeatures.SyncResourceSpecification(
                resource,
                (exchange, request) -> {
                    try {
                        String uri = request.uri();
                        Long characterId = extractIdFromUri(uri, "campaign://characters/");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        String json = objectMapper.writeValueAsString(character.mapToDTO(true));
                        return new ReadResourceResult(List.of(new TextResourceContents(
                                uri,
                                "application/json",
                                json
                        )));
                    } catch (Exception e) {
                        return new ReadResourceResult(List.of(new TextResourceContents(
                                request.uri(),
                                "text/plain",
                                "Error: " + e.getMessage()
                        )));
                    }
                }
        );
    }

    private McpServerFeatures.SyncResourceSpecification characterStatsResource() {
        Resource resource = new Resource(
                "campaign://characters/{id}/stats",
                "Character Calculated Stats",
                "Get all calculated stats for a character with bonus breakdowns",
                "application/json",
                null
        );

        return new McpServerFeatures.SyncResourceSpecification(
                resource,
                (exchange, request) -> {
                    try {
                        String uri = request.uri();
                        // Extract ID from pattern like campaign://characters/123/stats
                        String idPart = uri.replace("campaign://characters/", "").replace("/stats", "");
                        Long characterId = Long.parseLong(idPart);

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        BonusCalculator calculator = new BonusCalculator(character);

                        Map<String, Object> stats = new LinkedHashMap<>();
                        stats.put("character_id", characterId);
                        stats.put("character_name", character.getName());

                        // Ability scores
                        Map<String, Object> abilities = new LinkedHashMap<>();
                        for (AbilityType type : AbilityType.values()) {
                            if (type != AbilityType.NONE && type != AbilityType.STRENGTH_OR_DEXTERITY) {
                                abilities.put(type.name(), bonusCalculatorService.calculateAbilityScore(calculator, type));
                            }
                        }
                        stats.put("abilities", abilities);

                        // Combat stats - use BonusCalculator directly for stats not in service
                        BonusDetailsDTO armorClass = BonusDetailsDTO.createFrom(
                            calculator.calculateBonus(BonusQuery.builder()
                                .unifiedBonusType(UnifiedBonusType.ARMOR_CLASS)
                                .build())
                        );
                        stats.put("armor_class", armorClass);
                        stats.put("hit_points", bonusCalculatorService.calculateHitPoints(calculator));
                        stats.put("attack_bonuses", bonusCalculatorService.calculateAttackBonuses(calculator));

                        // Saving throws
                        BonusDetailsDTO fortitude = BonusDetailsDTO.createFrom(
                            calculator.calculateBonus(BonusQuery.builder()
                                .unifiedBonusType(UnifiedBonusType.FORTITUDE_SAVE)
                                .build())
                        );
                        BonusDetailsDTO reflex = BonusDetailsDTO.createFrom(
                            calculator.calculateBonus(BonusQuery.builder()
                                .unifiedBonusType(UnifiedBonusType.REFLEX_SAVE)
                                .build())
                        );
                        BonusDetailsDTO will = BonusDetailsDTO.createFrom(
                            calculator.calculateBonus(BonusQuery.builder()
                                .unifiedBonusType(UnifiedBonusType.WILL_SAVE)
                                .build())
                        );
                        SavingThrowsDTO savingThrows = SavingThrowsDTO.builder()
                            .fortitude(fortitude)
                            .reflex(reflex)
                            .will(will)
                            .build();
                        stats.put("saving_throws", savingThrows);

                        // Initiative
                        BonusDetailsDTO initiative = BonusDetailsDTO.createFrom(
                            calculator.calculateBonus(BonusQuery.builder()
                                .unifiedBonusType(UnifiedBonusType.INITIATIVE)
                                .build())
                        );
                        stats.put("initiative", initiative);

                        String json = objectMapper.writeValueAsString(stats);
                        return new ReadResourceResult(List.of(new TextResourceContents(
                                uri,
                                "application/json",
                                json
                        )));
                    } catch (Exception e) {
                        return new ReadResourceResult(List.of(new TextResourceContents(
                                request.uri(),
                                "text/plain",
                                "Error: " + e.getMessage()
                        )));
                    }
                }
        );
    }

    // Helper methods

    private Long extractIdFromUri(String uri, String prefix) {
        String idStr = uri.replace(prefix, "").split("/")[0];
        return Long.parseLong(idStr);
    }

    private Map<String, Object> createCharacterSummary(RPGCharacter character) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", character.getId());
        summary.put("name", character.getName());
        summary.put("race", character.getRace() != null ? character.getRace().getName() : "Unknown");

        int totalLevel = 0;
        List<String> classes = new ArrayList<>();
        for (CharacterClass cc : character.getCharacterClasses()) {
            totalLevel += cc.getLevel();
            classes.add(cc.getRpgClass().getName() + " " + cc.getLevel());
        }
        summary.put("level", totalLevel);
        summary.put("classes", classes);
        summary.put("alignment", character.getAlignment() != null ? character.getAlignment().name() : "NEUTRAL");

        return summary;
    }
}

package ai.elthoria.services.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.*;
import ai.elthoria.repositories.*;
import ai.elthoria.services.ChatFolderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for modular context injection into AI prompts.
 * Each context type can be independently enabled/disabled.
 * This mirrors the existing LLMPromptService approach but makes it modular.
 *
 * Note: Grid context is handled separately via the frontend - grids are not JPA entities
 * in this codebase. Grid data should be passed directly to buildContextWithGrid().
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContextInjectionService {

    private final CharacterRepository characterRepository;
    private final JournalEntryRepository journalEntryRepository;
    private final ChatFolderService chatFolderService;
    private final ObjectMapper objectMapper;

    /**
     * Configuration for what context to include.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ContextConfig {
        @Builder.Default
        private boolean includeCharacters = true;

        @Builder.Default
        private boolean includeGrid = true;

        @Builder.Default
        private boolean includeEntities = true;

        @Builder.Default
        private boolean includeJournalEntries = true;

        @Builder.Default
        private boolean includeInventory = false;

        @Builder.Default
        private boolean includeBuffs = true;

        @Builder.Default
        private int maxJournalEntries = 5;

        // For fog of war - if true, only show discovered areas
        @Builder.Default
        private boolean respectFogOfWar = false;

        private Set<String> visibleCells;
        private Map<String, Boolean> revealedTraps;
        private Map<String, Boolean> revealedSecrets;

        // Folder file injection - include reference file paths from chat folders
        @Builder.Default
        private boolean includeFolderFiles = true;

        // The folder ID to get files from (session's folder)
        private Long folderId;
    }

    /**
     * Build the full context string based on configuration.
     *
     * @param campaignId   The campaign ID for journal entries
     * @param gridContext  Optional pre-built grid context string (from frontend)
     * @param characterIds List of character IDs to include
     * @param config       Context configuration
     * @return Full context string
     */
    @Transactional(readOnly = true)
    public String buildContext(Long campaignId, String gridContext, List<Long> characterIds, ContextConfig config) {
        StringBuilder context = new StringBuilder();

        // Characters
        if (config.isIncludeCharacters() && characterIds != null && !characterIds.isEmpty()) {
            context.append(buildCharacterContext(characterIds, config));
        }

        // Grid/Map - use provided grid context
        if (config.isIncludeGrid() && gridContext != null && !gridContext.isEmpty()) {
            context.append("\n## CURRENT MAP\n\n");
            context.append(gridContext);
            context.append("\n");
        }

        // Journal entries
        if (config.isIncludeJournalEntries() && campaignId != null) {
            context.append(buildJournalContext(campaignId, config.getMaxJournalEntries()));
        }

        // Folder files - inject reference file paths
        if (config.isIncludeFolderFiles() && config.getFolderId() != null) {
            context.append(buildFolderFilesContext(config.getFolderId()));
        }

        return context.toString();
    }

    /**
     * Build folder files context - lists available reference files with their paths.
     * The agent can read these files if needed but doesn't have to.
     */
    private String buildFolderFilesContext(Long folderId) {
        try {
            return chatFolderService.buildFileInjectionPrompt(folderId);
        } catch (Exception e) {
            log.warn("Error building folder files context for folder {}: {}", folderId, e.getMessage());
            return "";
        }
    }

    /**
     * Build context with character data only (no grid).
     */
    @Transactional(readOnly = true)
    public String buildContextWithoutGrid(Long campaignId, List<Long> characterIds, ContextConfig config) {
        return buildContext(campaignId, null, characterIds, config);
    }

    // ===== Character Context =====

    private String buildCharacterContext(List<Long> characterIds, ContextConfig config) {
        StringBuilder sb = new StringBuilder();
        sb.append("\n## PLAYER CHARACTERS\n\n");

        List<RPGCharacter> characters = characterRepository.findAllById(characterIds);

        for (RPGCharacter character : characters) {
            try {
                sb.append("### ").append(character.getName()).append("\n");

                // Basic info - safely access race
                try {
                    Race race = character.getRace();
                    if (race != null) {
                        sb.append("Race: ").append(race.getName()).append("\n");
                    }
                } catch (Exception e) {
                    log.debug("Could not load race for character {}: {}", character.getName(), e.getMessage());
                }

                // Classes and level - safely access characterClasses
                try {
                    Set<CharacterClass> charClasses = character.getCharacterClasses();
                    if (charClasses != null && !charClasses.isEmpty()) {
                        String classes = charClasses.stream()
                                .filter(cc -> cc.getRpgClass() != null)
                                .map(cc -> cc.getRpgClass().getName() + " " + cc.getLevel())
                                .collect(Collectors.joining("/"));
                        if (!classes.isEmpty()) {
                            sb.append("Class: ").append(classes).append("\n");
                        }
                    }
                } catch (Exception e) {
                    log.debug("Could not load classes for character {}: {}", character.getName(), e.getMessage());
                }

                // Stats from stat block
                StatBlock statBlock = character.getStatBlock();
                if (statBlock != null) {
                    sb.append("HP: ").append(statBlock.getHitPoints())
                            .append(" (max: ").append(statBlock.calculateMaxHP()).append(")\n");
                    sb.append("AC: ").append(statBlock.getArmorClass()).append("\n");

                    // Ability scores
                    sb.append("STR: ").append(statBlock.getStrength())
                            .append(" (").append(formatModifier(statBlock.getStrengthModifier())).append(")\n");
                    sb.append("DEX: ").append(statBlock.getDexterity())
                            .append(" (").append(formatModifier(statBlock.getDexterityModifier())).append(")\n");
                    sb.append("CON: ").append(statBlock.getConstitution())
                            .append(" (").append(formatModifier(statBlock.getConstitutionModifier())).append(")\n");
                    sb.append("INT: ").append(statBlock.getIntelligence())
                            .append(" (").append(formatModifier(statBlock.getIntelligenceModifier())).append(")\n");
                    sb.append("WIS: ").append(statBlock.getWisdom())
                            .append(" (").append(formatModifier(statBlock.getWisdomModifier())).append(")\n");
                    sb.append("CHA: ").append(statBlock.getCharisma())
                            .append(" (").append(formatModifier(statBlock.getCharismaModifier())).append(")\n");

                    // Saves
                    sb.append("Saves: Fort ").append(formatModifier(statBlock.getFortitudeSave()))
                            .append(", Ref ").append(formatModifier(statBlock.getReflexSave()))
                            .append(", Will ").append(formatModifier(statBlock.getWillSave())).append("\n");
                }

                // Active buffs - safely access characterBuffs
                if (config.isIncludeBuffs()) {
                    try {
                        Set<CharacterBuff> charBuffs = character.getCharacterBuffs();
                        if (charBuffs != null && !charBuffs.isEmpty()) {
                            List<String> activeBuffs = charBuffs.stream()
                                    .filter(CharacterBuff::isEnabled)
                                    .map(cb -> cb.getBuff() != null ? cb.getBuff().getName() : "Unknown")
                                    .collect(Collectors.toList());
                            if (!activeBuffs.isEmpty()) {
                                sb.append("Active Buffs: ").append(String.join(", ", activeBuffs)).append("\n");
                            }
                        }
                    } catch (Exception e) {
                        log.debug("Could not load buffs for character {}: {}", character.getName(), e.getMessage());
                    }
                }

                sb.append("\n");
            } catch (Exception e) {
                log.warn("Error building context for character {}: {}", character.getId(), e.getMessage());
            }
        }

        return sb.toString();
    }

    // ===== Journal Context =====
    // Note: Journal entries are organized by Act, not by Campaign.
    // For now, we'll skip journal context or require an actId.

    private String buildJournalContext(Long campaignId, int maxEntries) {
        // Journal entries are fetched by actId, not campaignId.
        // For now, return empty. The frontend can pass journal context directly if needed.
        return "";
    }

    // ===== Helpers =====

    private String formatModifier(int mod) {
        return mod >= 0 ? "+" + mod : String.valueOf(mod);
    }

    /**
     * Create a default configuration with all context enabled.
     */
    public static ContextConfig defaultConfig() {
        return ContextConfig.builder().build();
    }

    /**
     * Create a combat-focused configuration.
     */
    public static ContextConfig combatConfig() {
        return ContextConfig.builder()
                .includeCharacters(true)
                .includeGrid(true)
                .includeEntities(true)
                .includeBuffs(true)
                .includeJournalEntries(false)
                .includeInventory(false)
                .build();
    }

    /**
     * Create a roleplay-focused configuration.
     */
    public static ContextConfig roleplayConfig() {
        return ContextConfig.builder()
                .includeCharacters(true)
                .includeGrid(false)
                .includeEntities(false)
                .includeBuffs(false)
                .includeJournalEntries(true)
                .maxJournalEntries(10)
                .build();
    }
}

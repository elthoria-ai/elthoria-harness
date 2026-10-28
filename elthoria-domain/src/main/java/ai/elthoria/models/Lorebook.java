package ai.elthoria.models;

import ai.elthoria.models.dto.LorebookDTO;
import ai.elthoria.models.dto.LorebookEntryDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * A Lorebook is a keyword-triggered context injection system for the AI Game Master.
 * Inspired by SillyTavern's World Info feature.
 * When specific keywords appear in recent messages, the associated lore entries are
 * automatically injected into the AI context, enriching the GM's knowledge without
 * requiring explicit mention.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "lorebooks")
public class Lorebook {

    /**
     * Controls the scope of a lorebook — which sessions it applies to.
     */
    public enum LorebookScope {
        /** Applies to all campaigns and sessions */
        GLOBAL,
        /** Applies to a specific campaign only */
        CAMPAIGN,
        /** Applies when a specific character is active */
        CHARACTER,
        /** Applies to one specific chat session */
        CHAT_SESSION
    }

    /**
     * Controls where in the context the lorebook's activated entries are injected.
     */
    public enum InsertionPosition {
        /** Injected before the character/system definition */
        BEFORE_CHAR,
        /** Injected after the character/system definition */
        AFTER_CHAR,
        /** Injected inline within the chat history */
        IN_CHAT,
        /** Injected at the very top of the context window */
        TOP_OF_CONTEXT
    }

    @Id
    @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "scope", nullable = false)
    @Builder.Default
    private LorebookScope scope = LorebookScope.GLOBAL;

    /** Set when scope = CAMPAIGN */
    @Column(name = "campaign_id")
    private Long campaignId;

    /** Set when scope = CHARACTER */
    @Column(name = "character_id")
    private Long characterId;

    /** Set when scope = CHAT_SESSION */
    @Column(name = "chat_session_id")
    private Long chatSessionId;

    @Builder.Default
    private boolean enabled = true;

    /** How many recent messages to scan for keyword matches (from the end of history) */
    @Column(name = "scan_depth")
    @Builder.Default
    private int scanDepth = 10;

    /** Maximum tokens this lorebook can inject into a single context build */
    @Column(name = "token_budget")
    @Builder.Default
    private int tokenBudget = 2000;

    /**
     * If true, activated entries' content is itself scanned for keywords of other entries,
     * allowing chain-activation of related lore.
     */
    @Column(name = "recursive_scanning_enabled")
    @Builder.Default
    private boolean recursiveScanningEnabled = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "insertion_position")
    @Builder.Default
    private InsertionPosition insertionPosition = InsertionPosition.AFTER_CHAR;

    /** Higher priority lorebooks are processed first and kept when budgets are tight */
    @Builder.Default
    private int priority = 0;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // ===== DTO Mapping =====

    public LorebookDTO mapToDTO(List<LorebookEntry> entries) {
        return LorebookDTO.builder()
                .id(this.id)
                .name(this.name)
                .description(this.description)
                .scope(this.scope != null ? this.scope.name() : LorebookScope.GLOBAL.name())
                .campaignId(this.campaignId)
                .characterId(this.characterId)
                .chatSessionId(this.chatSessionId)
                .enabled(this.enabled)
                .scanDepth(this.scanDepth)
                .tokenBudget(this.tokenBudget)
                .recursiveScanningEnabled(this.recursiveScanningEnabled)
                .insertionPosition(this.insertionPosition != null ? this.insertionPosition.name() : InsertionPosition.AFTER_CHAR.name())
                .priority(this.priority)
                .createdAt(this.createdAt)
                .updatedAt(this.updatedAt)
                .entries(entries != null
                        ? entries.stream().map(LorebookEntry::mapToDTO).collect(Collectors.toList())
                        : Collections.emptyList())
                .build();
    }

    public LorebookDTO mapToDTO() {
        return mapToDTO(null);
    }
}

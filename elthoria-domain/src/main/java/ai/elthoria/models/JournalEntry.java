package ai.elthoria.models;

import ai.elthoria.models.dto.JournalEntryDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "journal_entries")
public class JournalEntry {

    /**
     * Types of journal entries in the system.
     */
    public enum EntryType {
        /** General campaign journal entry (default) */
        GENERAL,
        /** Character background story */
        CHARACTER_BACKGROUND,
        /** NPC background story */
        NPC_BACKGROUND,
        /** Session notes/recap */
        SESSION_NOTES,
        /** Quest or mission description */
        QUEST,
        /** NPC notes */
        NPC_NOTES,
        /** Location description */
        LOCATION,
        /** Plot or story arc */
        PLOT
    }

    @Id
    @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(nullable = true, name = "act_id")
    private Long actId;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false)
    @Builder.Default
    private EntryType entryType = EntryType.GENERAL;

    /**
     * Optional character ID for character-specific entries like CHARACTER_BACKGROUND.
     * Null for general journal entries.
     */
    @Column(name = "character_id", nullable = true)
    private Long characterId;

    /**
     * Optional NPC ID for NPC-specific entries like NPC_BACKGROUND.
     * Null for non-NPC entries.
     */
    @Column(name = "npc_id", nullable = true)
    private Long npcId;

    /**
     * Optional location ID for location-specific entries (LOCATION type).
     * References a HexLocation.
     */
    @Column(name = "location_id", nullable = true)
    private Long locationId;

    /**
     * Game ID for game-scoped filtering.
     * Set automatically when creating entries through an act.
     */
    @Column(name = "game_id", nullable = true)
    private Long gameId;

    public JournalEntryDTO mapToDTO(boolean includeIds) {
        JournalEntryDTO.JournalEntryDTOBuilder builder = JournalEntryDTO.builder()
                .title(this.title)
                .content(this.content)
                .createdAt(this.createdAt)
                .updatedAt(this.updatedAt)
                .actId(this.actId)
                .entryType(this.entryType != null ? this.entryType.name() : EntryType.GENERAL.name())
                .characterId(this.characterId)
                .npcId(this.npcId)
                .locationId(this.locationId)
                .gameId(this.gameId);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }

    public JournalEntryDTO mapToDTO() {
        return mapToDTO(true);
    }
}

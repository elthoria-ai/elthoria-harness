package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.JournalEntry;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class JournalEntryDTO {
    private Long id;
    private String title;
    private String content;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long actId;
    private String entryType;
    private Long characterId;
    private Long npcId;
    private Long locationId;
    private Long gameId;

    public JournalEntry mapToEntity(boolean includeIds) {
        JournalEntry.JournalEntryBuilder builder = JournalEntry.builder()
                .title(this.title)
                .content(this.content)
                .actId(this.actId)
                .characterId(this.characterId)
                .npcId(this.npcId)
                .locationId(this.locationId)
                .gameId(this.gameId);

        // Parse entry type, defaulting to GENERAL if not specified or invalid
        if (this.entryType != null && !this.entryType.isEmpty()) {
            try {
                builder.entryType(JournalEntry.EntryType.valueOf(this.entryType));
            } catch (IllegalArgumentException e) {
                builder.entryType(JournalEntry.EntryType.GENERAL);
            }
        } else {
            builder.entryType(JournalEntry.EntryType.GENERAL);
        }

        if (includeIds && this.id != null) {
            builder.id(this.id);
        }

        return builder.build();
    }

    public JournalEntry mapToEntity() {
        return mapToEntity(true);
    }
}

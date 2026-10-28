package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import ai.elthoria.models.Buff;
import ai.elthoria.models.BuffLoadoutEntry;

/**
 * DTO for BuffLoadoutEntry - represents a single buff in a loadout.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BuffLoadoutEntryDTO {
    private Long id;
    private Long buffId;
    private String buffName;
    private int sortOrder;

    /**
     * Create DTO from entity
     */
    public static BuffLoadoutEntryDTO fromEntity(BuffLoadoutEntry entry) {
        if (entry == null) return null;

        return BuffLoadoutEntryDTO.builder()
                .id(entry.getId())
                .buffId(entry.getBuff() != null ? entry.getBuff().getId() : null)
                .buffName(entry.getBuff() != null ? entry.getBuff().getName() : null)
                .sortOrder(entry.getSortOrder())
                .build();
    }

    /**
     * Create entity from DTO (requires buff to be set separately)
     */
    public BuffLoadoutEntry mapToEntity(boolean includeIds) {
        BuffLoadoutEntry.BuffLoadoutEntryBuilder builder = BuffLoadoutEntry.builder()
                .sortOrder(this.sortOrder);

        if (includeIds && this.id != null) {
            builder.id(this.id);
        }

        return builder.build();
    }

    /**
     * Create entity from DTO with the given buff
     */
    public BuffLoadoutEntry mapToEntity(boolean includeIds, Buff buff) {
        BuffLoadoutEntry entry = mapToEntity(includeIds);
        entry.setBuff(buff);
        return entry;
    }
}

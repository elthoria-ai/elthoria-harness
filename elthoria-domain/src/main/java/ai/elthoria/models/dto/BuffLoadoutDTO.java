package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import ai.elthoria.models.BuffLoadout;
import ai.elthoria.models.BuffLoadoutEntry;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * DTO for BuffLoadout - represents a saved configuration of buffs.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BuffLoadoutDTO {
    private Long id;
    private String name;
    private String description;
    private Long gameId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @Builder.Default
    private List<BuffLoadoutEntryDTO> entries = new ArrayList<>();

    /**
     * Create DTO from entity
     */
    public static BuffLoadoutDTO fromEntity(BuffLoadout loadout) {
        if (loadout == null) return null;

        return BuffLoadoutDTO.builder()
                .id(loadout.getId())
                .name(loadout.getName())
                .description(loadout.getDescription())
                .gameId(loadout.getGame() != null ? loadout.getGame().getId() : null)
                .createdAt(loadout.getCreatedAt())
                .updatedAt(loadout.getUpdatedAt())
                .entries(loadout.getEntries() != null
                        ? loadout.getEntries().stream()
                            .map(BuffLoadoutEntryDTO::fromEntity)
                            .collect(Collectors.toList())
                        : new ArrayList<>())
                .build();
    }

    /**
     * Create entity from DTO (Game and Buff references must be set separately)
     */
    public BuffLoadout mapToEntity(boolean includeIds) {
        BuffLoadout.BuffLoadoutBuilder builder = BuffLoadout.builder()
                .name(this.name)
                .description(this.description)
                .createdAt(this.createdAt)
                .updatedAt(this.updatedAt)
                .entries(new ArrayList<>());

        if (includeIds && this.id != null) {
            builder.id(this.id);
        }

        BuffLoadout loadout = builder.build();

        // Map entries (buff references must be resolved by caller)
        if (this.entries != null) {
            for (BuffLoadoutEntryDTO entryDTO : this.entries) {
                BuffLoadoutEntry entry = entryDTO.mapToEntity(includeIds);
                entry.setLoadout(loadout);
                loadout.getEntries().add(entry);
            }
        }

        return loadout;
    }

    /**
     * Create entity from DTO including IDs
     */
    public BuffLoadout mapToEntity() {
        return mapToEntity(true);
    }

    /**
     * Get the number of buffs in this loadout
     */
    public int getBuffCount() {
        return entries != null ? entries.size() : 0;
    }
}

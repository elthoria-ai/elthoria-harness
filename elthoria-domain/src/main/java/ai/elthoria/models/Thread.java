package ai.elthoria.models;

import ai.elthoria.models.dto.ThreadDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class Thread {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    private String name;
    /** Long-form quest text: forged hooks carry summary + complication + provenance. */
    @Column(columnDefinition = "TEXT")
    private String description;
    private String status; // e.g., ongoing, resolved, etc.

    @Column(name = "game_id")
    private Long gameId;

    public ThreadDTO mapToDTO() {
        return mapToDTO(true);
    }

    public ThreadDTO mapToDTO(boolean includeIds) {
        ThreadDTO.ThreadDTOBuilder builder = ThreadDTO.builder()
                .name(this.name)
                .description(this.description)
                .status(this.status);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}

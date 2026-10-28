// FILE: java/org/campaignbuilder/models/dto/NoteDTO.java
package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.Note;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NoteDTO {
    private long id;
    private String content;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long entityId;
    private String entityType;
    // Optional: Add UserDTO if user association is added
    // private UserDTO user;

    public Note mapToEntity(boolean includeIds) {
        Note.NoteBuilder builder = Note.builder()
                .content(this.content)
                // createdAt and updatedAt are usually managed by the database/JPA
                .entityId(this.entityId)
                .entityType(this.entityType);

        if (includeIds) {
            builder.id(this.id);
        }
        // Add user mapping if user association is added
        // .user(this.user != null ? this.user.mapToEntity(includeIds) : null)

        return builder.build();
    }

    public Note mapToEntity() {
        return mapToEntity(true);
    }
}
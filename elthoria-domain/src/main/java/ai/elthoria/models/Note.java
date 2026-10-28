// FILE: java/org/campaignbuilder/models/Note.java
package ai.elthoria.models;

import ai.elthoria.models.dto.NoteDTO;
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
@Table(name = "notes")
public class Note {

    @Id
    @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(nullable = false, name = "entity_id")
    private Long entityId; // The ID of the entity this note is attached to

    @Column(nullable = false, name = "entity_type")
    private String entityType; // The type of entity (e.g., "RPGCharacter", "Location", "Campaign")

    // Optional: Add user association if needed
    // @ManyToOne(fetch = FetchType.LAZY)
    // @JoinColumn(name = "user_id")
    // private User user;

    public NoteDTO mapToDTO(boolean includeIds) {
        NoteDTO.NoteDTOBuilder builder = NoteDTO.builder()
                .content(this.content)
                .createdAt(this.createdAt)
                .updatedAt(this.updatedAt)
                .entityId(this.entityId)
                .entityType(this.entityType);

        if (includeIds) {
            builder.id(this.id);
        }
        // Add user DTO mapping if user association is added
        // .user(this.user != null ? this.user.mapToDTO(includeIds) : null)

        return builder.build();
    }

    public NoteDTO mapToDTO() {
        return mapToDTO(true);
    }
}
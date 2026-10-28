package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.npc.NPC;

/**
 * DTO for Entity Stat Block Generation responses
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EntityStatBlockDTO {
    
    private String entityName;
    private String challengeRating;
    private String entityType;
    
    // Generated formats
    private String pathfinderText;
    private String antlrFormat;
    
    // Parsed NPC object
    private NPC npc;
    
    // Success/error info
    private boolean success;
    private String message;
    private String errorDetails;
}

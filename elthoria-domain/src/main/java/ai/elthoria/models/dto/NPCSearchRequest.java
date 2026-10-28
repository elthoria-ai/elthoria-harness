package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for NPC search requests.
 * Used for filtering NPCs by environment, CR, creature type, etc.
 * Supports AI-assisted encounter design.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NPCSearchRequest {

    /**
     * Environment type filter (e.g., "forest", "underground", "arctic")
     */
    private String environment;

    /**
     * Creature type filter (e.g., "humanoid", "beast", "undead")
     */
    private String creatureType;

    /**
     * Minimum challenge rating (inclusive)
     */
    private Double crMin;

    /**
     * Maximum challenge rating (inclusive)
     */
    private Double crMax;

    /**
     * Name search pattern (case-insensitive contains search)
     */
    private String namePattern;

    /**
     * Alignment filter (e.g., "ce", "lg", "n")
     */
    private String alignment;

    /**
     * Size filter (e.g., "medium", "large")
     */
    private String size;

    /**
     * Maximum number of results to return
     */
    @Builder.Default
    private Integer limit = 20;
}

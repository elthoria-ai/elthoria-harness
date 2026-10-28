package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request for AI-assisted NPC suggestions based on encounter context.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NPCSuggestionRequest {

    /**
     * Party level for CR calculation
     */
    private int partyLevel;

    /**
     * Party size for encounter balance
     */
    private int partySize;

    /**
     * Desired encounter difficulty: easy, medium, hard, deadly
     */
    private String desiredDifficulty;

    /**
     * Environment/terrain type for NPC selection
     */
    private String environment;

    /**
     * Climate type for additional filtering
     */
    private String climate;

    /**
     * Danger level (1-10 scale)
     */
    private int dangerLevel;

    /**
     * Point of interest type (dungeon, cave, etc.)
     */
    private String poiType;

    /**
     * Number of NPCs to suggest
     */
    @Builder.Default
    private Integer count = 5;

    /**
     * Whether to prefer unique/boss monsters for high danger areas
     */
    @Builder.Default
    private boolean preferUniqueMonsters = false;
}

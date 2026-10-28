package ai.elthoria.worldsim.dto;

import ai.elthoria.worldsim.model.SimStatus;
import ai.elthoria.worldsim.model.SimSummaryMetrics;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorldSimSummaryDTO {

    private Long id;

    private Long gameId;

    private String name;

    private String seed;

    private int currentWeek;

    private String season;

    private SimStatus status;

    private Long mapEntityId;

    /** True when this is the game's primary world (injected into AI GM, lore, maps). */
    private boolean primary;

    private SimSummaryMetrics metrics;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}

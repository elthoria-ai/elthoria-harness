package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.GameStatus;
import ai.elthoria.models.StealthGameMode;
import ai.elthoria.models.StealthMiniGame;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class StealthMiniGameDTO {
    private Long id;
    private Long characterId;
    private String objective;
    private int alertLevel;
    private int maxAlertLevel;
    private int currentChallengeIndex;
    private GameStatus status;
    private StealthGameMode gameMode;
    private List<ChallengeDTO> challenges;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private String gameLog;

    // Pickpocket-specific state
    private int totalLootValue;
    private int totalLootStolen;
    private int itemsPlanted;

    // Crowd management state
    private int crowdDensity;
    private int crowdDCPerLevel;  // DC modifier per crowd density level (default: +1)
    private int distractionLevel;
    private int distractionDCPerLevel;  // DC reduction per distraction level (default: -2)
    private int crowdHostilityLevel;
    private int crowdAwareness;
    private String presentNpcs;

    // Time limit state
    private int timeLimit;
    private int currentRound;
    private int timeBonus;

    // Patrol state
    private int patrolRotationInterval;
    private int roundsUntilRotation;
    private int patrolAlertBonus;
    private int patrolDCPerLevel;  // DC modifier per patrol alert level (default: +1)
    private int timePressureDCBonus;  // DC bonus when low on time (default: +2)
    private String patrolsData;
    private String activePatrolPositions;

    public StealthMiniGame mapToEntity(boolean includeIds) {
        StealthMiniGame.StealthMiniGameBuilder builder = StealthMiniGame.builder()
                .objective(this.objective)
                .alertLevel(this.alertLevel)
                .maxAlertLevel(this.maxAlertLevel)
                .currentChallengeIndex(this.currentChallengeIndex)
                .status(this.status)
                .gameMode(this.gameMode != null ? this.gameMode : StealthGameMode.STANDARD)
                .challenges(this.challenges != null ?
                        this.challenges.stream()
                                .map(dto -> dto.mapToEntity(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>())
                .createdAt(this.createdAt)
                .completedAt(this.completedAt)
                .gameLog(this.gameLog)
                // Pickpocket state
                .totalLootValue(this.totalLootValue)
                .totalLootStolen(this.totalLootStolen)
                .itemsPlanted(this.itemsPlanted)
                // Crowd management state
                .crowdDensity(this.crowdDensity)
                .crowdDCPerLevel(this.crowdDCPerLevel > 0 ? this.crowdDCPerLevel : 1)
                .distractionLevel(this.distractionLevel)
                .distractionDCPerLevel(this.distractionDCPerLevel > 0 ? this.distractionDCPerLevel : 2)
                .crowdHostilityLevel(this.crowdHostilityLevel)
                .crowdAwareness(this.crowdAwareness)
                .presentNpcs(this.presentNpcs)
                // Time limit state
                .timeLimit(this.timeLimit)
                .currentRound(this.currentRound)
                .timeBonus(this.timeBonus)
                // Patrol state
                .patrolRotationInterval(this.patrolRotationInterval)
                .roundsUntilRotation(this.roundsUntilRotation)
                .patrolAlertBonus(this.patrolAlertBonus)
                .patrolDCPerLevel(this.patrolDCPerLevel > 0 ? this.patrolDCPerLevel : 1)
                .timePressureDCBonus(this.timePressureDCBonus > 0 ? this.timePressureDCBonus : 2)
                .patrolsData(this.patrolsData)
                .activePatrolPositions(this.activePatrolPositions);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }

    public StealthMiniGame mapToEntity() {
        return mapToEntity(true);
    }
}

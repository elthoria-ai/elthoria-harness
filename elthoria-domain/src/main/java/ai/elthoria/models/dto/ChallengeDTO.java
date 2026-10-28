package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.Challenge;
import ai.elthoria.models.ChallengeType;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ChallengeDTO {
    private Long id;
    private ChallengeType challengeType;
    private int dc;
    private boolean completed;
    private int orderIndex;
    private String notes;

    // NPC/Entity reference (optional - for challenges based on combat NPCs)
    private String entityId;
    private String entityName;
    private Integer entityPerception;

    // Pickpocket-specific fields
    private Integer lootValue;
    private String lootDescription;
    private Integer itemDC; // Additional DC for this specific item (0 = use target DC only)
    private boolean lootAcquired;
    private String itemToPlant;
    private boolean itemPlanted;

    // Crowd management fields
    private Integer crowdSize;
    private Integer crowdHostility;
    private boolean distractionCreated;
    private Integer distractionDuration;
    private boolean crowdIncited;

    // Patrol fields
    private String patrolId;
    private Integer patrolRoutePosition;
    private Integer roundsUntilPatrolArrives;
    private Integer patrolWindowDuration;
    private boolean requiresTiming;

    public Challenge mapToEntity(boolean includeIds) {
        Challenge.ChallengeBuilder builder = Challenge.builder()
                .challengeType(this.challengeType)
                .dc(this.dc)
                .completed(this.completed)
                .orderIndex(this.orderIndex)
                .notes(this.notes)
                .entityId(this.entityId)
                .entityName(this.entityName)
                .entityPerception(this.entityPerception)
                // Pickpocket fields
                .lootValue(this.lootValue)
                .lootDescription(this.lootDescription)
                .itemDC(this.itemDC != null ? this.itemDC : 0)
                .lootAcquired(this.lootAcquired)
                .itemToPlant(this.itemToPlant)
                .itemPlanted(this.itemPlanted)
                // Crowd management fields
                .crowdSize(this.crowdSize)
                .crowdHostility(this.crowdHostility)
                .distractionCreated(this.distractionCreated)
                .distractionDuration(this.distractionDuration)
                .crowdIncited(this.crowdIncited)
                // Patrol fields
                .patrolId(this.patrolId)
                .patrolRoutePosition(this.patrolRoutePosition)
                .roundsUntilPatrolArrives(this.roundsUntilPatrolArrives)
                .patrolWindowDuration(this.patrolWindowDuration)
                .requiresTiming(this.requiresTiming);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }

    public Challenge mapToEntity() {
        return mapToEntity(true);
    }
}

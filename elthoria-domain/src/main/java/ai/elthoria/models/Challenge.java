package ai.elthoria.models;

import ai.elthoria.models.dto.ChallengeDTO;
import lombok.*;

import javax.persistence.*;
import java.io.Serializable;

/**
 * Represents a challenge in the stealth mini-game
 */
@Entity
@Table(name = "challenges")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Challenge implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ChallengeType challengeType;

    @Column(nullable = false)
    private int dc; // The actual DC for this challenge (base + dice roll)

    @Column(nullable = false)
    private boolean completed;

    @Column(nullable = false)
    private int orderIndex; // Position in the sequence of challenges

    @ManyToOne
    @JoinColumn(name = "stealth_game_id")
    private StealthMiniGame stealthGame;

    @Column(length = 1000)
    private String notes; // Optional notes about how the challenge was overcome

    // NPC/Entity reference (optional - for challenges based on combat NPCs)
    @Column(name = "entity_id")
    private String entityId; // Grid entity ID

    @Column(name = "entity_name")
    private String entityName; // Name of the NPC/entity

    @Column(name = "entity_perception")
    private Integer entityPerception; // Perception bonus of the NPC (for guard challenges)

    // Pickpocket-specific fields
    @Column(name = "loot_value")
    private Integer lootValue; // Value of potential loot in gold pieces

    @Column(name = "loot_description", length = 500)
    private String lootDescription; // Description of what can be stolen

    @Column(name = "item_dc")
    @Builder.Default
    private Integer itemDC = 0; // Additional DC for this specific item (0 = use target DC only)

    @Column(name = "loot_acquired")
    private boolean lootAcquired; // Whether the loot was successfully stolen

    @Column(name = "item_to_plant", length = 500)
    private String itemToPlant; // For PLANT_ITEM challenges - what to plant

    @Column(name = "item_planted")
    private boolean itemPlanted; // Whether the item was successfully planted

    // Crowd management fields
    @Column(name = "crowd_size")
    private Integer crowdSize; // Number of people in the crowd (affects DC)

    @Column(name = "crowd_hostility")
    private Integer crowdHostility; // -2 to +2: hostile to friendly (affects DC)

    @Column(name = "distraction_created")
    private boolean distractionCreated; // Whether a distraction was created

    @Column(name = "distraction_duration")
    private Integer distractionDuration; // Number of rounds the distraction lasts

    @Column(name = "crowd_incited")
    private boolean crowdIncited; // Whether the crowd was incited

    // Patrol-specific fields
    @Column(name = "patrol_id")
    private String patrolId; // ID of the patrol this challenge relates to

    @Column(name = "patrol_route_position")
    private Integer patrolRoutePosition; // Current position in patrol route

    @Column(name = "rounds_until_patrol_arrives")
    private Integer roundsUntilPatrolArrives; // Countdown until patrol reaches this area

    @Column(name = "patrol_window_duration")
    private Integer patrolWindowDuration; // How many rounds the window lasts

    @Column(name = "requires_timing")
    @Builder.Default
    private boolean requiresTiming = false; // Whether this challenge has timing requirements

    public ChallengeDTO mapToDTO() {
        return mapToDTO(true);
    }

    public ChallengeDTO mapToDTO(boolean includeIds) {
        ChallengeDTO.ChallengeDTOBuilder builder = ChallengeDTO.builder()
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
                .itemDC(this.itemDC)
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
}

package ai.elthoria.models;

import ai.elthoria.models.dto.StealthMiniGameDTO;
import lombok.*;

import javax.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Represents a stealth mini-game session
 */
@Entity
@Table(name = "stealth_mini_games")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StealthMiniGame implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "character_id", nullable = false)
    private RPGCharacter character;

    @Column(nullable = false, length = 1000)
    private String objective;

    @Column(nullable = false)
    @Builder.Default
    private int alertLevel = 0;

    @Column(nullable = false)
    @Builder.Default
    private int maxAlertLevel = 5;

    @Column(nullable = false)
    @Builder.Default
    private int currentChallengeIndex = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private GameStatus status = GameStatus.IN_PROGRESS;

    @Enumerated(EnumType.STRING)
    @Column(name = "game_mode", nullable = false)
    @Builder.Default
    private StealthGameMode gameMode = StealthGameMode.STANDARD;

    @OneToMany(mappedBy = "stealthGame", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("orderIndex ASC")
    @Builder.Default
    private List<Challenge> challenges = new ArrayList<>();

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(length = 5000)
    private String gameLog; // Log of all actions taken during the game

    // Pickpocket-specific game state
    @Column(name = "total_loot_value")
    @Builder.Default
    private int totalLootValue = 0; // Total value of stolen items

    @Column(name = "total_loot_stolen")
    @Builder.Default
    private int totalLootStolen = 0; // Number of successful pickpockets

    @Column(name = "items_planted")
    @Builder.Default
    private int itemsPlanted = 0; // Number of items successfully planted

    // Crowd management state
    @Column(name = "crowd_density")
    @Builder.Default
    private int crowdDensity = 0; // 0=none, 1=sparse, 2=moderate, 3=dense, 4=packed

    @Column(name = "crowd_dc_per_level")
    @Builder.Default
    private int crowdDCPerLevel = 1; // DC modifier per crowd density level (default: +1)

    @Column(name = "distraction_level")
    @Builder.Default
    private int distractionLevel = 0; // Current overall distraction (lowers DCs)

    @Column(name = "distraction_dc_per_level")
    @Builder.Default
    private int distractionDCPerLevel = 2; // DC reduction per distraction level (default: -2)

    @Column(name = "crowd_hostility_level")
    @Builder.Default
    private int crowdHostilityLevel = 0; // -2 to +2: affects future checks

    @Column(name = "crowd_awareness")
    @Builder.Default
    private int crowdAwareness = 0; // How aware the crowd is of suspicious activity

    // NPCs present in the scene (stored as JSON array of names/IDs)
    @Column(name = "present_npcs", length = 2000)
    private String presentNpcs; // JSON array of NPC data

    // Time limit mechanics
    @Column(name = "time_limit")
    @Builder.Default
    private int timeLimit = 0; // Total rounds allowed (0 = no limit)

    @Column(name = "current_round")
    @Builder.Default
    private int currentRound = 1; // Current round number

    @Column(name = "time_bonus")
    @Builder.Default
    private int timeBonus = 0; // Bonus/penalty to remaining time

    // Patrol mechanics
    @Column(name = "patrol_rotation_interval")
    @Builder.Default
    private int patrolRotationInterval = 3; // Rounds until patrols rotate

    @Column(name = "rounds_until_rotation")
    @Builder.Default
    private int roundsUntilRotation = 3; // Countdown to next rotation

    @Column(name = "patrol_alert_bonus")
    @Builder.Default
    private int patrolAlertBonus = 0; // Cumulative bonus to patrol awareness

    @Column(name = "patrol_dc_per_level")
    @Builder.Default
    private int patrolDCPerLevel = 1; // DC modifier per patrol alert level (default: +1)

    @Column(name = "time_pressure_dc_bonus")
    @Builder.Default
    private int timePressureDCBonus = 2; // DC bonus when low on time (default: +2)

    @Column(name = "patrols_data", length = 3000)
    private String patrolsData; // JSON array of patrol configurations

    @Column(name = "active_patrol_positions", length = 1000)
    private String activePatrolPositions; // JSON array of current patrol positions

    /**
     * Add a new challenge to the game
     */
    public void addChallenge(Challenge challenge) {
        challenge.setStealthGame(this);
        challenge.setOrderIndex(challenges.size());
        challenges.add(challenge);
    }

    /**
     * Get the current challenge
     */
    public Challenge getCurrentChallenge() {
        if (currentChallengeIndex < challenges.size()) {
            return challenges.get(currentChallengeIndex);
        }
        return null;
    }

    /**
     * Move to the next challenge
     */
    public void advanceChallenge() {
        if (currentChallengeIndex < challenges.size() - 1) {
            currentChallengeIndex++;
        }
    }

    /**
     * Increase alert level and check if game should end
     */
    public void increaseAlertLevel(int amount) {
        this.alertLevel += amount;
        if (this.alertLevel >= this.maxAlertLevel) {
            this.status = GameStatus.DETECTED;
            this.completedAt = LocalDateTime.now();
        }
    }

    /**
     * Mark the current challenge as completed and advance
     */
    public void completeCurrentChallenge() {
        Challenge current = getCurrentChallenge();
        if (current != null) {
            current.setCompleted(true);
            advanceChallenge();

            // Check if all challenges are completed
            if (currentChallengeIndex >= challenges.size()) {
                this.status = GameStatus.SUCCESS;
                this.completedAt = LocalDateTime.now();
            }
        }
    }

    /**
     * Append to the game log
     */
    public void appendLog(String message) {
        if (this.gameLog == null) {
            this.gameLog = "";
        }
        this.gameLog += LocalDateTime.now() + ": " + message + "\n";
    }

    public StealthMiniGameDTO mapToDTO() {
        return mapToDTO(true);
    }

    public StealthMiniGameDTO mapToDTO(boolean includeIds) {
        StealthMiniGameDTO.StealthMiniGameDTOBuilder builder = StealthMiniGameDTO.builder()
                .objective(this.objective)
                .alertLevel(this.alertLevel)
                .maxAlertLevel(this.maxAlertLevel)
                .currentChallengeIndex(this.currentChallengeIndex)
                .status(this.status)
                .gameMode(this.gameMode)
                .challenges(this.challenges != null ?
                        this.challenges.stream()
                                .map(c -> c.mapToDTO(includeIds))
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
                .crowdDCPerLevel(this.crowdDCPerLevel)
                .distractionLevel(this.distractionLevel)
                .distractionDCPerLevel(this.distractionDCPerLevel)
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
                .patrolDCPerLevel(this.patrolDCPerLevel)
                .timePressureDCBonus(this.timePressureDCBonus)
                .patrolsData(this.patrolsData)
                .activePatrolPositions(this.activePatrolPositions);

        if (includeIds) {
            builder.id(this.id);
            builder.characterId(this.character != null ? this.character.getId() : null);
        }

        return builder.build();
    }

    /**
     * Add distraction effect (lowers DCs temporarily)
     */
    public void addDistraction(int amount) {
        this.distractionLevel = Math.min(5, this.distractionLevel + amount);
    }

    /**
     * Reduce distraction (each round it naturally fades)
     */
    public void fadeDistraction() {
        if (this.distractionLevel > 0) {
            this.distractionLevel--;
        }
    }

    /**
     * Increase crowd awareness of suspicious activity
     */
    public void increaseCrowdAwareness(int amount) {
        this.crowdAwareness = Math.min(10, this.crowdAwareness + amount);
        // High awareness increases alert level
        if (this.crowdAwareness >= 8) {
            increaseAlertLevel(1);
        }
    }

    /**
     * Record a successful pickpocket
     */
    public void recordPickpocket(int value) {
        this.totalLootStolen++;
        this.totalLootValue += value;
    }

    /**
     * Record a successfully planted item
     */
    public void recordPlantedItem() {
        this.itemsPlanted++;
    }

    /**
     * Get DC modifier based on current crowd state
     * Uses custom crowdDCPerLevel and distractionDCPerLevel values
     */
    public int getCrowdDCModifier() {
        int modifier = 0;
        // Crowd density increases DC (uses custom modifier)
        modifier += this.crowdDensity * this.crowdDCPerLevel;
        // Distraction lowers DC (uses custom modifier)
        modifier -= this.distractionLevel * this.distractionDCPerLevel;
        // Crowd awareness raises DC
        modifier += this.crowdAwareness;
        // Hostility affects DC
        modifier -= this.crowdHostilityLevel; // Friendly crowd = lower DC
        return modifier;
    }

    // ========================================
    // TIME LIMIT METHODS
    // ========================================

    /**
     * Advance to the next round
     * @return true if time has run out
     */
    public boolean advanceRound() {
        this.currentRound++;

        // Handle patrol rotation countdown
        this.roundsUntilRotation--;
        if (this.roundsUntilRotation <= 0) {
            rotatePatrols();
            this.roundsUntilRotation = this.patrolRotationInterval;
        }

        // Fade distraction each round
        fadeDistraction();

        // Check time limit
        if (this.timeLimit > 0 && this.currentRound > this.timeLimit + this.timeBonus) {
            this.status = GameStatus.DETECTED;
            this.completedAt = LocalDateTime.now();
            appendLog("Time ran out! Mission failed.");
            return true;
        }
        return false;
    }

    /**
     * Get remaining rounds before time runs out
     */
    public int getRemainingRounds() {
        if (this.timeLimit <= 0) return -1; // No limit
        return Math.max(0, (this.timeLimit + this.timeBonus) - this.currentRound + 1);
    }

    /**
     * Add bonus time (can be negative for penalty)
     */
    public void addTimeBonus(int rounds) {
        this.timeBonus += rounds;
    }

    /**
     * Check if running low on time (last 3 rounds)
     */
    public boolean isLowOnTime() {
        int remaining = getRemainingRounds();
        return remaining >= 0 && remaining <= 3;
    }

    // ========================================
    // PATROL METHODS
    // ========================================

    /**
     * Rotate all patrols to their next position
     * Increases patrol alert bonus (patrols become more vigilant)
     */
    public void rotatePatrols() {
        this.patrolAlertBonus = Math.min(5, this.patrolAlertBonus + 1);
        appendLog("Patrols rotated to new positions. Alert level increased.");
    }

    /**
     * Get DC modifier from patrol state
     * Uses custom patrolDCPerLevel value
     */
    public int getPatrolDCModifier() {
        return this.patrolAlertBonus * this.patrolDCPerLevel;
    }

    /**
     * Get combined DC modifier from all sources
     * Uses custom timePressureDCBonus value for time pressure
     */
    public int getTotalDCModifier() {
        int modifier = 0;
        modifier += getCrowdDCModifier();
        modifier += getPatrolDCModifier();
        // Time pressure increases DC in final rounds (uses custom modifier)
        if (isLowOnTime()) {
            modifier += this.timePressureDCBonus;
        }
        return modifier;
    }

    /**
     * Reset patrol alert when a distraction is created
     */
    public void distractPatrols() {
        this.patrolAlertBonus = Math.max(0, this.patrolAlertBonus - 2);
        this.roundsUntilRotation = this.patrolRotationInterval; // Reset rotation timer
        appendLog("Patrols distracted. Alert bonus reduced.");
    }

    /**
     * Check if patrol rotation is imminent (next round)
     */
    public boolean isPatrolRotationImminent() {
        return this.roundsUntilRotation == 1;
    }
}

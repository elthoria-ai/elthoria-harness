package ai.elthoria.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a combat session that can be saved and resumed.
 * Each session contains a snapshot of entities in the Info View tab
 * of the combat-manager-mini component.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "combat_session")
public class CombatSession {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 2000)
    private String description;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "current_round")
    @Builder.Default
    private Integer currentRound = 1;

    @Column(name = "current_turn")
    @Builder.Default
    private Integer currentTurn = 0;

    @ManyToOne
    @JoinColumn(name = "game_id")
    private Game game;

    @OneToMany(mappedBy = "combatSession", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonIgnore
    @Builder.Default
    @OrderBy("orderIndex ASC")
    private List<CombatSessionEntity> entities = new ArrayList<>();

    /**
     * Update the timestamp when session is modified
     */
    public void markUpdated() {
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Add an entity to this session
     */
    public void addEntity(CombatSessionEntity entity) {
        entities.add(entity);
        entity.setCombatSession(this);
        markUpdated();
    }

    /**
     * Remove an entity from this session
     */
    public void removeEntity(CombatSessionEntity entity) {
        entities.remove(entity);
        entity.setCombatSession(null);
        markUpdated();
    }

    /**
     * Clear all entities from this session
     */
    public void clearEntities() {
        for (CombatSessionEntity entity : new ArrayList<>(entities)) {
            removeEntity(entity);
        }
    }
}

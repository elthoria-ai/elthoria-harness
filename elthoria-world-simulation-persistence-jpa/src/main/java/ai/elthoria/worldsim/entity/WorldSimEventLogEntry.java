package ai.elthoria.worldsim.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Index;
import javax.persistence.Lob;
import javax.persistence.Table;
import java.time.LocalDateTime;

/**
 * One durable line in a world's event log: something reached the world, or the world did
 * something to itself.
 *
 * <p>The STOMP pushes on {@code /topic/world-sim/events} are for whoever happens to be
 * watching. This is for whoever wasn't. With the clock running, weeks turn while the table
 * is empty, and "what happened while we were away" has to survive a page reload, a restart,
 * and a week off.
 *
 * <p>Written on the way past — recording a line must never be what stops a world event
 * from being applied.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "world_sim_event_log", indexes = {
        @Index(name = "idx_wsel_simulation", columnList = "simulation_id, id"),
        @Index(name = "idx_wsel_game", columnList = "game_id, id")
})
public class WorldSimEventLogEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "simulation_id", nullable = false)
    private Long simulationId;

    @Column(name = "game_id")
    private Long gameId;

    /** Sim week the line belongs to — not wall-clock time; the world keeps its own calendar. */
    @Column(name = "week")
    private int week;

    /** NPC_DEATH, PARTY_MEMBER_DEATH, WEEK_ADVANCED, AUTO_ADVANCE_FAILED, LORE_APPLIED, … */
    @Column(name = "type", length = 64)
    private String type;

    /** Where it came from: COMBAT, API, GM, SIM, SCHEDULER. */
    @Column(name = "source", length = 32)
    private String source;

    @Column(name = "severity")
    private double severity;

    /** One human-readable line — this is what a catch-up reader actually reads. */
    @Column(name = "summary", length = 1024)
    private String summary;

    /** Whether the local truth of the event was written into the world at once. */
    @Column(name = "applied")
    private boolean applied;

    @Column(name = "npc_id")
    private Long npcId;

    @Column(name = "character_id")
    private Long characterId;

    @Column(name = "location_ref", length = 255)
    private String locationRef;

    /** Everything else the push carried, verbatim, for surfaces that want the detail. */
    @Lob
    @Column(name = "details_json", columnDefinition = "CLOB")
    private String detailsJson;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}

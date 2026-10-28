package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

/**
 * Stores a serialized snapshot of a Race within a RulesSnapshot.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "snapshot_race", indexes = {
    @Index(name = "idx_snapshot_race_name", columnList = "snapshot_id,race_name")
})
public class SnapshotRace {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "snapshot_id", nullable = false)
    private RulesSnapshot snapshot;

    @Column(name = "race_data", columnDefinition = "TEXT", nullable = false)
    private String raceData; // JSON serialized Race

    @Column(name = "original_race_id")
    private Long originalRaceId;

    @Column(name = "race_name")
    private String raceName;
}

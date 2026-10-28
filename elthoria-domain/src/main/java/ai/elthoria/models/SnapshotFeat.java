package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

/**
 * Stores a serialized snapshot of a Feat within a RulesSnapshot.
 * Uses JSON to preserve the complete feat data as it existed at snapshot time.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "snapshot_feat", indexes = {
    @Index(name = "idx_snapshot_feat_name", columnList = "snapshot_id,feat_name")
})
public class SnapshotFeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "snapshot_id", nullable = false)
    private RulesSnapshot snapshot;

    @Column(name = "feat_data", columnDefinition = "TEXT", nullable = false)
    private String featData; // JSON serialized Feat

    @Column(name = "original_feat_id")
    private Long originalFeatId; // Reference to live feat if exists

    @Column(name = "feat_name")
    private String featName; // Denormalized for querying
}

package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

/**
 * Stores a serialized snapshot of an RPGClass within a RulesSnapshot.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "snapshot_class", indexes = {
    @Index(name = "idx_snapshot_class_name", columnList = "snapshot_id,class_name")
})
public class SnapshotClass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "snapshot_id", nullable = false)
    private RulesSnapshot snapshot;

    @Column(name = "class_data", columnDefinition = "TEXT", nullable = false)
    private String classData; // JSON serialized RPGClass

    @Column(name = "original_class_id")
    private Long originalClassId;

    @Column(name = "class_name")
    private String className;
}

package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

/**
 * Stores a serialized snapshot of an Item within a RulesSnapshot.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "snapshot_item", indexes = {
    @Index(name = "idx_snapshot_item_name", columnList = "snapshot_id,item_name")
})
public class SnapshotItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "snapshot_id", nullable = false)
    private RulesSnapshot snapshot;

    @Column(name = "item_data", columnDefinition = "TEXT", nullable = false)
    private String itemData; // JSON serialized Item

    @Column(name = "original_item_id")
    private Long originalItemId;

    @Column(name = "item_name")
    private String itemName;

    @Column(name = "item_type")
    private String itemType; // weapon, armor, accessory, etc.
}

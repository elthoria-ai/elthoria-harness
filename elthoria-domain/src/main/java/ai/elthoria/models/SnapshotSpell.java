package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

/**
 * Stores a serialized snapshot of a Spell within a RulesSnapshot.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "snapshot_spell", indexes = {
    @Index(name = "idx_snapshot_spell_name", columnList = "snapshot_id,spell_name")
})
public class SnapshotSpell {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "snapshot_id", nullable = false)
    private RulesSnapshot snapshot;

    @Column(name = "spell_data", columnDefinition = "TEXT", nullable = false)
    private String spellData; // JSON serialized Spell

    @Column(name = "original_spell_id")
    private Long originalSpellId;

    @Column(name = "spell_name")
    private String spellName;
}

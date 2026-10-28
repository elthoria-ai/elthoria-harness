package ai.elthoria.models;

import com.fasterxml.jackson.annotation.JsonBackReference;
import lombok.*;

import javax.persistence.*;

/**
 * Represents a single buff entry within a buff loadout.
 * This is a join table entity linking BuffLoadout to Buff with ordering.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "buff_loadout_entries")
@EqualsAndHashCode(exclude = {"loadout"})
public class BuffLoadoutEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loadout_id", nullable = false)
    @JsonBackReference("loadout-entries")
    private BuffLoadout loadout;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "buff_id", nullable = false)
    private Buff buff;

    @Column(name = "sort_order")
    @Builder.Default
    private int sortOrder = 0;

    @Override
    public String toString() {
        return "BuffLoadoutEntry{" +
                "id=" + id +
                ", buffId=" + (buff != null ? buff.getId() : null) +
                ", buffName=" + (buff != null ? buff.getName() : null) +
                ", sortOrder=" + sortOrder +
                '}';
    }
}

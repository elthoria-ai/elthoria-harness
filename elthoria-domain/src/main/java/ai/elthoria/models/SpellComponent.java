package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import javax.persistence.*;
import java.util.Objects;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "spell_components")
public class SpellComponent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Enumerated(EnumType.STRING)
    @Column()
    private ComponentType type;

    @Column(columnDefinition = "TEXT")
    private String details;

    private boolean consumed;

    private Integer cost;

    @ManyToOne(fetch = FetchType.LAZY)
    private Spell spell;

    @Override
    public String toString() {
        return "SpellComponent{" +
                "id=" + id +
                ", type=" + type +
                ", details='" + details + '\'' +
                ", consumed=" + consumed +
                ", cost=" + cost +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SpellComponent that = (SpellComponent) o;
        return id == that.id && consumed == that.consumed && type == that.type && Objects.equals(details, that.details) && Objects.equals(cost, that.cost);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, type, details, consumed, cost);
    }
}
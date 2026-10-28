package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import javax.persistence.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "spell_effects")
public class SpellEffect {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column()
    private String type;

    @Column(columnDefinition = "TEXT")
    private String description;

    private int duration;

    @Column(columnDefinition = "TEXT")
    private String condition;

    @ManyToOne(fetch = FetchType.LAZY)
    private Spell spell;
}
package ai.elthoria.models;

import ai.elthoria.models.dto.SpellLevelDTO;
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
@Table(name = "spell_levels")
public class SpellLevel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "spell_id")
    private Spell spell;

    @ManyToOne(fetch = FetchType.EAGER)  // Changed to EAGER to ensure class is always loaded
    @JoinColumn(name = "class_id")
    private RPGClass rpgClass;

    private int level;

    public SpellLevelDTO mapToDTO(boolean includeIds) {
        return SpellLevelDTO.builder()
                .id(includeIds ? this.id : 0)
                .className(this.rpgClass != null ? this.rpgClass.getName() : null)
                .level(this.level)
                .build();
    }
}
package ai.elthoria.models;

import ai.elthoria.models.dto.SpellsPerDayDTO;
import lombok.*;

import javax.persistence.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@EqualsAndHashCode(exclude = "spellBook")
@ToString(exclude = "spellBook")
public class SpellsPerDay {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    private int spellLevel;
    private int spellsPerDay;

    // Parent SpellBook owns the lifecycle; avoid cascading back to prevent circular saves
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "spellbook_id")
    private SpellBook spellBook;

    public SpellsPerDayDTO mapToDTO() {
        return mapToDTO(true);
    }

    public SpellsPerDayDTO mapToDTO(boolean includeIds) {
        SpellsPerDayDTO.SpellsPerDayDTOBuilder builder = SpellsPerDayDTO.builder()
                .spellLevel(this.spellLevel)
                .spellsPerDay(this.spellsPerDay);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}

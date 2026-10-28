package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import ai.elthoria.models.SpellsPerDay;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@EqualsAndHashCode(exclude = "spellBook")
@ToString(exclude = "spellBook")
public class SpellsPerDayDTO {
    private long id;
    private int spellLevel;
    private int spellsPerDay;
    @JsonBackReference("spells-per-day-spellbook")
    private SpellBookDTO spellBook;

    public SpellsPerDay mapToEntity() {
        return mapToEntity(true);
    }

    public SpellsPerDay mapToEntity(boolean includeIds) {
        return SpellsPerDay.builder()
                .id(includeIds ? this.id : 0)
                .spellLevel(this.spellLevel)
                .spellsPerDay(this.spellsPerDay)
                .build();
    }
}
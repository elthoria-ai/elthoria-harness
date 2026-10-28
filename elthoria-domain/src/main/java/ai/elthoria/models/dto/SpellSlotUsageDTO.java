package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import ai.elthoria.models.SpellSlotUsage;

import java.util.Map;
import java.util.HashMap;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@EqualsAndHashCode(exclude = {"spellbook","character"})
public class SpellSlotUsageDTO {
    private long id;
    @JsonBackReference("spell-book-slot-usage")
    private SpellBookDTO spellBook;
    @JsonBackReference("character-spell-slot-usage")
    private RPGCharacterDTO character;
    private Map<Integer, Integer> usedSlots = new HashMap<>();


    public SpellSlotUsage mapToEntity() {
        return mapToEntity(true);
    }

    public SpellSlotUsage mapToEntity(boolean includeIds) {
        return SpellSlotUsage.builder()
                .id(includeIds ? this.id : 0)
                .usedSlots(this.usedSlots)
                .build();
    }
}
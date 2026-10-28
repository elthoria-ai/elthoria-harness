package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonBackReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import ai.elthoria.models.CharacterSpell;
import ai.elthoria.models.RPGCharacter;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@EqualsAndHashCode(exclude = {"character", "characterClass"})
public class CharacterSpellDTO {
    private long id;
    private SpellDTO spell;
    @JsonBackReference("character-class")
    @ToString.Exclude
    private CharacterClassDTO characterClass;
    private int slotLevel;
    private boolean prepared;
    private boolean used;
    @JsonBackReference("character-spell")
    @ToString.Exclude
    private RPGCharacterDTO character;

    public CharacterSpell mapToEntity(boolean includeIds) {
        CharacterSpell.CharacterSpellBuilder builder = CharacterSpell.builder()
                .spell(this.spell != null ? this.spell.mapToEntity(includeIds) : null)
                .characterClass(this.characterClass != null ? this.characterClass.mapToEntity(includeIds) : null)
                .slotLevel(this.slotLevel)
                .prepared(this.prepared)
                .used(this.used);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}

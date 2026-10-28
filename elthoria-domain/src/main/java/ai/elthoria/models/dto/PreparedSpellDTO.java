package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.PreparedSpell;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PreparedSpellDTO {
    private long id;
    @JsonBackReference("character-prepared-spell")
    private RPGCharacterDTO character;
    @JsonBackReference("spellbook-prepared-spell")
    private SpellBookDTO spellBook;
    private SpellDTO spell;
    private boolean prepared;
    
    // Number of copies of this spell prepared (for prepared casters)
    @Builder.Default
    private int copies = 1;
    
    // Number of times this prepared spell has been cast (for prepared casters)
    @Builder.Default
    private int usedCopies = 0;

    public PreparedSpell mapToEntity() {
        return mapToEntity(true);
    }

    public PreparedSpell mapToEntity(boolean includeIds) {
        return PreparedSpell.builder()
                .id(includeIds ? this.id : 0)
                .character(this.character != null ? this.character.mapToEntity(includeIds) : null)
                .spellBook(this.spellBook != null ? this.spellBook.mapToEntity(includeIds) : null)
                .spell(this.spell != null ? this.spell.mapToEntity(includeIds) : null)
                .prepared(this.prepared)
                .copies(this.copies)
                .usedCopies(this.usedCopies)
                .build();
    }
}
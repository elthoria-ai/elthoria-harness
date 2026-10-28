package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.*;
import ai.elthoria.models.CharacterClass;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@EqualsAndHashCode(exclude = {"character", "spellbook"})
public class CharacterClassDTO {
    private long id;
    private RPGClassDTO rpgClass;
    private int level;
    private boolean favoredClass;
    private int favoredClassSkillPoints;
    @JsonBackReference("character-class")
    private RPGCharacterDTO character;
    private List<SpellDTO> knownSpells;
    private Map<Integer, Integer> spellSlotsUsed;
    private Set<Long> preparedSpellsUsed;
    @JsonManagedReference("spellbook-class")
    private SpellBookDTO spellbook;
    public CharacterClass mapToEntity() {
        return mapToEntity(true);
    }

    public CharacterClass mapToEntity(boolean includeIds) {
        CharacterClass result = CharacterClass.builder()
                .id(includeIds ? this.id : 0)
                .rpgClass(this.rpgClass != null ? this.rpgClass.mapToEntity(includeIds) : null)
                .level(this.level)
                .spellBook(this.spellbook != null ? this.spellbook.mapToEntity(includeIds) : null)
                .spellSlotsUsed(this.spellSlotsUsed != null ?
                        new java.util.HashMap<>(this.spellSlotsUsed) :
                        new java.util.HashMap<>())
                .preparedSpellsUsed(this.preparedSpellsUsed != null ?
                        new HashSet<>(this.preparedSpellsUsed) :
                        new HashSet<>())
                .build();

        // Set up the back-reference from SpellBook to CharacterClass
        if (result.getSpellBook() != null) {
            result.getSpellBook().setCharacterClass(result);
        }

        return result;
    }
}
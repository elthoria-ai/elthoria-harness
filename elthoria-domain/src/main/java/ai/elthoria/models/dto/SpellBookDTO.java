package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.SpellBook;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.CharacterClass;

import java.util.*;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SpellBookDTO {
    private long id;
    @JsonManagedReference("spell-spellbook")
    private List<SpellDTO> spells;
    @JsonManagedReference("spells-per-day-spellbook")
    private Set<SpellsPerDayDTO> spellsPerDay;
    private String name;
    @JsonBackReference("character-spellbook")
    private RPGCharacterDTO owner;
    @JsonBackReference("spellbook-class")
    private CharacterClassDTO characterClass;
    // Lightweight identifiers to avoid losing relationship context in JSON responses
    private Long ownerId;
    private Long characterClassId;

    public SpellBook mapToEntity() {
        return mapToEntity(true);
    }

    public SpellBook mapToEntity(boolean includeIds) {
        SpellBook ret =  SpellBook.builder()
                .id(includeIds ? this.id : 0)
                .name(this.name)
                .spells(this.spells != null ?
                        this.spells.stream()
                                .map(spell -> spell.mapToEntity(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>())
                .spellsPerDay(this.spellsPerDay != null ?
                        this.spellsPerDay.stream()
                                .map(spd -> spd.mapToEntity(includeIds))
                                .collect(Collectors.toSet()) :
                        new LinkedHashSet<>())
                .build();

        // Preserve relationship links using IDs only to avoid circular references
        // The parent (RPGCharacter) will set up the actual relationship after mapping
        if (this.ownerId != null) {
            ret.setOwner(RPGCharacter.builder().id(this.ownerId).build());
        }

        // DON'T call characterClass.mapToEntity() - it causes infinite recursion
        // CharacterClass -> SpellBook -> CharacterClass -> ...
        // Just use the ID - the parent CharacterClass will set the relationship
        if (this.characterClassId != null) {
            ret.setCharacterClass(CharacterClass.builder().id(this.characterClassId).build());
        }

        ret.updateReferences();
        return ret;
    }

    public void updateReferences() {
        if (this.spellsPerDay != null) {
            for (SpellsPerDayDTO spd : this.spellsPerDay) {
                spd.setSpellBook(this);
            }
        }
    }
}

package ai.elthoria.models;

import ai.elthoria.models.dto.CharacterSpellDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.Objects;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Builder
@Table(name = "character_spell")
public class CharacterSpell {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne()
    @JoinColumn(name = "character_id")
    private RPGCharacter character;

    @ManyToOne()
    @JoinColumn(name = "spell_id")
    private Spell spell;

    @ManyToOne()
    @JoinColumn(name = "character_class_id")
    private CharacterClass characterClass;

    private boolean prepared;
    private boolean used;
    private int slotLevel; // For heightened spells or different slot usage



    public CharacterSpellDTO mapToDTO() {
        return mapToDTO(true);
    }

    public CharacterSpellDTO mapToDTO(boolean includeIds) {
        CharacterSpellDTO.CharacterSpellDTOBuilder builder = CharacterSpellDTO.builder()
                .spell(this.spell != null ? this.spell.mapToDTO(includeIds) : null)
                .characterClass(this.characterClass != null ? this.characterClass.mapToDTO(includeIds) : null)
                .prepared(this.prepared)
                .used(this.used)
                .slotLevel(this.slotLevel);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CharacterSpell that = (CharacterSpell) o;
        return id == that.id && 
               prepared == that.prepared && 
               used == that.used && 
               slotLevel == that.slotLevel && 
               Objects.equals(spell, that.spell) && 
               Objects.equals(characterClass, that.characterClass);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, spell, characterClass, prepared, used, slotLevel);
    }

    public void markUsed() {
        this.used = true;
    }

    public void resetUsage() {
        this.used = false;
    }

    public void prepare() {
        if (characterClass.getRpgClass().getCasterType() != CasterType.PREPARED) {
            throw new IllegalStateException("This class does not prepare spells");
        }
        this.prepared = true;
    }

    public void unprepare() {
        this.prepared = false;
        this.used = false;
    }
}

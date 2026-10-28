package ai.elthoria.models;

import ai.elthoria.models.dto.CharacterClassDTO;
import com.fasterxml.jackson.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Builder
@Table(name = "character_classes")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class CharacterClass {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private long id;

    @ManyToOne(cascade = {CascadeType.PERSIST,CascadeType.MERGE,CascadeType.REFRESH}, fetch = FetchType.EAGER)
    @JoinColumn(name = "character_id")
    @JsonBackReference("character-characterClasses")  // Prevent infinite recursion in JSON serialization
    private RPGCharacter character;

    @ManyToOne(cascade = {CascadeType.PERSIST,CascadeType.MERGE,CascadeType.REFRESH},fetch = FetchType.EAGER)
    @JoinColumn(name = "rpg_class_id")
    @EqualsAndHashCode.Include
    private RPGClass rpgClass;

    private int level;

    @Builder.Default
    @Column(columnDefinition = "boolean default false")
    private boolean favoredClass = false;

    // Number of levels where the player chose +1 skill point as favored class bonus
    @Builder.Default
    @Column(columnDefinition = "integer default 0")
    private int favoredClassSkillPoints = 0;

    @OneToOne(cascade = {CascadeType.PERSIST, CascadeType.MERGE}, fetch = FetchType.EAGER)
    private SpellBook spellBook = null;

    @ElementCollection
    @CollectionTable(name = "spell_slots_used", joinColumns = @JoinColumn(name = "character_class_id"))
    @MapKeyColumn(name = "spell_level")
    @Column(name = "slots_used")
    @Builder.Default
    private Map<Integer, Integer> spellSlotsUsed = new HashMap<>();

    @ElementCollection
    @CollectionTable(name = "prepared_spells_used", joinColumns = @JoinColumn(name = "character_class_id"))
    @Column(name = "spell_id")
    @Builder.Default
    private Set<Long> preparedSpellsUsed = new HashSet<>();






    public void unprepareSpell(Spell spell) {
        preparedSpellsUsed.remove(spell.getId());
    }



    public void forgetSpell(Spell spell) {
        spellBook.getSpells().remove(spell);
    }



    public void rest() {
        preparedSpellsUsed.clear();
        spellSlotsUsed.clear();
    }

    public CharacterClassDTO mapToDTO() {
        return mapToDTO(true);
    }

    public CharacterClassDTO mapToDTO(boolean includeIds) {
        CharacterClassDTO.CharacterClassDTOBuilder builder = CharacterClassDTO.builder()
                .rpgClass(this.rpgClass != null ? this.rpgClass.mapToDTO(includeIds) : null)
                .level(this.level)
                .favoredClass(this.favoredClass)
                .favoredClassSkillPoints(this.favoredClassSkillPoints)
                .spellbook(this.spellBook != null ? this.spellBook.mapToDTO(includeIds) : null)
                .spellSlotsUsed(this.spellSlotsUsed)
                .preparedSpellsUsed(this.preparedSpellsUsed);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}
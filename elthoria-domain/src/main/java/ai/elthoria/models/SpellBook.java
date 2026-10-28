package ai.elthoria.models;

import ai.elthoria.models.dto.SpellDTO;
import ai.elthoria.models.dto.SpellsPerDayDTO;
import lombok.*;
import lombok.experimental.SuperBuilder;
import ai.elthoria.models.dto.SpellBookDTO;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@EqualsAndHashCode(exclude = {"owner", "spells", "characterClass", "spellsPerDay"})
public class SpellBook {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    private String name;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "character_id")
    private RPGCharacter owner;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "spellbook_spell",
            joinColumns = @JoinColumn(name = "spellbook_id"),
            inverseJoinColumns = @JoinColumn(name = "spell_id")
    )
    @Builder.Default
    private Set<Spell> spells = new LinkedHashSet<>();

    @OneToOne(mappedBy = "spellBook", fetch = FetchType.LAZY)
    private CharacterClass characterClass;

    @OneToMany(mappedBy = "spellBook", fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<SpellsPerDay> spellsPerDay = new LinkedHashSet<>();

    /**
     * Updates this entity using data from the DTO.
     * Note: Owner and CharacterClass references are NOT updated here to prevent
     * partial object merging issues (like the Inventory deletion bug).
     * Those relationships should be managed by the Service layer fetching real entities.
     */
    public void updateFromDTO(SpellBookDTO dto) {
        if (dto.getName() != null) {
            this.name = dto.getName();
        }

        // Update Spells (Only if provided in DTO)
        if (dto.getSpells() != null) {
            this.spells.clear();
            this.spells.addAll(dto.getSpells().stream()
                    .map(SpellDTO::mapToEntity)
                    .collect(Collectors.toSet()));
        }

        // Update SpellsPerDay (Smart Merge)
        // This logic matches by Spell Level to avoid "ID: 0" Set collisions or DB constraint errors.
        if (dto.getSpellsPerDay() != null) {
            for (SpellsPerDayDTO incomingDto : dto.getSpellsPerDay()) {
                // Find existing entry by Level
                Optional<SpellsPerDay> existingMatch = this.spellsPerDay.stream()
                        .filter(s -> s.getSpellLevel() == incomingDto.getSpellLevel())
                        .findFirst();

                if (existingMatch.isPresent()) {
                    // Update in-place
                    existingMatch.get().setSpellsPerDay(incomingDto.getSpellsPerDay());
                } else {
                    // Create new and add
                    SpellsPerDay newEntity = incomingDto.mapToEntity();
                    newEntity.setSpellBook(this);
                    this.spellsPerDay.add(newEntity);
                }
            }
        }
    }

    public SpellBookDTO mapToDTO() {
        return mapToDTO(true);
    }

    public SpellBookDTO mapToDTO(boolean includeIds) {
        SpellBookDTO.SpellBookDTOBuilder builder = SpellBookDTO.builder()
                .name(this.name)
                .spells(this.spells != null ?
                        this.spells.stream()
                                .map(spell -> spell.mapToDTO(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>())
                .spellsPerDay(this.spellsPerDay != null ?
                        this.spellsPerDay.stream()
                                .map(spd -> spd.mapToDTO(includeIds))
                                .collect(Collectors.toSet()) :
                        new LinkedHashSet<>())
                .ownerId(this.owner != null ? this.owner.getId() : null)
                .characterClassId(this.characterClass != null ? this.characterClass.getId() : null);

        if (includeIds) {
            builder.id(this.id);
        }

        SpellBookDTO ret = builder.build();
        ret.updateReferences();
        return ret;
    }

    public void updateReferences() {
        if (spellsPerDay != null) {
            spellsPerDay.forEach(spd -> spd.setSpellBook(this));
        }
    }
}

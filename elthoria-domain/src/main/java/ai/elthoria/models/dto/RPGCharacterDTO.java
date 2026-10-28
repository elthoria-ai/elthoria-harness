package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonBackReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import ai.elthoria.models.Ability;
import ai.elthoria.models.CharacterSkill;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.bonusapplication.UnifiedBonusApplication;
import ai.elthoria.models.items.InventoryItem;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@EqualsAndHashCode(exclude = {"characterGroup", "characterClasses", "characterSpells"})
public class RPGCharacterDTO {
    private long id;
    private String name;
    private String description;
    private int xp;
    private RaceDTO race;

    // Additional fields for character import/listing
    private Long gameId;
    private String gameName;
    private String raceName;
    @Builder.Default
    private List<String> classNames = new ArrayList<>();
    private boolean useDoubleWeaponsAsDual;
    @JsonManagedReference("character-class")
    @Builder.Default
    private Set<CharacterClassDTO> characterClasses = new HashSet<>();
    @JsonManagedReference("character-feat")
    @Builder.Default
    private Set<CharacterFeatDTO> characterFeats = new HashSet<>();
    @JsonManagedReference("character-spell")
    @Builder.Default
    private Set<CharacterSpellDTO> characterSpells = new HashSet<>();
    @JsonManagedReference("character-skill")
    @Builder.Default
    private Set<CharacterSkillDTO> characterSkills = new HashSet<>();

    @JsonManagedReference("character-buff")
    @Builder.Default
    private Set<CharacterBuffDTO> characterBuffs = new HashSet<>();
    private List<String> relationships;
    private StatBlockDTO statBlock;
    private InventoryDTO inventory;
    private String alignment;
    @JsonBackReference("character-group")
    @ToString.Exclude
    private CharacterGroupDTO characterGroup;
    @JsonManagedReference("character-spell-slot-usage")
    @Builder.Default
    private Set<SpellSlotUsageDTO> spellSlotUsages = new HashSet<>();

    @JsonManagedReference("character-spellbook")
    @Builder.Default
    private Set<SpellBookDTO> spellBooks = new HashSet<>();

    @JsonManagedReference("character-resource-pool-usage")
    @Builder.Default
    private Set<ResourcePoolUsageDTO> resourcePoolUsages = new HashSet<>();

    @JsonManagedReference("referenceCharacter")
    @ToString.Exclude
    private Set<UnifiedBonusDTO> referencingBonuses = new HashSet<>();

    public RPGCharacter mapToEntity() {
        return mapToEntity(true);
    }

    public RPGCharacter mapToEntity(boolean includeIds) {
        RPGCharacter character = RPGCharacter.builder()
                .id(includeIds ? this.id : 0)
                .name(this.name)
                .description(this.description)
                .xp(this.xp)
                .race(this.race != null ? this.race.mapToEntity(includeIds) : null)
                .useDoubleWeaponsAsDual(this.useDoubleWeaponsAsDual)
                .characterClasses(this.characterClasses != null ?
                        this.characterClasses.stream()
                                .map(input -> input.mapToEntity(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>())
                .characterFeats(this.characterFeats != null ?
                        this.characterFeats.stream()
                                .map(input -> input.mapToEntity(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>())

                .characterSpells(this.characterSpells != null ?
                        this.characterSpells.stream()
                                .map(input -> input.mapToEntity(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>())
                .relationships(this.relationships != null ? new ArrayList<>(this.relationships) : new ArrayList<>())
                .statBlock(this.statBlock != null ? this.statBlock.mapToEntity(includeIds) : null)
                .inventory(this.inventory != null ? this.inventory.mapToEntity(includeIds) : null)
                .characterBuffs(this.characterBuffs != null ?
                        this.characterBuffs.stream()
                                .map(input -> input.mapToEntity(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>())
                .spellSlotUsages(this.spellSlotUsages != null ?
                        this.spellSlotUsages.stream()
                                .map(usage -> usage.mapToEntity(includeIds))
                                .collect(Collectors.toSet()) : new HashSet<>())
                .spellBooks(this.spellBooks != null ?
                        this.spellBooks.stream()
                                .map(sb -> sb.mapToEntity(includeIds))
                                .collect(Collectors.toSet()) : new HashSet<>())
                .build();

        // Setup bidirectional relationships
        if (character.getCharacterClasses() != null) {
            character.getCharacterClasses().forEach(cc -> cc.setCharacter(character));
        }
        if (character.getCharacterFeats() != null) {
            character.getCharacterFeats().forEach(cf -> cf.setCharacter(character));
        }
        if (character.getCharacterSpells() != null) {
            character.getCharacterSpells().forEach(cs -> cs.setCharacter(character));
        }
        if (character.getCharacterBuffs() != null) {
            character.getCharacterBuffs().forEach(buff -> buff.setCharacter(character));
        }

        if (character.getSpellSlotUsages() != null) {
            character.getSpellSlotUsages().forEach(usage -> usage.setCharacter(character));
        }

        if (character.getSpellBooks() != null) {
            character.getSpellBooks().forEach(sb -> sb.setOwner(character));
        }

        if(character.getCharacterSkills() != null) {
            character.getCharacterSkills().forEach(skill -> skill.setCharacter(character));
        }

        if (character.getInventory() != null && character.getInventory().getItems() != null) {
            for(InventoryItem item : character.getInventory().getItems()) {
                item.setInventory(character.getInventory());
                item.setItem(item.getItem());
            }
        }

        if (character.getStatBlock() != null) {
            if (character.getStatBlock().getAbilities() != null) {
                for(Ability ability : character.getStatBlock().getAbilities()) {
                    ability.setStatBlock(character.getStatBlock());
                }
            }

            if (character.getStatBlock().getBonusApplications() != null) {
                for(UnifiedBonusApplication bonus : character.getStatBlock().getBonusApplications()) {
                    bonus.setStatBlock(character.getStatBlock());
                }
            }
        }

        return character;
    }

    @Override
    public String toString() {
        return "RPGCharacterDTO{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", alignment='" + alignment + '\'' +
                '}';
    }
}

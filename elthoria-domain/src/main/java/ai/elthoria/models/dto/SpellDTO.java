package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.SaveRequirement;
import ai.elthoria.models.Spell;
import ai.elthoria.models.SpellComponent;
import ai.elthoria.models.SpellEffect;
import ai.elthoria.models.SpellLevel;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.spells.SpellSchool;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SpellDTO {
    private long id;
    private String name;
    private SpellSchool school;
    private String subschool;
    private String descriptor;
    private Set<SpellLevelDTO> levels;
    private Set<SpellComponentDTO> components;
    // Added: effects collection - was missing from exports
    private Set<SpellEffectDTO> effects;
    // Added: saveRequirements collection - was missing from exports
    private Set<SaveRequirementDTO> saveRequirements;
    private String castingTime;
    private String range;
    private String target;
    private String area;
    private String effect;
    private String materialComponent;
    private String focus;
    private boolean atWill;
    private boolean concentration;
    private boolean ritual;
    private String higherLevelDescription;
    private String duration;
    private String savingThrow;
    private String spellResistance;
    private String description;
    @JsonManagedReference("spell-bonus")
    private Set<UnifiedBonusDTO> bonuses;
    @JsonBackReference("spell-class")
    private RPGClassDTO rpgClass;
    @JsonBackReference("spell-spellbook")
    private SpellBookDTO spellBook;
    private Long triggeredBuffId;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SpellDTO spellDTO = (SpellDTO) o;
        return id == spellDTO.id && atWill == spellDTO.atWill && concentration == spellDTO.concentration && ritual == spellDTO.ritual && Objects.equals(name, spellDTO.name) && Objects.equals(subschool, spellDTO.subschool) && Objects.equals(descriptor, spellDTO.descriptor) && Objects.equals(castingTime, spellDTO.castingTime) && Objects.equals(range, spellDTO.range) && Objects.equals(target, spellDTO.target) && Objects.equals(area, spellDTO.area) && Objects.equals(effect, spellDTO.effect) && Objects.equals(materialComponent, spellDTO.materialComponent) && Objects.equals(focus, spellDTO.focus) && Objects.equals(higherLevelDescription, spellDTO.higherLevelDescription) && Objects.equals(duration, spellDTO.duration) && Objects.equals(savingThrow, spellDTO.savingThrow) && Objects.equals(spellResistance, spellDTO.spellResistance) && Objects.equals(description, spellDTO.description);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, subschool, descriptor, castingTime, range, target, area, effect, materialComponent, focus, atWill, concentration, ritual, higherLevelDescription, duration, savingThrow, spellResistance, description);
    }

    public Spell mapToEntity(boolean includeIds) {
        // NOTE: Set rpgClass to null to avoid creating stub entities with incomplete data
        // This prevents "null id in RPGClass" errors during migration
        Spell spell = Spell.builder()
                .id(includeIds ? this.id : 0)
                .rpgClass(null)
                .name(this.name)
                .school(this.school != null ? this.school : null)
                .subschool(this.subschool)
                .descriptor(this.descriptor)
                .castingTime(this.castingTime)
                .range(this.range)
                .target(this.target)
                .duration(this.duration)
                .savingThrow(this.savingThrow)
                .description(this.description)
                .components(new HashSet<>())
                .spellLevels(new HashSet<>())
                .effects(new HashSet<>())
                .saveRequirements(new HashSet<>())
                .bonuses(new HashSet<>())
                .build();

        if (this.components != null) {
            Set<SpellComponent> spellComponents = this.components.stream()
                    .map(comp -> {
                        SpellComponent component = comp.mapToEntity(includeIds);
                        component.setSpell(spell);
                        return component;
                    })
                    .collect(Collectors.toSet());
            spell.setComponents(spellComponents);
        }

        if (this.levels != null) {
            Set<SpellLevel> spellLevels = this.levels.stream()
                    .map(levelDto -> {
                        SpellLevel level = levelDto.mapToEntity(includeIds);
                        level.setSpell(spell);
                        // Note: The rpgClass will be resolved later by the service layer
                        // based on the className in the SpellLevelDTO
                        return level;
                    })
                    .collect(Collectors.toSet());
            spell.setSpellLevels(spellLevels);
        }

        // Handle effects if they exist - map and set parent reference
        if (this.effects != null) {
            Set<SpellEffect> mappedEffects = new HashSet<>();
            for (SpellEffectDTO effectDTO : this.effects) {
                SpellEffect effect = effectDTO.mapToEntity(includeIds);
                effect.setSpell(spell);
                mappedEffects.add(effect);
            }
            spell.setEffects(mappedEffects);
        }

        // Handle save requirements if they exist - map and set parent reference
        if (this.saveRequirements != null) {
            Set<SaveRequirement> mappedSaveRequirements = new HashSet<>();
            for (SaveRequirementDTO saveDTO : this.saveRequirements) {
                SaveRequirement save = saveDTO.mapToEntity(includeIds);
                save.setSpell(spell);
                mappedSaveRequirements.add(save);
            }
            spell.setSaveRequirements(mappedSaveRequirements);
        }

        // Handle bonuses if they exist - map and set parent reference to avoid circular reference
        if (this.bonuses != null) {
            Set<UnifiedBonus> mappedBonuses = new HashSet<>();
            for (UnifiedBonusDTO bonusDTO : this.bonuses) {
                UnifiedBonus bonus = bonusDTO.mapToEntity(includeIds);
                // Set the parent spell reference after mapping
                bonus.setSpell(spell);
                mappedBonuses.add(bonus);
            }
            spell.setBonuses(mappedBonuses);
        }

        return spell;
    }

    public Spell mapToEntity() {
        return mapToEntity(true);
    }
}

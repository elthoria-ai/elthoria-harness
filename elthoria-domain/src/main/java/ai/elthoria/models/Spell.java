package ai.elthoria.models;

import ai.elthoria.models.dto.SaveRequirementDTO;
import ai.elthoria.models.dto.SpellComponentDTO;
import ai.elthoria.models.dto.SpellDTO;
import ai.elthoria.models.dto.SpellEffectDTO;
import ai.elthoria.models.spells.SpellSchool;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import javax.persistence.*;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "spells")
public class Spell {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    @Column()
    private String name;

    @Column()
    @Enumerated(EnumType.STRING)
    private SpellSchool school;

    private String subschool;
    
    private String descriptor;

    private String castingTime;

    private String range;

    private String target;

    private String area;

    private String effect;

    private String duration;

    private String savingThrow;

    private String spellResistance;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String materialComponent;

    private String focus;

    private boolean atWill;

    private boolean concentration;

    private boolean ritual;

    @Column(columnDefinition = "TEXT")
    private String higherLevelDescription;

    // Changed to LAZY loading for performance - use JOIN FETCH when rpgClass is needed
    @ManyToOne(fetch = FetchType.LAZY, cascade = CascadeType.REFRESH)
    private RPGClass rpgClass;

    /**
     * Optional buff that gets auto-toggled ON when this spell is cast.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "triggered_buff_id")
    private Buff triggeredBuff;

    private int level;

    // A spell can appear in many spellbooks; avoid cascading back to prevent save loops
    @ManyToOne(fetch = FetchType.LAZY)
    private SpellBook spellBook;

    @Override
    public String toString() {
        return "Spell{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", school=" + school +
                ", subschool='" + subschool + '\'' +
                ", descriptor='" + descriptor + '\'' +
                ", castingTime='" + castingTime + '\'' +
                ", range='" + range + '\'' +
                ", target='" + target + '\'' +
                ", area='" + area + '\'' +
                ", effect='" + effect + '\'' +
                ", duration='" + duration + '\'' +
                ", savingThrow='" + savingThrow + '\'' +
                ", spellResistance='" + spellResistance + '\'' +
                ", description='" + description + '\'' +
                ", materialComponent='" + materialComponent + '\'' +
                ", focus='" + focus + '\'' +
                ", atWill=" + atWill +
                ", concentration=" + concentration +
                ", ritual=" + ritual +
                ", higherLevelDescription='" + higherLevelDescription + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Spell spell = (Spell) o;
        return id == spell.id && atWill == spell.atWill && concentration == spell.concentration && ritual == spell.ritual && Objects.equals(name, spell.name) && school == spell.school && Objects.equals(subschool, spell.subschool) && Objects.equals(descriptor, spell.descriptor) && Objects.equals(castingTime, spell.castingTime) && Objects.equals(range, spell.range) && Objects.equals(target, spell.target) && Objects.equals(area, spell.area) && Objects.equals(effect, spell.effect) && Objects.equals(duration, spell.duration) && Objects.equals(savingThrow, spell.savingThrow) && Objects.equals(spellResistance, spell.spellResistance) && Objects.equals(description, spell.description) && Objects.equals(materialComponent, spell.materialComponent) && Objects.equals(focus, spell.focus) && Objects.equals(higherLevelDescription, spell.higherLevelDescription) && Objects.equals(components, spell.components);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, school, subschool, descriptor, castingTime, range, target, area, effect, duration, savingThrow, spellResistance, description, materialComponent, focus, atWill, concentration, ritual, higherLevelDescription, components);
    }

    @OneToMany(
        mappedBy = "spell",
        cascade = CascadeType.ALL,
        orphanRemoval = true,
        fetch = FetchType.LAZY
    )
    @Builder.Default
    private Set<SpellComponent> components = new HashSet<>();

    @OneToMany(
        mappedBy = "spell",
        cascade = CascadeType.ALL,
        orphanRemoval = true,
        fetch = FetchType.LAZY
    )
    @Builder.Default
    private Set<SpellLevel> spellLevels = new HashSet<>();

    // Campaign removed

    @OneToMany(
        mappedBy = "spell",
        cascade = CascadeType.ALL,
        orphanRemoval = true,
        fetch = FetchType.LAZY
    )
    @Builder.Default
    private Set<SpellEffect> effects = new HashSet<>();

    @OneToMany(
        mappedBy = "spell",
        cascade = CascadeType.ALL,
        orphanRemoval = true,
        fetch = FetchType.LAZY
    )
    @Builder.Default
    private Set<SaveRequirement> saveRequirements = new HashSet<>();

    @OneToMany(
        mappedBy = "spell",
        cascade = CascadeType.ALL,
        orphanRemoval = true,
        fetch = FetchType.LAZY
    )
    @Builder.Default
    private Set<UnifiedBonus> bonuses = new HashSet<>();

    public void addComponent(SpellComponent component) {
        components.add(component);
        component.setSpell(this);
    }

    public void removeComponent(SpellComponent component) {
        components.remove(component);
        component.setSpell(null);
    }

    public void addSpellLevel(SpellLevel level) {
        spellLevels.add(level);
        level.setSpell(this);
    }

    public void removeSpellLevel(SpellLevel level) {
        spellLevels.remove(level);
        level.setSpell(null);
    }

    public void addEffect(SpellEffect effect) {
        effects.add(effect);
        effect.setSpell(this);
    }

    public void removeEffect(SpellEffect effect) {
        effects.remove(effect);
        effect.setSpell(null);
    }

    public void addSaveRequirement(SaveRequirement save) {
        saveRequirements.add(save);
        save.setSpell(this);
    }

    public void removeSaveRequirement(SaveRequirement save) {
        saveRequirements.remove(save);
        save.setSpell(null);
    }

    public void addBonus(UnifiedBonus bonus) {
        bonuses.add(bonus);
        bonus.setSpell(this);
    }

    public void removeBonus(UnifiedBonus bonus) {
        bonuses.remove(bonus);
        bonus.setSpell(null);
    }

    public SpellDTO mapToDTO(boolean includeIds) {
        return SpellDTO.builder()
                .id(includeIds ? this.id : 0)
                .name(this.name)
                .school(this.school)
                .subschool(this.subschool)
                .descriptor(this.descriptor)
                .levels(this.spellLevels != null ? this.spellLevels.stream()
                    .map(level -> level.mapToDTO(includeIds))
                    .collect(Collectors.toSet()) : null)
                // Include components - these were missing and caused incomplete exports
                .components(this.components != null ? this.components.stream()
                    .map(component -> SpellComponentDTO.fromEntity(component, includeIds))
                    .collect(Collectors.toSet()) : null)
                // Include effects - these were missing and caused incomplete exports
                .effects(this.effects != null ? this.effects.stream()
                    .map(effect -> SpellEffectDTO.fromEntity(effect, includeIds))
                    .collect(Collectors.toSet()) : null)
                // Include save requirements - these were missing and caused incomplete exports
                .saveRequirements(this.saveRequirements != null ? this.saveRequirements.stream()
                    .map(save -> SaveRequirementDTO.fromEntity(save, includeIds))
                    .collect(Collectors.toSet()) : null)
                // Include bonuses - these were missing and caused incomplete exports
                .bonuses(this.bonuses != null ? this.bonuses.stream()
                    .map(bonus -> bonus.mapToDTO(includeIds))
                    .collect(Collectors.toSet()) : null)
                .castingTime(this.castingTime)
                .range(this.range)
                .target(this.target)
                .area(this.area)
                .effect(this.effect)
                .duration(this.duration)
                .savingThrow(this.savingThrow)
                .spellResistance(this.spellResistance)
                .description(this.description)
                .materialComponent(this.materialComponent)
                .focus(this.focus)
                .atWill(this.atWill)
                .concentration(this.concentration)
                .ritual(this.ritual)
                .higherLevelDescription(this.higherLevelDescription)
                .triggeredBuffId(this.triggeredBuff != null ? this.triggeredBuff.getId() : null)
                .build();
    }

    public SpellDTO mapToDTO() {
        return mapToDTO(true);
    }
}

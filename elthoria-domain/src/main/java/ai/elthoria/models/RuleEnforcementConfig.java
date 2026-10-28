package ai.elthoria.models;

import ai.elthoria.models.dto.RuleEnforcementConfigDTO;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;

import javax.persistence.*;

/**
 * Per-game configuration for which Pathfinder 1e rule enforcement subsystems are active.
 * All toggles default to false (off) — the GM must explicitly enable each subsystem.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "rule_enforcement_config")
public class RuleEnforcementConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id", unique = true)
    @JsonIgnore
    private Game game;

    // --- Class & Character Creation ---

    /** Enforce level-by-level class feature generation on level-up */
    @Builder.Default
    @Column(name = "class_features_enabled", nullable = false)
    private boolean classFeatures = false;

    /** Use canonical PF1e spells-per-day tables + bonus slots from ability scores */
    @Builder.Default
    @Column(name = "spell_slots_enabled", nullable = false)
    private boolean spellSlots = false;

    /** Apply full racial traits (vision, immunities, skill bonuses, weapon familiarity, etc.) */
    @Builder.Default
    @Column(name = "racial_traits_enabled", nullable = false)
    private boolean racialTraits = false;

    /** Validate feat prerequisites against character stats when adding feats */
    @Builder.Default
    @Column(name = "feat_prerequisites_enabled", nullable = false)
    private boolean featPrerequisites = false;

    /** Use XP-to-level tables and advancement track selection */
    @Builder.Default
    @Column(name = "xp_leveling_enabled", nullable = false)
    private boolean xpLeveling = false;

    // --- Combat ---

    /** Full combat resolution pipeline: standard vs full attack, iterative attacks, flanking, charge */
    @Builder.Default
    @Column(name = "combat_resolution_enabled", nullable = false)
    private boolean combatResolution = false;

    /** Track standard/move/swift/free/full-round action economy per turn */
    @Builder.Default
    @Column(name = "action_economy_enabled", nullable = false)
    private boolean actionEconomy = false;

    /** CMB vs CMD resolution with automatic effect application */
    @Builder.Default
    @Column(name = "combat_maneuvers_enabled", nullable = false)
    private boolean combatManeuvers = false;

    /** Attacks of opportunity tracking and provocation rules */
    @Builder.Default
    @Column(name = "attacks_of_opportunity_enabled", nullable = false)
    private boolean attacksOfOpportunity = false;

    /** Grapple state machine (free/grappled/pinned/tied up) */
    @Builder.Default
    @Column(name = "grapple_state_machine_enabled", nullable = false)
    private boolean grappleStateMachine = false;

    // --- Damage & HP ---

    /** Auto-apply DR and energy resistance to incoming damage */
    @Builder.Default
    @Column(name = "damage_reduction_enabled", nullable = false)
    private boolean damageReduction = false;

    /** Enforce death/dying/stabilization rules at negative HP */
    @Builder.Default
    @Column(name = "death_dying_enabled", nullable = false)
    private boolean deathDying = false;

    // --- Magic ---

    /** Metamagic feat application: adjusted spell levels and slot consumption */
    @Builder.Default
    @Column(name = "metamagic_enabled", nullable = false)
    private boolean metamagic = false;

    /** Roll arcane spell failure % when arcane casters cast in armor */
    @Builder.Default
    @Column(name = "arcane_spell_failure_enabled", nullable = false)
    private boolean arcaneSpellFailure = false;

    // --- Movement & Modifiers ---

    /** Encumbrance system: STR-based load thresholds, speed/DEX/check penalty effects */
    @Builder.Default
    @Column(name = "encumbrance_enabled", nullable = false)
    private boolean encumbrance = false;

    /** Auto-apply size modifiers to attack, AC, CMB/CMD, stealth, fly */
    @Builder.Default
    @Column(name = "size_modifiers_enabled", nullable = false)
    private boolean sizeModifiers = false;

    public RuleEnforcementConfigDTO mapToDTO() {
        return RuleEnforcementConfigDTO.builder()
                .id(this.id)
                .gameId(this.game != null ? this.game.getId() : null)
                .classFeatures(this.classFeatures)
                .spellSlots(this.spellSlots)
                .racialTraits(this.racialTraits)
                .featPrerequisites(this.featPrerequisites)
                .xpLeveling(this.xpLeveling)
                .combatResolution(this.combatResolution)
                .actionEconomy(this.actionEconomy)
                .combatManeuvers(this.combatManeuvers)
                .attacksOfOpportunity(this.attacksOfOpportunity)
                .grappleStateMachine(this.grappleStateMachine)
                .damageReduction(this.damageReduction)
                .deathDying(this.deathDying)
                .metamagic(this.metamagic)
                .arcaneSpellFailure(this.arcaneSpellFailure)
                .encumbrance(this.encumbrance)
                .sizeModifiers(this.sizeModifiers)
                .build();
    }

    public void updateFromDTO(RuleEnforcementConfigDTO dto) {
        this.classFeatures = dto.isClassFeatures();
        this.spellSlots = dto.isSpellSlots();
        this.racialTraits = dto.isRacialTraits();
        this.featPrerequisites = dto.isFeatPrerequisites();
        this.xpLeveling = dto.isXpLeveling();
        this.combatResolution = dto.isCombatResolution();
        this.actionEconomy = dto.isActionEconomy();
        this.combatManeuvers = dto.isCombatManeuvers();
        this.attacksOfOpportunity = dto.isAttacksOfOpportunity();
        this.grappleStateMachine = dto.isGrappleStateMachine();
        this.damageReduction = dto.isDamageReduction();
        this.deathDying = dto.isDeathDying();
        this.metamagic = dto.isMetamagic();
        this.arcaneSpellFailure = dto.isArcaneSpellFailure();
        this.encumbrance = dto.isEncumbrance();
        this.sizeModifiers = dto.isSizeModifiers();
    }
}

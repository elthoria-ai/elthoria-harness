package ai.elthoria.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;

import javax.persistence.*;

/**
 * Represents a single entity (player or NPC) within a combat session.
 * Stores the stat block text and combat-related data for session resumption.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "combat_session_entity")
public class CombatSessionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "combat_session_id", nullable = false)
    @JsonIgnore
    private CombatSession combatSession;

    @Column(nullable = false)
    private String name;

    @Column(name = "is_player")
    @Builder.Default
    private Boolean isPlayer = false;

    @Column(name = "stat_block_text", columnDefinition = "TEXT")
    private String statBlockText;

    @Column(name = "source_type")
    private String sourceType; // 'grid', 'paste', 'manual'

    @Column(name = "character_id")
    private Long characterId; // For player characters

    @Column(name = "grid_entity_id")
    private String gridEntityId; // For grid entities

    @Column(name = "order_index")
    @Builder.Default
    private Integer orderIndex = 0;

    // Initiative data
    @Column(name = "initiative_bonus")
    private Integer initiativeBonus;

    @Column(name = "initiative_roll")
    private Integer initiativeRoll;

    @Column(name = "initiative_total")
    private Integer initiativeTotal;

    // Combat stats
    @Column(name = "ac")
    private Integer ac;

    @Column(name = "touch_ac")
    private Integer touchAC;

    @Column(name = "flat_footed_ac")
    private Integer flatFootedAC;

    @Column(name = "cmd")
    private Integer cmd;

    @Column(name = "cmb")
    private Integer cmb;

    // Save bonuses
    @Column(name = "fort_save")
    private Integer fortSave;

    @Column(name = "ref_save")
    private Integer refSave;

    @Column(name = "will_save")
    private Integer willSave;

    // Current HP tracking
    @Column(name = "current_hp")
    private Integer currentHp;

    @Column(name = "max_hp")
    private Integer maxHp;

    // Spellcasting
    @Column(name = "spell_resistance")
    private Integer spellResistance;

    @Column(name = "sr_penetration")
    private Integer srPenetration;

    @Column(name = "concentration")
    private Integer concentration;

    // Extended data stored as JSON for complex structures
    @Column(name = "attacks_json", columnDefinition = "TEXT")
    private String attacksJson;

    @Column(name = "spell_dcs_json", columnDefinition = "TEXT")
    private String spellDCsJson;

    @Column(name = "applied_debuffs_json", columnDefinition = "TEXT")
    private String appliedDebuffsJson;

    @Column(name = "opponent_data_json", columnDefinition = "TEXT")
    private String opponentDataJson;

    // Portrait URL for display in initiative panel
    @Column(name = "portrait_url", length = 1000)
    private String portraitUrl;

    /**
     * Updates bidirectional relationship
     */
    public void updateReferences() {
        // No complex references to update
    }
}

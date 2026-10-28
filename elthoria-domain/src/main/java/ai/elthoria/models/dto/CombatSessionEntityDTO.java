package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.CombatSessionEntity;

/**
 * DTO for CombatSessionEntity - represents a single entity in a combat session.
 * Matches the InfoViewEntity interface from the frontend.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CombatSessionEntityDTO {
    private Long id;
    private Long combatSessionId;
    private String name;
    private Boolean isPlayer;
    private String statBlockText;
    private String sourceType; // 'grid', 'paste', 'manual'
    private Long characterId;
    private String gridEntityId;
    private Integer orderIndex;

    // Initiative data
    private Integer initiativeBonus;
    private Integer initiativeRoll;
    private Integer initiativeTotal;

    // Combat stats
    private Integer ac;
    private Integer touchAC;
    private Integer flatFootedAC;
    private Integer cmd;
    private Integer cmb;

    // Save bonuses
    private Integer fortSave;
    private Integer refSave;
    private Integer willSave;

    // HP tracking
    private Integer currentHp;
    private Integer maxHp;

    // Spellcasting
    private Integer spellResistance;
    private Integer srPenetration;
    private Integer concentration;

    // JSON fields for complex data
    private String attacksJson;
    private String spellDCsJson;
    private String appliedDebuffsJson;
    private String opponentDataJson;

    /**
     * Create DTO from entity
     */
    public static CombatSessionEntityDTO fromEntity(CombatSessionEntity entity) {
        return CombatSessionEntityDTO.builder()
                .id(entity.getId())
                .combatSessionId(entity.getCombatSession() != null ? entity.getCombatSession().getId() : null)
                .name(entity.getName())
                .isPlayer(entity.getIsPlayer())
                .statBlockText(entity.getStatBlockText())
                .sourceType(entity.getSourceType())
                .characterId(entity.getCharacterId())
                .gridEntityId(entity.getGridEntityId())
                .orderIndex(entity.getOrderIndex())
                .initiativeBonus(entity.getInitiativeBonus())
                .initiativeRoll(entity.getInitiativeRoll())
                .initiativeTotal(entity.getInitiativeTotal())
                .ac(entity.getAc())
                .touchAC(entity.getTouchAC())
                .flatFootedAC(entity.getFlatFootedAC())
                .cmd(entity.getCmd())
                .cmb(entity.getCmb())
                .fortSave(entity.getFortSave())
                .refSave(entity.getRefSave())
                .willSave(entity.getWillSave())
                .currentHp(entity.getCurrentHp())
                .maxHp(entity.getMaxHp())
                .spellResistance(entity.getSpellResistance())
                .srPenetration(entity.getSrPenetration())
                .concentration(entity.getConcentration())
                .attacksJson(entity.getAttacksJson())
                .spellDCsJson(entity.getSpellDCsJson())
                .appliedDebuffsJson(entity.getAppliedDebuffsJson())
                .opponentDataJson(entity.getOpponentDataJson())
                .build();
    }

    /**
     * Convert DTO to entity
     */
    public CombatSessionEntity mapToEntity() {
        return CombatSessionEntity.builder()
                .id(this.id)
                .name(this.name)
                .isPlayer(this.isPlayer != null ? this.isPlayer : false)
                .statBlockText(this.statBlockText)
                .sourceType(this.sourceType)
                .characterId(this.characterId)
                .gridEntityId(this.gridEntityId)
                .orderIndex(this.orderIndex != null ? this.orderIndex : 0)
                .initiativeBonus(this.initiativeBonus)
                .initiativeRoll(this.initiativeRoll)
                .initiativeTotal(this.initiativeTotal)
                .ac(this.ac)
                .touchAC(this.touchAC)
                .flatFootedAC(this.flatFootedAC)
                .cmd(this.cmd)
                .cmb(this.cmb)
                .fortSave(this.fortSave)
                .refSave(this.refSave)
                .willSave(this.willSave)
                .currentHp(this.currentHp)
                .maxHp(this.maxHp)
                .spellResistance(this.spellResistance)
                .srPenetration(this.srPenetration)
                .concentration(this.concentration)
                .attacksJson(this.attacksJson)
                .spellDCsJson(this.spellDCsJson)
                .appliedDebuffsJson(this.appliedDebuffsJson)
                .opponentDataJson(this.opponentDataJson)
                .build();
    }
}

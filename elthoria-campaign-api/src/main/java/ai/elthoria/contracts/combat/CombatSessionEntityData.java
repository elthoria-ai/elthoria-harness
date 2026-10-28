package ai.elthoria.contracts.combat;

/**
 * Provider-neutral combatant data shared by Play, integrations, and authoring tools.
 */
public record CombatSessionEntityData(
        Long id,
        Long combatSessionId,
        String name,
        Boolean isPlayer,
        String statBlockText,
        String sourceType,
        Long characterId,
        String gridEntityId,
        Integer orderIndex,
        Integer initiativeBonus,
        Integer initiativeRoll,
        Integer initiativeTotal,
        Integer ac,
        Integer touchAC,
        Integer flatFootedAC,
        Integer cmd,
        Integer cmb,
        Integer fortSave,
        Integer refSave,
        Integer willSave,
        Integer currentHp,
        Integer maxHp,
        Integer spellResistance,
        Integer srPenetration,
        Integer concentration,
        String attacksJson,
        String spellDCsJson,
        String appliedDebuffsJson,
        String opponentDataJson
) {
}

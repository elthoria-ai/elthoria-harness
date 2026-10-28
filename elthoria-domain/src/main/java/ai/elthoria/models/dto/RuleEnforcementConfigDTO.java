package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** DTO for RuleEnforcementConfig entity. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RuleEnforcementConfigDTO {
    private Long id;
    private Long gameId;
    private boolean classFeatures;
    private boolean spellSlots;
    private boolean racialTraits;
    private boolean featPrerequisites;
    private boolean xpLeveling;
    private boolean combatResolution;
    private boolean actionEconomy;
    private boolean combatManeuvers;
    private boolean attacksOfOpportunity;
    private boolean grappleStateMachine;
    private boolean damageReduction;
    private boolean deathDying;
    private boolean metamagic;
    private boolean arcaneSpellFailure;
    private boolean encumbrance;
    private boolean sizeModifiers;
}

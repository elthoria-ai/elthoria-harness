package ai.elthoria.application.port;

import ai.elthoria.models.dto.importexport.BulkUsageCheckRequest;
import ai.elthoria.models.dto.importexport.BulkUsageCheckResponse;
import ai.elthoria.models.dto.importexport.GameMechanicUsageDTO;

/**
 * Application boundary for checking authoring dependency usage before mutation.
 */
public interface GameMechanicUsagePort {

    GameMechanicUsageDTO checkRPGClassUsage(Long classId, String className);

    GameMechanicUsageDTO checkRaceUsage(Long raceId, String raceName);

    GameMechanicUsageDTO checkFeatUsage(Long featId, String featName);

    GameMechanicUsageDTO checkSpellUsage(Long spellId, String spellName);

    GameMechanicUsageDTO checkBuffUsage(Long buffId, String buffName);

    GameMechanicUsageDTO checkItemUsage(Long itemId, String itemName);

    GameMechanicUsageDTO checkWeaponUsage(Long weaponId, String weaponName);

    GameMechanicUsageDTO checkArmorUsage(Long armorId, String armorName);

    GameMechanicUsageDTO checkAccessoryUsage(Long accessoryId, String accessoryName);

    GameMechanicUsageDTO checkClassFeatureUsage(Long featureId, String featureName);

    BulkUsageCheckResponse checkBulkUsage(BulkUsageCheckRequest request);
}

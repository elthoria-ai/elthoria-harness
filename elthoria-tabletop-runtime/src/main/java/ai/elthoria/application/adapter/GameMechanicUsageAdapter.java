package ai.elthoria.application.adapter;

import ai.elthoria.application.port.GameMechanicUsagePort;
import ai.elthoria.models.dto.importexport.BulkUsageCheckRequest;
import ai.elthoria.models.dto.importexport.BulkUsageCheckResponse;
import ai.elthoria.models.dto.importexport.GameMechanicUsageDTO;
import ai.elthoria.services.importexport.GameMechanicUsageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Compatibility adapter that keeps dependency checks behind the authoring
 * application boundary.
 */
@Service
@RequiredArgsConstructor
public class GameMechanicUsageAdapter implements GameMechanicUsagePort {

    private final GameMechanicUsageService usageService;

    @Override
    public GameMechanicUsageDTO checkRPGClassUsage(Long classId, String className) {
        return usageService.checkRPGClassUsage(classId, className);
    }

    @Override
    public GameMechanicUsageDTO checkRaceUsage(Long raceId, String raceName) {
        return usageService.checkRaceUsage(raceId, raceName);
    }

    @Override
    public GameMechanicUsageDTO checkFeatUsage(Long featId, String featName) {
        return usageService.checkFeatUsage(featId, featName);
    }

    @Override
    public GameMechanicUsageDTO checkSpellUsage(Long spellId, String spellName) {
        return usageService.checkSpellUsage(spellId, spellName);
    }

    @Override
    public GameMechanicUsageDTO checkBuffUsage(Long buffId, String buffName) {
        return usageService.checkBuffUsage(buffId, buffName);
    }

    @Override
    public GameMechanicUsageDTO checkItemUsage(Long itemId, String itemName) {
        return usageService.checkItemUsage(itemId, itemName);
    }

    @Override
    public GameMechanicUsageDTO checkWeaponUsage(Long weaponId, String weaponName) {
        return usageService.checkWeaponUsage(weaponId, weaponName);
    }

    @Override
    public GameMechanicUsageDTO checkArmorUsage(Long armorId, String armorName) {
        return usageService.checkArmorUsage(armorId, armorName);
    }

    @Override
    public GameMechanicUsageDTO checkAccessoryUsage(Long accessoryId, String accessoryName) {
        return usageService.checkAccessoryUsage(accessoryId, accessoryName);
    }

    @Override
    public GameMechanicUsageDTO checkClassFeatureUsage(Long featureId, String featureName) {
        return usageService.checkClassFeatureUsage(featureId, featureName);
    }

    @Override
    public BulkUsageCheckResponse checkBulkUsage(BulkUsageCheckRequest request) {
        return usageService.checkBulkUsage(request);
    }
}

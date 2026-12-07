package ai.elthoria.application.adapter;

import ai.elthoria.application.port.ImportExportPort;
import ai.elthoria.models.dto.AccessoryDTO;
import ai.elthoria.models.dto.ArmorDTO;
import ai.elthoria.models.dto.BuffDTO;
import ai.elthoria.models.dto.ClassFeatureDTO;
import ai.elthoria.models.dto.FeatDTO;
import ai.elthoria.models.dto.ItemDTO;
import ai.elthoria.models.dto.RPGClassDTO;
import ai.elthoria.models.dto.RaceDTO;
import ai.elthoria.models.dto.SpellDTO;
import ai.elthoria.models.dto.WeaponDTO;
import ai.elthoria.services.ImportExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Compatibility adapter that keeps the legacy import/export service behind the
 * reusable authoring application boundary.
 */
@Service
@RequiredArgsConstructor
public class ImportExportAdapter implements ImportExportPort {

    private final ImportExportService importExportService;

    @Override
    public List<RPGClassDTO> getAllRPGClasses() {
        return importExportService.getAllRPGClasses();
    }

    @Override
    public List<RaceDTO> getAllRaces() {
        return importExportService.getAllRaces();
    }

    @Override
    public List<FeatDTO> getAllFeats() {
        return importExportService.getAllFeats();
    }

    @Override
    public List<SpellDTO> getAllSpells() {
        return importExportService.getAllSpells();
    }

    @Override
    public List<BuffDTO> getAllBuffs() {
        return importExportService.getAllBuffs();
    }

    @Override
    public List<ItemDTO> getAllItems() {
        return importExportService.getAllItems();
    }

    @Override
    public List<WeaponDTO> getAllWeapons() {
        return importExportService.getAllWeapons();
    }

    @Override
    public List<ArmorDTO> getAllArmors() {
        return importExportService.getAllArmors();
    }

    @Override
    public List<AccessoryDTO> getAllAccessories() {
        return importExportService.getAllAccessories();
    }

    @Override
    public List<ClassFeatureDTO> getAllClassFeatures() {
        return importExportService.getAllClassFeatures();
    }

    @Override
    public Map<String, Object> importRPGClasses(List<RPGClassDTO> classDTOs, String mode) {
        return importExportService.importRPGClasses(classDTOs, mode);
    }

    @Override
    public Map<String, Object> importRaces(List<RaceDTO> raceDTOs, String mode) {
        return importExportService.importRaces(raceDTOs, mode);
    }

    @Override
    public Map<String, Object> importFeats(List<FeatDTO> featDTOs, String mode) {
        return importExportService.importFeats(featDTOs, mode);
    }

    @Override
    public Map<String, Object> importSpells(List<SpellDTO> spellDTOs, String mode) {
        return importExportService.importSpells(spellDTOs, mode);
    }

    @Override
    public Map<String, Object> importBuffs(List<BuffDTO> buffDTOs, String mode) {
        return importExportService.importBuffs(buffDTOs, mode);
    }

    @Override
    public Map<String, Object> importItems(List<ItemDTO> itemDTOs, String mode) {
        return importExportService.importItems(itemDTOs, mode);
    }

    @Override
    public Map<String, Object> importWeapons(List<WeaponDTO> weaponDTOs, String mode) {
        return importExportService.importWeapons(weaponDTOs, mode);
    }

    @Override
    public Map<String, Object> importArmors(List<ArmorDTO> armorDTOs, String mode) {
        return importExportService.importArmors(armorDTOs, mode);
    }

    @Override
    public Map<String, Object> importAccessories(List<AccessoryDTO> accessoryDTOs, String mode) {
        return importExportService.importAccessories(accessoryDTOs, mode);
    }

    @Override
    public Map<String, Object> importClassFeatures(List<ClassFeatureDTO> classFeatureDTOs, String mode) {
        return importExportService.importClassFeatures(classFeatureDTOs, mode);
    }
}

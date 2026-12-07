package ai.elthoria.services;

import ai.elthoria.contentio.ContentBundle;
import ai.elthoria.contentio.ContentIoRuntime;
import ai.elthoria.contentio.ContentSource;
import ai.elthoria.contenttooling.importvalidation.ContentType;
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
import ai.elthoria.services.importexport.AuthoringImportApplicationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ImportExportService {

    @Autowired
    private ContentIoRuntime contentIo;

    @Autowired
    private ContentSource contentSource;

    @Autowired
    private AuthoringImportApplicationService authoringImports;

    // GET methods for retrieving data

    public ContentBundle exportArchive(Set<ContentType> selectedTypes) {
        return contentIo.export(selectedTypes, contentSource);
    }

    public List<RPGClassDTO> getAllRPGClasses() {
        return export(ContentType.RPG_CLASSES, RPGClassDTO.class);
    }

    public List<RaceDTO> getAllRaces() {
        return export(ContentType.RACES, RaceDTO.class);
    }

    public List<FeatDTO> getAllFeats() {
        return export(ContentType.FEATS, FeatDTO.class);
    }

    public List<SpellDTO> getAllSpells() {
        return export(ContentType.SPELLS, SpellDTO.class);
    }

    public List<BuffDTO> getAllBuffs() {
        return export(ContentType.BUFFS, BuffDTO.class);
    }

    public List<ItemDTO> getAllItems() {
        return export(ContentType.ITEMS, ItemDTO.class);
    }

    public List<WeaponDTO> getAllWeapons() {
        return export(ContentType.WEAPONS, WeaponDTO.class);
    }

    public List<ArmorDTO> getAllArmors() {
        return export(ContentType.ARMORS, ArmorDTO.class);
    }

    public List<AccessoryDTO> getAllAccessories() {
        return export(ContentType.ACCESSORIES, AccessoryDTO.class);
    }

    public List<ClassFeatureDTO> getAllClassFeatures() {
        return export(ContentType.CLASS_FEATURES, ClassFeatureDTO.class);
    }

    private <T> List<T> export(ContentType type, Class<T> payloadType) {
        return exportArchive(Set.of(type)).items(type, payloadType);
    }

    // IMPORT methods delegate to the validated authoring runtime.

    public Map<String, Object> importRPGClasses(List<RPGClassDTO> classDTOs, String mode) {
        return authoringImports.importRPGClasses(classDTOs, mode);
    }

    public Map<String, Object> importRaces(List<RaceDTO> raceDTOs, String mode) {
        return authoringImports.importRaces(raceDTOs, mode);
    }

    public Map<String, Object> importFeats(List<FeatDTO> featDTOs, String mode) {
        return authoringImports.importFeats(featDTOs, mode);
    }

    public Map<String, Object> importSpells(List<SpellDTO> spellDTOs, String mode) {
        return authoringImports.importSpells(spellDTOs, mode);
    }

    public Map<String, Object> importBuffs(List<BuffDTO> buffDTOs, String mode) {
        return authoringImports.importBuffs(buffDTOs, mode);
    }

    public Map<String, Object> importItems(List<ItemDTO> itemDTOs, String mode) {
        return authoringImports.importItems(itemDTOs, mode);
    }

    public Map<String, Object> importWeapons(List<WeaponDTO> weaponDTOs, String mode) {
        return authoringImports.importWeapons(weaponDTOs, mode);
    }

    public Map<String, Object> importArmors(List<ArmorDTO> armorDTOs, String mode) {
        return authoringImports.importArmors(armorDTOs, mode);
    }

    public Map<String, Object> importAccessories(List<AccessoryDTO> accessoryDTOs, String mode) {
        return authoringImports.importAccessories(accessoryDTOs, mode);
    }

    public Map<String, Object> importClassFeatures(
            List<ClassFeatureDTO> classFeatureDTOs,
            String mode) {
        return authoringImports.importClassFeatures(classFeatureDTOs, mode);
    }
}
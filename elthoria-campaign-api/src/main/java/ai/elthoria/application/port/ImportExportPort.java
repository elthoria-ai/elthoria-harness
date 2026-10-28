package ai.elthoria.application.port;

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

import java.util.List;
import java.util.Map;

/**
 * Application boundary for reusable game-mechanics import/export workflows.
 *
 * <p>Legacy DTOs remain on this compatibility port while the authoring payloads
 * are extracted into versioned contracts.</p>
 */
public interface ImportExportPort {

    List<RPGClassDTO> getAllRPGClasses();

    List<RaceDTO> getAllRaces();

    List<FeatDTO> getAllFeats();

    List<SpellDTO> getAllSpells();

    List<BuffDTO> getAllBuffs();

    List<ItemDTO> getAllItems();

    List<WeaponDTO> getAllWeapons();

    List<ArmorDTO> getAllArmors();

    List<AccessoryDTO> getAllAccessories();

    List<ClassFeatureDTO> getAllClassFeatures();

    Map<String, Object> importRPGClasses(List<RPGClassDTO> classDTOs, String mode);

    Map<String, Object> importRaces(List<RaceDTO> raceDTOs, String mode);

    Map<String, Object> importFeats(List<FeatDTO> featDTOs, String mode);

    Map<String, Object> importSpells(List<SpellDTO> spellDTOs, String mode);

    Map<String, Object> importBuffs(List<BuffDTO> buffDTOs, String mode);

    Map<String, Object> importItems(List<ItemDTO> itemDTOs, String mode);

    Map<String, Object> importWeapons(List<WeaponDTO> weaponDTOs, String mode);

    Map<String, Object> importArmors(List<ArmorDTO> armorDTOs, String mode);

    Map<String, Object> importAccessories(List<AccessoryDTO> accessoryDTOs, String mode);

    Map<String, Object> importClassFeatures(List<ClassFeatureDTO> classFeatureDTOs, String mode);
}

package ai.elthoria.services.importexport;

import ai.elthoria.contentio.ContentSource;
import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.models.dto.RPGClassDTO;
import ai.elthoria.repositories.AccessoryRepository;
import ai.elthoria.repositories.ArmorRepository;
import ai.elthoria.repositories.BuffRepository;
import ai.elthoria.repositories.ClassFeatureRepository;
import ai.elthoria.repositories.FeatRepository;
import ai.elthoria.repositories.ItemRepository;
import ai.elthoria.repositories.RPGClassRepository;
import ai.elthoria.repositories.RaceRepository;
import ai.elthoria.repositories.WeaponRepository;
import ai.elthoria.services.SpellService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * App-owned repository/JPA source for export-ready authoring payloads.
 *
 * <p>Repository loading, eager relationship realization, and entity-to-DTO
 * mapping stay in the executable host. Canonical selection and archive ordering
 * are owned by the reusable authoring runtime.</p>
 */
@Component
public final class RepositoryAuthoringContentSource
        implements ContentSource {

    private final RPGClassRepository rpgClassRepository;
    private final RaceRepository raceRepository;
    private final FeatRepository featRepository;
    private final SpellService spellService;
    private final BuffRepository buffRepository;
    private final ItemRepository itemRepository;
    private final WeaponRepository weaponRepository;
    private final ArmorRepository armorRepository;
    private final AccessoryRepository accessoryRepository;
    private final ClassFeatureRepository classFeatureRepository;

    public RepositoryAuthoringContentSource(
            RPGClassRepository rpgClassRepository,
            RaceRepository raceRepository,
            FeatRepository featRepository,
            SpellService spellService,
            BuffRepository buffRepository,
            ItemRepository itemRepository,
            WeaponRepository weaponRepository,
            ArmorRepository armorRepository,
            AccessoryRepository accessoryRepository,
            ClassFeatureRepository classFeatureRepository) {
        this.rpgClassRepository = Objects.requireNonNull(rpgClassRepository, "rpgClassRepository");
        this.raceRepository = Objects.requireNonNull(raceRepository, "raceRepository");
        this.featRepository = Objects.requireNonNull(featRepository, "featRepository");
        this.spellService = Objects.requireNonNull(spellService, "spellService");
        this.buffRepository = Objects.requireNonNull(buffRepository, "buffRepository");
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository");
        this.weaponRepository = Objects.requireNonNull(weaponRepository, "weaponRepository");
        this.armorRepository = Objects.requireNonNull(armorRepository, "armorRepository");
        this.accessoryRepository = Objects.requireNonNull(accessoryRepository, "accessoryRepository");
        this.classFeatureRepository = Objects.requireNonNull(
                classFeatureRepository,
                "classFeatureRepository");
    }

    @Override
    public List<?> load(ContentType type) {
        Objects.requireNonNull(type, "type");
        return switch (type) {
            case RPG_CLASSES -> rpgClassRepository.findAll().stream()
                    .map(rpgClass -> {
                        RPGClassDTO dto = rpgClass.mapToDTO();
                        dto.setId(rpgClass.getId());
                        if (dto.getCharacterClasses() != null) {
                            dto.setCharacterClasses(null);
                        }
                        return dto;
                    })
                    .toList();
            case RACES -> raceRepository.findAll().stream()
                    .map(race -> {
                        var dto = race.mapToDTO(false);
                        dto.setId(race.getId());
                        return dto;
                    })
                    .toList();
            case FEATS -> featRepository.findAll().stream()
                    .map(feat -> {
                        var dto = feat.mapToDTO(false);
                        dto.setId(feat.getId());
                        return dto;
                    })
                    .toList();
            case SPELLS -> spellService.getAllSpellsWithAllRelationships().stream()
                    .map(spell -> {
                        var dto = spell.mapToDTO(false);
                        dto.setId(spell.getId());
                        return dto;
                    })
                    .toList();
            case BUFFS -> buffRepository.findAll().stream()
                    .map(buff -> {
                        var dto = buff.mapToDTO(false);
                        dto.setId(buff.getId());
                        return dto;
                    })
                    .toList();
            case ITEMS -> itemRepository.findAll().stream()
                    .map(item -> {
                        var dto = item.mapToDTO(false);
                        dto.setId(item.getId());
                        return dto;
                    })
                    .toList();
            case WEAPONS -> weaponRepository.findAll().stream()
                    .map(weapon -> {
                        var dto = weapon.mapToDTO(false);
                        dto.setId(weapon.getId());
                        return dto;
                    })
                    .toList();
            case ARMORS -> armorRepository.findAll().stream()
                    .map(armor -> {
                        var dto = armor.mapToDTO(false);
                        dto.setId(armor.getId());
                        return dto;
                    })
                    .toList();
            case ACCESSORIES -> accessoryRepository.findAll().stream()
                    .map(accessory -> {
                        var dto = accessory.mapToDTO(false);
                        dto.setId(accessory.getId());
                        return dto;
                    })
                    .toList();
            case CLASS_FEATURES -> classFeatureRepository.findAll().stream()
                    .map(feature -> {
                        var dto = feature.mapToDTO(false);
                        dto.setId(feature.getId());
                        return dto;
                    })
                    .toList();
        };
    }
}

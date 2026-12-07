package ai.elthoria.services.importexport;

import ai.elthoria.authoring.api.AuthoringSnapshotSource;
import ai.elthoria.authoring.api.AuthoringSnapshots;
import ai.elthoria.contenttooling.importvalidation.ContentItemSnapshot;
import ai.elthoria.contenttooling.importvalidation.ContentKey;
import ai.elthoria.contenttooling.importvalidation.ContentSnapshot;
import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.contenttooling.importvalidation.UsageReference;
import ai.elthoria.contenttooling.importvalidation.UsageSnapshot;
import ai.elthoria.contenttooling.usage.ContentUsageKind;
import ai.elthoria.contenttooling.usage.ContentUsageReference;
import ai.elthoria.contenttooling.usage.ContentUsageSnapshot;
import ai.elthoria.models.Buff;
import ai.elthoria.models.ClassFeature;
import ai.elthoria.models.Feat;
import ai.elthoria.models.RPGClass;
import ai.elthoria.models.Race;
import ai.elthoria.models.Spell;
import ai.elthoria.models.items.Accessory;
import ai.elthoria.models.items.Armor;
import ai.elthoria.models.items.Item;
import ai.elthoria.models.items.Weapon;
import ai.elthoria.repositories.AccessoryRepository;
import ai.elthoria.repositories.ArmorRepository;
import ai.elthoria.repositories.BuffRepository;
import ai.elthoria.repositories.ClassFeatureRepository;
import ai.elthoria.repositories.FeatRepository;
import ai.elthoria.repositories.ItemRepository;
import ai.elthoria.repositories.RPGClassRepository;
import ai.elthoria.repositories.RaceRepository;
import ai.elthoria.repositories.SpellRepository;
import ai.elthoria.repositories.WeaponRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Collects repository-backed identities and character references for the pure
 * import-validation core.
 */
@Service
public class RepositoryImportValidationSnapshotCollector implements AuthoringSnapshotSource {

    private final RPGClassRepository rpgClassRepository;
    private final RaceRepository raceRepository;
    private final FeatRepository featRepository;
    private final SpellRepository spellRepository;
    private final BuffRepository buffRepository;
    private final ItemRepository itemRepository;
    private final WeaponRepository weaponRepository;
    private final ArmorRepository armorRepository;
    private final AccessoryRepository accessoryRepository;
    private final ClassFeatureRepository classFeatureRepository;
    private final RepositoryContentUsageSnapshotCollector usageSnapshotCollector;

    public RepositoryImportValidationSnapshotCollector(
            RPGClassRepository rpgClassRepository,
            RaceRepository raceRepository,
            FeatRepository featRepository,
            SpellRepository spellRepository,
            BuffRepository buffRepository,
            ItemRepository itemRepository,
            WeaponRepository weaponRepository,
            ArmorRepository armorRepository,
            AccessoryRepository accessoryRepository,
            ClassFeatureRepository classFeatureRepository,
            RepositoryContentUsageSnapshotCollector usageSnapshotCollector) {
        this.rpgClassRepository = Objects.requireNonNull(rpgClassRepository, "rpgClassRepository");
        this.raceRepository = Objects.requireNonNull(raceRepository, "raceRepository");
        this.featRepository = Objects.requireNonNull(featRepository, "featRepository");
        this.spellRepository = Objects.requireNonNull(spellRepository, "spellRepository");
        this.buffRepository = Objects.requireNonNull(buffRepository, "buffRepository");
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository");
        this.weaponRepository = Objects.requireNonNull(weaponRepository, "weaponRepository");
        this.armorRepository = Objects.requireNonNull(armorRepository, "armorRepository");
        this.accessoryRepository = Objects.requireNonNull(accessoryRepository, "accessoryRepository");
        this.classFeatureRepository = Objects.requireNonNull(classFeatureRepository, "classFeatureRepository");
        this.usageSnapshotCollector = Objects.requireNonNull(usageSnapshotCollector, "usageSnapshotCollector");
    }

    @Override
    @Transactional(readOnly = true)
    public AuthoringSnapshots load() {
        ContentSnapshot content = collectContent();
        return new AuthoringSnapshots(content, collectUsage(content));
    }

    private ContentSnapshot collectContent() {
        Map<String, List<ContentItemSnapshot>> itemsByType = new LinkedHashMap<>();
        itemsByType.put(ContentType.RPG_CLASSES.wireType(), snapshots(
                ContentType.RPG_CLASSES, rpgClassRepository.findAll(), RPGClass::getId, RPGClass::getName));
        itemsByType.put(ContentType.RACES.wireType(), snapshots(
                ContentType.RACES, raceRepository.findAll(), Race::getId, Race::getName));
        itemsByType.put(ContentType.FEATS.wireType(), snapshots(
                ContentType.FEATS, featRepository.findAll(), Feat::getId, Feat::getName));
        itemsByType.put(ContentType.SPELLS.wireType(), snapshots(
                ContentType.SPELLS, spellRepository.findAll(), Spell::getId, Spell::getName));
        itemsByType.put(ContentType.BUFFS.wireType(), snapshots(
                ContentType.BUFFS, buffRepository.findAll(), Buff::getId, Buff::getName));
        itemsByType.put(ContentType.ITEMS.wireType(), snapshots(
                ContentType.ITEMS, itemRepository.findAll(), Item::getId, Item::getName));
        itemsByType.put(ContentType.WEAPONS.wireType(), snapshots(
                ContentType.WEAPONS, weaponRepository.findAll(), Weapon::getId, Weapon::getName));
        itemsByType.put(ContentType.ARMORS.wireType(), snapshots(
                ContentType.ARMORS, armorRepository.findAll(), Armor::getId, Armor::getName));
        itemsByType.put(ContentType.ACCESSORIES.wireType(), snapshots(
                ContentType.ACCESSORIES, accessoryRepository.findAll(), Accessory::getId, Accessory::getName));
        itemsByType.put(ContentType.CLASS_FEATURES.wireType(), snapshots(
                ContentType.CLASS_FEATURES,
                classFeatureRepository.findAll(),
                ClassFeature::getId,
                ClassFeature::getName));
        return new ContentSnapshot(itemsByType);
    }

    private UsageSnapshot collectUsage(ContentSnapshot content) {
        ContentUsageSnapshot source = usageSnapshotCollector.collect();
        Map<ContentKey, LinkedHashMap<Long, UsageReference>> referencesByOwner = new LinkedHashMap<>();

        for (ContentUsageReference reference : source.references()) {
            UsageReference usage = new UsageReference(
                    "character",
                    reference.dependent().id(),
                    reference.dependent().name(),
                    reference.dependent().level(),
                    reference.dependent().characterClass());
            for (String wireType : wireTypes(reference, content)) {
                ContentKey key = new ContentKey(wireType, reference.target().id());
                referencesByOwner
                        .computeIfAbsent(key, ignored -> new LinkedHashMap<>())
                        .putIfAbsent(usage.ownerId(), usage);
            }
        }

        Map<ContentKey, List<UsageReference>> references = new LinkedHashMap<>();
        referencesByOwner.forEach((key, byOwner) ->
                references.put(key, List.copyOf(byOwner.values())));
        return new UsageSnapshot(references);
    }

    private static List<String> wireTypes(
            ContentUsageReference reference,
            ContentSnapshot content) {
        ContentUsageKind kind = reference.target().kind().canonical();
        if (kind != ContentUsageKind.ITEM) {
            return List.of(switch (kind) {
                case RPG_CLASS -> ContentType.RPG_CLASSES.wireType();
                case RACE -> ContentType.RACES.wireType();
                case FEAT -> ContentType.FEATS.wireType();
                case SPELL -> ContentType.SPELLS.wireType();
                case BUFF -> ContentType.BUFFS.wireType();
                case CLASS_FEATURE -> ContentType.CLASS_FEATURES.wireType();
                default -> throw new IllegalArgumentException("Unsupported usage kind: " + kind);
            });
        }

        List<String> itemTypes = new ArrayList<>();
        for (ContentType type : List.of(
                ContentType.ITEMS,
                ContentType.WEAPONS,
                ContentType.ARMORS,
                ContentType.ACCESSORIES)) {
            if (!content.findById(type.wireType(), reference.target().id()).isEmpty()) {
                itemTypes.add(type.wireType());
            }
        }
        return itemTypes;
    }

    private static <T> List<ContentItemSnapshot> snapshots(
            ContentType type,
            List<T> entities,
            Function<T, Long> id,
            Function<T, String> name) {
        if (entities == null) {
            return List.of();
        }
        return entities.stream()
                .filter(Objects::nonNull)
                .map(entity -> new ContentItemSnapshot(type, id.apply(entity), name.apply(entity)))
                .toList();
    }

}

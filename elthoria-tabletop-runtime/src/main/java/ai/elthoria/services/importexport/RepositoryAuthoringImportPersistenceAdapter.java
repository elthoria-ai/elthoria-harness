package ai.elthoria.services.importexport;

import ai.elthoria.authoring.api.AuthoringImportMutationResult;
import ai.elthoria.authoring.api.AuthoringImportOperation;
import ai.elthoria.authoring.api.AuthoringImportPersistence;
import ai.elthoria.authoring.api.AuthoringImportPlan;
import ai.elthoria.authoring.api.AuthoringImportPreparationResult;
import ai.elthoria.authoring.api.AuthoringSnapshotSource;
import ai.elthoria.authoring.api.AuthoringSnapshots;
import ai.elthoria.contenttooling.importvalidation.ContentItemSnapshot;
import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.contenttooling.importvalidation.ImportAction;
import ai.elthoria.contenttooling.importvalidation.ImportMode;
import ai.elthoria.contenttooling.importvalidation.ImportValidationResult;
import ai.elthoria.models.Buff;
import ai.elthoria.models.ClassFeature;
import ai.elthoria.models.Feat;
import ai.elthoria.models.RPGClass;
import ai.elthoria.models.Race;
import ai.elthoria.models.Spell;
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
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * App-owned JPA adapter for authoring import mutations.
 *
 * <p>The reusable runtime sees only opaque payloads and explicit mutation
 * results. Repository deletion, DTO-to-entity mapping, identifiers, and partial
 * failure messages remain local to the executable application.</p>
 */
@Component
public final class RepositoryAuthoringImportPersistenceAdapter {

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
    private final AuthoringSnapshotSource snapshots;

    public RepositoryAuthoringImportPersistenceAdapter(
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
            AuthoringSnapshotSource snapshots) {
        this.rpgClassRepository = Objects.requireNonNull(rpgClassRepository, "rpgClassRepository");
        this.raceRepository = Objects.requireNonNull(raceRepository, "raceRepository");
        this.featRepository = Objects.requireNonNull(featRepository, "featRepository");
        this.spellRepository = Objects.requireNonNull(spellRepository, "spellRepository");
        this.buffRepository = Objects.requireNonNull(buffRepository, "buffRepository");
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository");
        this.weaponRepository = Objects.requireNonNull(weaponRepository, "weaponRepository");
        this.armorRepository = Objects.requireNonNull(armorRepository, "armorRepository");
        this.accessoryRepository = Objects.requireNonNull(accessoryRepository, "accessoryRepository");
        this.classFeatureRepository = Objects.requireNonNull(
                classFeatureRepository,
                "classFeatureRepository");
        this.snapshots = Objects.requireNonNull(snapshots, "snapshots");
    }

    public AuthoringImportPersistence<RPGClassDTO> rpgClasses() {
        return persistence(
                ContentType.RPG_CLASSES,
                "class",
                rpgClassRepository::deleteAll,
                (dto, ignored) -> mapRpgClass(dto),
                RPGClass::setId,
                entity -> rpgClassRepository.save(entity),
                RPGClassDTO::getName);
    }

    public AuthoringImportPersistence<RaceDTO> races() {
        return persistence(
                ContentType.RACES,
                "race",
                raceRepository::deleteAll,
                (dto, ignored) -> dto.mapToEntity(),
                Race::setId,
                entity -> raceRepository.save(entity),
                RaceDTO::getName);
    }

    public AuthoringImportPersistence<FeatDTO> feats() {
        return persistence(
                ContentType.FEATS,
                "feat",
                featRepository::deleteAll,
                (dto, ignored) -> dto.mapToEntity(),
                Feat::setId,
                entity -> featRepository.save(entity),
                FeatDTO::getName);
    }

    public AuthoringImportPersistence<SpellDTO> spells() {
        return persistence(
                ContentType.SPELLS,
                "spell",
                spellRepository::deleteAll,
                (dto, ignored) -> dto.mapToEntity(),
                Spell::setId,
                entity -> spellRepository.save(entity),
                SpellDTO::getName);
    }

    public AuthoringImportPersistence<BuffDTO> buffs() {
        return persistence(
                ContentType.BUFFS,
                "buff",
                buffRepository::deleteAll,
                (dto, ignored) -> dto.mapToEntity(),
                Buff::setId,
                entity -> buffRepository.save(entity),
                BuffDTO::getName);
    }

    public AuthoringImportPersistence<ItemDTO> items() {
        return persistence(
                ContentType.ITEMS,
                "item",
                itemRepository::deleteAll,
                (dto, ignored) -> dto.mapToEntity(),
                Item::setId,
                entity -> itemRepository.save(entity),
                ItemDTO::getName);
    }

    public AuthoringImportPersistence<WeaponDTO> weapons() {
        return persistence(
                ContentType.WEAPONS,
                "weapon",
                weaponRepository::deleteAll,
                (dto, update) -> dto.mapToEntity(update),
                Weapon::setId,
                entity -> weaponRepository.save(entity),
                WeaponDTO::getName);
    }

    public AuthoringImportPersistence<ArmorDTO> armors() {
        return persistence(
                ContentType.ARMORS,
                "armor",
                armorRepository::deleteAll,
                (dto, update) -> dto.mapToEntity(update),
                Armor::setId,
                entity -> armorRepository.save(entity),
                ArmorDTO::getName);
    }

    public AuthoringImportPersistence<AccessoryDTO> accessories() {
        return persistence(
                ContentType.ACCESSORIES,
                "accessory",
                accessoryRepository::deleteAll,
                (dto, update) -> dto.mapToEntity(update),
                Accessory::setId,
                entity -> accessoryRepository.save(entity),
                AccessoryDTO::getName);
    }

    public AuthoringImportPersistence<ClassFeatureDTO> classFeatures() {
        return persistence(
                ContentType.CLASS_FEATURES,
                "class feature",
                classFeatureRepository::deleteAll,
                (dto, ignored) -> dto.mapToEntity(),
                ClassFeature::setId,
                entity -> classFeatureRepository.save(entity),
                ClassFeatureDTO::getName);
    }

    private static RPGClass mapRpgClass(RPGClassDTO dto) {
        if (dto.getCharacterClasses() != null) {
            dto.setCharacterClasses(null);
        }
        return dto.mapToEntity();
    }

    private <T, E> AuthoringImportPersistence<T> persistence(
            ContentType contentType,
            String subject,
            Runnable deleteAll,
            BiFunction<T, Boolean, E> mapper,
            BiConsumer<E, Long> identifier,
            Consumer<E> save,
            Function<T, String> name) {
        return new AuthoringImportPersistence<>() {
            private boolean replacing;

            @Override
            public AuthoringImportPreparationResult prepare(
                    AuthoringImportPlan<T> plan,
                    ImportValidationResult validation) {
                replacing = plan.batch().mode() == ImportMode.REPLACE;
                if (!replacing) {
                    return AuthoringImportPreparationResult.ready();
                }

                try {
                    AuthoringSnapshots current = Objects.requireNonNull(
                            snapshots.load(),
                            "snapshot source result");
                    List<ContentItemSnapshot> inUse = current.content()
                            .itemsOf(contentType.wireType())
                            .stream()
                            .filter(item -> current.usage().isInUse(
                                    contentType.wireType(),
                                    item.id()))
                            .toList();
                    if (!inUse.isEmpty()
                            || validation.items().stream().anyMatch(
                                    decision -> decision.action() == ImportAction.ARCHIVE)) {
                        String names = inUse.stream()
                                .map(ContentItemSnapshot::name)
                                .filter(Objects::nonNull)
                                .sorted()
                                .toList()
                                .toString();
                        return AuthoringImportPreparationResult.failed(
                                "replace requires archive support for in-use "
                                        + subject
                                        + " content"
                                        + (names.equals("[]") ? "" : ": " + names));
                    }
                    deleteAll.run();
                    return AuthoringImportPreparationResult.ready();
                } catch (Exception exception) {
                    String detail = exception.getMessage() == null
                            ? exception.getClass().getSimpleName()
                            : exception.getMessage();
                    return AuthoringImportPreparationResult.failed(
                            "Error preparing " + subject + " replacement: " + detail);
                }
            }

            @Override
            public AuthoringImportMutationResult apply(
                    AuthoringImportOperation<T> operation) {
                T payload = operation.payload();
                String itemName = payload == null ? null : name.apply(payload);
                try {
                    if (payload == null) {
                        return AuthoringImportMutationResult.failed(
                                error(subject, itemName, "payload is null"));
                    }

                    ImportAction action = replacing
                            ? ImportAction.ADD
                            : operation.decision().action();
                    if (action != ImportAction.ADD && action != ImportAction.UPDATE) {
                        return AuthoringImportMutationResult.failed(error(
                                subject,
                                itemName,
                                "unsupported persistence action: " + action.wireValue()));
                    }

                    E entity = Objects.requireNonNull(
                            mapper.apply(payload, action == ImportAction.UPDATE),
                            "DTO mapper result");
                    if (action == ImportAction.UPDATE) {
                        Long existingId = operation.decision().existingId();
                        if (existingId == null) {
                            return AuthoringImportMutationResult.failed(error(
                                    subject,
                                    itemName,
                                    "validated update has no existing id"));
                        }
                        identifier.accept(entity, existingId);
                    }
                    save.accept(entity);
                    return AuthoringImportMutationResult.applied(action);
                } catch (Exception exception) {
                    String detail = exception.getMessage() == null
                            ? exception.getClass().getSimpleName()
                            : exception.getMessage();
                    return AuthoringImportMutationResult.failed(
                            error(subject, itemName, detail));
                }
            }
        };
    }

    private static String error(String subject, String name, String detail) {
        return "Error processing " + subject + " '"
                + (name == null ? "<unnamed>" : name) + "': " + detail;
    }
}

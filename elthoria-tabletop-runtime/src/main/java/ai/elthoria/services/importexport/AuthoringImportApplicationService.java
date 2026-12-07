package ai.elthoria.services.importexport;

import ai.elthoria.authoring.api.AuthoringImportExecutionResult;
import ai.elthoria.authoring.api.AuthoringImportPersistence;
import ai.elthoria.contentio.ContentBundle;
import ai.elthoria.contentio.ContentImportBinding;
import ai.elthoria.contentio.ContentImportResult;
import ai.elthoria.contentio.ContentIoRuntime;
import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.contenttooling.importvalidation.ImportMode;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Transactional application facade for the reusable authoring executor.
 *
 * <p>The reusable archive runtime owns legacy mode parsing, source-indexed
 * descriptor construction, payload alignment, and execution ordering. This host
 * facade supplies DTO type/name bindings, transaction rollback policy, legacy
 * response mapping, and repository-backed persistence.</p>
 */
@Service
@Transactional
public class AuthoringImportApplicationService {

    private final ContentIoRuntime contentIo;
    private final RepositoryAuthoringImportPersistenceAdapter persistence;

    public AuthoringImportApplicationService(
            ContentIoRuntime contentIo,
            RepositoryAuthoringImportPersistenceAdapter persistence) {
        this.contentIo = Objects.requireNonNull(
                contentIo,
                "contentIo");
        this.persistence = Objects.requireNonNull(persistence, "persistence");
    }

    public Map<String, Object> importRPGClasses(List<RPGClassDTO> payloads, String mode) {
        return execute(
                ContentType.RPG_CLASSES,
                payloads,
                RPGClassDTO.class,
                mode,
                RPGClassDTO::getName,
                persistence.rpgClasses());
    }

    public Map<String, Object> importRaces(List<RaceDTO> payloads, String mode) {
        return execute(
                ContentType.RACES,
                payloads,
                RaceDTO.class,
                mode,
                RaceDTO::getName,
                persistence.races());
    }

    public Map<String, Object> importFeats(List<FeatDTO> payloads, String mode) {
        return execute(
                ContentType.FEATS,
                payloads,
                FeatDTO.class,
                mode,
                FeatDTO::getName,
                persistence.feats());
    }

    public Map<String, Object> importSpells(List<SpellDTO> payloads, String mode) {
        return execute(
                ContentType.SPELLS,
                payloads,
                SpellDTO.class,
                mode,
                SpellDTO::getName,
                persistence.spells());
    }

    public Map<String, Object> importBuffs(List<BuffDTO> payloads, String mode) {
        return execute(
                ContentType.BUFFS,
                payloads,
                BuffDTO.class,
                mode,
                BuffDTO::getName,
                persistence.buffs());
    }

    public Map<String, Object> importItems(List<ItemDTO> payloads, String mode) {
        return execute(
                ContentType.ITEMS,
                payloads,
                ItemDTO.class,
                mode,
                ItemDTO::getName,
                persistence.items());
    }

    public Map<String, Object> importWeapons(List<WeaponDTO> payloads, String mode) {
        return execute(
                ContentType.WEAPONS,
                payloads,
                WeaponDTO.class,
                mode,
                WeaponDTO::getName,
                persistence.weapons());
    }

    public Map<String, Object> importArmors(List<ArmorDTO> payloads, String mode) {
        return execute(
                ContentType.ARMORS,
                payloads,
                ArmorDTO.class,
                mode,
                ArmorDTO::getName,
                persistence.armors());
    }

    public Map<String, Object> importAccessories(
            List<AccessoryDTO> payloads,
            String mode) {
        return execute(
                ContentType.ACCESSORIES,
                payloads,
                AccessoryDTO.class,
                mode,
                AccessoryDTO::getName,
                persistence.accessories());
    }

    public Map<String, Object> importClassFeatures(
            List<ClassFeatureDTO> payloads,
            String mode) {
        return execute(
                ContentType.CLASS_FEATURES,
                payloads,
                ClassFeatureDTO.class,
                mode,
                ClassFeatureDTO::getName,
                persistence.classFeatures());
    }

    /**
     * Imports every section in a decoded, typed bundle inside one host
     * transaction and returns a transport-friendly aggregate response.
     */
    public Map<String, Object> importArchive(ContentBundle bundle, String mode) {
        BundleExecution execution = executeBundle(bundle, mode, false);
        return toArchiveResult(execution.result(), execution.rolledBack());
    }

    /**
     * Activates an archived bundle atomically. Unlike legacy incremental imports,
     * every unsuccessful activation mode rolls back all mutations in the host
     * transaction.
     */
    public Map<String, Object> activateArchive(ContentBundle bundle, String mode) {
        BundleExecution execution = executeBundle(bundle, mode, true);
        return toArchiveResult(execution.result(), execution.rolledBack());
    }

    private <T> Map<String, Object> execute(
            ContentType type,
            List<T> payloads,
            Class<T> payloadType,
            String mode,
            Function<T, String> name,
            AuthoringImportPersistence<T> mutation) {
        BundleExecution execution = executeBundle(
                ContentBundle.single(type, payloads),
                mode,
                false);
        AuthoringImportExecutionResult result = execution.result().result(type)
                .orElseThrow(() -> new IllegalStateException(
                        "Authoring runtime omitted " + type.wireType()));
        return toLegacyResult(result, execution.rolledBack());
    }

    private BundleExecution executeBundle(
            ContentBundle bundle,
            String mode,
            boolean rollbackOnAnyFailure) {
        ContentImportResult result = contentIo.importBundle(
                Objects.requireNonNull(bundle, "bundle"),
                mode,
                bindings());
        boolean rolledBack = !result.successful()
                && (rollbackOnAnyFailure
                        || ImportMode.REPLACE
                                == ImportMode.fromWireValue(mode).orElse(null));
        if (rolledBack
                && TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        }
        return new BundleExecution(result, rolledBack);
    }

    private List<ContentImportBinding<?>> bindings() {
        return List.of(
                binding(
                        ContentType.RPG_CLASSES,
                        RPGClassDTO.class,
                        RPGClassDTO::getName,
                        persistence.rpgClasses()),
                binding(
                        ContentType.RACES,
                        RaceDTO.class,
                        RaceDTO::getName,
                        persistence.races()),
                binding(
                        ContentType.FEATS,
                        FeatDTO.class,
                        FeatDTO::getName,
                        persistence.feats()),
                binding(
                        ContentType.SPELLS,
                        SpellDTO.class,
                        SpellDTO::getName,
                        persistence.spells()),
                binding(
                        ContentType.BUFFS,
                        BuffDTO.class,
                        BuffDTO::getName,
                        persistence.buffs()),
                binding(
                        ContentType.ITEMS,
                        ItemDTO.class,
                        ItemDTO::getName,
                        persistence.items()),
                binding(
                        ContentType.WEAPONS,
                        WeaponDTO.class,
                        WeaponDTO::getName,
                        persistence.weapons()),
                binding(
                        ContentType.ARMORS,
                        ArmorDTO.class,
                        ArmorDTO::getName,
                        persistence.armors()),
                binding(
                        ContentType.ACCESSORIES,
                        AccessoryDTO.class,
                        AccessoryDTO::getName,
                        persistence.accessories()),
                binding(
                        ContentType.CLASS_FEATURES,
                        ClassFeatureDTO.class,
                        ClassFeatureDTO::getName,
                        persistence.classFeatures()));
    }

    private static <T> ContentImportBinding<T> binding(
            ContentType type,
            Class<T> payloadType,
            Function<T, String> name,
            AuthoringImportPersistence<T> mutation) {
        return new ContentImportBinding<>(
                type,
                payloadType,
                name,
                mutation);
    }

    private static Map<String, Object> toLegacyResult(
            AuthoringImportExecutionResult result,
            boolean rolledBack) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("added", rolledBack ? 0 : result.added());
        response.put("updated", rolledBack ? 0 : result.updated());
        response.put("archived", rolledBack ? 0 : result.archived());
        response.put("skipped", result.skipped());
        response.put("failed", result.failed());
        response.put("errors", result.errors());
        response.put("canProceed", result.successful());
        return response;
    }

    private static Map<String, Object> toArchiveResult(
            ContentImportResult result,
            boolean rolledBack) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("added", rolledBack ? 0 : result.added());
        response.put("updated", rolledBack ? 0 : result.updated());
        response.put("archived", rolledBack ? 0 : result.archived());
        response.put("deleted", rolledBack ? 0 : result.deleted());
        response.put("skipped", result.skipped());
        response.put("failed", result.failed());
        response.put("errors", result.errors());
        response.put("canProceed", result.successful());

        Map<String, Map<String, Object>> sections = new LinkedHashMap<>();
        result.results().forEach((wireType, sectionResult) ->
                sections.put(
                        wireType,
                        toArchiveSectionResult(sectionResult, rolledBack)));
        response.put("sections", sections);
        return response;
    }

    private static Map<String, Object> toArchiveSectionResult(
            AuthoringImportExecutionResult result,
            boolean rolledBack) {
        Map<String, Object> section = new LinkedHashMap<>();
        section.put("added", rolledBack ? 0 : result.added());
        section.put("updated", rolledBack ? 0 : result.updated());
        section.put("archived", rolledBack ? 0 : result.archived());
        section.put("deleted", rolledBack ? 0 : result.deleted());
        section.put("skipped", result.skipped());
        section.put("failed", result.failed());
        section.put("errors", result.errors());
        section.put("canProceed", result.successful());
        return section;
    }

    private record BundleExecution(
            ContentImportResult result,
            boolean rolledBack) {
    }
}

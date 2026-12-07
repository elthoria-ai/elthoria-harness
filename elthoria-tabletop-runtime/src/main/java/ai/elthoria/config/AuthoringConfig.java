package ai.elthoria.config;

import ai.elthoria.authoring.api.AuthoringImportExecution;
import ai.elthoria.authoring.api.AuthoringImportValidation;
import ai.elthoria.authoring.api.AuthoringSnapshotSource;
import ai.elthoria.authoring.runtime.DefaultAuthoringImportExecution;
import ai.elthoria.authoring.runtime.DefaultAuthoringImportValidation;
import ai.elthoria.contentio.ContentArchiveActivationPlanner;
import ai.elthoria.contentio.ContentArchiveRuntime;
import ai.elthoria.contentio.ContentArchiveStore;
import ai.elthoria.contentio.ContentBundleCodec;
import ai.elthoria.contentio.ContentBundleDiffer;
import ai.elthoria.contentio.ContentDiffBinding;
import ai.elthoria.contentio.ContentDiffSchema;
import ai.elthoria.contentio.ContentIoRuntime;
import ai.elthoria.contentio.ContentPayloadSchema;
import ai.elthoria.contentio.DefaultContentArchiveActivationPlanner;
import ai.elthoria.contentio.DefaultContentArchiveRuntime;
import ai.elthoria.contentio.DefaultContentIoRuntime;
import ai.elthoria.contentio.FileSystemContentArchiveStore;
import ai.elthoria.contentio.JacksonContentBundleCodec;
import ai.elthoria.contentio.JacksonContentBundleDiffer;
import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.contenttooling.importvalidation.ImportValidator;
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
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;
import java.time.Clock;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Spring composition for the framework-neutral authoring runtime.
 */
@Configuration
public class AuthoringConfig {

    @Bean
    public AuthoringImportValidation authoringImportValidation(
            ImportValidator validator,
            AuthoringSnapshotSource snapshots) {
        return new DefaultAuthoringImportValidation(validator, snapshots);
    }

    @Bean
    public AuthoringImportExecution authoringImportExecution(
            AuthoringImportValidation validation) {
        return new DefaultAuthoringImportExecution(validation);
    }

    @Bean
    public ContentIoRuntime contentIoRuntime(AuthoringImportExecution execution) {
        return new DefaultContentIoRuntime(execution);
    }

    @Bean
    public ContentBundleCodec contentBundleCodec(ObjectMapper objectMapper) {
        return new JacksonContentBundleCodec(objectMapper);
    }

    @Bean
    public ContentBundleDiffer contentBundleDiffer(ObjectMapper objectMapper) {
        return new JacksonContentBundleDiffer(objectMapper);
    }

    @Bean
    public ContentArchiveStore contentArchiveStore(
            @Value("${elthoria.content-archive.directory:${user.home}/.elthoria/content-archives}")
            String archiveDirectory,
            ObjectMapper objectMapper) {
        return new FileSystemContentArchiveStore(Path.of(archiveDirectory), objectMapper);
    }

    @Bean
    public ContentArchiveRuntime contentArchiveRuntime(
            ContentBundleCodec codec,
            ContentArchiveStore store) {
        return new DefaultContentArchiveRuntime(codec, store, Clock.systemUTC());
    }

    @Bean
    public ContentArchiveActivationPlanner contentArchiveActivationPlanner(
            ContentArchiveRuntime archives,
            ContentIoRuntime contentIo,
            ContentBundleDiffer differ) {
        return new DefaultContentArchiveActivationPlanner(archives, contentIo, differ);
    }

    @Bean
    public ContentPayloadSchema authoringContentPayloadSchema() {
        Map<ContentType, Class<?>> payloadTypes = new EnumMap<>(ContentType.class);
        payloadTypes.put(ContentType.RPG_CLASSES, RPGClassDTO.class);
        payloadTypes.put(ContentType.RACES, RaceDTO.class);
        payloadTypes.put(ContentType.FEATS, FeatDTO.class);
        payloadTypes.put(ContentType.SPELLS, SpellDTO.class);
        payloadTypes.put(ContentType.BUFFS, BuffDTO.class);
        payloadTypes.put(ContentType.ITEMS, ItemDTO.class);
        payloadTypes.put(ContentType.WEAPONS, WeaponDTO.class);
        payloadTypes.put(ContentType.ARMORS, ArmorDTO.class);
        payloadTypes.put(ContentType.ACCESSORIES, AccessoryDTO.class);
        payloadTypes.put(ContentType.CLASS_FEATURES, ClassFeatureDTO.class);
        return new ContentPayloadSchema(payloadTypes);
    }

    @Bean
    public ContentDiffSchema authoringContentDiffSchema() {
        return new ContentDiffSchema(List.of(
                new ContentDiffBinding<>(
                        ContentType.RPG_CLASSES,
                        RPGClassDTO.class,
                        value -> value.getId(),
                        RPGClassDTO::getName),
                new ContentDiffBinding<>(
                        ContentType.RACES,
                        RaceDTO.class,
                        value -> value.getId(),
                        RaceDTO::getName),
                new ContentDiffBinding<>(
                        ContentType.FEATS,
                        FeatDTO.class,
                        value -> value.getId(),
                        FeatDTO::getName),
                new ContentDiffBinding<>(
                        ContentType.SPELLS,
                        SpellDTO.class,
                        value -> value.getId(),
                        SpellDTO::getName),
                new ContentDiffBinding<>(
                        ContentType.BUFFS,
                        BuffDTO.class,
                        value -> value.getId(),
                        BuffDTO::getName),
                new ContentDiffBinding<>(
                        ContentType.ITEMS,
                        ItemDTO.class,
                        value -> value.getId(),
                        ItemDTO::getName),
                new ContentDiffBinding<>(
                        ContentType.WEAPONS,
                        WeaponDTO.class,
                        value -> value.getId(),
                        WeaponDTO::getName),
                new ContentDiffBinding<>(
                        ContentType.ARMORS,
                        ArmorDTO.class,
                        value -> value.getId(),
                        ArmorDTO::getName),
                new ContentDiffBinding<>(
                        ContentType.ACCESSORIES,
                        AccessoryDTO.class,
                        value -> value.getId(),
                        AccessoryDTO::getName),
                new ContentDiffBinding<>(
                        ContentType.CLASS_FEATURES,
                        ClassFeatureDTO.class,
                        value -> value.getId(),
                        ClassFeatureDTO::getName)));
    }
}

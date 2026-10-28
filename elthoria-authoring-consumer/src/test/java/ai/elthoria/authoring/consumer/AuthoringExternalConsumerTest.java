package ai.elthoria.authoring.consumer;

import ai.elthoria.authoring.api.AuthoringImportExecution;
import ai.elthoria.authoring.api.AuthoringImportExecutionResult;
import ai.elthoria.authoring.api.AuthoringImportMutationResult;
import ai.elthoria.authoring.api.AuthoringImportOperation;
import ai.elthoria.authoring.api.AuthoringImportPersistence;
import ai.elthoria.authoring.api.AuthoringImportPlan;
import ai.elthoria.authoring.api.AuthoringImportPreparationResult;
import ai.elthoria.authoring.api.AuthoringImportStep;
import ai.elthoria.authoring.api.AuthoringImportStepStatus;
import ai.elthoria.authoring.api.AuthoringImportValidation;
import ai.elthoria.authoring.api.AuthoringSnapshotSource;
import ai.elthoria.authoring.api.AuthoringSnapshots;
import ai.elthoria.authoring.runtime.DefaultAuthoringImportExecution;
import ai.elthoria.authoring.runtime.DefaultAuthoringImportValidation;
import ai.elthoria.contenttooling.importvalidation.ContentItemSnapshot;
import ai.elthoria.contenttooling.importvalidation.ContentSnapshot;
import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.contenttooling.importvalidation.ImportAction;
import ai.elthoria.contenttooling.importvalidation.ImportBatch;
import ai.elthoria.contenttooling.importvalidation.ImportItemSnapshot;
import ai.elthoria.contenttooling.importvalidation.ImportMode;
import ai.elthoria.contenttooling.importvalidation.ImportValidationResult;
import ai.elthoria.contenttooling.importvalidation.ImportValidator;
import ai.elthoria.contenttooling.importvalidation.UsageSnapshot;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthoringExternalConsumerTest {

    private static final List<String> FORBIDDEN_ENTRY_PREFIXES = List.of(
            "ai/elthoria/models/",
            "ai/elthoria/repositories/",
            "ai/elthoria/services/",
            "ai/elthoria/controllers/",
            "ai/elthoria/application/",
            "ai/elthoria/worldsim/",
            "org/springframework/",
            "org/hibernate/",
            "javax/persistence/",
            "jakarta/persistence/",
            "BOOT-INF/");

    @Test
    void externalHostComposesValidationThroughThePublicAuthoringBoundary() {
        AuthoringSnapshotSource source = () -> new AuthoringSnapshots(
                new ContentSnapshot(Map.of(
                        ContentType.FEATS.wireType(),
                        List.of(new ContentItemSnapshot(ContentType.FEATS, 7L, "Power Attack")))),
                new UsageSnapshot(Map.of()));
        AuthoringImportValidation validation =
                new DefaultAuthoringImportValidation(new ImportValidator(), source);

        ImportValidationResult result = validation.validate(new ImportBatch(
                ImportMode.UPDATE,
                List.of(new ImportItemSnapshot(ContentType.FEATS, null, " power attack "))));

        assertTrue(result.canProceed());
        assertEquals(7L, result.items().get(0).existingId());
        assertEquals(ImportAction.UPDATE, result.items().get(0).action());

        AuthoringImportExecution execution =
                new DefaultAuthoringImportExecution(validation);
        AuthoringImportExecutionResult executed = execution.execute(
                new AuthoringImportPlan<>(
                        new ImportBatch(
                                ImportMode.UPDATE,
                                List.of(new ImportItemSnapshot(
                                        ContentType.FEATS,
                                        null,
                                        " power attack ",
                                        0))),
                        List.of("external payload")),
                operation -> {
                    assertEquals("external payload", operation.payload());
                    assertEquals(ImportAction.UPDATE, operation.decision().action());
                    return AuthoringImportMutationResult.applied(ImportAction.UPDATE);
                });

        assertTrue(executed.successful());
        assertEquals(1, executed.updated());
    }

    @Test
    void packagedJarsContainOnlyThePublicAuthoringSurface() throws IOException {
        assertJar(
                "authoring.api.jar.path",
                Set.of(
                        classEntry(AuthoringImportValidation.class),
                        classEntry(AuthoringImportExecution.class),
                        classEntry(AuthoringImportExecutionResult.class),
                        classEntry(AuthoringImportMutationResult.class),
                        classEntry(AuthoringImportOperation.class),
                        classEntry(AuthoringImportPersistence.class),
                        classEntry(AuthoringImportPlan.class),
                        classEntry(AuthoringImportPreparationResult.class),
                        classEntry(AuthoringImportStep.class),
                        classEntry(AuthoringImportStepStatus.class),
                        classEntry(AuthoringSnapshotSource.class),
                        classEntry(AuthoringSnapshots.class)));
        assertJar(
                "authoring.runtime.jar.path",
                Set.of(
                        classEntry(DefaultAuthoringImportExecution.class),
                        classEntry(DefaultAuthoringImportValidation.class)));
    }

    private static void assertJar(String property, Set<String> requiredEntries) throws IOException {
        String configuredPath = System.getProperty(property);
        assertNotNull(configuredPath, "Maven must pass " + property);
        Path jarPath = Path.of(configuredPath);
        assertTrue(Files.isRegularFile(jarPath), "Expected packaged JAR at " + jarPath.toAbsolutePath());

        try (JarFile jarFile = new JarFile(jarPath.toFile())) {
            Set<String> entries = jarFile.stream()
                    .map(JarEntry::getName)
                    .collect(Collectors.toSet());
            assertTrue(entries.containsAll(requiredEntries), "Missing public entries in " + jarPath);
            List<String> forbidden = entries.stream()
                    .filter(entry -> FORBIDDEN_ENTRY_PREFIXES.stream().anyMatch(entry::startsWith))
                    .sorted()
                    .toList();
            assertTrue(forbidden.isEmpty(), "Packaged authoring JAR contains host/framework entries: " + forbidden);
        }
    }

    private static String classEntry(Class<?> type) {
        return type.getName().replace('.', '/') + ".class";
    }
}

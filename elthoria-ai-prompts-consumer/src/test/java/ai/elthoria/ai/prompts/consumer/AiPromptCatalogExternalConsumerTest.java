package ai.elthoria.ai.prompts.consumer;

import ai.elthoria.ai.prompts.DefaultPromptTemplateCatalog;
import ai.elthoria.ai.prompts.PromptTemplateDefinition;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.jar.JarFile;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiPromptCatalogExternalConsumerTest {

    @Test
    void consumesCatalogWithoutSpringOrPersistence() {
        DefaultPromptTemplateCatalog catalog = new DefaultPromptTemplateCatalog();
        List<PromptTemplateDefinition> definitions = catalog.defaultTemplates();

        assertTrue(definitions.size() >= 20);
        assertTrue(definitions.stream().anyMatch(definition -> "GAME_MASTER_CONTEXT".equals(definition.getKey())));
        assertTrue(definitions.stream().anyMatch(definition -> "WORLD_SIM_ORACLE_PROTOCOL".equals(definition.getKey())));

        String composed = catalog.composePrompt(List.of("GAME_MASTER_CONTEXT", "WORLD_SIM_ORACLE_PROTOCOL"));
        assertTrue(composed.startsWith("# Game Master System Prompt"));
        assertTrue(composed.contains("LIVING WORLD SIMULATION"));
        assertTrue(catalog.defaultTemplateKeys().contains("GAME_MASTER_CONTEXT"));
    }

    @Test
    void packagedJarContainsOnlyReusablePromptSurface() throws IOException {
        Path jarPath = Path.of(System.getProperty("ai.prompts.jar.path"));
        try (JarFile jar = new JarFile(jarPath.toFile())) {
            Set<String> entries = jar.stream().map(entry -> entry.getName()).collect(Collectors.toSet());

            assertTrue(entries.contains("ai/elthoria/ai/prompts/DefaultPromptTemplateCatalog.class"));
            assertTrue(entries.contains("ai/elthoria/ai/prompts/PromptTemplateDefinition.class"));
            assertFalse(entries.stream().anyMatch(entry -> entry.startsWith("ai/elthoria/services/")));
            assertFalse(entries.stream().anyMatch(entry -> entry.startsWith("ai/elthoria/repositories/")));
            assertFalse(entries.stream().anyMatch(entry -> entry.startsWith("org/springframework/")));
            assertFalse(entries.stream().anyMatch(entry -> entry.startsWith("javax/persistence/")));
            assertFalse(entries.stream().anyMatch(entry -> entry.startsWith("com/fasterxml/jackson/")));
        }
    }
}

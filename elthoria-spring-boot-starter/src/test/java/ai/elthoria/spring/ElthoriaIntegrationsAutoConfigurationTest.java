package ai.elthoria.spring;

import ai.elthoria.worldsim.application.media.ProviderNeutralSceneMediaPlanner;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class ElthoriaIntegrationsAutoConfigurationTest {

    @Test
    void exposesReplaceableProviderNeutralMediaPlanner() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(
                ElthoriaIntegrationsAutoConfiguration.class
        )) {
            assertNotNull(context.getBean(ProviderNeutralSceneMediaPlanner.class));
        }
    }
}

package ai.elthoria.config;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

/** Ensures the compatibility DDL runs before Hibernate validates or updates the model. */
@Configuration(proxyBeanMethods = false)
public class InitiativeTrackerSchemaBridgeConfiguration {

    private static final String ENTITY_MANAGER_FACTORY = "entityManagerFactory";
    private static final String SCHEMA_BRIDGE = "initiativeTrackerSchemaBridge";

    @Bean
    static BeanFactoryPostProcessor initiativeTrackerSchemaBridgeDependency() {
        return beanFactory -> {
            if (!beanFactory.containsBeanDefinition(ENTITY_MANAGER_FACTORY)) return;
            BeanDefinition definition = beanFactory.getBeanDefinition(ENTITY_MANAGER_FACTORY);
            Set<String> dependencies = new LinkedHashSet<>();
            if (definition.getDependsOn() != null) {
                dependencies.addAll(Arrays.asList(definition.getDependsOn()));
            }
            dependencies.add(SCHEMA_BRIDGE);
            definition.setDependsOn(dependencies.toArray(String[]::new));
        };
    }
}

package ai.elthoria.spring;

import ai.elthoria.worldsim.application.media.ProviderNeutralSceneMediaPlanner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Optional host composition for the provider-neutral integration/media runtime.
 *
 * <p>The starter contributes only replaceable policy beans. Persistence entities,
 * provider credentials, transport, and asset storage remain application-owned.</p>
 */
@Configuration(proxyBeanMethods = false)
public class ElthoriaIntegrationsAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ProviderNeutralSceneMediaPlanner providerNeutralSceneMediaPlanner() {
        return new ProviderNeutralSceneMediaPlanner();
    }
}

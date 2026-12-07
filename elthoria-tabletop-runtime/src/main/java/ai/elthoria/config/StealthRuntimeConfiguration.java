package ai.elthoria.config;

import ai.elthoria.gameplay.stealth.StealthRuntime;
import ai.elthoria.services.StealthNpcStateStoreAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.security.SecureRandom;

/** Wires the shared stealth runtime onto the game's JPA store and real dice. */
@Configuration
public class StealthRuntimeConfiguration {

    @Bean
    public StealthRuntime stealthRuntime(StealthNpcStateStoreAdapter store) {
        SecureRandom random = new SecureRandom();
        return new StealthRuntime(store, () -> random.nextInt(20) + 1);
    }
}

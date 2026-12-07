package ai.elthoria.config;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Registers all Elthoria JPA entities and Spring Data repositories under {@code ai.elthoria}
 * so any host application (including {@code StandaloneMcpServerApplication} in
 * {@code ai.elthoria.mcp.server}) gets full headless tabletop persistence regardless of
 * its main class package.
 */
@Configuration
@EntityScan(basePackages = "ai.elthoria")
@EnableJpaRepositories(basePackages = "ai.elthoria")
public class TabletopJpaConfiguration {
}

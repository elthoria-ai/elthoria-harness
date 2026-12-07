package ai.elthoria.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;

import javax.annotation.PostConstruct;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Adds an explicit nullable race movement policy without interpreting legacy race data.
 * Existing databases are bridged before Hibernate; new schemas are finalized after refresh.
 */
@Configuration(proxyBeanMethods = false)
public class RaceMovementSchemaBridge {

    @Autowired
    private DataSource dataSource;

    /** Preserve other schema bridge dependencies while running before Hibernate schema work. */
    @Bean
    static BeanFactoryPostProcessor raceMovementSchemaBridgeDependency() {
        return beanFactory -> {
            if (!beanFactory.containsBeanDefinition("entityManagerFactory")) return;
            BeanDefinition definition = beanFactory.getBeanDefinition("entityManagerFactory");
            Set<String> dependencies = new LinkedHashSet<>();
            if (definition.getDependsOn() != null) {
                dependencies.addAll(Arrays.asList(definition.getDependsOn()));
            }
            dependencies.add("raceMovementSchemaBridge");
            definition.setDependsOn(dependencies.toArray(String[]::new));
        };
    }

    @PostConstruct
    public void initialize() {
        try (Connection connection = dataSource.getConnection()) {
            if (!tableExists(connection, "RACE")) return;
            try (Statement statement = connection.createStatement()) {
                statement.execute("ALTER TABLE race ADD COLUMN IF NOT EXISTS armor_load_movement_policy VARCHAR(40)");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not initialize race movement policy schema", exception);
        }
    }

    /** A new database has no race table before Hibernate creates its schema. */
    @EventListener(ContextRefreshedEvent.class)
    public void initializeNewSchema() {
        initialize();
    }

    private static boolean tableExists(Connection connection, String table) throws SQLException {
        try (ResultSet tables = connection.getMetaData()
                .getTables(null, null, table, new String[]{"TABLE"})) {
            return tables.next();
        }
    }
}

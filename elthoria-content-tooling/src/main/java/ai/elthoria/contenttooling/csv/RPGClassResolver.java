package ai.elthoria.contenttooling.csv;

import ai.elthoria.models.RPGClass;

import java.util.Optional;

/**
 * Repository-neutral lookup boundary used while transforming spell class levels.
 */
@FunctionalInterface
public interface RPGClassResolver {

    Optional<RPGClass> resolve(String className);
}

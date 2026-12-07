package ai.elthoria.repositories;

import ai.elthoria.models.CustomTheme;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for custom theme persistence operations.
 */
@Repository
public interface CustomThemeRepository extends JpaRepository<CustomTheme, Long> {

    /**
     * Find a custom theme by its unique name
     */
    Optional<CustomTheme> findByName(String name);

    /**
     * Check if a theme with the given name exists
     */
    boolean existsByName(String name);

    /**
     * Find all themes ordered by display name
     */
    List<CustomTheme> findAllByOrderByDisplayNameAsc();

    /**
     * Delete a theme by name
     */
    void deleteByName(String name);
}

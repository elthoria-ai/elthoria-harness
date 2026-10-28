package ai.elthoria.application.port;

import ai.elthoria.contracts.themes.ThemeDefinition;
import ai.elthoria.contracts.themes.ThemeSelector;

import java.util.List;
import java.util.Optional;

/**
 * Application boundary for customizable visual themes and generated CSS.
 */
public interface ThemePort {

    List<ThemeDefinition> all();

    Optional<ThemeDefinition> byId(Long id);

    Optional<ThemeDefinition> byName(String name);

    ThemeDefinition create(ThemeDefinition theme);

    ThemeDefinition update(Long id, ThemeDefinition theme);

    void delete(Long id);

    Optional<String> cssById(Long id);

    Optional<String> cssByName(String name);

    ThemeDefinition template();

    String previewCss(ThemeDefinition theme);

    List<ThemeSelector> selectors();

    Optional<ThemeDefinition> duplicate(Long id);
}

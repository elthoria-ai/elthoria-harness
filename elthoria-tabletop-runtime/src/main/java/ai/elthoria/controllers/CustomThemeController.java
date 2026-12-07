package ai.elthoria.controllers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.application.port.ThemePort;
import ai.elthoria.contracts.themes.ThemeDefinition;
import ai.elthoria.contracts.themes.ThemeSelector;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for managing custom themes.
 */
@RestController
@RequestMapping("/api/custom-themes")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class CustomThemeController {

    private final ThemePort customThemeService;

    /**
     * Get all custom themes
     */
    @GetMapping
    public ResponseEntity<List<ThemeDefinition>> getAllThemes() {
        log.debug("REST request to get all custom themes");
        return ResponseEntity.ok(customThemeService.all());
    }

    /**
     * Get a custom theme by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<ThemeDefinition> getThemeById(@PathVariable Long id) {
        log.debug("REST request to get custom theme by id: {}", id);
        return customThemeService.byId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get a custom theme by name
     */
    @GetMapping("/name/{name}")
    public ResponseEntity<ThemeDefinition> getThemeByName(@PathVariable String name) {
        log.debug("REST request to get custom theme by name: {}", name);
        return customThemeService.byName(name)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Create a new custom theme
     */
    @PostMapping
    public ResponseEntity<ThemeDefinition> createTheme(@RequestBody ThemeDefinition theme) {
        log.debug("REST request to create custom theme: {}", theme.displayName());
        try {
            ThemeDefinition created = customThemeService.create(theme);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (Exception e) {
            log.error("Error creating custom theme", e);
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Update an existing theme
     */
    @PutMapping("/{id}")
    public ResponseEntity<ThemeDefinition> updateTheme(@PathVariable Long id, @RequestBody ThemeDefinition theme) {
        log.debug("REST request to update custom theme: {}", id);
        try {
            ThemeDefinition updated = customThemeService.update(id, theme);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            log.error("Error updating custom theme", e);
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Delete a theme
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTheme(@PathVariable Long id) {
        log.debug("REST request to delete custom theme: {}", id);
        customThemeService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Get CSS for a specific theme
     */
    @GetMapping(value = "/{id}/css", produces = "text/css")
    public ResponseEntity<String> getThemeCss(@PathVariable Long id) {
        log.debug("REST request to get CSS for custom theme: {}", id);
        return customThemeService.cssById(id)
                .map(theme -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType("text/css"))
                        .body(theme))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get CSS for a theme by name
     */
    @GetMapping(value = "/name/{name}/css", produces = "text/css")
    public ResponseEntity<String> getThemeCssByName(@PathVariable String name) {
        log.debug("REST request to get CSS for custom theme by name: {}", name);
        return customThemeService.cssByName(name)
                .map(theme -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType("text/css"))
                        .body(theme))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get a default theme template (for starting new theme creation)
     */
    @GetMapping("/template")
    public ResponseEntity<ThemeDefinition> getThemeTemplate() {
        log.debug("REST request to get custom theme template");
        return ResponseEntity.ok(customThemeService.template());
    }

    /**
     * Preview CSS for a theme without saving
     */
    @PostMapping(value = "/preview-css", produces = "text/css")
    public ResponseEntity<String> previewThemeCss(@RequestBody ThemeDefinition theme) {
        log.debug("REST request to preview CSS for custom theme");
        String css = customThemeService.previewCss(theme);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/css"))
                .body(css);
    }

    /**
     * Get all themes as theme selector format (matching frontend Theme interface)
     */
    @GetMapping("/selector-format")
    public ResponseEntity<List<ThemeSelector>> getThemesForSelector() {
        log.debug("REST request to get custom themes in selector format");
        return ResponseEntity.ok(customThemeService.selectors());
    }

    /**
     * Duplicate an existing theme
     */
    @PostMapping("/{id}/duplicate")
    public ResponseEntity<ThemeDefinition> duplicateTheme(@PathVariable Long id) {
        log.debug("REST request to duplicate custom theme: {}", id);
        return customThemeService.duplicate(id)
                .map(created -> ResponseEntity.status(HttpStatus.CREATED).body(created))
                .orElse(ResponseEntity.notFound().build());
    }
}

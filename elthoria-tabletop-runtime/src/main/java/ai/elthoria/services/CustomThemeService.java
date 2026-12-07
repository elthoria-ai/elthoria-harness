package ai.elthoria.services;

import ai.elthoria.repositories.CustomThemeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.CustomTheme;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Service for managing custom themes.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CustomThemeService {

    private final CustomThemeRepository customThemeRepository;

    /**
     * Get all custom themes
     */
    public List<CustomTheme> getAllThemes() {
        return customThemeRepository.findAllByOrderByDisplayNameAsc();
    }

    /**
     * Get a theme by ID
     */
    public Optional<CustomTheme> getThemeById(Long id) {
        return customThemeRepository.findById(id);
    }

    /**
     * Get a theme by name
     */
    public Optional<CustomTheme> getThemeByName(String name) {
        return customThemeRepository.findByName(name);
    }

    /**
     * Create a new custom theme
     */
    @Transactional
    public CustomTheme createTheme(CustomTheme theme) {
        // Normalize the name to be URL-friendly
        String normalizedName = normalizeThemeName(theme.getDisplayName());
        theme.setName(normalizedName);

        // Check for duplicate name
        if (customThemeRepository.existsByName(normalizedName)) {
            // Append a number to make it unique
            int counter = 1;
            String baseName = normalizedName;
            while (customThemeRepository.existsByName(normalizedName)) {
                normalizedName = baseName + "-" + counter++;
            }
            theme.setName(normalizedName);
        }

        log.info("Creating custom theme: {} ({})", theme.getDisplayName(), theme.getName());
        return customThemeRepository.save(theme);
    }

    /**
     * Update an existing theme
     */
    @Transactional
    public CustomTheme updateTheme(Long id, CustomTheme updatedTheme) {
        return customThemeRepository.findById(id)
                .map(existing -> {
                    // Update all fields
                    existing.setDisplayName(updatedTheme.getDisplayName());
                    existing.setDescription(updatedTheme.getDescription());
                    existing.setEmoji(updatedTheme.getEmoji());
                    existing.setIsDarkTheme(updatedTheme.getIsDarkTheme());

                    // Primary colors
                    existing.setPrimaryRed(updatedTheme.getPrimaryRed());
                    existing.setPrimaryGreen(updatedTheme.getPrimaryGreen());
                    existing.setPrimaryBlue(updatedTheme.getPrimaryBlue());

                    // Accent colors
                    existing.setAccentRed(updatedTheme.getAccentRed());
                    existing.setAccentGreen(updatedTheme.getAccentGreen());
                    existing.setAccentBlue(updatedTheme.getAccentBlue());

                    // Warn colors
                    existing.setWarnRed(updatedTheme.getWarnRed());
                    existing.setWarnGreen(updatedTheme.getWarnGreen());
                    existing.setWarnBlue(updatedTheme.getWarnBlue());

                    // Background colors
                    existing.setBgStartRed(updatedTheme.getBgStartRed());
                    existing.setBgStartGreen(updatedTheme.getBgStartGreen());
                    existing.setBgStartBlue(updatedTheme.getBgStartBlue());
                    existing.setBgEndRed(updatedTheme.getBgEndRed());
                    existing.setBgEndGreen(updatedTheme.getBgEndGreen());
                    existing.setBgEndBlue(updatedTheme.getBgEndBlue());

                    // Card colors
                    existing.setCardRed(updatedTheme.getCardRed());
                    existing.setCardGreen(updatedTheme.getCardGreen());
                    existing.setCardBlue(updatedTheme.getCardBlue());
                    existing.setCardOpacity(updatedTheme.getCardOpacity());

                    // Toolbar colors
                    existing.setToolbarStartRed(updatedTheme.getToolbarStartRed());
                    existing.setToolbarStartGreen(updatedTheme.getToolbarStartGreen());
                    existing.setToolbarStartBlue(updatedTheme.getToolbarStartBlue());
                    existing.setToolbarEndRed(updatedTheme.getToolbarEndRed());
                    existing.setToolbarEndGreen(updatedTheme.getToolbarEndGreen());
                    existing.setToolbarEndBlue(updatedTheme.getToolbarEndBlue());

                    // Text colors
                    existing.setTextRed(updatedTheme.getTextRed());
                    existing.setTextGreen(updatedTheme.getTextGreen());
                    existing.setTextBlue(updatedTheme.getTextBlue());
                    existing.setTextMutedOpacity(updatedTheme.getTextMutedOpacity());

                    log.info("Updating custom theme: {} ({})", existing.getDisplayName(), existing.getName());
                    return customThemeRepository.save(existing);
                })
                .orElseThrow(() -> new RuntimeException("Theme not found with id: " + id));
    }

    /**
     * Delete a theme
     */
    @Transactional
    public void deleteTheme(Long id) {
        customThemeRepository.findById(id).ifPresent(theme -> {
            log.info("Deleting custom theme: {} ({})", theme.getDisplayName(), theme.getName());
            customThemeRepository.deleteById(id);
        });
    }

    /**
     * Generate CSS for a custom theme
     */
    public String generateThemeCss(CustomTheme theme) {
        String cssClass = theme.getCssClass();
        String primaryHex = theme.getPrimaryHex();
        String accentHex = theme.getAccentHex();
        String warnHex = theme.getWarnHex();

        StringBuilder css = new StringBuilder();

        // Root variables for this theme
        css.append(String.format("body.%s {\n", cssClass));
        css.append(String.format("  --theme-primary: %s;\n", primaryHex));
        css.append(String.format("  --theme-accent: %s;\n", accentHex));
        css.append(String.format("  --theme-warn: %s;\n", warnHex));
        css.append(String.format("  --theme-bg-start: %s;\n", theme.getBgStartHex()));
        css.append(String.format("  --theme-bg-end: %s;\n", theme.getBgEndHex()));
        css.append(String.format("  --theme-card-bg: %s;\n", theme.getCardRgba()));
        css.append(String.format("  --theme-toolbar-start: %s;\n", theme.getToolbarStartHex()));
        css.append(String.format("  --theme-toolbar-end: %s;\n", theme.getToolbarEndHex()));
        css.append(String.format("  --theme-text: %s;\n", theme.getTextHex()));
        css.append(String.format("  --theme-text-muted-opacity: %.2f;\n", theme.getTextMutedOpacity()));

        // Background gradient
        css.append(String.format("  background: linear-gradient(135deg, %s 0%%, %s 100%%) !important;\n",
                theme.getBgStartHex(), theme.getBgEndHex()));
        css.append("  min-height: 100vh;\n");
        css.append("  color: var(--theme-text);\n\n");

        // Card backgrounds
        css.append("  mat-card, .mat-mdc-card {\n");
        css.append(String.format("    background: %s !important;\n", theme.getCardRgba()));
        css.append(String.format("    border-left: 4px solid %s;\n", primaryHex));
        css.append("  }\n\n");

        // Toolbar gradient
        css.append("  mat-toolbar, .mat-toolbar {\n");
        css.append(String.format("    background: linear-gradient(90deg, %s 0%%, %s 100%%) !important;\n",
                theme.getToolbarStartHex(), theme.getToolbarEndHex()));
        if (theme.getIsDarkTheme()) {
            css.append("    color: white !important;\n");
        }
        css.append("  }\n\n");

        // Panel backgrounds
        css.append("  mat-expansion-panel, .mat-expansion-panel {\n");
        css.append(String.format("    background: rgba(%d, %d, %d, 0.9) !important;\n",
                theme.getCardRed(), theme.getCardGreen(), theme.getCardBlue()));
        css.append("  }\n\n");

        // Dialog backgrounds
        css.append("  .mat-mdc-dialog-surface {\n");
        css.append(String.format("    background: rgba(%d, %d, %d, 0.98) !important;\n",
                theme.getCardRed(), theme.getCardGreen(), theme.getCardBlue()));
        css.append("  }\n\n");

        // Sidenav backgrounds
        css.append("  mat-sidenav, .mat-drawer {\n");
        css.append(String.format("    background: rgba(%d, %d, %d, 0.98) !important;\n",
                theme.getBgStartRed(), theme.getBgStartGreen(), theme.getBgStartBlue()));
        css.append("  }\n\n");

        // Table backgrounds
        css.append("  .mat-mdc-table {\n");
        css.append(String.format("    background: rgba(%d, %d, %d, 0.9) !important;\n",
                theme.getCardRed(), theme.getCardGreen(), theme.getCardBlue()));
        css.append("  }\n\n");

        // Form field backgrounds
        css.append("  .mat-mdc-form-field .mat-mdc-text-field-wrapper {\n");
        css.append(String.format("    background: rgba(%d, %d, %d, 0.7) !important;\n",
                theme.getCardRed(), theme.getCardGreen(), theme.getCardBlue()));
        css.append("  }\n\n");

        // Buttons
        css.append("  .mat-mdc-raised-button.mat-primary, .mat-mdc-unelevated-button.mat-primary {\n");
        css.append(String.format("    background-color: %s !important;\n", primaryHex));
        if (theme.getIsDarkTheme() || isColorDark(theme.getPrimaryRed(), theme.getPrimaryGreen(), theme.getPrimaryBlue())) {
            css.append("    color: white !important;\n");
        } else {
            css.append("    color: rgba(0, 0, 0, 0.87) !important;\n");
        }
        css.append("  }\n\n");

        css.append("  .mat-mdc-raised-button.mat-accent, .mat-mdc-unelevated-button.mat-accent {\n");
        css.append(String.format("    background-color: %s !important;\n", accentHex));
        if (theme.getIsDarkTheme() || isColorDark(theme.getAccentRed(), theme.getAccentGreen(), theme.getAccentBlue())) {
            css.append("    color: white !important;\n");
        } else {
            css.append("    color: rgba(0, 0, 0, 0.87) !important;\n");
        }
        css.append("  }\n\n");

        // Agent Chat themed styles
        css.append("  .agent-chat-container {\n");
        css.append(String.format("    --agent-chat-bg: rgba(%d, %d, %d, 0.98);\n",
                theme.getBgStartRed(), theme.getBgStartGreen(), theme.getBgStartBlue()));
        css.append(String.format("    --agent-chat-text: %s;\n", theme.getTextHex()));
        css.append(String.format("    --agent-chat-header-bg: linear-gradient(90deg, rgba(%d, %d, %d, 0.1) 0%%, rgba(%d, %d, %d, 0.1) 100%%);\n",
                theme.getPrimaryRed(), theme.getPrimaryGreen(), theme.getPrimaryBlue(),
                theme.getAccentRed(), theme.getAccentGreen(), theme.getAccentBlue()));
        css.append(String.format("    --agent-chat-border: rgba(%d, %d, %d, 0.2);\n",
                theme.getPrimaryRed(), theme.getPrimaryGreen(), theme.getPrimaryBlue()));
        css.append(String.format("    --agent-chat-muted: rgba(%d, %d, %d, %.2f);\n",
                theme.getTextRed(), theme.getTextGreen(), theme.getTextBlue(), theme.getTextMutedOpacity()));
        css.append(String.format("    --agent-chat-bar-bg: rgba(%d, %d, %d, 0.9);\n",
                theme.getBgStartRed(), theme.getBgStartGreen(), theme.getBgStartBlue()));
        css.append(String.format("    --agent-chat-panel-bg: rgba(%d, %d, %d, 0.95);\n",
                theme.getBgEndRed(), theme.getBgEndGreen(), theme.getBgEndBlue()));
        css.append(String.format("    --agent-chat-hover-bg: rgba(%d, %d, %d, 0.08);\n",
                theme.getPrimaryRed(), theme.getPrimaryGreen(), theme.getPrimaryBlue()));
        css.append(String.format("    --agent-chat-active-bg: rgba(%d, %d, %d, 0.12);\n",
                theme.getPrimaryRed(), theme.getPrimaryGreen(), theme.getPrimaryBlue()));
        css.append(String.format("    --agent-chat-input-bg: rgba(%d, %d, %d, 0.95);\n",
                theme.getBgEndRed(), theme.getBgEndGreen(), theme.getBgEndBlue()));
        css.append(String.format("    --agent-chat-user-bg: %s;\n", primaryHex));
        css.append("    --agent-chat-user-text: white;\n");
        css.append(String.format("    --agent-chat-assistant-bg: rgba(%d, %d, %d, 0.08);\n",
                theme.getPrimaryRed(), theme.getPrimaryGreen(), theme.getPrimaryBlue()));
        css.append(String.format("    --agent-chat-assistant-text: %s;\n", theme.getTextHex()));
        css.append(String.format("    --agent-chat-system-bg: rgba(%d, %d, %d, 0.15);\n",
                theme.getAccentRed(), theme.getAccentGreen(), theme.getAccentBlue()));
        css.append(String.format("    --agent-chat-system-text: %s;\n", theme.getTextHex()));
        css.append(String.format("    --agent-chat-system-border: %s;\n", accentHex));
        css.append(String.format("    --agent-chat-code-bg: rgba(%d, %d, %d, 0.1);\n",
                theme.getPrimaryRed(), theme.getPrimaryGreen(), theme.getPrimaryBlue()));
        css.append(String.format("    --agent-chat-chip-bg: rgba(%d, %d, %d, 0.08);\n",
                theme.getPrimaryRed(), theme.getPrimaryGreen(), theme.getPrimaryBlue()));
        css.append(String.format("    --agent-chat-chip-hover-bg: rgba(%d, %d, %d, 0.15);\n",
                theme.getPrimaryRed(), theme.getPrimaryGreen(), theme.getPrimaryBlue()));
        css.append(String.format("    --agent-chat-empty-bg: rgba(%d, %d, %d, 0.5);\n",
                theme.getBgStartRed(), theme.getBgStartGreen(), theme.getBgStartBlue()));
        css.append(String.format("    --agent-chat-tag-bg: rgba(%d, %d, %d, 0.1);\n",
                theme.getPrimaryRed(), theme.getPrimaryGreen(), theme.getPrimaryBlue()));
        css.append(String.format("    border: 1px solid rgba(%d, %d, %d, 0.2);\n",
                theme.getPrimaryRed(), theme.getPrimaryGreen(), theme.getPrimaryBlue()));
        css.append(String.format("    box-shadow: 0 2px 8px rgba(%d, %d, %d, 0.1);\n",
                theme.getPrimaryRed(), theme.getPrimaryGreen(), theme.getPrimaryBlue()));
        css.append("  }\n");

        css.append("}\n");

        return css.toString();
    }

    /**
     * Determine if a color is dark (for contrast text calculation)
     */
    private boolean isColorDark(int r, int g, int b) {
        // Using relative luminance formula
        double luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255;
        return luminance < 0.5;
    }

    /**
     * Normalize theme name for URL/CSS usage
     */
    private String normalizeThemeName(String displayName) {
        return displayName.toLowerCase()
                .replaceAll("[^a-z0-9\\s]", "")
                .replaceAll("\\s+", "-")
                .trim();
    }

    /**
     * Create a default theme preset
     */
    public CustomTheme createDefaultTheme() {
        return CustomTheme.builder()
                .displayName("My Custom Theme")
                .description("A custom theme created by me")
                .emoji("\uD83C\uDFA8") // Artist palette emoji
                .isDarkTheme(false)
                // Primary - Material Blue
                .primaryRed(33)
                .primaryGreen(150)
                .primaryBlue(243)
                // Accent - Material Pink
                .accentRed(233)
                .accentGreen(30)
                .accentBlue(99)
                // Warn - Material Red
                .warnRed(244)
                .warnGreen(67)
                .warnBlue(54)
                // Background gradient
                .bgStartRed(250)
                .bgStartGreen(250)
                .bgStartBlue(255)
                .bgEndRed(240)
                .bgEndGreen(245)
                .bgEndBlue(255)
                // Card
                .cardRed(255)
                .cardGreen(255)
                .cardBlue(255)
                .cardOpacity(0.95)
                // Toolbar
                .toolbarStartRed(33)
                .toolbarStartGreen(150)
                .toolbarStartBlue(243)
                .toolbarEndRed(63)
                .toolbarEndGreen(81)
                .toolbarEndBlue(181)
                // Text
                .textRed(51)
                .textGreen(51)
                .textBlue(51)
                .textMutedOpacity(0.5)
                .build();
    }
}

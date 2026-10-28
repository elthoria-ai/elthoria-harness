package ai.elthoria.models;

import lombok.*;

import javax.persistence.*;

/**
 * Entity for storing user-created custom themes.
 * Custom themes allow users to define their own color schemes
 * using RGB values for various UI components.
 */
@Entity
@Table(name = "custom_themes")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomTheme {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Unique name for the theme (used as identifier)
     */
    @Column(nullable = false, unique = true)
    private String name;

    /**
     * Display name shown to users (can include emoji)
     */
    @Column(nullable = false)
    private String displayName;

    /**
     * Short description of the theme
     */
    @Column(length = 500)
    private String description;

    // ==================== Primary Color ====================
    /**
     * Primary color RGB values (main brand color)
     */
    @Column(nullable = false)
    private Integer primaryRed;

    @Column(nullable = false)
    private Integer primaryGreen;

    @Column(nullable = false)
    private Integer primaryBlue;

    // ==================== Accent Color ====================
    /**
     * Accent color RGB values (secondary highlight color)
     */
    @Column(nullable = false)
    private Integer accentRed;

    @Column(nullable = false)
    private Integer accentGreen;

    @Column(nullable = false)
    private Integer accentBlue;

    // ==================== Warn Color ====================
    /**
     * Warn color RGB values (error/warning color)
     */
    @Column(nullable = false)
    private Integer warnRed;

    @Column(nullable = false)
    private Integer warnGreen;

    @Column(nullable = false)
    private Integer warnBlue;

    // ==================== Background Colors ====================
    /**
     * Background gradient start color
     */
    @Column(nullable = false)
    private Integer bgStartRed;

    @Column(nullable = false)
    private Integer bgStartGreen;

    @Column(nullable = false)
    private Integer bgStartBlue;

    /**
     * Background gradient end color
     */
    @Column(nullable = false)
    private Integer bgEndRed;

    @Column(nullable = false)
    private Integer bgEndGreen;

    @Column(nullable = false)
    private Integer bgEndBlue;

    // ==================== Card/Surface Colors ====================
    /**
     * Card background color RGB
     */
    @Column(nullable = false)
    private Integer cardRed;

    @Column(nullable = false)
    private Integer cardGreen;

    @Column(nullable = false)
    private Integer cardBlue;

    /**
     * Card background opacity (0.0 - 1.0)
     */
    @Column(nullable = false)
    private Double cardOpacity;

    // ==================== Toolbar Colors ====================
    /**
     * Toolbar gradient start color
     */
    @Column(nullable = false)
    private Integer toolbarStartRed;

    @Column(nullable = false)
    private Integer toolbarStartGreen;

    @Column(nullable = false)
    private Integer toolbarStartBlue;

    /**
     * Toolbar gradient end color
     */
    @Column(nullable = false)
    private Integer toolbarEndRed;

    @Column(nullable = false)
    private Integer toolbarEndGreen;

    @Column(nullable = false)
    private Integer toolbarEndBlue;

    // ==================== Text Colors ====================
    /**
     * Primary text color RGB
     */
    @Column(nullable = false)
    private Integer textRed;

    @Column(nullable = false)
    private Integer textGreen;

    @Column(nullable = false)
    private Integer textBlue;

    /**
     * Muted/secondary text opacity (0.0 - 1.0)
     */
    @Column(nullable = false)
    private Double textMutedOpacity;

    // ==================== Additional Settings ====================
    /**
     * Whether this is a dark theme (affects contrast text colors)
     */
    @Column(nullable = false)
    private Boolean isDarkTheme;

    /**
     * Custom emoji for the theme (displayed in theme selector)
     */
    @Column(length = 10)
    private String emoji;

    // ==================== Helper Methods ====================

    /**
     * Get primary color as hex string
     */
    public String getPrimaryHex() {
        return String.format("#%02x%02x%02x", primaryRed, primaryGreen, primaryBlue);
    }

    /**
     * Get accent color as hex string
     */
    public String getAccentHex() {
        return String.format("#%02x%02x%02x", accentRed, accentGreen, accentBlue);
    }

    /**
     * Get warn color as hex string
     */
    public String getWarnHex() {
        return String.format("#%02x%02x%02x", warnRed, warnGreen, warnBlue);
    }

    /**
     * Get background start color as hex string
     */
    public String getBgStartHex() {
        return String.format("#%02x%02x%02x", bgStartRed, bgStartGreen, bgStartBlue);
    }

    /**
     * Get background end color as hex string
     */
    public String getBgEndHex() {
        return String.format("#%02x%02x%02x", bgEndRed, bgEndGreen, bgEndBlue);
    }

    /**
     * Get card color as rgba string
     */
    public String getCardRgba() {
        return String.format("rgba(%d, %d, %d, %.2f)", cardRed, cardGreen, cardBlue, cardOpacity);
    }

    /**
     * Get toolbar start color as hex string
     */
    public String getToolbarStartHex() {
        return String.format("#%02x%02x%02x", toolbarStartRed, toolbarStartGreen, toolbarStartBlue);
    }

    /**
     * Get toolbar end color as hex string
     */
    public String getToolbarEndHex() {
        return String.format("#%02x%02x%02x", toolbarEndRed, toolbarEndGreen, toolbarEndBlue);
    }

    /**
     * Get text color as hex string
     */
    public String getTextHex() {
        return String.format("#%02x%02x%02x", textRed, textGreen, textBlue);
    }

    /**
     * Get CSS class name for this theme
     */
    public String getCssClass() {
        return "custom-theme-" + name.toLowerCase().replaceAll("[^a-z0-9]", "-");
    }

    /**
     * Get display name with emoji
     */
    public String getFullDisplayName() {
        if (emoji != null && !emoji.isEmpty()) {
            return emoji + " " + displayName;
        }
        return displayName;
    }
}

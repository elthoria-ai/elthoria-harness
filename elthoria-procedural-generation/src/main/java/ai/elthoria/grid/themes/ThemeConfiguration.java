package ai.elthoria.grid.themes;

import java.util.*;

/**
 * Configuration for theme-based content generation.
 * Allows combining multiple themes to create unique dungeons.
 */
public class ThemeConfiguration {
    private ThemeCategory primaryTheme;
    private List<ThemeCategory> secondaryThemes;
    private Map<String, Object> themeProperties;
    private int themeIntensity; // 1-10, how strongly themes are applied
    
    public ThemeConfiguration(ThemeCategory primaryTheme) {
        this.primaryTheme = primaryTheme;
        this.secondaryThemes = new ArrayList<>();
        this.themeProperties = new HashMap<>();
        this.themeIntensity = 5; // Default medium intensity
    }
    
    /**
     * Add a secondary theme to blend with the primary
     */
    public ThemeConfiguration addSecondaryTheme(ThemeCategory theme) {
        if (theme != primaryTheme && 
            primaryTheme.isCompatibleWith(theme) &&
            secondaryThemes.size() < 3) { // Max 3 secondary themes
            secondaryThemes.add(theme);
        }
        return this;
    }
    
    /**
     * Set how strongly themes influence generation (1-10)
     */
    public ThemeConfiguration setIntensity(int intensity) {
        this.themeIntensity = Math.max(1, Math.min(10, intensity));
        return this;
    }
    
    /**
     * Add custom theme property
     */
    public ThemeConfiguration addProperty(String key, Object value) {
        themeProperties.put(key, value);
        return this;
    }
    
    /**
     * Get all active themes (primary + secondary)
     */
    public List<ThemeCategory> getAllThemes() {
        List<ThemeCategory> all = new ArrayList<>();
        all.add(primaryTheme);
        all.addAll(secondaryThemes);
        return all;
    }
    
    /**
     * Check if a theme is active in this configuration
     */
    public boolean hasTheme(ThemeCategory theme) {
        return primaryTheme == theme || secondaryThemes.contains(theme);
    }
    
    /**
     * Get the weight/probability for the primary theme (0.0-1.0)
     */
    public double getPrimaryThemeWeight() {
        // Primary theme gets higher weight based on intensity
        return 0.5 + (themeIntensity * 0.05);
    }
    
    /**
     * Get the combined weight for secondary themes (0.0-1.0)
     */
    public double getSecondaryThemeWeight() {
        return 1.0 - getPrimaryThemeWeight();
    }
    
    /**
     * Get weight for a specific theme
     */
    public double getThemeWeight(ThemeCategory theme) {
        if (theme == primaryTheme) {
            return getPrimaryThemeWeight();
        } else if (secondaryThemes.contains(theme)) {
            // Distribute secondary weight evenly
            return getSecondaryThemeWeight() / secondaryThemes.size();
        }
        return 0.0;
    }
    
    // Getters
    public ThemeCategory getPrimaryTheme() {
        return primaryTheme;
    }
    
    public List<ThemeCategory> getSecondaryThemes() {
        return new ArrayList<>(secondaryThemes);
    }
    
    public int getThemeIntensity() {
        return themeIntensity;
    }
    
    public Map<String, Object> getThemeProperties() {
        return new HashMap<>(themeProperties);
    }
    
    public Object getProperty(String key) {
        return themeProperties.get(key);
    }
    
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Theme: ").append(primaryTheme.getDisplayName());
        if (!secondaryThemes.isEmpty()) {
            sb.append(" + ");
            sb.append(secondaryThemes.stream()
                .map(ThemeCategory::getDisplayName)
                .reduce((a, b) -> a + ", " + b)
                .orElse(""));
        }
        sb.append(" (Intensity: ").append(themeIntensity).append("/10)");
        return sb.toString();
    }
}

package ai.elthoria.application.adapter;

import ai.elthoria.application.port.ThemePort;
import ai.elthoria.contracts.themes.ThemeDefinition;
import ai.elthoria.contracts.themes.ThemeSelector;
import ai.elthoria.models.CustomTheme;
import ai.elthoria.services.CustomThemeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Compatibility adapter that keeps visual theme persistence and CSS generation
 * behind the provider-neutral theme port.
 */
@Component
@RequiredArgsConstructor
public class ThemeAdapter implements ThemePort {

    private final CustomThemeService themeService;

    @Override
    public List<ThemeDefinition> all() {
        return themeService.getAllThemes().stream()
                .map(ThemeAdapter::toContract)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<ThemeDefinition> byId(Long id) {
        return themeService.getThemeById(id).map(ThemeAdapter::toContract);
    }

    @Override
    public Optional<ThemeDefinition> byName(String name) {
        return themeService.getThemeByName(name).map(ThemeAdapter::toContract);
    }

    @Override
    public ThemeDefinition create(ThemeDefinition theme) {
        return toContract(themeService.createTheme(toEntity(theme)));
    }

    @Override
    public ThemeDefinition update(Long id, ThemeDefinition theme) {
        return toContract(themeService.updateTheme(id, toEntity(theme)));
    }

    @Override
    public void delete(Long id) {
        themeService.deleteTheme(id);
    }

    @Override
    public Optional<String> cssById(Long id) {
        return themeService.getThemeById(id).map(themeService::generateThemeCss);
    }

    @Override
    public Optional<String> cssByName(String name) {
        return themeService.getThemeByName(name).map(themeService::generateThemeCss);
    }

    @Override
    public ThemeDefinition template() {
        return toContract(themeService.createDefaultTheme());
    }

    @Override
    public String previewCss(ThemeDefinition theme) {
        return themeService.generateThemeCss(toEntity(theme));
    }

    @Override
    public List<ThemeSelector> selectors() {
        return themeService.getAllThemes().stream()
                .map(theme -> new ThemeSelector(
                        "custom-" + theme.getName(),
                        theme.getFullDisplayName(),
                        theme.getDescription(),
                        theme.getCssClass(),
                        "",
                        "true",
                        theme.getId() == null ? null : theme.getId().toString()))
                .collect(Collectors.toList());
    }

    @Override
    public Optional<ThemeDefinition> duplicate(Long id) {
        return themeService.getThemeById(id).map(existing -> {
            ThemeDefinition original = toContract(existing);
            ThemeDefinition copy = copyOf(original);
            return toContract(themeService.createTheme(toEntity(copy)));
        });
    }

    private static ThemeDefinition copyOf(ThemeDefinition theme) {
        return new ThemeDefinition(
                null,
                theme.name(),
                theme.displayName() + " (Copy)",
                theme.description(),
                theme.primaryRed(),
                theme.primaryGreen(),
                theme.primaryBlue(),
                theme.accentRed(),
                theme.accentGreen(),
                theme.accentBlue(),
                theme.warnRed(),
                theme.warnGreen(),
                theme.warnBlue(),
                theme.bgStartRed(),
                theme.bgStartGreen(),
                theme.bgStartBlue(),
                theme.bgEndRed(),
                theme.bgEndGreen(),
                theme.bgEndBlue(),
                theme.cardRed(),
                theme.cardGreen(),
                theme.cardBlue(),
                theme.cardOpacity(),
                theme.toolbarStartRed(),
                theme.toolbarStartGreen(),
                theme.toolbarStartBlue(),
                theme.toolbarEndRed(),
                theme.toolbarEndGreen(),
                theme.toolbarEndBlue(),
                theme.textRed(),
                theme.textGreen(),
                theme.textBlue(),
                theme.textMutedOpacity(),
                theme.isDarkTheme(),
                theme.emoji());
    }

    private static CustomTheme toEntity(ThemeDefinition theme) {
        return CustomTheme.builder()
                .id(theme.id())
                .name(theme.name())
                .displayName(theme.displayName())
                .description(theme.description())
                .primaryRed(theme.primaryRed())
                .primaryGreen(theme.primaryGreen())
                .primaryBlue(theme.primaryBlue())
                .accentRed(theme.accentRed())
                .accentGreen(theme.accentGreen())
                .accentBlue(theme.accentBlue())
                .warnRed(theme.warnRed())
                .warnGreen(theme.warnGreen())
                .warnBlue(theme.warnBlue())
                .bgStartRed(theme.bgStartRed())
                .bgStartGreen(theme.bgStartGreen())
                .bgStartBlue(theme.bgStartBlue())
                .bgEndRed(theme.bgEndRed())
                .bgEndGreen(theme.bgEndGreen())
                .bgEndBlue(theme.bgEndBlue())
                .cardRed(theme.cardRed())
                .cardGreen(theme.cardGreen())
                .cardBlue(theme.cardBlue())
                .cardOpacity(theme.cardOpacity())
                .toolbarStartRed(theme.toolbarStartRed())
                .toolbarStartGreen(theme.toolbarStartGreen())
                .toolbarStartBlue(theme.toolbarStartBlue())
                .toolbarEndRed(theme.toolbarEndRed())
                .toolbarEndGreen(theme.toolbarEndGreen())
                .toolbarEndBlue(theme.toolbarEndBlue())
                .textRed(theme.textRed())
                .textGreen(theme.textGreen())
                .textBlue(theme.textBlue())
                .textMutedOpacity(theme.textMutedOpacity())
                .isDarkTheme(theme.isDarkTheme())
                .emoji(theme.emoji())
                .build();
    }

    private static ThemeDefinition toContract(CustomTheme theme) {
        return new ThemeDefinition(
                theme.getId(),
                theme.getName(),
                theme.getDisplayName(),
                theme.getDescription(),
                theme.getPrimaryRed(),
                theme.getPrimaryGreen(),
                theme.getPrimaryBlue(),
                theme.getAccentRed(),
                theme.getAccentGreen(),
                theme.getAccentBlue(),
                theme.getWarnRed(),
                theme.getWarnGreen(),
                theme.getWarnBlue(),
                theme.getBgStartRed(),
                theme.getBgStartGreen(),
                theme.getBgStartBlue(),
                theme.getBgEndRed(),
                theme.getBgEndGreen(),
                theme.getBgEndBlue(),
                theme.getCardRed(),
                theme.getCardGreen(),
                theme.getCardBlue(),
                theme.getCardOpacity(),
                theme.getToolbarStartRed(),
                theme.getToolbarStartGreen(),
                theme.getToolbarStartBlue(),
                theme.getToolbarEndRed(),
                theme.getToolbarEndGreen(),
                theme.getToolbarEndBlue(),
                theme.getTextRed(),
                theme.getTextGreen(),
                theme.getTextBlue(),
                theme.getTextMutedOpacity(),
                theme.getIsDarkTheme(),
                theme.getEmoji());
    }
}

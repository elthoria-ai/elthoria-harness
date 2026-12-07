package ai.elthoria.application.adapter;

import ai.elthoria.application.port.IconCatalogPort;
import ai.elthoria.contracts.icons.IconAsset;
import ai.elthoria.contracts.icons.IconType;
import ai.elthoria.models.CustomIcon;
import ai.elthoria.services.CustomIconService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Compatibility adapter that translates the legacy custom-icon service into
 * reusable icon contracts.
 */
@Component
@RequiredArgsConstructor
public class IconCatalogAdapter implements IconCatalogPort {

    private final CustomIconService iconService;

    @Override
    public List<IconAsset> all() {
        return map(iconService.getAllCustomIcons());
    }

    @Override
    public Optional<IconAsset> byId(Long id) {
        return iconService.getCustomIconById(id).map(IconCatalogAdapter::toContract);
    }

    @Override
    public IconAsset create(IconAsset icon) {
        return toContract(iconService.createCustomIcon(toEntity(icon)));
    }

    @Override
    public IconAsset update(Long id, IconAsset icon) {
        CustomIcon entity = toEntity(icon);
        entity.setId(id);
        return toContract(iconService.updateCustomIcon(entity));
    }

    @Override
    public void delete(Long id) {
        iconService.deleteCustomIcon(id);
    }

    @Override
    public List<IconAsset> byType(IconType type) {
        return map(iconService.getCustomIconsByType(toLegacyType(type)));
    }

    @Override
    public List<IconAsset> current() {
        return map(iconService.getCustomIconsForCurrentCampaign());
    }

    @Override
    public List<IconAsset> byCampaign(Long campaignId) {
        return map(iconService.getCustomIconsByCampaign(campaignId));
    }

    @Override
    public List<IconAsset> currentByType(IconType type) {
        return map(iconService.getCustomIconsForCurrentCampaignAndType(toLegacyType(type)));
    }

    @Override
    public List<IconAsset> byCampaignAndType(Long campaignId, IconType type) {
        return map(iconService.getCustomIconsByCampaignAndType(campaignId, toLegacyType(type)));
    }

    @Override
    public String generateDefaultPath(String name, IconType type) {
        return iconService.generateDefaultIconPath(name, toLegacyType(type));
    }

    @Override
    public boolean existsByName(String name) {
        return iconService.existsByName(name);
    }

    private static List<IconAsset> map(List<CustomIcon> icons) {
        return icons.stream().map(IconCatalogAdapter::toContract).collect(Collectors.toList());
    }

    private static CustomIcon toEntity(IconAsset icon) {
        return CustomIcon.builder()
                .id(icon.id())
                .name(icon.name())
                .description(icon.description())
                .iconPath(icon.iconPath())
                .materialIconName(icon.materialIconName())
                .iconType(toLegacyType(icon.iconType()))
                .build();
    }

    private static IconAsset toContract(CustomIcon icon) {
        return new IconAsset(
                icon.getId(),
                icon.getName(),
                icon.getDescription(),
                icon.getIconPath(),
                icon.getMaterialIconName(),
                toContractType(icon.getIconType()),
                null);
    }

    private static ai.elthoria.models.IconType toLegacyType(IconType type) {
        return type == null ? null : ai.elthoria.models.IconType.valueOf(type.name());
    }

    private static IconType toContractType(ai.elthoria.models.IconType type) {
        return type == null ? null : IconType.valueOf(type.name());
    }
}

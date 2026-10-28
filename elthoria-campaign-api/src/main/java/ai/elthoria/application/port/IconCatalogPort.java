package ai.elthoria.application.port;

import ai.elthoria.contracts.icons.IconAsset;
import ai.elthoria.contracts.icons.IconType;

import java.util.List;
import java.util.Optional;

/**
 * Application boundary for reusable icon metadata and asset paths.
 */
public interface IconCatalogPort {

    List<IconAsset> all();

    Optional<IconAsset> byId(Long id);

    IconAsset create(IconAsset icon);

    IconAsset update(Long id, IconAsset icon);

    void delete(Long id);

    List<IconAsset> byType(IconType type);

    List<IconAsset> current();

    List<IconAsset> byCampaign(Long campaignId);

    List<IconAsset> currentByType(IconType type);

    List<IconAsset> byCampaignAndType(Long campaignId, IconType type);

    String generateDefaultPath(String name, IconType type);

    boolean existsByName(String name);
}

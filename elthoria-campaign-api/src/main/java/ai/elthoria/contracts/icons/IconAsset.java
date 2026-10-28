package ai.elthoria.contracts.icons;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Provider-neutral icon metadata shared by Play, Studio, and asset integrations.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record IconAsset(
        long id,
        String name,
        String description,
        String iconPath,
        String materialIconName,
        IconType iconType,
        Long campaignId
) {
}

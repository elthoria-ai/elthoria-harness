package ai.elthoria.contracts.character;

import java.util.List;

/**
 * Enabled character feature toggles used when verifying derived state.
 */
public record CharacterActiveFeatures(
        List<CharacterFeatureToggle> buffs,
        List<CharacterFeatureToggle> feats,
        List<CharacterFeatureToggle> classFeatures
) {
}
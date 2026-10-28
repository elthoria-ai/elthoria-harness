package ai.elthoria.contracts.character;

import java.util.List;

/**
 * Provider-neutral result for a character verification run.
 */
public record CharacterVerificationResult(
        boolean overallResult,
        String characterIdentifier,
        String description,
        List<CharacterComparisonResult> comparisonResults
) {
}
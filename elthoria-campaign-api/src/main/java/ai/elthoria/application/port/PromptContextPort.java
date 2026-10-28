package ai.elthoria.application.port;

import ai.elthoria.contracts.prompt.PromptContextOptions;

import java.util.List;

/**
 * Application boundary for composing campaign and character context for prompts.
 */
public interface PromptContextPort {

    String buildContext(
            Long campaignId,
            String gridContext,
            List<Long> characterIds,
            PromptContextOptions options);
}

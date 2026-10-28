package ai.elthoria.application.port;

import ai.elthoria.contracts.prompt.PromptTemplateDraft;
import ai.elthoria.contracts.prompt.PromptTemplateSummary;

import java.util.List;
import java.util.Optional;

/**
 * Application boundary for reusable agent prompt templates.
 */
public interface PromptTemplatePort {

    List<PromptTemplateSummary> list();

    List<PromptTemplateSummary> active();

    List<PromptTemplateSummary> byCategory(String category);

    List<PromptTemplateSummary> defaults();

    List<String> defaultKeys();

    Optional<PromptTemplateSummary> findByKey(String key);

    Optional<PromptTemplateSummary> find(Long id);

    PromptTemplateSummary create(PromptTemplateDraft draft);

    Optional<PromptTemplateSummary> update(Long id, PromptTemplateDraft draft);

    void delete(Long id);

    String compose(List<String> templateKeys);
}

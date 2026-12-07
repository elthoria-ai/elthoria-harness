package ai.elthoria.application.adapter;

import ai.elthoria.application.port.PromptTemplatePort;
import ai.elthoria.contracts.prompt.PromptTemplateDraft;
import ai.elthoria.contracts.prompt.PromptTemplateSummary;
import ai.elthoria.models.PromptTemplate;
import ai.elthoria.services.agent.PromptTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Compatibility adapter that keeps JPA prompt templates behind a reusable
 * provider-neutral port for Studio and agent integrations.
 */
@Service
@RequiredArgsConstructor
public class PromptTemplateAdapter implements PromptTemplatePort {

    private final PromptTemplateService templateService;

    @Override
    public List<PromptTemplateSummary> list() {
        return templateService.getAllTemplates().stream().map(PromptTemplateAdapter::map).toList();
    }

    @Override
    public List<PromptTemplateSummary> active() {
        return templateService.getActiveTemplates().stream().map(PromptTemplateAdapter::map).toList();
    }

    @Override
    public List<PromptTemplateSummary> byCategory(String category) {
        PromptTemplate.TemplateCategory parsed = PromptTemplate.TemplateCategory.valueOf(category);
        return templateService.getTemplatesByCategory(parsed).stream().map(PromptTemplateAdapter::map).toList();
    }

    @Override
    public List<PromptTemplateSummary> defaults() {
        return templateService.getDefaultTemplates().stream().map(PromptTemplateAdapter::map).toList();
    }

    @Override
    public List<String> defaultKeys() {
        return templateService.getDefaultTemplateKeys();
    }

    @Override
    public Optional<PromptTemplateSummary> findByKey(String key) {
        return templateService.getTemplate(key).map(PromptTemplateAdapter::map);
    }

    @Override
    public Optional<PromptTemplateSummary> find(Long id) {
        return templateService.getTemplateById(id).map(PromptTemplateAdapter::map);
    }

    @Override
    public PromptTemplateSummary create(PromptTemplateDraft draft) {
        PromptTemplate template = toModel(draft);
        template.setId(null);
        template.setBuiltIn(false);
        return map(templateService.saveTemplate(template));
    }

    @Override
    public Optional<PromptTemplateSummary> update(Long id, PromptTemplateDraft draft) {
        return templateService.getTemplateById(id).map(existing -> {
            PromptTemplate template = toModel(draft);
            if (existing.isBuiltIn()) {
                template.setKey(existing.getKey());
            }
            template.setId(id);
            template.setBuiltIn(existing.isBuiltIn());
            return map(templateService.saveTemplate(template));
        });
    }

    @Override
    public void delete(Long id) {
        templateService.deleteTemplate(id);
    }

    @Override
    public String compose(List<String> templateKeys) {
        return templateService.composePrompt(templateKeys);
    }

    private static PromptTemplate toModel(PromptTemplateDraft draft) {
        if (draft == null) {
            return PromptTemplate.builder().build();
        }
        return PromptTemplate.builder()
                .id(draft.id())
                .key(draft.key())
                .name(draft.name())
                .category(parseCategory(draft.category()))
                .content(draft.content())
                .description(draft.description())
                .orderIndex(draft.orderIndex() != null ? draft.orderIndex() : 0)
                .active(draft.active() != null ? draft.active() : true)
                .builtIn(draft.builtIn() != null && draft.builtIn())
                .includeByDefault(draft.includeByDefault() != null && draft.includeByDefault())
                .build();
    }

    private static PromptTemplate.TemplateCategory parseCategory(String category) {
        return category == null ? PromptTemplate.TemplateCategory.CUSTOM
                : PromptTemplate.TemplateCategory.valueOf(category);
    }

    private static PromptTemplateSummary map(PromptTemplate template) {
        return new PromptTemplateSummary(
                template.getId(),
                template.getKey(),
                template.getName(),
                template.getCategory() == null ? null : template.getCategory().name(),
                template.getContent(),
                template.getDescription(),
                template.getOrderIndex(),
                template.isActive(),
                template.isBuiltIn(),
                template.isIncludeByDefault(),
                template.getCreatedAt(),
                template.getUpdatedAt());
    }
}

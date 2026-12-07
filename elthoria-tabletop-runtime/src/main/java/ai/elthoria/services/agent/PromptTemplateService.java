package ai.elthoria.services.agent;

import ai.elthoria.ai.prompts.DefaultPromptTemplateCatalog;
import ai.elthoria.ai.prompts.PromptTemplateDefinition;
import ai.elthoria.models.PromptTemplate;
import ai.elthoria.repositories.PromptTemplateRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Spring/JPA adapter for the reusable prompt catalog.
 *
 * <p>The default prompt content lives in {@link DefaultPromptTemplateCatalog};
 * this service only maps definitions to the application's entity and owns
 * repository-backed CRUD.</p>
 */
@Slf4j
@Service
public class PromptTemplateService {

    private final PromptTemplateRepository templateRepository;
    private final DefaultPromptTemplateCatalog defaultCatalog;

    public PromptTemplateService(PromptTemplateRepository templateRepository) {
        this.templateRepository = templateRepository;
        this.defaultCatalog = new DefaultPromptTemplateCatalog();
    }

    @PostConstruct
    public void initialize() {
        defaultCatalog.defaultTemplates().forEach(this::createTemplate);
    }

    private void createTemplate(PromptTemplateDefinition definition) {
        Optional<PromptTemplate> existing = templateRepository.findByKey(definition.getKey());
        if (existing.isPresent()) {
            PromptTemplate existingTemplate = existing.get();
            if (existingTemplate.isBuiltIn()) {
                existingTemplate.setContent(definition.getContent());
                existingTemplate.setDescription(definition.getDescription());
                existingTemplate.setIncludeByDefault(definition.isIncludeByDefault());
                existingTemplate.setOrderIndex(definition.getOrderIndex());
                templateRepository.save(existingTemplate);
            }
            return;
        }
        templateRepository.save(toEntity(definition));
    }

    private PromptTemplate toEntity(PromptTemplateDefinition definition) {
        return PromptTemplate.builder()
                .key(definition.getKey())
                .name(definition.getName())
                .category(PromptTemplate.TemplateCategory.valueOf(definition.getCategory().name()))
                .content(definition.getContent())
                .description(definition.getDescription())
                .orderIndex(definition.getOrderIndex())
                .active(definition.isActive())
                .builtIn(definition.isBuiltIn())
                .includeByDefault(definition.isIncludeByDefault())
                .build();
    }

    public List<PromptTemplate> getAllTemplates() {
        return templateRepository.findAll();
    }

    public List<PromptTemplate> getActiveTemplates() {
        return templateRepository.findByActiveTrue();
    }

    public List<PromptTemplate> getTemplatesByCategory(PromptTemplate.TemplateCategory category) {
        return templateRepository.findByCategory(category);
    }

    public List<PromptTemplate> getDefaultTemplates() {
        return templateRepository.findByIncludeByDefaultTrue();
    }

    public Optional<PromptTemplate> getTemplate(String key) {
        return templateRepository.findByKey(key);
    }

    public Optional<PromptTemplate> getTemplateById(Long id) {
        return templateRepository.findById(id);
    }

    @Transactional
    public PromptTemplate saveTemplate(PromptTemplate template) {
        return templateRepository.save(template);
    }

    @Transactional
    public void deleteTemplate(Long id) {
        templateRepository.findById(id).ifPresent(template -> {
            if (!template.isBuiltIn()) {
                templateRepository.delete(template);
            } else {
                log.warn("Cannot delete built-in template: {}", template.getKey());
            }
        });
    }

    public String composePrompt(List<String> templateKeys) {
        return templateRepository.findByKeyIn(templateKeys)
                .stream()
                .filter(PromptTemplate::isActive)
                .sorted((a, b) -> Integer.compare(a.getOrderIndex(), b.getOrderIndex()))
                .map(template -> "# " + template.getName() + "\n\n" + template.getContent() + "\n\n")
                .collect(Collectors.joining());
    }

    public List<String> getDefaultTemplateKeys() {
        return templateRepository.findByIncludeByDefaultTrue()
                .stream()
                .sorted((a, b) -> Integer.compare(a.getOrderIndex(), b.getOrderIndex()))
                .map(PromptTemplate::getKey)
                .collect(Collectors.toList());
    }
}

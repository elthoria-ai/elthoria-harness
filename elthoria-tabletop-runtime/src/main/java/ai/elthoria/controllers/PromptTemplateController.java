package ai.elthoria.controllers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.application.port.PromptTemplatePort;
import ai.elthoria.contracts.prompt.PromptTemplateDraft;
import ai.elthoria.contracts.prompt.PromptTemplateSummary;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for prompt template management.
 */
@Slf4j
@RestController
@RequestMapping("/api/prompt-templates")
@RequiredArgsConstructor
public class PromptTemplateController {

    private final PromptTemplatePort templateService;

    /**
     * Get all templates.
     */
    @GetMapping
    public ResponseEntity<List<PromptTemplateSummary>> getAllTemplates() {
        return ResponseEntity.ok(templateService.list());
    }

    /**
     * Get active templates only.
     */
    @GetMapping("/active")
    public ResponseEntity<List<PromptTemplateSummary>> getActiveTemplates() {
        return ResponseEntity.ok(templateService.active());
    }

    /**
     * Get templates by category.
     */
    @GetMapping("/category/{category}")
    public ResponseEntity<List<PromptTemplateSummary>> getByCategory(
            @PathVariable String category) {
        return ResponseEntity.ok(templateService.byCategory(category));
    }

    /**
     * Get default templates (those included by default in new sessions).
     */
    @GetMapping("/defaults")
    public ResponseEntity<List<PromptTemplateSummary>> getDefaultTemplates() {
        return ResponseEntity.ok(templateService.defaults());
    }

    /**
     * Get default template keys.
     */
    @GetMapping("/defaults/keys")
    public ResponseEntity<List<String>> getDefaultTemplateKeys() {
        return ResponseEntity.ok(templateService.defaultKeys());
    }

    /**
     * Get a specific template by key.
     */
    @GetMapping("/key/{key}")
    public ResponseEntity<PromptTemplateSummary> getByKey(@PathVariable String key) {
        return templateService.findByKey(key)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get a specific template by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<PromptTemplateSummary> getById(@PathVariable Long id) {
        return templateService.find(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Create a new template.
     */
    @PostMapping
    public ResponseEntity<PromptTemplateSummary> createTemplate(@RequestBody PromptTemplateDraft template) {
        return ResponseEntity.ok(templateService.create(template));
    }

    /**
     * Update an existing template.
     */
    @PutMapping("/{id}")
    public ResponseEntity<PromptTemplateSummary> updateTemplate(
            @PathVariable Long id,
            @RequestBody PromptTemplateDraft template) {

        return templateService.update(id, template)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Delete a template (only non-built-in templates).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTemplate(@PathVariable Long id) {
        templateService.delete(id);
        return ResponseEntity.ok().build();
    }

    /**
     * Compose a prompt from multiple template keys.
     */
    @PostMapping("/compose")
    public ResponseEntity<String> composePrompt(@RequestBody List<String> templateKeys) {
        String composed = templateService.compose(templateKeys);
        return ResponseEntity.ok(composed);
    }

    /**
     * Preview a composed prompt with a sample message.
     */
    @PostMapping("/preview")
    public ResponseEntity<String> previewPrompt(
            @RequestBody PreviewRequest request) {
        String composed = templateService.compose(request.getTemplateKeys());
        return ResponseEntity.ok(composed + "\n\n## USER MESSAGE\n\n" + request.getSampleMessage());
    }

    public static class PreviewRequest {
        private List<String> templateKeys;
        private String sampleMessage;

        public List<String> getTemplateKeys() { return templateKeys; }
        public void setTemplateKeys(List<String> templateKeys) { this.templateKeys = templateKeys; }
        public String getSampleMessage() { return sampleMessage; }
        public void setSampleMessage(String sampleMessage) { this.sampleMessage = sampleMessage; }
    }
}

package ai.elthoria.controllers;

import ai.elthoria.models.Lorebook;
import ai.elthoria.models.LorebookEntry;
import ai.elthoria.models.dto.LorebookDTO;
import ai.elthoria.models.dto.LorebookEntryDTO;
import ai.elthoria.services.LorebookService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.persistence.EntityNotFoundException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * REST surface for lorebooks (keyword-triggered GM context). Until now lorebooks were
 * reachable only through MCP tools; this powers the Lore tab's lorebook manager.
 */
@RestController
@RequestMapping("/api/lorebooks")
public class LorebookController {

    @Autowired
    private LorebookService lorebookService;

    /**
     * List lorebooks. With campaignId: that campaign's books plus (by default) GLOBAL
     * books, since both feed seeding, drift validation, and GM activation.
     */
    @GetMapping
    public List<LorebookDTO> list(@RequestParam(required = false) Long campaignId,
                                  @RequestParam(required = false) String scope,
                                  @RequestParam(required = false, defaultValue = "true") boolean includeGlobal) {
        List<Lorebook> books = new ArrayList<>();
        if (campaignId != null) {
            books.addAll(lorebookService.getLorebooksByCampaign(campaignId));
            if (includeGlobal) {
                books.addAll(lorebookService.getLorebooksByScope(Lorebook.LorebookScope.GLOBAL));
            }
        } else if (scope != null && !scope.isBlank()) {
            books.addAll(lorebookService.getLorebooksByScope(
                    Lorebook.LorebookScope.valueOf(scope.trim().toUpperCase(Locale.ROOT))));
        } else {
            books.addAll(lorebookService.getAllLorebooks());
        }
        return books.stream()
                .sorted(Comparator.comparingInt(Lorebook::getPriority).reversed()
                        .thenComparing(Lorebook::getId))
                .map(Lorebook::mapToDTO)
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<LorebookDTO> get(@PathVariable Long id) {
        LorebookDTO dto = lorebookService.getLorebookWithEntries(id);
        return dto == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(dto);
    }

    @PostMapping
    public LorebookDTO create(@RequestBody LorebookDTO dto) {
        return lorebookService.createLorebook(dto).mapToDTO();
    }

    @PutMapping("/{id}")
    public LorebookDTO update(@PathVariable Long id, @RequestBody LorebookDTO dto) {
        return lorebookService.updateLorebook(id, dto).mapToDTO();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        lorebookService.deleteLorebook(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/entries")
    public List<LorebookEntryDTO> searchEntries(@PathVariable Long id,
                                                @RequestParam(required = false) String query) {
        return lorebookService.searchEntries(id, query).stream()
                .sorted(Comparator.comparingInt(LorebookEntry::getInsertionOrder)
                        .thenComparing(entry -> entry.getId() == null ? Long.MAX_VALUE : entry.getId()))
                .map(LorebookEntry::mapToDTO)
                .toList();
    }

    @PostMapping("/{id}/entries")
    public LorebookEntryDTO createEntry(@PathVariable Long id, @RequestBody LorebookEntryDTO dto) {
        return lorebookService.createEntry(id, dto).mapToDTO();
    }

    @PutMapping("/{id}/entries/{entryId}")
    public LorebookEntryDTO updateEntry(@PathVariable Long id, @PathVariable Long entryId,
                                        @RequestBody LorebookEntryDTO dto) {
        return lorebookService.updateEntry(id, entryId, dto).mapToDTO();
    }

    @DeleteMapping("/{id}/entries/{entryId}")
    public ResponseEntity<Void> deleteEntry(@PathVariable Long id, @PathVariable Long entryId) {
        lorebookService.deleteEntry(id, entryId);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<String> notFound(EntityNotFoundException e) {
        return ResponseEntity.status(404).body(e.getMessage());
    }
}

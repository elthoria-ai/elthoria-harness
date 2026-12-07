package ai.elthoria.services;

import ai.elthoria.models.Lorebook;
import ai.elthoria.models.LorebookEntry;
import ai.elthoria.models.dto.LorebookDTO;
import ai.elthoria.models.dto.LorebookEntryDTO;
import ai.elthoria.repositories.LorebookEntryRepository;
import ai.elthoria.repositories.LorebookRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Lorebook CRUD used by the REST controller, the MCP tools, and the world-sim lore
 * flows. DTOs are treated as full desired state (callers build them from the current
 * entity and apply changes), except null strings, which leave the field untouched.
 */
@Service
@Transactional
public class LorebookService {

    @Autowired
    private LorebookRepository lorebookRepository;

    @Autowired
    private LorebookEntryRepository lorebookEntryRepository;

    // ------------------------------------------------------------------
    // Books
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<Lorebook> getLorebooksByCampaign(Long campaignId) {
        return lorebookRepository.findByScopeAndCampaignId(Lorebook.LorebookScope.CAMPAIGN, campaignId);
    }

    @Transactional(readOnly = true)
    public List<Lorebook> getLorebooksByCharacter(Long characterId) {
        return lorebookRepository.findByScopeAndCharacterId(Lorebook.LorebookScope.CHARACTER, characterId);
    }

    @Transactional(readOnly = true)
    public List<Lorebook> getLorebooksByChatSession(Long chatSessionId) {
        return lorebookRepository.findByScopeAndChatSessionId(Lorebook.LorebookScope.CHAT_SESSION, chatSessionId);
    }

    @Transactional(readOnly = true)
    public List<Lorebook> getLorebooksByScope(Lorebook.LorebookScope scope) {
        return lorebookRepository.findByScope(scope);
    }

    @Transactional(readOnly = true)
    public List<Lorebook> getAllLorebooks() {
        return lorebookRepository.findAll();
    }

    @Transactional(readOnly = true)
    public LorebookDTO getLorebookWithEntries(Long lorebookId) {
        Lorebook book = lorebookRepository.findById(lorebookId).orElse(null);
        if (book == null) {
            return null;
        }
        List<LorebookEntry> entries = lorebookEntryRepository.findByLorebookId(lorebookId).stream()
                .sorted(Comparator.comparingInt(LorebookEntry::getInsertionOrder)
                        .thenComparing(entry -> entry.getId() == null ? Long.MAX_VALUE : entry.getId()))
                .toList();
        return book.mapToDTO(entries);
    }

    public Lorebook createLorebook(LorebookDTO dto) {
        Lorebook book = new Lorebook();
        applyBookFields(dto, book);
        return lorebookRepository.save(book);
    }

    public Lorebook updateLorebook(Long id, LorebookDTO dto) {
        Lorebook book = lorebookRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Lorebook not found: " + id));
        applyBookFields(dto, book);
        return lorebookRepository.save(book);
    }

    public void deleteLorebook(Long id) {
        if (!lorebookRepository.existsById(id)) {
            throw new EntityNotFoundException("Lorebook not found: " + id);
        }
        lorebookEntryRepository.deleteByLorebookId(id);
        lorebookRepository.deleteById(id);
    }

    // ------------------------------------------------------------------
    // Entries
    // ------------------------------------------------------------------

    public LorebookEntry createEntry(Long lorebookId, LorebookEntryDTO dto) {
        if (!lorebookRepository.existsById(lorebookId)) {
            throw new EntityNotFoundException("Lorebook not found: " + lorebookId);
        }
        LorebookEntry entry = new LorebookEntry();
        applyEntryFields(dto, entry);
        entry.setLorebookId(lorebookId);
        return lorebookEntryRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public Optional<LorebookEntry> getEntryById(Long entryId) {
        return lorebookEntryRepository.findById(entryId);
    }

    public LorebookEntry updateEntry(Long lorebookId, Long entryId, LorebookEntryDTO dto) {
        LorebookEntry entry = requireEntryInBook(lorebookId, entryId);
        applyEntryFields(dto, entry);
        return lorebookEntryRepository.save(entry);
    }

    public void deleteEntry(Long lorebookId, Long entryId) {
        LorebookEntry entry = requireEntryInBook(lorebookId, entryId);
        lorebookEntryRepository.delete(entry);
    }

    @Transactional(readOnly = true)
    public List<LorebookEntry> searchEntries(Long lorebookId, String query) {
        List<LorebookEntry> entries = lorebookEntryRepository.findByLorebookId(lorebookId);
        if (query == null || query.isBlank()) {
            return entries;
        }
        String needle = query.toLowerCase(Locale.ROOT);
        return entries.stream()
                .filter(entry -> containsIgnoreCase(entry.getKeys(), needle)
                        || containsIgnoreCase(entry.getSecondaryKeys(), needle)
                        || containsIgnoreCase(entry.getContent(), needle)
                        || containsIgnoreCase(entry.getComment(), needle))
                .toList();
    }

    // ------------------------------------------------------------------
    // Field mapping
    // ------------------------------------------------------------------

    private LorebookEntry requireEntryInBook(Long lorebookId, Long entryId) {
        LorebookEntry entry = lorebookEntryRepository.findById(entryId)
                .orElseThrow(() -> new EntityNotFoundException("Lorebook entry not found: " + entryId));
        if (lorebookId != null && !lorebookId.equals(entry.getLorebookId())) {
            throw new EntityNotFoundException(
                    "Entry " + entryId + " does not belong to lorebook " + lorebookId);
        }
        return entry;
    }

    private void applyBookFields(LorebookDTO dto, Lorebook book) {
        if (dto.getName() != null) {
            book.setName(dto.getName());
        }
        if (dto.getDescription() != null) {
            book.setDescription(dto.getDescription());
        }
        if (dto.getScope() != null) {
            book.setScope(parseEnum(Lorebook.LorebookScope.class, dto.getScope(), book.getScope()));
        }
        if (dto.getCampaignId() != null) {
            book.setCampaignId(dto.getCampaignId());
        }
        if (dto.getCharacterId() != null) {
            book.setCharacterId(dto.getCharacterId());
        }
        if (dto.getChatSessionId() != null) {
            book.setChatSessionId(dto.getChatSessionId());
        }
        book.setEnabled(dto.isEnabled());
        book.setRecursiveScanningEnabled(dto.isRecursiveScanningEnabled());
        book.setPriority(dto.getPriority());
        if (dto.getScanDepth() > 0) {
            book.setScanDepth(dto.getScanDepth());
        }
        if (dto.getTokenBudget() > 0) {
            book.setTokenBudget(dto.getTokenBudget());
        }
        if (dto.getInsertionPosition() != null) {
            book.setInsertionPosition(parseEnum(Lorebook.InsertionPosition.class,
                    dto.getInsertionPosition(), book.getInsertionPosition()));
        }
    }

    private void applyEntryFields(LorebookEntryDTO dto, LorebookEntry entry) {
        if (dto.getKeys() != null) {
            entry.setKeys(dto.getKeys());
        }
        if (dto.getSecondaryKeys() != null) {
            entry.setSecondaryKeys(dto.getSecondaryKeys());
        }
        if (dto.getContent() != null) {
            entry.setContent(dto.getContent());
        }
        if (dto.getComment() != null) {
            entry.setComment(dto.getComment());
        }
        if (dto.getInclusionGroup() != null) {
            entry.setInclusionGroup(dto.getInclusionGroup());
        }
        if (dto.getPosition() != null) {
            entry.setPosition(parseEnum(LorebookEntry.EntryPosition.class,
                    dto.getPosition(), entry.getPosition()));
        }
        entry.setConstant(dto.isConstant());
        entry.setEnabled(dto.isEnabled());
        entry.setSelective(dto.isSelective());
        entry.setCaseSensitive(dto.isCaseSensitive());
        entry.setUseRegex(dto.isUseRegex());
        entry.setInsertionOrder(dto.getInsertionOrder());
        entry.setPriority(dto.getPriority());
        entry.setDepth(dto.getDepth());
        entry.setSticky(dto.getSticky());
        entry.setCooldown(dto.getCooldown());
        entry.setDelay(dto.getDelay());
        entry.setProbability(dto.getProbability() > 0 ? Math.min(100, dto.getProbability()) : entry.getProbability());
        entry.setGroupWeight(dto.getGroupWeight() > 0 ? dto.getGroupWeight() : entry.getGroupWeight());
    }

    private <E extends Enum<E>> E parseEnum(Class<E> type, String raw, E fallback) {
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    private boolean containsIgnoreCase(String haystack, String lowerNeedle) {
        return haystack != null && haystack.toLowerCase(Locale.ROOT).contains(lowerNeedle);
    }
}

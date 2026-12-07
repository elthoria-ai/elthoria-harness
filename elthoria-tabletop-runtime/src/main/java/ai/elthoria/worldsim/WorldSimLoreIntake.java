package ai.elthoria.worldsim;

import ai.elthoria.models.Lorebook;
import ai.elthoria.models.LorebookEntry;
import ai.elthoria.repositories.LorebookEntryRepository;
import ai.elthoria.repositories.LorebookRepository;
import ai.elthoria.worldsim.dto.LoreIntakeApplyRequest;
import ai.elthoria.worldsim.dto.LoreIntakePreview;
import ai.elthoria.worldsim.dto.LoreIntakeRequest;
import ai.elthoria.worldsim.dto.LoreIntakeResult;
import ai.elthoria.worldsim.lore.WorldLoreIntakePolicy;
import ai.elthoria.worldsim.model.WorldSimState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Slf4j
@Component
public class WorldSimLoreIntake {

    private static final String BOOK_MARKER = "[world-sim:intake]";
    private static final int MAX_ENTRY_CONTENT = 7500;
    private static final int MAX_ENTRY_KEYS = 2000;

    @Autowired
    private WorldLoreIntakePolicy policy;
    @Autowired
    private WorldSimLoreReconciliationService reconciliationService;
    @Autowired(required = false)
    private LorebookRepository lorebookRepository;
    @Autowired(required = false)
    private LorebookEntryRepository lorebookEntryRepository;

    public LoreIntakePreview preview(WorldSimState state, LoreIntakeRequest request) {
        return policy.preview(state, request);
    }

    public LoreIntakeResult apply(WorldSimState state, Long gameId, LoreIntakeApplyRequest request) {
        LoreIntakeResult result = policy.apply(state, request);
        if (request != null && request.isPersistLore() && gameId != null) {
            persistLore(gameId, request.getSourceText(), policy.acceptedNames(request), result);
        }
        if (gameId != null && reconciliationService != null) {
            try {
                result.setValidation(reconciliationService.validate(gameId, state));
            } catch (RuntimeException e) {
                log.warn("Lore intake: post-apply validation failed for game {}: {}", gameId, e.getMessage());
            }
        }
        return result;
    }

private void persistLore(Long gameId, String sourceText, List<String> acceptedNames,
                             LoreIntakeResult result) {
        if (lorebookRepository == null || lorebookEntryRepository == null
                || sourceText == null || sourceText.isBlank()) {
            return;
        }
        try {
            Lorebook book = lorebookRepository
                    .findByScopeAndCampaignId(Lorebook.LorebookScope.CAMPAIGN, gameId).stream()
                    .filter(candidate -> candidate.getDescription() != null
                            && candidate.getDescription().contains(BOOK_MARKER))
                    .findFirst()
                    .orElseGet(() -> {
                        Lorebook created = new Lorebook();
                        created.setScope(Lorebook.LorebookScope.CAMPAIGN);
                        created.setCampaignId(gameId);
                        created.setName("Campaign Lore (intake)");
                        created.setDescription("Lore pasted through the world-sim intake flow. " + BOOK_MARKER);
                        created.setTokenBudget(2500);
                        return created;
                    });
            book.setEnabled(true);
            book = lorebookRepository.save(book);

            List<LorebookEntry> existingEntries = new ArrayList<>(lorebookEntryRepository
                    .findEnabledEntriesForLorebooks(List.of(book.getId())));
            int existing = existingEntries.size();
            String keys = String.join(",", acceptedNames);
            String persistedKeys = keys.length() > MAX_ENTRY_KEYS
                    ? keys.substring(0, MAX_ENTRY_KEYS) : keys;
            String text = sourceText.trim();
            for (int offset = 0, chunk = 0; offset < text.length(); offset += MAX_ENTRY_CONTENT, chunk++) {
                String content = text.substring(offset, Math.min(text.length(), offset + MAX_ENTRY_CONTENT));
                String comment = "world-sim lore intake" + (chunk > 0 ? " (cont. " + chunk + ")" : "");
                if (existingEntries.stream().anyMatch(candidate ->
                        isSameIntakeEntry(candidate, persistedKeys, content, comment))) {
                    continue;
                }
                LorebookEntry entry = LorebookEntry.builder()
                        .lorebookId(book.getId())
                        .keys(persistedKeys)
                        .content(content)
                        .comment(comment)
                        .insertionOrder((existing + chunk + 1) * 10)
                        .build();
                LorebookEntry saved = lorebookEntryRepository.save(entry);
                result.getLoreEntryIds().add(saved.getId());
                existingEntries.add(saved);
            }
        } catch (RuntimeException e) {
            log.warn("Lore intake: persisting lorebook entry failed for game {}: {}", gameId, e.getMessage());
        }
    }

    private boolean isSameIntakeEntry(LorebookEntry candidate, String keys, String content, String comment) {
        if (candidate == null || !candidate.isEnabled() || candidate.getComment() == null
                || !candidate.getComment().toLowerCase(Locale.ROOT).contains("world-sim lore intake")) {
            return false;
        }
        return normalizeLoreValue(candidate.getKeys()).equals(normalizeLoreValue(keys))
                && normalizeLoreValue(candidate.getContent()).equals(normalizeLoreValue(content))
                && normalizeLoreValue(candidate.getComment()).equals(normalizeLoreValue(comment));
    }

    private String normalizeLoreValue(String value) {
        return value == null ? "" : value.replace("\r\n", "\n").replace('\r', '\n').trim();
    }
}

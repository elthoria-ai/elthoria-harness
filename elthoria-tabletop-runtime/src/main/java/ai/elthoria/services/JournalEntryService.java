package ai.elthoria.services;

import ai.elthoria.repositories.ActRepository;
import ai.elthoria.repositories.JournalEntryRepository;
import ai.elthoria.models.JournalEntry;
import ai.elthoria.models.JournalEntry.EntryType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class JournalEntryService {

    @Autowired
    private JournalEntryRepository journalEntryRepository;

    @Autowired
    private ActRepository actRepository;

    /**
     * Creates a new journal entry for a specific act.
     *
     * @param actId   The ID of the act.
     * @param title   The title of the journal entry.
     * @param content The content of the journal entry.
     * @return The newly created JournalEntry object.
     */
    @Transactional
    public JournalEntry createJournalEntry(Long actId, String title, String content) {
        Long gameId = resolveGameIdFromAct(actId);
        JournalEntry journalEntry = JournalEntry.builder()
                .actId(actId)
                .gameId(gameId)
                .title(title)
                .content(content)
                .build();
        return journalEntryRepository.save(journalEntry);
    }

    /**
     * Creates a new journal entry using a JournalEntry object.
     *
     * @param journalEntry The JournalEntry object containing actId, title, and content.
     * @return The newly created JournalEntry object.
     */
    @Transactional
    public JournalEntry createJournalEntry(JournalEntry journalEntry) {
        if (journalEntry.getActId() == null && journalEntry.getGameId() == null) {
            throw new IllegalArgumentException("JournalEntry must have an actId or gameId.");
        }
        if (journalEntry.getTitle() == null || journalEntry.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("JournalEntry must have a title.");
        }
        if (journalEntry.getGameId() == null && journalEntry.getActId() != null) {
            journalEntry.setGameId(resolveGameIdFromAct(journalEntry.getActId()));
        }
        return journalEntryRepository.save(journalEntry);
    }

    /**
     * Retrieves all journal entries for a specific act, ordered by creation date (newest first).
     *
     * @param actId The ID of the act.
     * @return A list of journal entries.
     */
    @Transactional(readOnly = true)
    public List<JournalEntry> getJournalEntriesForAct(Long actId) {
        return journalEntryRepository.findByActIdOrderByCreatedAtDesc(actId);
    }

    /**
     * Retrieves a specific journal entry by its ID.
     *
     * @param id The ID of the journal entry.
     * @return An Optional containing the journal entry if found.
     */
    @Transactional(readOnly = true)
    public Optional<JournalEntry> getJournalEntryById(Long id) {
        return journalEntryRepository.findById(id);
    }

    /**
     * Updates an existing journal entry.
     *
     * @param id      The ID of the journal entry to update.
     * @param title   The new title for the journal entry.
     * @param content The new content for the journal entry.
     * @return The updated JournalEntry object.
     * @throws EntityNotFoundException if the journal entry with the given ID is not found.
     */
    @Transactional
    public JournalEntry updateJournalEntry(Long id, String title, String content) {
        JournalEntry existingEntry = journalEntryRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Journal entry not found with id: " + id));

        if (title != null) {
            existingEntry.setTitle(title);
        }
        if (content != null) {
            existingEntry.setContent(content);
        }

        return journalEntryRepository.save(existingEntry);
    }

    /**
     * Updates an existing journal entry using a JournalEntry object.
     *
     * @param id           The ID of the journal entry to update.
     * @param journalEntry The JournalEntry object containing the new title and content.
     * @return The updated JournalEntry object.
     * @throws EntityNotFoundException if the journal entry with the given ID is not found.
     */
    @Transactional
    public JournalEntry updateJournalEntry(Long id, JournalEntry journalEntry) {
        JournalEntry existingEntry = journalEntryRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Journal entry not found with id: " + id));

        if (journalEntry.getTitle() != null) {
            existingEntry.setTitle(journalEntry.getTitle());
        }
        if (journalEntry.getContent() != null) {
            existingEntry.setContent(journalEntry.getContent());
        }

        return journalEntryRepository.save(existingEntry);
    }

    /**
     * Deletes a specific journal entry by its ID.
     *
     * @param id The ID of the journal entry to delete.
     * @throws EntityNotFoundException if the journal entry with the given ID is not found.
     */
    @Transactional
    public void deleteJournalEntry(Long id) {
        if (!journalEntryRepository.existsById(id)) {
            throw new EntityNotFoundException("Journal entry not found with id: " + id);
        }
        journalEntryRepository.deleteById(id);
    }

    /**
     * Deletes all journal entries associated with a specific act.
     *
     * @param actId The ID of the act.
     */
    @Transactional
    public void deleteJournalEntriesForAct(Long actId) {
        journalEntryRepository.deleteByActId(actId);
    }

    // ===== Character Background Methods =====

    /**
     * Gets the background entry for a specific character.
     * Each character should have at most one background entry.
     *
     * @param characterId The ID of the character.
     * @return Optional containing the character's background if it exists.
     */
    @Transactional(readOnly = true)
    public Optional<JournalEntry> getCharacterBackground(Long characterId) {
        return journalEntryRepository.findByCharacterIdAndEntryType(characterId, EntryType.CHARACTER_BACKGROUND);
    }

    /**
     * Creates or updates a character's background entry.
     * If a background already exists for the character, it will be updated.
     * If not, a new background entry will be created.
     *
     * @param characterId The ID of the character.
     * @param title       The title of the background entry.
     * @param content     The background content/story.
     * @return The created or updated background entry.
     */
    @Transactional
    public JournalEntry saveCharacterBackground(Long characterId, String title, String content) {
        Optional<JournalEntry> existingBackground = getCharacterBackground(characterId);

        if (existingBackground.isPresent()) {
            // Update existing background
            JournalEntry entry = existingBackground.get();
            entry.setTitle(title);
            entry.setContent(content);
            return journalEntryRepository.save(entry);
        } else {
            // Create new background
            JournalEntry newBackground = JournalEntry.builder()
                    .characterId(characterId)
                    .entryType(EntryType.CHARACTER_BACKGROUND)
                    .title(title)
                    .content(content)
                    .build();
            return journalEntryRepository.save(newBackground);
        }
    }

    /**
     * Deletes a character's background entry.
     *
     * @param characterId The ID of the character.
     * @return true if a background was deleted, false if none existed.
     */
    @Transactional
    public boolean deleteCharacterBackground(Long characterId) {
        Optional<JournalEntry> background = getCharacterBackground(characterId);
        if (background.isPresent()) {
            journalEntryRepository.delete(background.get());
            return true;
        }
        return false;
    }

    /**
     * Gets all journal entries for a specific character.
     *
     * @param characterId The ID of the character.
     * @return List of journal entries for the character.
     */
    @Transactional(readOnly = true)
    public List<JournalEntry> getJournalEntriesForCharacter(Long characterId) {
        return journalEntryRepository.findByCharacterIdOrderByCreatedAtDesc(characterId);
    }

    /**
     * Gets all entries of a specific type.
     *
     * @param entryType The type of entries to retrieve.
     * @return List of journal entries of the specified type.
     */
    @Transactional(readOnly = true)
    public List<JournalEntry> getEntriesByType(EntryType entryType) {
        return journalEntryRepository.findByEntryTypeOrderByCreatedAtDesc(entryType);
    }

    /**
     * Gets all journal entries for a specific game and type.
     *
     * @param gameId The ID of the game.
     * @param entryType The type of entries to retrieve.
     * @return List of journal entries of the specified type for the game.
     */
    @Transactional(readOnly = true)
    public List<JournalEntry> getEntriesByGameAndType(Long gameId, EntryType entryType) {
        return journalEntryRepository.findByGameIdAndEntryTypeOrderByCreatedAtDesc(gameId, entryType);
    }

    /**
     * Deletes all journal entries for a specific character.
     *
     * @param characterId The ID of the character.
     */
    @Transactional
    public void deleteJournalEntriesForCharacter(Long characterId) {
        journalEntryRepository.deleteByCharacterId(characterId);
    }

    // ===== NPC Background Methods =====

    /**
     * Gets the background entry for a specific NPC.
     * Each NPC should have at most one background entry.
     *
     * @param npcId The ID of the NPC.
     * @return Optional containing the NPC's background if it exists.
     */
    @Transactional(readOnly = true)
    public Optional<JournalEntry> getNpcBackground(Long npcId) {
        return journalEntryRepository.findByNpcIdAndEntryType(npcId, EntryType.NPC_BACKGROUND);
    }

    /**
     * Creates or updates an NPC's background entry.
     * If a background already exists for the NPC, it will be updated.
     * If not, a new background entry will be created.
     *
     * @param npcId   The ID of the NPC.
     * @param title   The title of the background entry.
     * @param content The background content/story.
     * @return The created or updated background entry.
     */
    @Transactional
    public JournalEntry saveNpcBackground(Long npcId, String title, String content) {
        Optional<JournalEntry> existingBackground = getNpcBackground(npcId);

        if (existingBackground.isPresent()) {
            // Update existing background
            JournalEntry entry = existingBackground.get();
            entry.setTitle(title);
            entry.setContent(content);
            return journalEntryRepository.save(entry);
        } else {
            // Create new background
            JournalEntry newBackground = JournalEntry.builder()
                    .npcId(npcId)
                    .entryType(EntryType.NPC_BACKGROUND)
                    .title(title)
                    .content(content)
                    .build();
            return journalEntryRepository.save(newBackground);
        }
    }

    /**
     * Deletes an NPC's background entry.
     *
     * @param npcId The ID of the NPC.
     * @return true if a background was deleted, false if none existed.
     */
    @Transactional
    public boolean deleteNpcBackground(Long npcId) {
        Optional<JournalEntry> background = getNpcBackground(npcId);
        if (background.isPresent()) {
            journalEntryRepository.delete(background.get());
            return true;
        }
        return false;
    }

    /**
     * Gets all journal entries for a specific NPC.
     *
     * @param npcId The ID of the NPC.
     * @return List of journal entries for the NPC.
     */
    @Transactional(readOnly = true)
    public List<JournalEntry> getJournalEntriesForNpc(Long npcId) {
        return journalEntryRepository.findByNpcIdOrderByCreatedAtDesc(npcId);
    }

    /**
     * Deletes all journal entries for a specific NPC.
     *
     * @param npcId The ID of the NPC.
     */
    @Transactional
    public void deleteJournalEntriesForNpc(Long npcId) {
        journalEntryRepository.deleteByNpcId(npcId);
    }

    // ===== Batch Background Methods (for conversation context) =====

    /**
     * Gets backgrounds for multiple characters at once.
     *
     * @param characterIds List of character IDs.
     * @return List of background entries for the specified characters.
     */
    @Transactional(readOnly = true)
    public List<JournalEntry> getCharacterBackgrounds(List<Long> characterIds) {
        if (characterIds == null || characterIds.isEmpty()) {
            return List.of();
        }
        return journalEntryRepository.findByCharacterIdInAndEntryType(characterIds, EntryType.CHARACTER_BACKGROUND);
    }

    /**
     * Gets backgrounds for multiple NPCs at once.
     *
     * @param npcIds List of NPC IDs.
     * @return List of background entries for the specified NPCs.
     */
    @Transactional(readOnly = true)
    public List<JournalEntry> getNpcBackgrounds(List<Long> npcIds) {
        if (npcIds == null || npcIds.isEmpty()) {
            return List.of();
        }
        return journalEntryRepository.findByNpcIdInAndEntryType(npcIds, EntryType.NPC_BACKGROUND);
    }

    // ===== Location Methods =====

    @Transactional(readOnly = true)
    public List<JournalEntry> getJournalEntriesForLocation(Long locationId) {
        return journalEntryRepository.findByLocationIdOrderByCreatedAtDesc(locationId);
    }

    @Transactional
    public JournalEntry createLocationJournalEntry(Long locationId, String title, String content) {
        JournalEntry entry = JournalEntry.builder()
                .locationId(locationId)
                .entryType(JournalEntry.EntryType.LOCATION)
                .title(title)
                .content(content)
                .build();
        return journalEntryRepository.save(entry);
    }

    @Transactional
    public void deleteJournalEntriesForLocation(Long locationId) {
        journalEntryRepository.deleteByLocationId(locationId);
    }

    // ===== Game-scoped Methods =====

    /**
     * Retrieves all journal entries for a specific game.
     *
     * @param gameId The ID of the game.
     * @return A list of journal entries for the game, ordered by creation date descending.
     */
    @Transactional(readOnly = true)
    public List<JournalEntry> getJournalEntriesForGame(Long gameId) {
        return journalEntryRepository.findByGameIdOrderByCreatedAtDesc(gameId);
    }

    // ===== Admin / Batch Methods =====

    /**
     * Retrieves all journal entries in the system.
     *
     * @return A list of all journal entries, ordered by creation date descending.
     */
    @Transactional(readOnly = true)
    public List<JournalEntry> getAllJournalEntries() {
        return journalEntryRepository.findAll(
            Sort.by(Sort.Direction.DESC, "createdAt")
        );
    }

    /**
     * Searches all journal entries by title or content.
     *
     * @param term The search term.
     * @return A list of matching journal entries.
     */
    @Transactional(readOnly = true)
    public List<JournalEntry> searchJournalEntries(String term) {
        if (term == null || term.trim().isEmpty()) {
            return getAllJournalEntries();
        }
        return journalEntryRepository.searchByTitleOrContent(term.trim());
    }

    /**
     * Batch updates journal entries. Updates title, content, gameId, and actId.
     * For gameId and actId, a value of -1 is treated as "clear" (set to null).
     *
     * @param updates List of JournalEntry objects containing id and fields to update.
     * @return List of updated journal entries.
     */
    @Transactional
    public List<JournalEntry> batchUpdateJournalEntries(List<JournalEntry> updates) {
        List<JournalEntry> updatedEntries = new ArrayList<>();
        for (JournalEntry update : updates) {
            if (update.getId() == null) continue;
            Optional<JournalEntry> existingOpt = journalEntryRepository.findById(update.getId());
            if (existingOpt.isPresent()) {
                JournalEntry existing = existingOpt.get();
                if (update.getTitle() != null) {
                    existing.setTitle(update.getTitle());
                }
                if (update.getContent() != null) {
                    existing.setContent(update.getContent());
                }
                // Allow updating gameId: -1 means clear, any other value sets it
                if (update.getGameId() != null) {
                    existing.setGameId(update.getGameId() == -1L ? null : update.getGameId());
                }
                // Allow updating actId: -1 means clear, any other value sets it
                if (update.getActId() != null) {
                    existing.setActId(update.getActId() == -1L ? null : update.getActId());
                }
                updatedEntries.add(journalEntryRepository.save(existing));
            }
        }
        return updatedEntries;
    }

    /**
     * Batch deletes journal entries by their IDs.
     *
     * @param ids List of journal entry IDs to delete.
     */
    @Transactional
    public void batchDeleteJournalEntries(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return;
        for (Long id : ids) {
            if (journalEntryRepository.existsById(id)) {
                journalEntryRepository.deleteById(id);
            }
        }
    }

    /**
     * Resolves the gameId from an act's game relationship.
     *
     * @param actId The act ID.
     * @return The game ID, or null if not found.
     */
    private Long resolveGameIdFromAct(Long actId) {
        if (actId == null) return null;
        return actRepository.findById(actId)
                .map(act -> act.getGame() != null ? act.getGame().getId() : null)
                .orElse(null);
    }
}

package ai.elthoria.application.port;

import ai.elthoria.models.JournalEntry;
import ai.elthoria.models.JournalEntry.EntryType;

import java.util.List;
import java.util.Optional;

/**
 * Application boundary for the narrative journal and background experience.
 *
 * <p>JournalEntry remains on this compatibility port while its rich narrative
 * payload is extracted into versioned contracts.</p>
 */
public interface JournalEntryPort {

    JournalEntry createJournalEntry(Long actId, String title, String content);

    JournalEntry createJournalEntry(JournalEntry journalEntry);

    List<JournalEntry> getJournalEntriesForAct(Long actId);

    List<JournalEntry> getJournalEntriesForGame(Long gameId);

    Optional<JournalEntry> getJournalEntryById(Long id);

    JournalEntry updateJournalEntry(Long id, String title, String content);

    JournalEntry updateJournalEntry(Long id, JournalEntry journalEntry);

    void deleteJournalEntry(Long id);

    void deleteJournalEntriesForAct(Long actId);

    Optional<JournalEntry> getCharacterBackground(Long characterId);

    JournalEntry saveCharacterBackground(Long characterId, String title, String content);

    boolean deleteCharacterBackground(Long characterId);

    List<JournalEntry> getJournalEntriesForCharacter(Long characterId);

    List<JournalEntry> getEntriesByType(EntryType entryType);

    List<JournalEntry> getEntriesByGameAndType(Long gameId, EntryType entryType);

    Optional<JournalEntry> getNpcBackground(Long npcId);

    JournalEntry saveNpcBackground(Long npcId, String title, String content);

    boolean deleteNpcBackground(Long npcId);

    List<JournalEntry> getJournalEntriesForNpc(Long npcId);

    List<JournalEntry> getJournalEntriesForLocation(Long locationId);

    JournalEntry createLocationJournalEntry(Long locationId, String title, String content);

    void deleteJournalEntriesForLocation(Long locationId);

    List<JournalEntry> getCharacterBackgrounds(List<Long> characterIds);

    List<JournalEntry> getNpcBackgrounds(List<Long> npcIds);

    List<JournalEntry> getAllJournalEntries();

    List<JournalEntry> searchJournalEntries(String term);

    List<JournalEntry> batchUpdateJournalEntries(List<JournalEntry> updates);

    void batchDeleteJournalEntries(List<Long> ids);
}

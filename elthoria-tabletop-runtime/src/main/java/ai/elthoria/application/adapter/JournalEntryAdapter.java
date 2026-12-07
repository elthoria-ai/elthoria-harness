package ai.elthoria.application.adapter;

import ai.elthoria.application.port.JournalEntryPort;
import ai.elthoria.models.JournalEntry;
import ai.elthoria.models.JournalEntry.EntryType;
import ai.elthoria.services.JournalEntryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Compatibility adapter that keeps the legacy journal service behind the
 * reusable narrative application boundary.
 */
@Service
@RequiredArgsConstructor
public class JournalEntryAdapter implements JournalEntryPort {

    private final JournalEntryService journalEntryService;

    @Override
    public JournalEntry createJournalEntry(Long actId, String title, String content) {
        return journalEntryService.createJournalEntry(actId, title, content);
    }

    @Override
    public JournalEntry createJournalEntry(JournalEntry journalEntry) {
        return journalEntryService.createJournalEntry(journalEntry);
    }

    @Override
    public List<JournalEntry> getJournalEntriesForAct(Long actId) {
        return journalEntryService.getJournalEntriesForAct(actId);
    }

    @Override
    public List<JournalEntry> getJournalEntriesForGame(Long gameId) {
        return journalEntryService.getJournalEntriesForGame(gameId);
    }

    @Override
    public Optional<JournalEntry> getJournalEntryById(Long id) {
        return journalEntryService.getJournalEntryById(id);
    }

    @Override
    public JournalEntry updateJournalEntry(Long id, String title, String content) {
        return journalEntryService.updateJournalEntry(id, title, content);
    }

    @Override
    public JournalEntry updateJournalEntry(Long id, JournalEntry journalEntry) {
        return journalEntryService.updateJournalEntry(id, journalEntry);
    }

    @Override
    public void deleteJournalEntry(Long id) {
        journalEntryService.deleteJournalEntry(id);
    }

    @Override
    public void deleteJournalEntriesForAct(Long actId) {
        journalEntryService.deleteJournalEntriesForAct(actId);
    }

    @Override
    public Optional<JournalEntry> getCharacterBackground(Long characterId) {
        return journalEntryService.getCharacterBackground(characterId);
    }

    @Override
    public JournalEntry saveCharacterBackground(Long characterId, String title, String content) {
        return journalEntryService.saveCharacterBackground(characterId, title, content);
    }

    @Override
    public boolean deleteCharacterBackground(Long characterId) {
        return journalEntryService.deleteCharacterBackground(characterId);
    }

    @Override
    public List<JournalEntry> getJournalEntriesForCharacter(Long characterId) {
        return journalEntryService.getJournalEntriesForCharacter(characterId);
    }

    @Override
    public List<JournalEntry> getEntriesByType(EntryType entryType) {
        return journalEntryService.getEntriesByType(entryType);
    }

    @Override
    public List<JournalEntry> getEntriesByGameAndType(Long gameId, EntryType entryType) {
        return journalEntryService.getEntriesByGameAndType(gameId, entryType);
    }

    @Override
    public Optional<JournalEntry> getNpcBackground(Long npcId) {
        return journalEntryService.getNpcBackground(npcId);
    }

    @Override
    public JournalEntry saveNpcBackground(Long npcId, String title, String content) {
        return journalEntryService.saveNpcBackground(npcId, title, content);
    }

    @Override
    public boolean deleteNpcBackground(Long npcId) {
        return journalEntryService.deleteNpcBackground(npcId);
    }

    @Override
    public List<JournalEntry> getJournalEntriesForNpc(Long npcId) {
        return journalEntryService.getJournalEntriesForNpc(npcId);
    }

    @Override
    public List<JournalEntry> getJournalEntriesForLocation(Long locationId) {
        return journalEntryService.getJournalEntriesForLocation(locationId);
    }

    @Override
    public JournalEntry createLocationJournalEntry(Long locationId, String title, String content) {
        return journalEntryService.createLocationJournalEntry(locationId, title, content);
    }

    @Override
    public void deleteJournalEntriesForLocation(Long locationId) {
        journalEntryService.deleteJournalEntriesForLocation(locationId);
    }

    @Override
    public List<JournalEntry> getCharacterBackgrounds(List<Long> characterIds) {
        return journalEntryService.getCharacterBackgrounds(characterIds);
    }

    @Override
    public List<JournalEntry> getNpcBackgrounds(List<Long> npcIds) {
        return journalEntryService.getNpcBackgrounds(npcIds);
    }

    @Override
    public List<JournalEntry> getAllJournalEntries() {
        return journalEntryService.getAllJournalEntries();
    }

    @Override
    public List<JournalEntry> searchJournalEntries(String term) {
        return journalEntryService.searchJournalEntries(term);
    }

    @Override
    public List<JournalEntry> batchUpdateJournalEntries(List<JournalEntry> updates) {
        return journalEntryService.batchUpdateJournalEntries(updates);
    }

    @Override
    public void batchDeleteJournalEntries(List<Long> ids) {
        journalEntryService.batchDeleteJournalEntries(ids);
    }
}

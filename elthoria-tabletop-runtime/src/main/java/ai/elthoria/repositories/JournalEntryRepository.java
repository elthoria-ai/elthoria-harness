package ai.elthoria.repositories;

import ai.elthoria.models.JournalEntry;
import ai.elthoria.models.JournalEntry.EntryType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface JournalEntryRepository extends JpaRepository<JournalEntry, Long> {

    /**
     * Finds all journal entries associated with a specific act.
     *
     * @param actId The ID of the act.
     * @return A list of journal entries for the specified act, ordered by creation date descending.
     */
    List<JournalEntry> findByActIdOrderByCreatedAtDesc(Long actId);

    /**
     * Finds all journal entries of a specific type for an act.
     *
     * @param actId The ID of the act.
     * @param entryType The type of entry to filter by.
     * @return A list of journal entries matching the criteria.
     */
    List<JournalEntry> findByActIdAndEntryTypeOrderByCreatedAtDesc(Long actId, EntryType entryType);

    /**
     * Finds all journal entries for a specific character.
     *
     * @param characterId The ID of the character.
     * @return A list of journal entries for the character, ordered by creation date descending.
     */
    List<JournalEntry> findByCharacterIdOrderByCreatedAtDesc(Long characterId);

    /**
     * Finds journal entries for a character by entry type.
     *
     * @param characterId The ID of the character.
     * @param entryType The type of entry to filter by.
     * @return A list of journal entries matching the criteria.
     */
    List<JournalEntry> findByCharacterIdAndEntryTypeOrderByCreatedAtDesc(Long characterId, EntryType entryType);

    /**
     * Finds the character background entry for a specific character.
     * There should only be one background entry per character.
     *
     * @param characterId The ID of the character.
     * @return Optional containing the character's background entry if it exists.
     */
    Optional<JournalEntry> findByCharacterIdAndEntryType(Long characterId, EntryType entryType);

    /**
     * Finds all journal entries of a specific type.
     *
     * @param entryType The type of entry to filter by.
     * @return A list of journal entries of the specified type.
     */
    List<JournalEntry> findByEntryTypeOrderByCreatedAtDesc(EntryType entryType);

    /**
     * Deletes all journal entries associated with a specific act.
     * Useful when deleting the parent act.
     *
     * @param actId The ID of the act.
     */
    void deleteByActId(Long actId);

    /**
     * Deletes all journal entries for a specific character.
     *
     * @param characterId The ID of the character.
     */
    void deleteByCharacterId(Long characterId);

    // ===== NPC Background Methods =====

    /**
     * Finds all journal entries for a specific NPC.
     *
     * @param npcId The ID of the NPC.
     * @return A list of journal entries for the NPC, ordered by creation date descending.
     */
    List<JournalEntry> findByNpcIdOrderByCreatedAtDesc(Long npcId);

    /**
     * Finds journal entries for an NPC by entry type.
     *
     * @param npcId The ID of the NPC.
     * @param entryType The type of entry to filter by.
     * @return A list of journal entries matching the criteria.
     */
    List<JournalEntry> findByNpcIdAndEntryTypeOrderByCreatedAtDesc(Long npcId, EntryType entryType);

    /**
     * Finds the NPC background entry for a specific NPC.
     * There should only be one background entry per NPC.
     *
     * @param npcId The ID of the NPC.
     * @param entryType The entry type (should be NPC_BACKGROUND).
     * @return Optional containing the NPC's background entry if it exists.
     */
    Optional<JournalEntry> findByNpcIdAndEntryType(Long npcId, EntryType entryType);

    /**
     * Deletes all journal entries for a specific NPC.
     *
     * @param npcId The ID of the NPC.
     */
    void deleteByNpcId(Long npcId);

    /**
     * Finds backgrounds for multiple characters by their IDs.
     *
     * @param characterIds List of character IDs.
     * @param entryType The entry type (should be CHARACTER_BACKGROUND).
     * @return List of background entries.
     */
    List<JournalEntry> findByCharacterIdInAndEntryType(List<Long> characterIds, EntryType entryType);

    /**
     * Finds backgrounds for multiple NPCs by their IDs.
     *
     * @param npcIds List of NPC IDs.
     * @param entryType The entry type (should be NPC_BACKGROUND).
     * @return List of background entries.
     */
    List<JournalEntry> findByNpcIdInAndEntryType(List<Long> npcIds, EntryType entryType);

    /**
     * Finds all entries of a type within one game (e.g. every NPC_BACKGROUND
     * written for this campaign — the backstory-derived NPC signal).
     */
    List<JournalEntry> findByGameIdAndEntryType(Long gameId, EntryType entryType);

    /**
     * Finds every entry in a game that references an NPC. Used to scope the
     * global NPC table to "NPCs this campaign has actually touched".
     */
    List<JournalEntry> findByGameIdAndNpcIdIsNotNull(Long gameId);

    // ===== Location Methods =====

    List<JournalEntry> findByLocationIdOrderByCreatedAtDesc(Long locationId);

    void deleteByLocationId(Long locationId);

    // ===== Automation / Dedup Methods =====

    /**
     * Finds journal entries for an NPC with a specific title created after a given time.
     * Used by JournalAutomationService to deduplicate fact entries within a time window.
     *
     * @param npcId   The ID of the NPC.
     * @param title   The exact title to match.
     * @param after   Only return entries created after this timestamp.
     * @return List of matching journal entries.
     */
    List<JournalEntry> findByNpcIdAndTitleAndCreatedAtAfter(Long npcId, String title, java.time.LocalDateTime after);

    // ===== Game-scoped Methods =====

    /**
     * Finds all journal entries for a specific game.
     *
     * @param gameId The ID of the game.
     * @return A list of journal entries for the game, ordered by creation date descending.
     */
    List<JournalEntry> findByGameIdOrderByCreatedAtDesc(Long gameId);

    /**
     * Finds all journal entries for a specific game and entry type.
     *
     * @param gameId The ID of the game.
     * @param entryType The type of entry to filter by.
     * @return A list of journal entries matching the criteria.
     */
    List<JournalEntry> findByGameIdAndEntryTypeOrderByCreatedAtDesc(Long gameId, EntryType entryType);

    /**
     * Finds the most recent N journal entries for a game, ordered by id descending.
     * Used by NarrativeSceneService to populate recentNotes in the scene context.
     */
    @Query("SELECT j FROM JournalEntry j WHERE j.gameId = :gameId ORDER BY j.id DESC")
    org.springframework.data.domain.Page<JournalEntry> findTopByGameIdOrderByIdDesc(
            @Param("gameId") Long gameId,
            org.springframework.data.domain.Pageable pageable);

    // ===== Search Methods =====

    /**
     * Searches journal entries by title or content (case insensitive).
     *
     * @param searchTerm The search term.
     * @return List of matching journal entries, ordered by creation date descending.
     */
    @Query(
        "SELECT j FROM JournalEntry j WHERE " +
        "LOWER(j.title) LIKE LOWER(CONCAT('%', :term, '%')) OR " +
        "LOWER(j.content) LIKE LOWER(CONCAT('%', :term, '%')) " +
        "ORDER BY j.createdAt DESC"
    )
    List<JournalEntry> searchByTitleOrContent(@Param("term") String searchTerm);

    /**
     * Searches journal entries by title or content within a specific act.
     *
     * @param actId The act ID to scope the search.
     * @param searchTerm The search term.
     * @return List of matching journal entries.
     */
    @Query(
        "SELECT j FROM JournalEntry j WHERE j.actId = :actId AND (" +
        "LOWER(j.title) LIKE LOWER(CONCAT('%', :term, '%')) OR " +
        "LOWER(j.content) LIKE LOWER(CONCAT('%', :term, '%'))) " +
        "ORDER BY j.createdAt DESC"
    )
    List<JournalEntry> searchByActIdAndTitleOrContent(
        @Param("actId") Long actId,
        @Param("term") String searchTerm
    );

    /**
     * Finds all journal entries for acts belonging to a specific game.
     *
     * @param actIds List of act IDs belonging to the game.
     * @return List of journal entries.
     */
    @Query(
        "SELECT j FROM JournalEntry j WHERE j.actId IN :actIds ORDER BY j.createdAt DESC"
    )
    List<JournalEntry> findByActIdIn(@Param("actIds") List<Long> actIds);

    /**
     * Searches journal entries within a list of acts (game-scoped search).
     *
     * @param actIds List of act IDs belonging to the game.
     * @param searchTerm The search term.
     * @return List of matching journal entries.
     */
    @Query(
        "SELECT j FROM JournalEntry j WHERE j.actId IN :actIds AND (" +
        "LOWER(j.title) LIKE LOWER(CONCAT('%', :term, '%')) OR " +
        "LOWER(j.content) LIKE LOWER(CONCAT('%', :term, '%'))) " +
        "ORDER BY j.createdAt DESC"
    )
    List<JournalEntry> searchByActIdsAndTitleOrContent(
        @Param("actIds") List<Long> actIds,
        @Param("term") String searchTerm
    );
}

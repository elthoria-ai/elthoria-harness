package ai.elthoria.repositories;

import ai.elthoria.models.ChatFolder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChatFolderRepository extends JpaRepository<ChatFolder, Long> {

    /**
     * Find all root folders (folders without a parent) ordered by sort order
     */
    @Query("SELECT f FROM ChatFolder f WHERE f.parentFolder IS NULL ORDER BY f.sortOrder ASC, f.name ASC")
    List<ChatFolder> findRootFolders();

    /**
     * Find all root folders for a specific game
     */
    @Query("SELECT f FROM ChatFolder f WHERE f.parentFolder IS NULL AND f.game.id = :gameId ORDER BY f.sortOrder ASC, f.name ASC")
    List<ChatFolder> findRootFoldersByGameId(@Param("gameId") Long gameId);

    /**
     * Find all subfolders of a parent folder
     */
    @Query("SELECT f FROM ChatFolder f WHERE f.parentFolder.id = :parentId ORDER BY f.sortOrder ASC, f.name ASC")
    List<ChatFolder> findByParentFolderId(@Param("parentId") Long parentId);

    /**
     * Find folder by name within a parent folder
     */
    @Query("SELECT f FROM ChatFolder f WHERE f.name = :name AND f.parentFolder.id = :parentId")
    Optional<ChatFolder> findByNameAndParentFolderId(@Param("name") String name, @Param("parentId") Long parentId);

    /**
     * Find root folder by name
     */
    @Query("SELECT f FROM ChatFolder f WHERE f.name = :name AND f.parentFolder IS NULL")
    Optional<ChatFolder> findRootFolderByName(@Param("name") String name);

    /**
     * Find all folders for a specific game
     */
    @Query("SELECT f FROM ChatFolder f WHERE f.game.id = :gameId ORDER BY f.name ASC")
    List<ChatFolder> findAllByGameId(@Param("gameId") Long gameId);

    /**
     * Count sessions in a folder
     */
    @Query("SELECT COUNT(s) FROM ChatSession s WHERE s.folder.id = :folderId")
    long countSessionsInFolder(@Param("folderId") Long folderId);

    /**
     * Count files in a folder
     */
    @Query("SELECT COUNT(f) FROM ChatFolderFile f WHERE f.folder.id = :folderId")
    long countFilesInFolder(@Param("folderId") Long folderId);

    /**
     * Count subfolders
     */
    @Query("SELECT COUNT(f) FROM ChatFolder f WHERE f.parentFolder.id = :parentId")
    long countSubfolders(@Param("parentId") Long parentId);

    /**
     * Search folders by name (case-insensitive)
     */
    @Query("SELECT f FROM ChatFolder f WHERE LOWER(f.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) ORDER BY f.name ASC")
    List<ChatFolder> searchByName(@Param("searchTerm") String searchTerm);

    /**
     * Get all ancestor folder IDs for a given folder (for breadcrumb navigation)
     * Note: This returns folders from immediate parent up to root
     */
    @Query("SELECT f FROM ChatFolder f WHERE f.id IN " +
           "(SELECT pf.id FROM ChatFolder c JOIN c.parentFolder pf WHERE c.id = :folderId)")
    List<ChatFolder> findAncestors(@Param("folderId") Long folderId);
}

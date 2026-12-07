package ai.elthoria.repositories;

import ai.elthoria.models.ChatFolderFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChatFolderFileRepository extends JpaRepository<ChatFolderFile, Long> {

    /**
     * Find all files in a folder ordered by priority (descending) then name
     */
    @Query("SELECT f FROM ChatFolderFile f WHERE f.folder.id = :folderId ORDER BY f.priority DESC, f.name ASC")
    List<ChatFolderFile> findByFolderId(@Param("folderId") Long folderId);

    /**
     * Find all files in a folder that should be auto-injected into prompts
     */
    @Query("SELECT f FROM ChatFolderFile f WHERE f.folder.id = :folderId AND f.autoInject = true ORDER BY f.priority DESC, f.name ASC")
    List<ChatFolderFile> findAutoInjectFilesByFolderId(@Param("folderId") Long folderId);

    /**
     * Find file by name in a specific folder
     */
    @Query("SELECT f FROM ChatFolderFile f WHERE f.folder.id = :folderId AND f.name = :name")
    Optional<ChatFolderFile> findByFolderIdAndName(@Param("folderId") Long folderId, @Param("name") String name);

    /**
     * Find files by category in a folder
     */
    @Query("SELECT f FROM ChatFolderFile f WHERE f.folder.id = :folderId AND f.category = :category ORDER BY f.priority DESC, f.name ASC")
    List<ChatFolderFile> findByFolderIdAndCategory(@Param("folderId") Long folderId, @Param("category") ChatFolderFile.FileCategory category);

    /**
     * Find all files in a folder and its subfolders (recursive via folder IDs)
     */
    @Query("SELECT f FROM ChatFolderFile f WHERE f.folder.id IN :folderIds ORDER BY f.priority DESC, f.name ASC")
    List<ChatFolderFile> findByFolderIds(@Param("folderIds") List<Long> folderIds);

    /**
     * Find all auto-inject files in multiple folders
     */
    @Query("SELECT f FROM ChatFolderFile f WHERE f.folder.id IN :folderIds AND f.autoInject = true ORDER BY f.priority DESC, f.name ASC")
    List<ChatFolderFile> findAutoInjectFilesByFolderIds(@Param("folderIds") List<Long> folderIds);

    /**
     * Search files by name or description
     */
    @Query("SELECT f FROM ChatFolderFile f WHERE " +
           "LOWER(f.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(f.description) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(f.tags) LIKE LOWER(CONCAT('%', :searchTerm, '%')) " +
           "ORDER BY f.name ASC")
    List<ChatFolderFile> searchFiles(@Param("searchTerm") String searchTerm);

    /**
     * Find files by tag (tag is part of comma-separated tags field)
     */
    @Query("SELECT f FROM ChatFolderFile f WHERE LOWER(f.tags) LIKE LOWER(CONCAT('%', :tag, '%')) ORDER BY f.name ASC")
    List<ChatFolderFile> findByTag(@Param("tag") String tag);

    /**
     * Count files by category across all folders
     */
    @Query("SELECT f.category, COUNT(f) FROM ChatFolderFile f GROUP BY f.category")
    List<Object[]> countByCategory();

    /**
     * Find file by file path
     */
    Optional<ChatFolderFile> findByFilePath(String filePath);

    /**
     * Delete all files in a folder
     */
    void deleteByFolderId(Long folderId);
}

package ai.elthoria.application.port;

import ai.elthoria.models.ChatFolderFile;
import ai.elthoria.models.dto.ChatFolderDTO;
import ai.elthoria.models.dto.ChatFolderFileDTO;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Application boundary for Play chat-folder organization and reference files.
 *
 * <p>The legacy DTOs remain on this compatibility port while the folder payloads
 * are extracted into versioned contracts.</p>
 */
public interface ChatFolderPort {

    ChatFolderDTO createFolder(String name, String description, Long parentFolderId, Long gameId);

    Optional<ChatFolderDTO> getFolder(Long folderId, boolean includeFiles, boolean includeSessions);

    List<ChatFolderDTO> getRootFolders(Long gameId, boolean includeSubFolders);

    List<ChatFolderDTO> getFolderTree(Long gameId);

    ChatFolderDTO updateFolder(Long folderId, String name, String description,
                               String icon, String color, Integer sortOrder);

    ChatFolderDTO moveFolder(Long folderId, Long newParentId);

    void deleteFolder(Long folderId, boolean deleteFiles);

    ChatFolderFileDTO uploadFile(Long folderId, MultipartFile file, String name,
                                 String description, ChatFolderFile.FileCategory category,
                                 boolean autoInject, int priority) throws IOException;

    Optional<ChatFolderFileDTO> getFile(Long fileId);

    List<ChatFolderFileDTO> getFilesInFolder(Long folderId);

    List<ChatFolderFileDTO> getAutoInjectFiles(Long folderId);

    ChatFolderFileDTO updateFile(Long fileId, String name, String description,
                                 String tags, ChatFolderFile.FileCategory category,
                                 Boolean autoInject, Integer priority);

    ChatFolderFileDTO moveFile(Long fileId, Long newFolderId);

    void deleteFile(Long fileId);

    String getFilePath(Long fileId);

    void moveSessionToFolder(Long sessionId, Long folderId);

    List<ChatFolderDTO.ChatSessionSummaryDTO> getSessionsInFolder(Long folderId);

    String buildFileInjectionPrompt(Long folderId);
}

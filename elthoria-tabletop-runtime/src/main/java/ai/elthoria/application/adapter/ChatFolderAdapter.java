package ai.elthoria.application.adapter;

import ai.elthoria.application.port.ChatFolderPort;
import ai.elthoria.models.ChatFolderFile;
import ai.elthoria.models.dto.ChatFolderDTO;
import ai.elthoria.models.dto.ChatFolderFileDTO;
import ai.elthoria.services.ChatFolderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Compatibility adapter that keeps the legacy chat-folder service behind the
 * reusable application boundary.
 */
@Service
@RequiredArgsConstructor
public class ChatFolderAdapter implements ChatFolderPort {

    private final ChatFolderService folderService;

    @Override
    public ChatFolderDTO createFolder(String name, String description, Long parentFolderId, Long gameId) {
        return folderService.createFolder(name, description, parentFolderId, gameId);
    }

    @Override
    public Optional<ChatFolderDTO> getFolder(Long folderId, boolean includeFiles, boolean includeSessions) {
        return folderService.getFolder(folderId, includeFiles, includeSessions);
    }

    @Override
    public List<ChatFolderDTO> getRootFolders(Long gameId, boolean includeSubFolders) {
        return folderService.getRootFolders(gameId, includeSubFolders);
    }

    @Override
    public List<ChatFolderDTO> getFolderTree(Long gameId) {
        return folderService.getFolderTree(gameId);
    }

    @Override
    public ChatFolderDTO updateFolder(Long folderId, String name, String description,
                                      String icon, String color, Integer sortOrder) {
        return folderService.updateFolder(folderId, name, description, icon, color, sortOrder);
    }

    @Override
    public ChatFolderDTO moveFolder(Long folderId, Long newParentId) {
        return folderService.moveFolder(folderId, newParentId);
    }

    @Override
    public void deleteFolder(Long folderId, boolean deleteFiles) {
        folderService.deleteFolder(folderId, deleteFiles);
    }

    @Override
    public ChatFolderFileDTO uploadFile(Long folderId, MultipartFile file, String name,
                                        String description, ChatFolderFile.FileCategory category,
                                        boolean autoInject, int priority) throws IOException {
        return folderService.uploadFile(folderId, file, name, description, category, autoInject, priority);
    }

    @Override
    public Optional<ChatFolderFileDTO> getFile(Long fileId) {
        return folderService.getFile(fileId);
    }

    @Override
    public List<ChatFolderFileDTO> getFilesInFolder(Long folderId) {
        return folderService.getFilesInFolder(folderId);
    }

    @Override
    public List<ChatFolderFileDTO> getAutoInjectFiles(Long folderId) {
        return folderService.getAutoInjectFiles(folderId);
    }

    @Override
    public ChatFolderFileDTO updateFile(Long fileId, String name, String description,
                                        String tags, ChatFolderFile.FileCategory category,
                                        Boolean autoInject, Integer priority) {
        return folderService.updateFile(fileId, name, description, tags, category, autoInject, priority);
    }

    @Override
    public ChatFolderFileDTO moveFile(Long fileId, Long newFolderId) {
        return folderService.moveFile(fileId, newFolderId);
    }

    @Override
    public void deleteFile(Long fileId) {
        folderService.deleteFile(fileId);
    }

    @Override
    public String getFilePath(Long fileId) {
        return folderService.getFilePath(fileId);
    }

    @Override
    public void moveSessionToFolder(Long sessionId, Long folderId) {
        folderService.moveSessionToFolder(sessionId, folderId);
    }

    @Override
    public List<ChatFolderDTO.ChatSessionSummaryDTO> getSessionsInFolder(Long folderId) {
        return folderService.getSessionsInFolder(folderId);
    }

    @Override
    public String buildFileInjectionPrompt(Long folderId) {
        return folderService.buildFileInjectionPrompt(folderId);
    }
}

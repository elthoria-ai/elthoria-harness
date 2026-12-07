package ai.elthoria.controllers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.application.port.ChatFolderPort;
import ai.elthoria.models.ChatFolderFile;
import ai.elthoria.models.dto.ChatFolderDTO;
import ai.elthoria.models.dto.ChatFolderFileDTO;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

/**
 * REST controller for managing chat folders and their files.
 * Folders organize chat sessions and provide reference files for AI agents.
 */
@RestController
@RequestMapping("/api/chat/folders")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class ChatFolderController {

    private final ChatFolderPort folderService;

    // ==================== Folder Endpoints ====================

    /**
     * Get folder tree structure
     */
    @GetMapping("/tree")
    public ResponseEntity<List<ChatFolderDTO>> getFolderTree(
            @RequestParam(required = false) Long gameId) {
        return ResponseEntity.ok(folderService.getFolderTree(gameId));
    }

    /**
     * Get root folders
     */
    @GetMapping("/root")
    public ResponseEntity<List<ChatFolderDTO>> getRootFolders(
            @RequestParam(required = false) Long gameId,
            @RequestParam(defaultValue = "false") boolean includeSubFolders) {
        return ResponseEntity.ok(folderService.getRootFolders(gameId, includeSubFolders));
    }

    /**
     * Get folder by ID
     */
    @GetMapping("/{folderId}")
    public ResponseEntity<ChatFolderDTO> getFolder(
            @PathVariable Long folderId,
            @RequestParam(defaultValue = "true") boolean includeFiles,
            @RequestParam(defaultValue = "true") boolean includeSessions) {
        return folderService.getFolder(folderId, includeFiles, includeSessions)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Create a new folder
     */
    @PostMapping
    public ResponseEntity<ChatFolderDTO> createFolder(@RequestBody CreateFolderRequest request) {
        ChatFolderDTO folder = folderService.createFolder(
                request.getName(),
                request.getDescription(),
                request.getParentFolderId(),
                request.getGameId()
        );
        return ResponseEntity.ok(folder);
    }

    /**
     * Update folder
     */
    @PutMapping("/{folderId}")
    public ResponseEntity<ChatFolderDTO> updateFolder(
            @PathVariable Long folderId,
            @RequestBody UpdateFolderRequest request) {
        ChatFolderDTO folder = folderService.updateFolder(
                folderId,
                request.getName(),
                request.getDescription(),
                request.getIcon(),
                request.getColor(),
                request.getSortOrder()
        );
        return ResponseEntity.ok(folder);
    }

    /**
     * Move folder to new parent
     */
    @PutMapping("/{folderId}/move")
    public ResponseEntity<ChatFolderDTO> moveFolder(
            @PathVariable Long folderId,
            @RequestParam(required = false) Long newParentId) {
        ChatFolderDTO folder = folderService.moveFolder(folderId, newParentId);
        return ResponseEntity.ok(folder);
    }

    /**
     * Delete folder
     */
    @DeleteMapping("/{folderId}")
    public ResponseEntity<Void> deleteFolder(
            @PathVariable Long folderId,
            @RequestParam(defaultValue = "true") boolean deleteFiles) {
        folderService.deleteFolder(folderId, deleteFiles);
        return ResponseEntity.ok().build();
    }

    // ==================== File Endpoints ====================

    /**
     * Get files in a folder
     */
    @GetMapping("/{folderId}/files")
    public ResponseEntity<List<ChatFolderFileDTO>> getFilesInFolder(@PathVariable Long folderId) {
        return ResponseEntity.ok(folderService.getFilesInFolder(folderId));
    }

    /**
     * Upload file to folder
     */
    @PostMapping("/{folderId}/files")
    public ResponseEntity<ChatFolderFileDTO> uploadFile(
            @PathVariable Long folderId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) ChatFolderFile.FileCategory category,
            @RequestParam(defaultValue = "true") boolean autoInject,
            @RequestParam(defaultValue = "0") int priority) throws IOException {
        ChatFolderFileDTO uploaded = folderService.uploadFile(
                folderId, file, name, description, category, autoInject, priority);
        return ResponseEntity.ok(uploaded);
    }

    /**
     * Get file metadata by ID
     */
    @GetMapping("/files/{fileId}")
    public ResponseEntity<ChatFolderFileDTO> getFile(@PathVariable Long fileId) {
        return folderService.getFile(fileId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Download/view file content
     */
    @GetMapping("/files/{fileId}/content")
    public ResponseEntity<Resource> getFileContent(@PathVariable Long fileId) throws IOException {
        String filePath = folderService.getFilePath(fileId);
        Path path = Paths.get(filePath);

        if (!Files.exists(path)) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = new FileSystemResource(path);
        String contentType = Files.probeContentType(path);
        if (contentType == null) {
            contentType = "application/octet-stream";
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + path.getFileName() + "\"")
                .body(resource);
    }

    /**
     * Update file metadata
     */
    @PutMapping("/files/{fileId}")
    public ResponseEntity<ChatFolderFileDTO> updateFile(
            @PathVariable Long fileId,
            @RequestBody UpdateFileRequest request) {
        ChatFolderFileDTO file = folderService.updateFile(
                fileId,
                request.getName(),
                request.getDescription(),
                request.getTags(),
                request.getCategory(),
                request.getAutoInject(),
                request.getPriority()
        );
        return ResponseEntity.ok(file);
    }

    /**
     * Move file to different folder
     */
    @PutMapping("/files/{fileId}/move")
    public ResponseEntity<ChatFolderFileDTO> moveFile(
            @PathVariable Long fileId,
            @RequestParam Long newFolderId) {
        ChatFolderFileDTO file = folderService.moveFile(fileId, newFolderId);
        return ResponseEntity.ok(file);
    }

    /**
     * Delete file
     */
    @DeleteMapping("/files/{fileId}")
    public ResponseEntity<Void> deleteFile(@PathVariable Long fileId) {
        folderService.deleteFile(fileId);
        return ResponseEntity.ok().build();
    }

    // ==================== Session-Folder Endpoints ====================

    /**
     * Move session to folder
     */
    @PutMapping("/sessions/{sessionId}/folder")
    public ResponseEntity<Void> moveSessionToFolder(
            @PathVariable Long sessionId,
            @RequestParam(required = false) Long folderId) {
        folderService.moveSessionToFolder(sessionId, folderId);
        return ResponseEntity.ok().build();
    }

    /**
     * Get sessions in folder
     */
    @GetMapping("/{folderId}/sessions")
    public ResponseEntity<List<ChatFolderDTO.ChatSessionSummaryDTO>> getSessionsInFolder(
            @PathVariable Long folderId) {
        return ResponseEntity.ok(folderService.getSessionsInFolder(folderId));
    }

    // ==================== Prompt Injection Endpoints ====================

    /**
     * Get prompt injection text for a folder's files
     */
    @GetMapping("/{folderId}/prompt-injection")
    public ResponseEntity<Map<String, String>> getPromptInjection(@PathVariable Long folderId) {
        String injectionText = folderService.buildFileInjectionPrompt(folderId);
        return ResponseEntity.ok(Map.of("injectionText", injectionText));
    }

    /**
     * Get auto-inject files for a folder (includes parent folders)
     */
    @GetMapping("/{folderId}/auto-inject-files")
    public ResponseEntity<List<ChatFolderFileDTO>> getAutoInjectFiles(@PathVariable Long folderId) {
        return ResponseEntity.ok(folderService.getAutoInjectFiles(folderId));
    }

    // ==================== Request DTOs ====================

    @lombok.Data
    public static class CreateFolderRequest {
        private String name;
        private String description;
        private Long parentFolderId;
        private Long gameId;
    }

    @lombok.Data
    public static class UpdateFolderRequest {
        private String name;
        private String description;
        private String icon;
        private String color;
        private Integer sortOrder;
    }

    @lombok.Data
    public static class UpdateFileRequest {
        private String name;
        private String description;
        private String tags;
        private ChatFolderFile.FileCategory category;
        private Boolean autoInject;
        private Integer priority;
    }
}

package ai.elthoria.services;

import ai.elthoria.repositories.ChatFolderFileRepository;
import ai.elthoria.repositories.ChatFolderRepository;
import ai.elthoria.repositories.ChatSessionRepository;
import ai.elthoria.repositories.GameRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.ChatFolder;
import ai.elthoria.models.ChatFolderFile;
import ai.elthoria.models.ChatSession;
import ai.elthoria.models.Game;
import ai.elthoria.models.dto.ChatFolderDTO;
import ai.elthoria.models.dto.ChatFolderFileDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service for managing chat folders and their files.
 * Folders organize chat sessions and reference files that agents can access.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ChatFolderService {

    private final ChatFolderRepository folderRepository;
    private final ChatFolderFileRepository fileRepository;
    private final ChatSessionRepository sessionRepository;
    private final GameRepository gameRepository;

    @Value("${chat.folder.storage.path:data/chat-folders}")
    private String storagePath;

    @PostConstruct
    public void init() {
        // Ensure storage directory exists
        try {
            Path path = Paths.get(storagePath);
            if (!Files.exists(path)) {
                Files.createDirectories(path);
                log.info("Created chat folder storage directory: {}", path.toAbsolutePath());
            }
        } catch (IOException e) {
            log.error("Failed to create chat folder storage directory: {}", e.getMessage());
        }
    }

    // ==================== Folder Operations ====================

    /**
     * Create a new folder
     */
    @Transactional
    public ChatFolderDTO createFolder(String name, String description, Long parentFolderId, Long gameId) {
        ChatFolder folder = ChatFolder.builder()
                .name(name)
                .description(description)
                .build();

        if (parentFolderId != null) {
            ChatFolder parent = folderRepository.findById(parentFolderId)
                    .orElseThrow(() -> new IllegalArgumentException("Parent folder not found: " + parentFolderId));
            folder.setParentFolder(parent);
        }

        if (gameId != null) {
            Game game = gameRepository.findById(gameId)
                    .orElseThrow(() -> new IllegalArgumentException("Game not found: " + gameId));
            folder.setGame(game);
        }

        folder = folderRepository.save(folder);
        log.info("Created folder: {} (id={})", folder.getName(), folder.getId());
        return mapToDTO(folder, false, false);
    }

    /**
     * Get folder by ID
     */
    @Transactional(readOnly = true)
    public Optional<ChatFolderDTO> getFolder(Long folderId, boolean includeFiles, boolean includeSessions) {
        return folderRepository.findById(folderId)
                .map(f -> mapToDTO(f, includeFiles, includeSessions));
    }

    /**
     * Get all root folders (optionally filtered by game)
     */
    @Transactional(readOnly = true)
    public List<ChatFolderDTO> getRootFolders(Long gameId, boolean includeSubFolders) {
        List<ChatFolder> folders = gameId != null
                ? folderRepository.findRootFoldersByGameId(gameId)
                : folderRepository.findRootFolders();

        return folders.stream()
                .map(f -> mapToDTOWithSubFolders(f, includeSubFolders))
                .collect(Collectors.toList());
    }

    /**
     * Get folder tree (recursive structure)
     */
    @Transactional(readOnly = true)
    public List<ChatFolderDTO> getFolderTree(Long gameId) {
        return getRootFolders(gameId, true);
    }

    /**
     * Update folder
     */
    @Transactional
    public ChatFolderDTO updateFolder(Long folderId, String name, String description,
                                       String icon, String color, Integer sortOrder) {
        ChatFolder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new IllegalArgumentException("Folder not found: " + folderId));

        if (name != null) folder.setName(name);
        if (description != null) folder.setDescription(description);
        if (icon != null) folder.setIcon(icon);
        if (color != null) folder.setColor(color);
        if (sortOrder != null) folder.setSortOrder(sortOrder);

        folder = folderRepository.save(folder);
        log.info("Updated folder: {} (id={})", folder.getName(), folder.getId());
        return mapToDTO(folder, false, false);
    }

    /**
     * Move folder to a new parent
     */
    @Transactional
    public ChatFolderDTO moveFolder(Long folderId, Long newParentId) {
        ChatFolder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new IllegalArgumentException("Folder not found: " + folderId));

        if (newParentId != null) {
            // Prevent moving folder into itself or its descendants
            if (isDescendant(newParentId, folderId)) {
                throw new IllegalArgumentException("Cannot move folder into its own descendant");
            }
            ChatFolder newParent = folderRepository.findById(newParentId)
                    .orElseThrow(() -> new IllegalArgumentException("Parent folder not found: " + newParentId));
            folder.setParentFolder(newParent);
        } else {
            folder.setParentFolder(null);
        }

        folder = folderRepository.save(folder);
        log.info("Moved folder {} to parent {}", folderId, newParentId);
        return mapToDTO(folder, false, false);
    }

    /**
     * Delete folder and all contents
     */
    @Transactional
    public void deleteFolder(Long folderId, boolean deleteFiles) {
        ChatFolder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new IllegalArgumentException("Folder not found: " + folderId));

        // Move sessions to no folder
        for (ChatSession session : folder.getSessions()) {
            session.setFolder(null);
            sessionRepository.save(session);
        }

        // Delete files from disk if requested
        if (deleteFiles) {
            for (ChatFolderFile file : folder.getFiles()) {
                deleteFileFromDisk(file.getFilePath());
            }
        }

        folderRepository.delete(folder);
        log.info("Deleted folder: {} (id={})", folder.getName(), folderId);
    }

    // ==================== File Operations ====================

    /**
     * Upload a file to a folder
     */
    @Transactional
    public ChatFolderFileDTO uploadFile(Long folderId, MultipartFile file, String name,
                                         String description, ChatFolderFile.FileCategory category,
                                         boolean autoInject, int priority) throws IOException {
        ChatFolder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new IllegalArgumentException("Folder not found: " + folderId));

        // Generate unique filename
        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename);
        String uniqueFilename = UUID.randomUUID().toString() + (extension.isEmpty() ? "" : "." + extension);

        // Create folder-specific subdirectory
        Path folderPath = Paths.get(storagePath, "folder-" + folderId);
        Files.createDirectories(folderPath);

        // Save file to disk
        Path filePath = folderPath.resolve(uniqueFilename);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        // Create database record
        ChatFolderFile folderFile = ChatFolderFile.builder()
                .name(name != null ? name : originalFilename)
                .originalFilename(originalFilename)
                .filePath(filePath.toAbsolutePath().toString())
                .contentType(file.getContentType())
                .fileSize(file.getSize())
                .description(description)
                .category(category != null ? category : ChatFolderFile.FileCategory.REFERENCE)
                .autoInject(autoInject)
                .priority(priority)
                .folder(folder)
                .build();

        folderFile = fileRepository.save(folderFile);
        log.info("Uploaded file: {} to folder {} (id={})", folderFile.getName(), folder.getName(), folderFile.getId());
        return mapFileToDTO(folderFile);
    }

    /**
     * Get file by ID
     */
    @Transactional(readOnly = true)
    public Optional<ChatFolderFileDTO> getFile(Long fileId) {
        return fileRepository.findById(fileId)
                .map(this::mapFileToDTO);
    }

    /**
     * Get all files in a folder
     */
    @Transactional(readOnly = true)
    public List<ChatFolderFileDTO> getFilesInFolder(Long folderId) {
        return fileRepository.findByFolderId(folderId).stream()
                .map(this::mapFileToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get files for prompt injection (auto-inject files in folder and its ancestors)
     */
    @Transactional(readOnly = true)
    public List<ChatFolderFileDTO> getAutoInjectFiles(Long folderId) {
        List<Long> folderIds = new ArrayList<>();
        folderIds.add(folderId);

        // Include parent folders' files
        ChatFolder folder = folderRepository.findById(folderId).orElse(null);
        while (folder != null && folder.getParentFolder() != null) {
            folder = folder.getParentFolder();
            folderIds.add(folder.getId());
        }

        return fileRepository.findAutoInjectFilesByFolderIds(folderIds).stream()
                .map(this::mapFileToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Update file metadata
     */
    @Transactional
    public ChatFolderFileDTO updateFile(Long fileId, String name, String description,
                                         String tags, ChatFolderFile.FileCategory category,
                                         Boolean autoInject, Integer priority) {
        ChatFolderFile file = fileRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("File not found: " + fileId));

        if (name != null) file.setName(name);
        if (description != null) file.setDescription(description);
        if (tags != null) file.setTags(tags);
        if (category != null) file.setCategory(category);
        if (autoInject != null) file.setAutoInject(autoInject);
        if (priority != null) file.setPriority(priority);

        file = fileRepository.save(file);
        log.info("Updated file: {} (id={})", file.getName(), file.getId());
        return mapFileToDTO(file);
    }

    /**
     * Move file to different folder
     */
    @Transactional
    public ChatFolderFileDTO moveFile(Long fileId, Long newFolderId) {
        ChatFolderFile file = fileRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("File not found: " + fileId));
        ChatFolder newFolder = folderRepository.findById(newFolderId)
                .orElseThrow(() -> new IllegalArgumentException("Folder not found: " + newFolderId));

        file.setFolder(newFolder);
        file = fileRepository.save(file);
        log.info("Moved file {} to folder {}", fileId, newFolderId);
        return mapFileToDTO(file);
    }

    /**
     * Delete file
     */
    @Transactional
    public void deleteFile(Long fileId) {
        ChatFolderFile file = fileRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("File not found: " + fileId));

        deleteFileFromDisk(file.getFilePath());
        fileRepository.delete(file);
        log.info("Deleted file: {} (id={})", file.getName(), fileId);
    }

    /**
     * Get the actual file path for reading
     */
    @Transactional(readOnly = true)
    public String getFilePath(Long fileId) {
        return fileRepository.findById(fileId)
                .map(ChatFolderFile::getFilePath)
                .orElseThrow(() -> new IllegalArgumentException("File not found: " + fileId));
    }

    // ==================== Session-Folder Operations ====================

    /**
     * Move session to folder
     */
    @Transactional
    public void moveSessionToFolder(Long sessionId, Long folderId) {
        ChatSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

        if (folderId != null) {
            ChatFolder folder = folderRepository.findById(folderId)
                    .orElseThrow(() -> new IllegalArgumentException("Folder not found: " + folderId));
            session.setFolder(folder);
        } else {
            session.setFolder(null);
        }

        sessionRepository.save(session);
        log.info("Moved session {} to folder {}", sessionId, folderId);
    }

    /**
     * Get sessions in folder
     */
    @Transactional(readOnly = true)
    public List<ChatFolderDTO.ChatSessionSummaryDTO> getSessionsInFolder(Long folderId) {
        ChatFolder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new IllegalArgumentException("Folder not found: " + folderId));

        return folder.getSessions().stream()
                .map(this::mapSessionToSummary)
                .collect(Collectors.toList());
    }

    // ==================== Prompt Injection ====================

    /**
     * Build prompt injection text for files in a folder hierarchy.
     * This text explains to the agent what files are available.
     */
    @Transactional(readOnly = true)
    public String buildFileInjectionPrompt(Long folderId) {
        List<ChatFolderFileDTO> files = getAutoInjectFiles(folderId);

        if (files.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("\n\n--- REFERENCE FILES AVAILABLE ---\n");
        sb.append("The following reference files are available in the current folder. ");
        sb.append("You can read these files using your file reading capabilities if you need their contents. ");
        sb.append("You do NOT need to read all files - only reference them when relevant to the user's request.\n\n");

        for (ChatFolderFileDTO file : files) {
            sb.append("- [").append(file.getCategory().name()).append("] ");
            sb.append(file.getName());
            if (file.getDescription() != null && !file.getDescription().isEmpty()) {
                sb.append(": ").append(file.getDescription());
            }
            sb.append("\n  Path: ").append(file.getFilePath()).append("\n");
        }

        sb.append("\n--- END REFERENCE FILES ---\n");

        return sb.toString();
    }

    // ==================== Helper Methods ====================

    private ChatFolderDTO mapToDTO(ChatFolder folder, boolean includeFiles, boolean includeSessions) {
        ChatFolderDTO dto = ChatFolderDTO.builder()
                .id(folder.getId())
                .name(folder.getName())
                .description(folder.getDescription())
                .parentFolderId(folder.getParentFolder() != null ? folder.getParentFolder().getId() : null)
                .parentFolderName(folder.getParentFolder() != null ? folder.getParentFolder().getName() : null)
                .gameId(folder.getGame() != null ? folder.getGame().getId() : null)
                .createdAt(folder.getCreatedAt())
                .updatedAt(folder.getUpdatedAt())
                .sortOrder(folder.getSortOrder())
                .expanded(folder.isExpanded())
                .icon(folder.getIcon())
                .color(folder.getColor())
                .fullPath(folder.getFullPath())
                .depth(folder.getDepth())
                .sessionCount(folder.getSessions().size())
                .fileCount(folder.getFiles().size())
                .subFolderCount(folder.getSubFolders().size())
                .build();

        if (includeFiles) {
            dto.setFiles(folder.getFiles().stream()
                    .map(this::mapFileToDTO)
                    .collect(Collectors.toList()));
        }

        if (includeSessions) {
            dto.setSessions(folder.getSessions().stream()
                    .map(this::mapSessionToSummary)
                    .collect(Collectors.toList()));
        }

        return dto;
    }

    private ChatFolderDTO mapToDTOWithSubFolders(ChatFolder folder, boolean recursive) {
        ChatFolderDTO dto = mapToDTO(folder, true, true);

        if (recursive && !folder.getSubFolders().isEmpty()) {
            dto.setSubFolders(folder.getSubFolders().stream()
                    .map(f -> mapToDTOWithSubFolders(f, true))
                    .collect(Collectors.toList()));
        }

        return dto;
    }

    private ChatFolderFileDTO mapFileToDTO(ChatFolderFile file) {
        return ChatFolderFileDTO.builder()
                .id(file.getId())
                .name(file.getName())
                .originalFilename(file.getOriginalFilename())
                .filePath(file.getFilePath())
                .contentType(file.getContentType())
                .fileSize(file.getFileSize())
                .description(file.getDescription())
                .tags(file.getTags())
                .folderId(file.getFolder().getId())
                .folderName(file.getFolder().getName())
                .createdAt(file.getCreatedAt())
                .updatedAt(file.getUpdatedAt())
                .autoInject(file.isAutoInject())
                .priority(file.getPriority())
                .category(file.getCategory())
                .build();
    }

    private ChatFolderDTO.ChatSessionSummaryDTO mapSessionToSummary(ChatSession session) {
        return ChatFolderDTO.ChatSessionSummaryDTO.builder()
                .id(session.getId())
                .sessionName(session.getSessionName())
                .updatedAt(session.getUpdatedAt())
                .messageCount(session.getMessageCount())
                .archived(session.isArchived())
                .build();
    }

    private boolean isDescendant(Long potentialDescendantId, Long ancestorId) {
        ChatFolder folder = folderRepository.findById(potentialDescendantId).orElse(null);
        while (folder != null) {
            if (folder.getId().equals(ancestorId)) {
                return true;
            }
            folder = folder.getParentFolder();
        }
        return false;
    }

    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".") + 1);
    }

    private void deleteFileFromDisk(String filePath) {
        try {
            Path path = Paths.get(filePath);
            if (Files.exists(path)) {
                Files.delete(path);
                log.debug("Deleted file from disk: {}", filePath);
            }
        } catch (IOException e) {
            log.warn("Failed to delete file from disk: {}", filePath, e);
        }
    }
}

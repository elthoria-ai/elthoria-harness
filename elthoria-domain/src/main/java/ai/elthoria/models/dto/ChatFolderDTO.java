package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DTO for ChatFolder to avoid circular references during JSON serialization.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChatFolderDTO {
    private Long id;
    private String name;
    private String description;
    private Long parentFolderId;
    private String parentFolderName;
    private Long gameId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private int sortOrder;
    private boolean expanded;
    private String icon;
    private String color;
    private String fullPath;
    private int depth;

    // Counts for display purposes
    private int sessionCount;
    private int fileCount;
    private int subFolderCount;

    // Child folders (for tree display)
    @Builder.Default
    private List<ChatFolderDTO> subFolders = new ArrayList<>();

    // Files in this folder
    @Builder.Default
    private List<ChatFolderFileDTO> files = new ArrayList<>();

    // Sessions in this folder (lightweight - just id and name)
    @Builder.Default
    private List<ChatSessionSummaryDTO> sessions = new ArrayList<>();

    /**
     * Lightweight session summary for folder listing
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ChatSessionSummaryDTO {
        private Long id;
        private String sessionName;
        private LocalDateTime updatedAt;
        private int messageCount;
        private boolean archived;
    }
}

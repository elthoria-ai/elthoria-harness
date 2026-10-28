package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.ChatFolderFile;

import java.time.LocalDateTime;

/**
 * DTO for ChatFolderFile to avoid circular references during JSON serialization.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChatFolderFileDTO {
    private Long id;
    private String name;
    private String originalFilename;
    private String filePath;
    private String contentType;
    private Long fileSize;
    private String description;
    private String tags;
    private Long folderId;
    private String folderName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private boolean autoInject;
    private int priority;
    private ChatFolderFile.FileCategory category;

    /**
     * Human-readable file size (e.g., "1.5 MB", "256 KB")
     */
    public String getFormattedFileSize() {
        if (fileSize == null) {
            return "Unknown";
        }
        if (fileSize < 1024) {
            return fileSize + " B";
        } else if (fileSize < 1024 * 1024) {
            return String.format("%.1f KB", fileSize / 1024.0);
        } else if (fileSize < 1024 * 1024 * 1024) {
            return String.format("%.1f MB", fileSize / (1024.0 * 1024));
        } else {
            return String.format("%.1f GB", fileSize / (1024.0 * 1024 * 1024));
        }
    }

    /**
     * Check if file is a text-based file that can be displayed inline
     */
    public boolean isTextFile() {
        if (contentType == null) {
            return false;
        }
        return contentType.startsWith("text/") ||
               contentType.equals("application/json") ||
               contentType.equals("application/xml") ||
               contentType.equals("application/javascript");
    }

    /**
     * Check if file is an image
     */
    public boolean isImageFile() {
        if (contentType == null) {
            return false;
        }
        return contentType.startsWith("image/");
    }

    /**
     * Check if file is a PDF
     */
    public boolean isPdfFile() {
        return "application/pdf".equals(contentType);
    }
}

package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DTO representing an encounter generation job.
 * Jobs can run concurrently and persist across page refreshes.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GenerationJobDTO {

    private String id;
    private String name;
    private JobStatus status;
    private int progressPercentage;
    private String currentStage;
    private String currentStageDescription;

    // Environment context
    private String terrainType;
    private String climate;
    private String poiName;
    private int dangerLevel;

    // Party info
    private int partySize;
    private int averageLevel;

    // Preferences
    private String difficulty;
    private String encounterType;

    // Generation mode
    private String generationMode;

    // AI agent used for generation
    private String agent;

    // Timing
    private LocalDateTime createdAt;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;

    // Results
    private String resultJson;
    private String antlrText;
    private String errorMessage;

    // Progress stages
    @Builder.Default
    private List<GenerationStageDTO> stages = new ArrayList<>();

    // Chat messages for this job
    @Builder.Default
    private List<ChatMessageDTO> chatMessages = new ArrayList<>();

    // Streaming content
    private String streamingContent;

    public enum JobStatus {
        QUEUED,
        RUNNING,
        COMPLETED,
        FAILED,
        CANCELLED
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GenerationStageDTO {
        private String id;
        private String label;
        private String description;
        private String icon;
        private StageStatus status;

        public enum StageStatus {
            PENDING,
            ACTIVE,
            COMPLETE,
            ERROR
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChatMessageDTO {
        private String role; // user, assistant, system
        private String content;
        private LocalDateTime timestamp;
        private boolean isStreaming;
    }
}

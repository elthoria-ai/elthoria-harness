package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Entity representing an encounter generation job.
 * Persisted to database for history and reload capability.
 */
@Entity
@Table(name = "generation_jobs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GenerationJob {

    @Id
    private String id;

    private String name;

    @Enumerated(EnumType.STRING)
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

    // Results - stored as TEXT for large content
    @Column(columnDefinition = "TEXT")
    private String resultJson;

    @Column(columnDefinition = "TEXT")
    private String antlrText;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    // Progress stages - stored as JSON string
    @Column(columnDefinition = "TEXT")
    private String stagesJson;

    // Chat messages - stored as JSON string
    @Column(columnDefinition = "TEXT")
    private String chatMessagesJson;

    // Streaming content
    @Column(columnDefinition = "TEXT")
    private String streamingContent;

    public enum JobStatus {
        QUEUED,
        RUNNING,
        COMPLETED,
        FAILED,
        CANCELLED
    }
}

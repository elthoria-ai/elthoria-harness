package ai.elthoria.contracts.generation;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Provider-neutral generation job state shared by Play, Studio, and integrations.
 */
public record GenerationJob(
        String id,
        String name,
        GenerationJobStatus status,
        int progressPercentage,
        String currentStage,
        String currentStageDescription,
        String terrainType,
        String climate,
        String poiName,
        int dangerLevel,
        int partySize,
        int averageLevel,
        String difficulty,
        String encounterType,
        String generationMode,
        String agent,
        LocalDateTime createdAt,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        String resultJson,
        String antlrText,
        String errorMessage,
        List<GenerationJobStage> stages,
        List<GenerationJobChatMessage> chatMessages,
        String streamingContent
) {
    public GenerationJob {
        stages = stages == null ? List.of() : List.copyOf(stages);
        chatMessages = chatMessages == null ? List.of() : List.copyOf(chatMessages);
    }
}

package ai.elthoria.application.adapter;

import ai.elthoria.application.port.GenerationJobPort;
import ai.elthoria.contracts.generation.GenerationJob;
import ai.elthoria.contracts.generation.GenerationJobChatMessage;
import ai.elthoria.contracts.generation.GenerationJobStage;
import ai.elthoria.contracts.generation.GenerationJobStatus;
import ai.elthoria.contracts.generation.GenerationStageStatus;
import ai.elthoria.models.dto.GenerationJobDTO;
import ai.elthoria.models.dto.GenerationJobDTO.ChatMessageDTO;
import ai.elthoria.models.dto.GenerationJobDTO.GenerationStageDTO;
import ai.elthoria.services.GenerationJobService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Compatibility adapter that keeps the legacy generation-job service behind a
 * provider-neutral application boundary.
 */
@Component
@RequiredArgsConstructor
public class GenerationJobAdapter implements GenerationJobPort {

    private final GenerationJobService jobService;
    private final Map<String, Map<Consumer<GenerationJob>, GenerationJobService.JobUpdateListener>> listeners =
            new ConcurrentHashMap<>();

    @Override
    public GenerationJob create(GenerationJob request) {
        return toContract(jobService.createJob(toDto(request)));
    }

    @Override
    public List<GenerationJob> all(GenerationJobStatus status) {
        return jobService.getAllJobs(toLegacyStatus(status)).stream()
                .map(GenerationJobAdapter::toContract)
                .collect(Collectors.toList());
    }

    @Override
    public List<GenerationJob> active() {
        return jobService.getActiveJobs().stream()
                .map(GenerationJobAdapter::toContract)
                .collect(Collectors.toList());
    }

    @Override
    public List<GenerationJob> completed() {
        return jobService.getCompletedJobs().stream()
                .map(GenerationJobAdapter::toContract)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<GenerationJob> byId(String jobId) {
        return jobService.getJob(jobId).map(GenerationJobAdapter::toContract);
    }

    @Override
    public GenerationJob start(String jobId) {
        return toContract(jobService.startJob(jobId));
    }

    @Override
    public GenerationJob updateProgress(String jobId, int percentage, String stage, String description) {
        return toContract(jobService.updateJobProgress(jobId, percentage, stage, description));
    }

    @Override
    public GenerationJob updateStreamingContent(String jobId, String content) {
        return toContract(jobService.updateStreamingContent(jobId, content));
    }

    @Override
    public void addChatMessage(String jobId, String role, String content) {
        jobService.addChatMessage(jobId, role, content);
    }

    @Override
    public GenerationJob complete(String jobId, String resultJson, String antlrText) {
        return toContract(jobService.completeJob(jobId, resultJson, antlrText));
    }

    @Override
    public GenerationJob fail(String jobId, String errorMessage) {
        return toContract(jobService.failJob(jobId, errorMessage));
    }

    @Override
    public GenerationJob cancel(String jobId) {
        return toContract(jobService.cancelJob(jobId));
    }

    @Override
    public boolean delete(String jobId) {
        return jobService.deleteJob(jobId);
    }

    @Override
    public int clearOld(int hoursOld) {
        return jobService.clearOldJobs(hoursOld);
    }

    @Override
    public void addListener(String jobId, Consumer<GenerationJob> listener) {
        GenerationJobService.JobUpdateListener legacyListener =
                job -> listener.accept(toContract(job));
        listeners.computeIfAbsent(jobId, ignored -> new ConcurrentHashMap<>())
                .put(listener, legacyListener);
        jobService.addListener(jobId, legacyListener);
    }

    @Override
    public void removeListener(String jobId, Consumer<GenerationJob> listener) {
        Map<Consumer<GenerationJob>, GenerationJobService.JobUpdateListener> jobListeners = listeners.get(jobId);
        if (jobListeners == null) {
            return;
        }
        GenerationJobService.JobUpdateListener legacyListener = jobListeners.remove(listener);
        if (legacyListener != null) {
            jobService.removeListener(jobId, legacyListener);
        }
        if (jobListeners.isEmpty()) {
            listeners.remove(jobId, jobListeners);
        }
    }

    private static GenerationJobDTO toDto(GenerationJob job) {
        if (job == null) {
            return null;
        }
        return GenerationJobDTO.builder()
                .id(job.id())
                .name(job.name())
                .status(toLegacyStatus(job.status()))
                .progressPercentage(job.progressPercentage())
                .currentStage(job.currentStage())
                .currentStageDescription(job.currentStageDescription())
                .terrainType(job.terrainType())
                .climate(job.climate())
                .poiName(job.poiName())
                .dangerLevel(job.dangerLevel())
                .partySize(job.partySize())
                .averageLevel(job.averageLevel())
                .difficulty(job.difficulty())
                .encounterType(job.encounterType())
                .generationMode(job.generationMode())
                .agent(job.agent())
                .createdAt(job.createdAt())
                .startedAt(job.startedAt())
                .completedAt(job.completedAt())
                .resultJson(job.resultJson())
                .antlrText(job.antlrText())
                .errorMessage(job.errorMessage())
                .stages(job.stages().stream().map(GenerationJobAdapter::toDto).collect(Collectors.toList()))
                .chatMessages(job.chatMessages().stream().map(GenerationJobAdapter::toDto).collect(Collectors.toList()))
                .streamingContent(job.streamingContent())
                .build();
    }

    private static GenerationJob toContract(GenerationJobDTO job) {
        if (job == null) {
            return null;
        }
        List<GenerationJobStage> stages = job.getStages() == null
                ? List.of()
                : job.getStages().stream().map(GenerationJobAdapter::toContract).collect(Collectors.toList());
        List<GenerationJobChatMessage> chatMessages = job.getChatMessages() == null
                ? List.of()
                : job.getChatMessages().stream().map(GenerationJobAdapter::toContract).collect(Collectors.toList());
        return new GenerationJob(
                job.getId(),
                job.getName(),
                toContractStatus(job.getStatus()),
                job.getProgressPercentage(),
                job.getCurrentStage(),
                job.getCurrentStageDescription(),
                job.getTerrainType(),
                job.getClimate(),
                job.getPoiName(),
                job.getDangerLevel(),
                job.getPartySize(),
                job.getAverageLevel(),
                job.getDifficulty(),
                job.getEncounterType(),
                job.getGenerationMode(),
                job.getAgent(),
                job.getCreatedAt(),
                job.getStartedAt(),
                job.getCompletedAt(),
                job.getResultJson(),
                job.getAntlrText(),
                job.getErrorMessage(),
                stages,
                chatMessages,
                job.getStreamingContent());
    }

    private static GenerationStageDTO toDto(GenerationJobStage stage) {
        return GenerationStageDTO.builder()
                .id(stage.id())
                .label(stage.label())
                .description(stage.description())
                .icon(stage.icon())
                .status(stage.status() == null ? null : GenerationStageDTO.StageStatus.valueOf(stage.status().name()))
                .build();
    }

    private static GenerationJobStage toContract(GenerationStageDTO stage) {
        return new GenerationJobStage(
                stage.getId(),
                stage.getLabel(),
                stage.getDescription(),
                stage.getIcon(),
                stage.getStatus() == null ? null : GenerationStageStatus.valueOf(stage.getStatus().name()));
    }

    private static ChatMessageDTO toDto(GenerationJobChatMessage message) {
        return ChatMessageDTO.builder()
                .role(message.role())
                .content(message.content())
                .timestamp(message.timestamp())
                .isStreaming(message.streaming())
                .build();
    }

    private static GenerationJobChatMessage toContract(ChatMessageDTO message) {
        return new GenerationJobChatMessage(
                message.getRole(),
                message.getContent(),
                message.getTimestamp(),
                message.isStreaming());
    }

    private static GenerationJobDTO.JobStatus toLegacyStatus(GenerationJobStatus status) {
        return status == null ? null : GenerationJobDTO.JobStatus.valueOf(status.name());
    }

    private static GenerationJobStatus toContractStatus(GenerationJobDTO.JobStatus status) {
        return status == null ? null : GenerationJobStatus.valueOf(status.name());
    }
}

package ai.elthoria.services;

import ai.elthoria.repositories.GenerationJobRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.GenerationJob;
import ai.elthoria.models.dto.GenerationJobDTO;
import ai.elthoria.models.dto.GenerationJobDTO.ChatMessageDTO;
import ai.elthoria.models.dto.GenerationJobDTO.GenerationStageDTO;
import ai.elthoria.models.dto.GenerationJobDTO.JobStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Service for managing encounter generation jobs.
 * Jobs are persisted to database and support concurrent execution.
 */
@Service
@Slf4j
public class GenerationJobService {

    @Autowired
    private GenerationJobRepository jobRepository;

    @Autowired
    private ObjectMapper objectMapper;

    // In-memory cache for active jobs (for real-time updates during generation)
    private final Map<String, GenerationJobDTO> activeJobsCache = new ConcurrentHashMap<>();

    // Listeners for job updates (for SSE streaming)
    private final Map<String, List<JobUpdateListener>> listeners = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        // Load any running jobs from database on startup (they likely failed on restart)
        List<GenerationJob> runningJobs = jobRepository.findByStatusInOrderByCreatedAtAsc(
                Arrays.asList(GenerationJob.JobStatus.QUEUED, GenerationJob.JobStatus.RUNNING));

        for (GenerationJob job : runningJobs) {
            // Mark interrupted jobs as failed
            job.setStatus(GenerationJob.JobStatus.FAILED);
            job.setCompletedAt(LocalDateTime.now());
            job.setErrorMessage("Job was interrupted by server restart");
            jobRepository.save(job);
            log.warn("Marked interrupted job as failed: {}", job.getId());
        }
    }

    /**
     * Create a new generation job
     */
    @Transactional
    public GenerationJobDTO createJob(GenerationJobDTO jobRequest) {
        String jobId = UUID.randomUUID().toString();

        List<GenerationStageDTO> stages = createDefaultStages(jobRequest.getGenerationMode());

        GenerationJobDTO jobDTO = GenerationJobDTO.builder()
                .id(jobId)
                .name(jobRequest.getName() != null ? jobRequest.getName() : "Encounter Generation")
                .status(JobStatus.QUEUED)
                .progressPercentage(0)
                .currentStage("queued")
                .currentStageDescription("Waiting to start...")
                .terrainType(jobRequest.getTerrainType())
                .climate(jobRequest.getClimate())
                .poiName(jobRequest.getPoiName())
                .dangerLevel(jobRequest.getDangerLevel())
                .partySize(jobRequest.getPartySize())
                .averageLevel(jobRequest.getAverageLevel())
                .difficulty(jobRequest.getDifficulty())
                .encounterType(jobRequest.getEncounterType())
                .generationMode(jobRequest.getGenerationMode())
                .agent(jobRequest.getAgent())
                .createdAt(LocalDateTime.now())
                .stages(stages)
                .chatMessages(new ArrayList<>())
                .build();

        // Save to database
        GenerationJob entity = toEntity(jobDTO);
        jobRepository.save(entity);

        // Cache for active updates
        activeJobsCache.put(jobId, jobDTO);

        log.info("Created generation job: {} for {} terrain", jobId, jobDTO.getTerrainType());

        return jobDTO;
    }

    /**
     * Get a job by ID
     */
    public Optional<GenerationJobDTO> getJob(String jobId) {
        // Check active cache first
        GenerationJobDTO cached = activeJobsCache.get(jobId);
        if (cached != null) {
            return Optional.of(cached);
        }

        // Otherwise load from database
        return jobRepository.findById(jobId).map(this::toDTO);
    }

    /**
     * Get all jobs, optionally filtered by status
     */
    public List<GenerationJobDTO> getAllJobs(JobStatus status) {
        List<GenerationJob> entities;
        if (status == null) {
            entities = jobRepository.findAllByOrderByCreatedAtDesc();
        } else {
            entities = jobRepository.findByStatusOrderByCreatedAtDesc(toEntityStatus(status));
        }
        return entities.stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get active jobs (queued or running)
     */
    public List<GenerationJobDTO> getActiveJobs() {
        List<GenerationJob> entities = jobRepository.findByStatusInOrderByCreatedAtAsc(
                Arrays.asList(GenerationJob.JobStatus.QUEUED, GenerationJob.JobStatus.RUNNING));
        return entities.stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get completed jobs for history display
     */
    public List<GenerationJobDTO> getCompletedJobs() {
        List<GenerationJob> entities = jobRepository.findByStatusOrderByCompletedAtDesc(
                GenerationJob.JobStatus.COMPLETED);
        return entities.stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Start a job (move from queued to running)
     */
    @Transactional
    public GenerationJobDTO startJob(String jobId) {
        GenerationJobDTO job = activeJobsCache.get(jobId);
        if (job == null) {
            Optional<GenerationJob> entityOpt = jobRepository.findById(jobId);
            if (entityOpt.isPresent()) {
                job = toDTO(entityOpt.get());
                activeJobsCache.put(jobId, job);
            }
        }

        if (job != null && job.getStatus() == JobStatus.QUEUED) {
            job.setStatus(JobStatus.RUNNING);
            job.setStartedAt(LocalDateTime.now());
            job.setCurrentStage("analyze");
            job.setCurrentStageDescription("Analyzing environment...");

            // Add system message
            addChatMessage(jobId, "system",
                    "Starting encounter generation for " + job.getPoiName() + " in " + job.getTerrainType() + " terrain.");

            // Save to database
            jobRepository.save(toEntity(job));

            notifyListeners(jobId, job);
            log.info("Started job: {}", jobId);
        }
        return job;
    }

    /**
     * Update job progress
     */
    @Transactional
    public GenerationJobDTO updateJobProgress(String jobId, int percentage, String stage, String description) {
        GenerationJobDTO job = activeJobsCache.get(jobId);
        if (job != null) {
            job.setProgressPercentage(percentage);
            job.setCurrentStage(stage);
            job.setCurrentStageDescription(description);

            // Update stage statuses
            updateStageStatuses(job, stage);

            // Periodically save to database (every 10% progress)
            if (percentage % 10 == 0) {
                jobRepository.save(toEntity(job));
            }

            notifyListeners(jobId, job);
        }
        return job;
    }

    /**
     * Update streaming content for a job
     */
    public GenerationJobDTO updateStreamingContent(String jobId, String content) {
        GenerationJobDTO job = activeJobsCache.get(jobId);
        if (job != null) {
            job.setStreamingContent(content);

            // Update or create streaming assistant message
            List<ChatMessageDTO> messages = job.getChatMessages();
            if (!messages.isEmpty()) {
                ChatMessageDTO lastMessage = messages.get(messages.size() - 1);
                if ("assistant".equals(lastMessage.getRole()) && lastMessage.isStreaming()) {
                    lastMessage.setContent(content);
                } else {
                    messages.add(ChatMessageDTO.builder()
                            .role("assistant")
                            .content(content)
                            .timestamp(LocalDateTime.now())
                            .isStreaming(true)
                            .build());
                }
            }

            notifyListeners(jobId, job);
        }
        return job;
    }

    /**
     * Add a chat message to a job
     */
    public void addChatMessage(String jobId, String role, String content) {
        GenerationJobDTO job = activeJobsCache.get(jobId);
        if (job != null) {
            job.getChatMessages().add(ChatMessageDTO.builder()
                    .role(role)
                    .content(content)
                    .timestamp(LocalDateTime.now())
                    .isStreaming(false)
                    .build());
            notifyListeners(jobId, job);
        }
    }

    /**
     * Complete a job successfully
     */
    @Transactional
    public GenerationJobDTO completeJob(String jobId, String resultJson, String antlrText) {
        GenerationJobDTO job = activeJobsCache.get(jobId);
        if (job != null) {
            job.setStatus(JobStatus.COMPLETED);
            job.setCompletedAt(LocalDateTime.now());
            job.setProgressPercentage(100);
            job.setCurrentStage("complete");
            job.setCurrentStageDescription("Generation complete!");
            job.setResultJson(resultJson);
            job.setAntlrText(antlrText);

            // Mark all stages complete
            job.getStages().forEach(stage ->
                    stage.setStatus(GenerationStageDTO.StageStatus.COMPLETE));

            // Finalize streaming message
            List<ChatMessageDTO> messages = job.getChatMessages();
            if (!messages.isEmpty()) {
                ChatMessageDTO lastMessage = messages.get(messages.size() - 1);
                if (lastMessage.isStreaming()) {
                    lastMessage.setStreaming(false);
                }
            }

            // Save to database
            jobRepository.save(toEntity(job));

            // Remove from active cache but keep in database
            activeJobsCache.remove(jobId);

            notifyListeners(jobId, job);
            log.info("Completed job: {}", jobId);
        }
        return job;
    }

    /**
     * Fail a job with an error
     */
    @Transactional
    public GenerationJobDTO failJob(String jobId, String errorMessage) {
        GenerationJobDTO job = activeJobsCache.get(jobId);
        if (job != null) {
            job.setStatus(JobStatus.FAILED);
            job.setCompletedAt(LocalDateTime.now());
            job.setCurrentStage("error");
            job.setCurrentStageDescription(errorMessage);
            job.setErrorMessage(errorMessage);

            addChatMessage(jobId, "system", "Error: " + errorMessage);

            // Save to database
            jobRepository.save(toEntity(job));

            // Remove from active cache
            activeJobsCache.remove(jobId);

            notifyListeners(jobId, job);
            log.error("Failed job: {} - {}", jobId, errorMessage);
        }
        return job;
    }

    /**
     * Cancel a job
     */
    @Transactional
    public GenerationJobDTO cancelJob(String jobId) {
        GenerationJobDTO job = activeJobsCache.get(jobId);
        if (job != null && (job.getStatus() == JobStatus.QUEUED || job.getStatus() == JobStatus.RUNNING)) {
            job.setStatus(JobStatus.CANCELLED);
            job.setCompletedAt(LocalDateTime.now());
            job.setCurrentStage("cancelled");
            job.setCurrentStageDescription("Job was cancelled");

            addChatMessage(jobId, "system", "Job cancelled by user.");

            // Save to database
            jobRepository.save(toEntity(job));

            // Remove from active cache
            activeJobsCache.remove(jobId);

            notifyListeners(jobId, job);
            log.info("Cancelled job: {}", jobId);
        }
        return job;
    }

    /**
     * Delete a job (only completed/failed/cancelled jobs)
     */
    @Transactional
    public boolean deleteJob(String jobId) {
        Optional<GenerationJob> entityOpt = jobRepository.findById(jobId);
        if (entityOpt.isPresent()) {
            GenerationJob entity = entityOpt.get();
            if (entity.getStatus() != GenerationJob.JobStatus.RUNNING) {
                jobRepository.delete(entity);
                activeJobsCache.remove(jobId);
                listeners.remove(jobId);
                log.info("Deleted job: {}", jobId);
                return true;
            }
        }
        return false;
    }

    /**
     * Clear completed jobs older than specified hours
     */
    @Transactional
    public int clearOldJobs(int hoursOld) {
        LocalDateTime cutoff = LocalDateTime.now().minusHours(hoursOld);

        // Get jobs to delete
        List<GenerationJob> allJobs = jobRepository.findAllByOrderByCreatedAtDesc();
        List<GenerationJob> toRemove = allJobs.stream()
                .filter(job -> job.getStatus() != GenerationJob.JobStatus.RUNNING &&
                        job.getStatus() != GenerationJob.JobStatus.QUEUED &&
                        job.getCompletedAt() != null &&
                        job.getCompletedAt().isBefore(cutoff))
                .collect(Collectors.toList());

        // Delete from database
        jobRepository.deleteAll(toRemove);

        // Clear from cache
        toRemove.forEach(job -> {
            activeJobsCache.remove(job.getId());
            listeners.remove(job.getId());
        });

        log.info("Cleared {} old jobs", toRemove.size());
        return toRemove.size();
    }

    /**
     * Register a listener for job updates
     */
    public void addListener(String jobId, JobUpdateListener listener) {
        listeners.computeIfAbsent(jobId, k -> new ArrayList<>()).add(listener);
    }

    /**
     * Remove a listener
     */
    public void removeListener(String jobId, JobUpdateListener listener) {
        List<JobUpdateListener> jobListeners = listeners.get(jobId);
        if (jobListeners != null) {
            jobListeners.remove(listener);
        }
    }

    /**
     * Notify all listeners of a job update
     */
    private void notifyListeners(String jobId, GenerationJobDTO job) {
        List<JobUpdateListener> jobListeners = listeners.get(jobId);
        if (jobListeners != null) {
            jobListeners.forEach(listener -> {
                try {
                    listener.onJobUpdate(job);
                } catch (Exception e) {
                    log.warn("Error notifying listener for job {}: {}", jobId, e.getMessage());
                }
            });
        }
    }

    /**
     * Create default generation stages based on mode
     */
    private List<GenerationStageDTO> createDefaultStages(String generationMode) {
        List<GenerationStageDTO> stages = new ArrayList<>();

        stages.add(GenerationStageDTO.builder()
                .id("analyze")
                .label("Analyzing Environment")
                .description("Evaluating terrain, climate, and danger level...")
                .icon("terrain")
                .status(GenerationStageDTO.StageStatus.PENDING)
                .build());

        stages.add(GenerationStageDTO.builder()
                .id("party")
                .label("Assessing Party")
                .description("Calculating appropriate challenge rating...")
                .icon("groups")
                .status(GenerationStageDTO.StageStatus.PENDING)
                .build());

        stages.add(GenerationStageDTO.builder()
                .id("layout")
                .label("Designing Layout")
                .description("Creating grid layout and room placement...")
                .icon("grid_view")
                .status(GenerationStageDTO.StageStatus.PENDING)
                .build());

        stages.add(GenerationStageDTO.builder()
                .id("npcs")
                .label("Selecting NPCs")
                .description("Choosing appropriate creatures...")
                .icon("person")
                .status(GenerationStageDTO.StageStatus.PENDING)
                .build());

        stages.add(GenerationStageDTO.builder()
                .id("narrative")
                .label("Crafting Narrative")
                .description("Generating story hooks...")
                .icon("menu_book")
                .status(GenerationStageDTO.StageStatus.PENDING)
                .build());

        if ("full-antlr".equals(generationMode) || "hybrid".equals(generationMode)) {
            stages.add(GenerationStageDTO.builder()
                    .id("antlr")
                    .label("Generating ANTLR")
                    .description("Creating map definition...")
                    .icon("code")
                    .status(GenerationStageDTO.StageStatus.PENDING)
                    .build());
        }

        stages.add(GenerationStageDTO.builder()
                .id("finalize")
                .label("Finalizing")
                .description("Preparing encounter data...")
                .icon("check_circle")
                .status(GenerationStageDTO.StageStatus.PENDING)
                .build());

        return stages;
    }

    /**
     * Update stage statuses based on current stage
     */
    private void updateStageStatuses(GenerationJobDTO job, String currentStageId) {
        boolean foundCurrent = false;
        for (GenerationStageDTO stage : job.getStages()) {
            if (stage.getId().equals(currentStageId)) {
                stage.setStatus(GenerationStageDTO.StageStatus.ACTIVE);
                foundCurrent = true;
            } else if (!foundCurrent) {
                stage.setStatus(GenerationStageDTO.StageStatus.COMPLETE);
            } else {
                stage.setStatus(GenerationStageDTO.StageStatus.PENDING);
            }
        }
    }

    // ===== Entity/DTO Conversion Methods =====

    /**
     * Convert DTO to JPA Entity
     */
    private GenerationJob toEntity(GenerationJobDTO dto) {
        String stagesJson = null;
        String chatMessagesJson = null;

        try {
            if (dto.getStages() != null && !dto.getStages().isEmpty()) {
                stagesJson = objectMapper.writeValueAsString(dto.getStages());
            }
            if (dto.getChatMessages() != null && !dto.getChatMessages().isEmpty()) {
                chatMessagesJson = objectMapper.writeValueAsString(dto.getChatMessages());
            }
        } catch (JsonProcessingException e) {
            log.error("Error serializing job data: {}", e.getMessage());
        }

        return GenerationJob.builder()
                .id(dto.getId())
                .name(dto.getName())
                .status(toEntityStatus(dto.getStatus()))
                .progressPercentage(dto.getProgressPercentage())
                .currentStage(dto.getCurrentStage())
                .currentStageDescription(dto.getCurrentStageDescription())
                .terrainType(dto.getTerrainType())
                .climate(dto.getClimate())
                .poiName(dto.getPoiName())
                .dangerLevel(dto.getDangerLevel())
                .partySize(dto.getPartySize())
                .averageLevel(dto.getAverageLevel())
                .difficulty(dto.getDifficulty())
                .encounterType(dto.getEncounterType())
                .generationMode(dto.getGenerationMode())
                .agent(dto.getAgent())
                .createdAt(dto.getCreatedAt())
                .startedAt(dto.getStartedAt())
                .completedAt(dto.getCompletedAt())
                .resultJson(dto.getResultJson())
                .antlrText(dto.getAntlrText())
                .errorMessage(dto.getErrorMessage())
                .stagesJson(stagesJson)
                .chatMessagesJson(chatMessagesJson)
                .streamingContent(dto.getStreamingContent())
                .build();
    }

    /**
     * Convert JPA Entity to DTO
     */
    private GenerationJobDTO toDTO(GenerationJob entity) {
        List<GenerationStageDTO> stages = new ArrayList<>();
        List<ChatMessageDTO> chatMessages = new ArrayList<>();

        try {
            if (entity.getStagesJson() != null && !entity.getStagesJson().isEmpty()) {
                stages = objectMapper.readValue(entity.getStagesJson(),
                        new TypeReference<List<GenerationStageDTO>>() {});
            }
            if (entity.getChatMessagesJson() != null && !entity.getChatMessagesJson().isEmpty()) {
                chatMessages = objectMapper.readValue(entity.getChatMessagesJson(),
                        new TypeReference<List<ChatMessageDTO>>() {});
            }
        } catch (JsonProcessingException e) {
            log.error("Error deserializing job data: {}", e.getMessage());
        }

        return GenerationJobDTO.builder()
                .id(entity.getId())
                .name(entity.getName())
                .status(toDTOStatus(entity.getStatus()))
                .progressPercentage(entity.getProgressPercentage())
                .currentStage(entity.getCurrentStage())
                .currentStageDescription(entity.getCurrentStageDescription())
                .terrainType(entity.getTerrainType())
                .climate(entity.getClimate())
                .poiName(entity.getPoiName())
                .dangerLevel(entity.getDangerLevel())
                .partySize(entity.getPartySize())
                .averageLevel(entity.getAverageLevel())
                .difficulty(entity.getDifficulty())
                .encounterType(entity.getEncounterType())
                .generationMode(entity.getGenerationMode())
                .agent(entity.getAgent())
                .createdAt(entity.getCreatedAt())
                .startedAt(entity.getStartedAt())
                .completedAt(entity.getCompletedAt())
                .resultJson(entity.getResultJson())
                .antlrText(entity.getAntlrText())
                .errorMessage(entity.getErrorMessage())
                .stages(stages)
                .chatMessages(chatMessages)
                .streamingContent(entity.getStreamingContent())
                .build();
    }

    /**
     * Convert DTO status to Entity status
     */
    private GenerationJob.JobStatus toEntityStatus(JobStatus status) {
        if (status == null) return null;
        return GenerationJob.JobStatus.valueOf(status.name());
    }

    /**
     * Convert Entity status to DTO status
     */
    private JobStatus toDTOStatus(GenerationJob.JobStatus status) {
        if (status == null) return null;
        return JobStatus.valueOf(status.name());
    }

    /**
     * Listener interface for job updates
     */
    public interface JobUpdateListener {
        void onJobUpdate(GenerationJobDTO job);
    }
}

package ai.elthoria.controllers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.application.port.GenerationJobPort;
import ai.elthoria.contracts.generation.GenerationJob;
import ai.elthoria.contracts.generation.GenerationJobStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * REST controller for managing encounter generation jobs.
 */
@RestController
@RequestMapping("/api/generation-jobs")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class GenerationJobController {

    private final GenerationJobPort jobService;
    private final ExecutorService sseExecutor = Executors.newCachedThreadPool();

    /**
     * Create a new generation job
     */
    @PostMapping
    public ResponseEntity<GenerationJob> createJob(@RequestBody GenerationJob request) {
        GenerationJob job = jobService.create(request);
        return ResponseEntity.ok(job);
    }

    /**
     * Get all jobs
     */
    @GetMapping
    public ResponseEntity<List<GenerationJob>> getAllJobs(
            @RequestParam(required = false) GenerationJobStatus status) {
        List<GenerationJob> jobs = jobService.all(status);
        return ResponseEntity.ok(jobs);
    }

    /**
     * Get active jobs (queued or running)
     */
    @GetMapping("/active")
    public ResponseEntity<List<GenerationJob>> getActiveJobs() {
        List<GenerationJob> jobs = jobService.active();
        return ResponseEntity.ok(jobs);
    }

    /**
     * Get completed jobs for history/reload
     */
    @GetMapping("/completed")
    public ResponseEntity<List<GenerationJob>> getCompletedJobs() {
        List<GenerationJob> jobs = jobService.completed();
        return ResponseEntity.ok(jobs);
    }

    /**
     * Get a specific job by ID
     */
    @GetMapping("/{jobId}")
    public ResponseEntity<GenerationJob> getJob(@PathVariable String jobId) {
        return jobService.byId(jobId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Start a queued job
     */
    @PostMapping("/{jobId}/start")
    public ResponseEntity<GenerationJob> startJob(@PathVariable String jobId) {
        GenerationJob job = jobService.start(jobId);
        if (job != null) {
            return ResponseEntity.ok(job);
        }
        return ResponseEntity.notFound().build();
    }

    /**
     * Update job progress (used by AI service during generation)
     */
    @PutMapping("/{jobId}/progress")
    public ResponseEntity<GenerationJob> updateProgress(
            @PathVariable String jobId,
            @RequestParam int percentage,
            @RequestParam String stage,
            @RequestParam(required = false) String description) {
        GenerationJob job = jobService.updateProgress(
                jobId, percentage, stage, description != null ? description : "");
        if (job != null) {
            return ResponseEntity.ok(job);
        }
        return ResponseEntity.notFound().build();
    }

    /**
     * Update streaming content for a job
     */
    @PutMapping("/{jobId}/stream")
    public ResponseEntity<GenerationJob> updateStreamingContent(
            @PathVariable String jobId,
            @RequestBody String content) {
        GenerationJob job = jobService.updateStreamingContent(jobId, content);
        if (job != null) {
            return ResponseEntity.ok(job);
        }
        return ResponseEntity.notFound().build();
    }

    /**
     * Add a chat message to a job
     */
    @PostMapping("/{jobId}/messages")
    public ResponseEntity<Void> addChatMessage(
            @PathVariable String jobId,
            @RequestParam String role,
            @RequestBody String content) {
        jobService.addChatMessage(jobId, role, content);
        return ResponseEntity.ok().build();
    }

    /**
     * Complete a job
     */
    @PostMapping("/{jobId}/complete")
    public ResponseEntity<GenerationJob> completeJob(
            @PathVariable String jobId,
            @RequestBody(required = false) CompleteJobRequest request) {
        String resultJson = request != null ? request.getResultJson() : null;
        String antlrText = request != null ? request.getAntlrText() : null;
        GenerationJob job = jobService.complete(jobId, resultJson, antlrText);
        if (job != null) {
            return ResponseEntity.ok(job);
        }
        return ResponseEntity.notFound().build();
    }

    /**
     * Fail a job
     */
    @PostMapping("/{jobId}/fail")
    public ResponseEntity<GenerationJob> failJob(
            @PathVariable String jobId,
            @RequestBody String errorMessage) {
        GenerationJob job = jobService.fail(jobId, errorMessage);
        if (job != null) {
            return ResponseEntity.ok(job);
        }
        return ResponseEntity.notFound().build();
    }

    /**
     * Cancel a job
     */
    @PostMapping("/{jobId}/cancel")
    public ResponseEntity<GenerationJob> cancelJob(@PathVariable String jobId) {
        GenerationJob job = jobService.cancel(jobId);
        if (job != null) {
            return ResponseEntity.ok(job);
        }
        return ResponseEntity.notFound().build();
    }

    /**
     * Delete a job
     */
    @DeleteMapping("/{jobId}")
    public ResponseEntity<Void> deleteJob(@PathVariable String jobId) {
        if (jobService.delete(jobId)) {
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.notFound().build();
    }

    /**
     * Clear old completed jobs
     */
    @DeleteMapping("/old")
    public ResponseEntity<Integer> clearOldJobs(
            @RequestParam(defaultValue = "24") int hoursOld) {
        int cleared = jobService.clearOld(hoursOld);
        return ResponseEntity.ok(cleared);
    }

    /**
     * Subscribe to job updates via Server-Sent Events
     */
    @GetMapping(value = "/{jobId}/subscribe", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribeToJob(@PathVariable String jobId) {
        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);

        // Get initial job state
        jobService.byId(jobId).ifPresent(job -> {
            try {
                emitter.send(SseEmitter.event()
                        .name("job-update")
                        .data(job));
            } catch (IOException e) {
                log.warn("Failed to send initial job state: {}", e.getMessage());
            }
        });

        // Create listener for updates
        Consumer<GenerationJob> listener = job -> {
            sseExecutor.execute(() -> {
                try {
                    emitter.send(SseEmitter.event()
                            .name("job-update")
                            .data(job));

                    // Complete emitter if job is finished
                    if (job.status() == GenerationJobStatus.COMPLETED ||
                            job.status() == GenerationJobStatus.FAILED ||
                            job.status() == GenerationJobStatus.CANCELLED) {
                        emitter.complete();
                    }
                } catch (IOException e) {
                    log.debug("SSE connection closed for job {}", jobId);
                    emitter.completeWithError(e);
                }
            });
        };

        // Register listener
        jobService.addListener(jobId, listener);

        // Cleanup on completion/timeout
        emitter.onCompletion(() -> jobService.removeListener(jobId, listener));
        emitter.onTimeout(() -> {
            jobService.removeListener(jobId, listener);
            emitter.complete();
        });
        emitter.onError(e -> jobService.removeListener(jobId, listener));

        return emitter;
    }

    /**
     * Subscribe to all active job updates
     */
    @GetMapping(value = "/subscribe/active", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribeToActiveJobs() {
        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);

        // Send initial list of active jobs
        sseExecutor.execute(() -> {
            try {
                List<GenerationJob> activeJobs = jobService.active();
                emitter.send(SseEmitter.event()
                        .name("active-jobs")
                        .data(activeJobs));
            } catch (IOException e) {
                log.warn("Failed to send initial active jobs: {}", e.getMessage());
            }
        });

        // Note: For full implementation, you'd want to listen for any job changes
        // and send updates. This is simplified for the basic case.

        return emitter;
    }

    /**
     * Request class for completing a job
     */
    @lombok.Data
    public static class CompleteJobRequest {
        private String resultJson;
        private String antlrText;
    }
}

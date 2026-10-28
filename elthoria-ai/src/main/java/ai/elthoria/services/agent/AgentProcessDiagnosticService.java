package ai.elthoria.services.agent;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for tracking and diagnosing agent process status.
 * Provides real-time visibility into CLI agent processes.
 */
@Slf4j
@Service
public class AgentProcessDiagnosticService {

    // Current active process (only one at a time)
    private volatile ProcessStatus currentProcess = null;

    // History of recent processes (last 20)
    private final LinkedList<ProcessStatus> processHistory = new LinkedList<>();
    private static final int MAX_HISTORY = 20;

    // Lock for thread-safe operations
    private final Object lock = new Object();

    /**
     * Process status enum
     */
    public enum ProcessState {
        STARTING,      // Process is being created
        RUNNING,       // Process is actively running
        STREAMING,     // Process is streaming output
        COMPLETED,     // Process completed successfully
        FAILED,        // Process failed with error
        TIMEOUT,       // Process timed out
        CANCELLED      // Process was cancelled
    }

    /**
     * Detailed process status information
     */
    @Data
    public static class ProcessStatus {
        private final String id;
        private final String agentName;
        private final LocalDateTime startTime;
        private LocalDateTime endTime;
        private ProcessState state;
        private Long pid;
        private String command;
        private List<String> commandArgs;
        private int exitCode = -1;
        private String errorMessage;
        private int linesReceived;
        private int chunksStreamed;
        private long bytesReceived;
        private List<String> modifiedFiles = new ArrayList<>();
        private List<String> recentOutput = new ArrayList<>();  // Last 50 lines
        private Map<String, Object> metadata = new HashMap<>();

        public ProcessStatus(String agentName) {
            this.id = UUID.randomUUID().toString().substring(0, 8);
            this.agentName = agentName;
            this.startTime = LocalDateTime.now();
            this.state = ProcessState.STARTING;
        }

        public long getDurationMs() {
            LocalDateTime end = endTime != null ? endTime : LocalDateTime.now();
            return Duration.between(startTime, end).toMillis();
        }

        public boolean isActive() {
            return state == ProcessState.STARTING ||
                   state == ProcessState.RUNNING ||
                   state == ProcessState.STREAMING;
        }

        public void addOutputLine(String line) {
            if (recentOutput.size() >= 50) {
                recentOutput.remove(0);
            }
            recentOutput.add(line);
            linesReceived++;
            bytesReceived += line.length();
        }
    }

    /**
     * Summary of diagnostic state for quick status checks
     */
    @Data
    public static class DiagnosticSummary {
        private boolean hasActiveProcess;
        private String activeProcessId;
        private String activeAgentName;
        private ProcessState activeProcessState;
        private long activeProcessDurationMs;
        private int activeProcessLinesReceived;
        private int recentProcessCount;
        private int failedProcessCount;
        private LocalDateTime lastProcessTime;
        private String lastError;
    }

    /**
     * Start tracking a new process
     */
    public ProcessStatus startProcess(String agentName, List<String> command) {
        synchronized (lock) {
            ProcessStatus status = new ProcessStatus(agentName);
            status.setCommand(command.isEmpty() ? "" : command.get(0));
            status.setCommandArgs(command.size() > 1 ? command.subList(1, command.size()) : List.of());
            status.setState(ProcessState.STARTING);

            currentProcess = status;
            log.info("Started tracking process {} for agent {}", status.getId(), agentName);

            return status;
        }
    }

    /**
     * Update process with PID once started
     */
    public void processStarted(String processId, long pid) {
        synchronized (lock) {
            if (currentProcess != null && currentProcess.getId().equals(processId)) {
                currentProcess.setPid(pid);
                currentProcess.setState(ProcessState.RUNNING);
                log.debug("Process {} started with PID {}", processId, pid);
            }
        }
    }

    /**
     * Mark process as actively streaming
     */
    public void processStreaming(String processId) {
        synchronized (lock) {
            if (currentProcess != null && currentProcess.getId().equals(processId)) {
                currentProcess.setState(ProcessState.STREAMING);
            }
        }
    }

    /**
     * Record output line received
     */
    public void outputReceived(String processId, String line) {
        synchronized (lock) {
            if (currentProcess != null && currentProcess.getId().equals(processId)) {
                currentProcess.addOutputLine(line);
                currentProcess.setChunksStreamed(currentProcess.getChunksStreamed() + 1);
            }
        }
    }

    /**
     * Record modified file
     */
    public void fileModified(String processId, String filePath) {
        synchronized (lock) {
            if (currentProcess != null && currentProcess.getId().equals(processId)) {
                if (!currentProcess.getModifiedFiles().contains(filePath)) {
                    currentProcess.getModifiedFiles().add(filePath);
                }
            }
        }
    }

    /**
     * Mark process as completed
     */
    public void processCompleted(String processId, int exitCode) {
        synchronized (lock) {
            if (currentProcess != null && currentProcess.getId().equals(processId)) {
                currentProcess.setEndTime(LocalDateTime.now());
                currentProcess.setExitCode(exitCode);
                currentProcess.setState(exitCode == 0 ? ProcessState.COMPLETED : ProcessState.FAILED);

                archiveProcess(currentProcess);
                log.info("Process {} completed with exit code {}", processId, exitCode);
            }
        }
    }

    /**
     * Mark process as failed with error
     */
    public void processFailed(String processId, String errorMessage) {
        synchronized (lock) {
            if (currentProcess != null && currentProcess.getId().equals(processId)) {
                currentProcess.setEndTime(LocalDateTime.now());
                currentProcess.setState(ProcessState.FAILED);
                currentProcess.setErrorMessage(errorMessage);

                archiveProcess(currentProcess);
                log.error("Process {} failed: {}", processId, errorMessage);
            }
        }
    }

    /**
     * Mark process as timed out
     */
    public void processTimeout(String processId) {
        synchronized (lock) {
            if (currentProcess != null && currentProcess.getId().equals(processId)) {
                currentProcess.setEndTime(LocalDateTime.now());
                currentProcess.setState(ProcessState.TIMEOUT);
                currentProcess.setErrorMessage("Process timed out");

                archiveProcess(currentProcess);
                log.warn("Process {} timed out", processId);
            }
        }
    }

    /**
     * Mark process as cancelled
     */
    public void processCancelled(String processId) {
        synchronized (lock) {
            if (currentProcess != null && currentProcess.getId().equals(processId)) {
                currentProcess.setEndTime(LocalDateTime.now());
                currentProcess.setState(ProcessState.CANCELLED);

                archiveProcess(currentProcess);
                log.info("Process {} cancelled", processId);
            }
        }
    }

    /**
     * Add metadata to current process
     */
    public void addMetadata(String processId, String key, Object value) {
        synchronized (lock) {
            if (currentProcess != null && currentProcess.getId().equals(processId)) {
                currentProcess.getMetadata().put(key, value);
            }
        }
    }

    /**
     * Get current process status
     */
    public Optional<ProcessStatus> getCurrentProcess() {
        synchronized (lock) {
            return Optional.ofNullable(currentProcess);
        }
    }

    /**
     * Get process history
     */
    public List<ProcessStatus> getProcessHistory() {
        synchronized (lock) {
            return new ArrayList<>(processHistory);
        }
    }

    /**
     * Get diagnostic summary
     */
    public DiagnosticSummary getSummary() {
        synchronized (lock) {
            DiagnosticSummary summary = new DiagnosticSummary();

            if (currentProcess != null && currentProcess.isActive()) {
                summary.setHasActiveProcess(true);
                summary.setActiveProcessId(currentProcess.getId());
                summary.setActiveAgentName(currentProcess.getAgentName());
                summary.setActiveProcessState(currentProcess.getState());
                summary.setActiveProcessDurationMs(currentProcess.getDurationMs());
                summary.setActiveProcessLinesReceived(currentProcess.getLinesReceived());
            }

            summary.setRecentProcessCount(processHistory.size());
            summary.setFailedProcessCount((int) processHistory.stream()
                    .filter(p -> p.getState() == ProcessState.FAILED || p.getState() == ProcessState.TIMEOUT)
                    .count());

            if (!processHistory.isEmpty()) {
                ProcessStatus last = processHistory.getLast();
                summary.setLastProcessTime(last.getEndTime());
                if (last.getState() == ProcessState.FAILED) {
                    summary.setLastError(last.getErrorMessage());
                }
            }

            return summary;
        }
    }

    /**
     * Check if an agent CLI is available
     */
    public Map<String, Object> checkAgentAvailability(String agentName, String command) {
        Map<String, Object> result = new HashMap<>();
        result.put("agent", agentName);
        result.put("command", command);

        try {
            ProcessBuilder pb = new ProcessBuilder(command, "--version");
            pb.redirectErrorStream(true);
            Process process = pb.start();

            StringBuilder output = new StringBuilder();
            try (var reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                }
            }

            boolean completed = process.waitFor(5, java.util.concurrent.TimeUnit.SECONDS);
            if (completed) {
                int exitCode = process.exitValue();
                result.put("available", exitCode == 0);
                result.put("exitCode", exitCode);
                result.put("version", output.toString().trim());
            } else {
                process.destroyForcibly();
                result.put("available", false);
                result.put("error", "Version check timed out");
            }
        } catch (Exception e) {
            result.put("available", false);
            result.put("error", e.getMessage());
        }

        return result;
    }

    /**
     * Archive completed process to history
     */
    private void archiveProcess(ProcessStatus process) {
        if (processHistory.size() >= MAX_HISTORY) {
            processHistory.removeFirst();
        }
        processHistory.addLast(process);

        // Clear current if it's the one being archived
        if (currentProcess != null && currentProcess.getId().equals(process.getId())) {
            currentProcess = null;
        }
    }

    /**
     * Clear all history (for testing/debugging)
     */
    public void clearHistory() {
        synchronized (lock) {
            processHistory.clear();
            currentProcess = null;
            log.info("Process history cleared");
        }
    }
}

package ai.elthoria.application.port;

import ai.elthoria.contracts.generation.GenerationJob;
import ai.elthoria.contracts.generation.GenerationJobStatus;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Application boundary for durable, observable generation jobs.
 */
public interface GenerationJobPort {

    GenerationJob create(GenerationJob request);

    List<GenerationJob> all(GenerationJobStatus status);

    List<GenerationJob> active();

    List<GenerationJob> completed();

    Optional<GenerationJob> byId(String jobId);

    GenerationJob start(String jobId);

    GenerationJob updateProgress(String jobId, int percentage, String stage, String description);

    GenerationJob updateStreamingContent(String jobId, String content);

    void addChatMessage(String jobId, String role, String content);

    GenerationJob complete(String jobId, String resultJson, String antlrText);

    GenerationJob fail(String jobId, String errorMessage);

    GenerationJob cancel(String jobId);

    boolean delete(String jobId);

    int clearOld(int hoursOld);

    void addListener(String jobId, Consumer<GenerationJob> listener);

    void removeListener(String jobId, Consumer<GenerationJob> listener);
}

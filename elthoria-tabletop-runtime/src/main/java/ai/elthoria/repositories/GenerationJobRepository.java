package ai.elthoria.repositories;

import ai.elthoria.models.GenerationJob;
import ai.elthoria.models.GenerationJob.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for GenerationJob entities.
 */
@Repository
public interface GenerationJobRepository extends JpaRepository<GenerationJob, String> {

    /**
     * Find jobs by status
     */
    List<GenerationJob> findByStatus(JobStatus status);

    /**
     * Find jobs by status, ordered by creation date descending
     */
    List<GenerationJob> findByStatusOrderByCreatedAtDesc(JobStatus status);

    /**
     * Find active jobs (queued or running)
     */
    List<GenerationJob> findByStatusInOrderByCreatedAtAsc(List<JobStatus> statuses);

    /**
     * Find completed jobs ordered by completion date
     */
    List<GenerationJob> findByStatusOrderByCompletedAtDesc(JobStatus status);

    /**
     * Find all jobs ordered by creation date descending
     */
    List<GenerationJob> findAllByOrderByCreatedAtDesc();

    /**
     * Delete jobs older than a certain date
     */
    void deleteByCreatedAtBefore(LocalDateTime cutoff);

    /**
     * Count jobs by status
     */
    long countByStatus(JobStatus status);
}

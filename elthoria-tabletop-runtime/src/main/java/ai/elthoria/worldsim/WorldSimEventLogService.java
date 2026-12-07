package ai.elthoria.worldsim;

import ai.elthoria.worldsim.persistence.WorldSimEventLogRecord;
import ai.elthoria.worldsim.persistence.WorldSimEventLogStore;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.model.InboundWorldEvent;
import ai.elthoria.worldsim.model.WeekResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import javax.annotation.PostConstruct;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The world's written record — what happened, in order, whether or not anyone was watching.
 *
 * <p>Everything the sim announces over STOMP also lands here. That matters most when the
 * clock is running: {@link WorldSimAutoAdvanceScheduler} turns weeks unattended, and without
 * a durable log those weeks would exist only as a push nobody received. When the table sits
 * back down, this is what they read.
 *
 * <p>Two rules hold everywhere in this class:
 * <ul>
 *   <li><b>Recording never throws.</b> A failed log write must not undo the event it describes.</li>
 *   <li><b>Recording runs in its own transaction.</b> Same reason — a constraint failure here
 *       would otherwise mark the caller's transaction rollback-only and take the world event
 *       down with it.</li>
 * </ul>
 */
@Slf4j
@Service
public class WorldSimEventLogService {

    /** Written by the sim's own clock rather than by anything at the table. */
    public static final String SOURCE_SCHEDULER = "SCHEDULER";
    public static final String SOURCE_SIM = "SIM";

    public static final String TYPE_WEEK_ADVANCED = "WEEK_ADVANCED";
    public static final String TYPE_AUTO_ADVANCE_FAILED = "AUTO_ADVANCE_FAILED";

    private static final int MAX_SUMMARY = 1000;

    @Autowired
    private WorldSimEventLogStore eventLogStore;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired(required = false)
    private PlatformTransactionManager transactionManager;

    /** Opens the isolated transaction each write runs in; see {@link #record}. */
    private TransactionTemplate isolatedWrite;

    @PostConstruct
    void buildIsolatedWriteTemplate() {
        if (transactionManager != null) {
            isolatedWrite = new TransactionTemplate(transactionManager);
            isolatedWrite.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        }
    }

    /**
     * How many lines a single world keeps. Old news falls off the back; the week results and
     * the campaign journal remain the permanent record.
     */
    @Value("${elthoria.worldsim.event-log.max-entries:1000}")
    private int maxEntries;

    // ---------------------------------------------------------------- writes

    /** Record an inbound event — a death, a burned town, word from the table. */
    public void recordEvent(WorldSimulation sim, InboundWorldEvent event, boolean applied,
                            String summary) {
        if (sim == null || event == null) {
            return;
        }
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("eventId", event.getId());
        record(WorldSimEventLogRecord.pending(
                sim.getId(),
                sim.getGameId(),
                event.getSubmittedWeek(),
                event.getType() != null ? event.getType().name() : "CUSTOM_GM_EVENT",
                event.getSource() != null ? event.getSource().name() : "API",
                event.getSeverity(),
                summary,
                applied,
                event.getNpcId(),
                event.getCharacterId(),
                event.getLocationRef(),
                toJson(details)));
    }

    /** Record something the sim did to itself — a hook taken up, lore folded in. */
    public void recordChange(WorldSimulation sim, String type, String summary,
                             Map<String, Object> details) {
        if (sim == null) {
            return;
        }
        record(WorldSimEventLogRecord.pending(
                sim.getId(),
                sim.getGameId(),
                sim.getCurrentWeek(),
                type,
                SOURCE_SIM,
                0.5,
                summary,
                true,
                toJson(details)));
    }

    /**
     * Record a week turning. This is the line that makes an unattended advance visible:
     * the same chronicle the table would have seen pushed live, kept for whenever they ask.
     */
    public void recordWeek(WorldSimulation sim, WeekResult week, String title,
                           List<String> lines, String source) {
        if (sim == null || week == null) {
            return;
        }
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("title", title);
        details.put("lines", lines != null ? lines : List.of());
        record(WorldSimEventLogRecord.pending(
                sim.getId(),
                sim.getGameId(),
                week.getWeek(),
                TYPE_WEEK_ADVANCED,
                source != null ? source : SOURCE_SIM,
                0.5,
                title,
                true,
                toJson(details)));
    }

    /**
     * Record a clock tick that failed. A world that has silently stopped advancing looks
     * exactly like a quiet world, so the failure has to be as durable as the success.
     */
    public void recordSchedulerFailure(WorldSimulation sim, String message) {
        if (sim == null) {
            return;
        }
        record(WorldSimEventLogRecord.pending(
                sim.getId(),
                sim.getGameId(),
                sim.getCurrentWeek(),
                TYPE_AUTO_ADVANCE_FAILED,
                SOURCE_SCHEDULER,
                1.0,
                "The world's clock stuck: " + (message != null ? message : "unknown cause"),
                false,
                null));
    }

    /**
     * The one write path. Runs in its own transaction and swallows its own failures, so no
     * caller can be harmed by having asked for a line to be written.
     *
     * <p>The template — rather than {@code @Transactional(REQUIRES_NEW)} on this method — is
     * what makes that true. An annotation puts the commit <em>outside</em> the method, so a
     * catch in here would swallow the constraint violation and still let the proxy throw
     * {@code UnexpectedRollbackException} at commit; the caller loses its week over a log line
     * either way. Committing inside the try block is the only place the failure can actually
     * be absorbed. It also means the {@code record*} methods above need no annotation of their
     * own — the boundary lives at the write, not at whichever door the caller came through.
     *
     * <p>The cost of that isolation: a caller whose own transaction rolls back afterwards
     * leaves its line behind. That trade is deliberate — a feed with a stale line is a
     * cosmetic problem, a week lost because writing a note about it failed is not.
     */
    public void record(WorldSimEventLogRecord entry) {
        if (entry == null || entry.simulationId() == null) {
            return;
        }
        WorldSimEventLogRecord storedEntry = withSummary(entry, trim(entry.summary()));
        try {
            isolated(() -> {
                eventLogStore.append(storedEntry);
                prune(storedEntry.simulationId());
            });
        } catch (RuntimeException e) {
            log.warn("World event log write failed for sim {}: {}",
                    storedEntry.simulationId(), e.getMessage());
        }
    }

    /**
     * Run the write in its own transaction when there is a transaction manager to open one
     * with; plain unit tests wire this service by hand and write straight through.
     */
    private void isolated(Runnable work) {
        TransactionTemplate template = isolatedWrite;
        if (template == null) {
            work.run();
            return;
        }
        template.execute(status -> {
            work.run();
            return null;
        });
    }

    // ---------------------------------------------------------------- reads

    /** Newest first — what someone sitting back down wants to see. */
    @Transactional(readOnly = true)
    public List<WorldSimEventLogRecord> recent(Long simulationId, int limit) {
        if (simulationId == null) {
            return List.of();
        }
        return eventLogStore.recent(simulationId, clamp(limit));
    }

    /** Oldest first from a watermark — what a live surface wants to catch up in order. */
    @Transactional(readOnly = true)
    public List<WorldSimEventLogRecord> since(Long simulationId, Long sinceId, int limit) {
        if (simulationId == null) {
            return List.of();
        }
        if (sinceId == null) {
            List<WorldSimEventLogRecord> newestFirst = recent(simulationId, limit);
            // Hand back in reading order regardless of which way the query walked.
            return newestFirst.stream()
                    .sorted((a, b) -> Long.compare(a.id(), b.id()))
                    .toList();
        }
        return eventLogStore.since(simulationId, sinceId, clamp(limit));
    }

    @Transactional(readOnly = true)
    public long count(Long simulationId) {
        return simulationId == null ? 0L : eventLogStore.count(simulationId);
    }

    @Transactional
    public void deleteForSimulation(Long simulationId) {
        if (simulationId != null) {
            eventLogStore.deleteBySimulationId(simulationId);
        }
    }

    // ---------------------------------------------------------------- internals

    private void prune(Long simulationId) {
        if (maxEntries <= 0) {
            return;
        }
        long total = eventLogStore.count(simulationId);
        long excess = total - maxEntries;
        if (excess <= 0) {
            return;
        }
        List<Long> doomed = eventLogStore.oldestIds(simulationId,
                (int) Math.min(excess, Integer.MAX_VALUE));
        if (!doomed.isEmpty()) {
            eventLogStore.deleteIds(doomed);
        }
    }

    private int clamp(int limit) {
        if (limit <= 0) {
            return 50;
        }
        return Math.min(limit, 500);
    }

    private String trim(String summary) {
        if (summary == null) {
            return null;
        }
        return summary.length() <= MAX_SUMMARY ? summary : summary.substring(0, MAX_SUMMARY);
    }

    private static WorldSimEventLogRecord withSummary(
            WorldSimEventLogRecord record,
            String summary) {
        return new WorldSimEventLogRecord(
                record.id(),
                record.simulationId(),
                record.gameId(),
                record.week(),
                record.type(),
                record.source(),
                record.severity(),
                summary,
                record.applied(),
                record.npcId(),
                record.characterId(),
                record.locationRef(),
                record.detailsJson(),
                record.createdAt());
    }

    private String toJson(Map<String, Object> details) {
        if (details == null || details.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(details);
        } catch (Exception e) {
            log.debug("World event log detail serialization failed: {}", e.getMessage());
            return null;
        }
    }
}

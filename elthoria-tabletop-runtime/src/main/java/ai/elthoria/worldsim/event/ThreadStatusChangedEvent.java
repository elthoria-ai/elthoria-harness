package ai.elthoria.worldsim.event;

/**
 * Application event fired when a narrative quest/thread changes status.
 * Consumed by WorldSimIngestionListener (→ world-sim queue) and JournalAutomationService (→ journal fact).
 */
public record ThreadStatusChangedEvent(Long threadId, String threadName, String status, Long gameId) {}

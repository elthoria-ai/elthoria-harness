package ai.elthoria.worldsim;

import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.model.WeekResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pushes a templated "town crier" chronicle over STOMP after every advance, so chat
 * surfaces feel the week turn without asking. Deterministic templating over the
 * WeekResult — no LLM; clients may offer a "dramatize" action that sends the digest
 * through the model on demand. Failures never propagate into the advance.
 */
@Slf4j
@Component
public class WorldSimChronicleNotifier {

    public static final String TOPIC_WEEKS = "/topic/world-sim/weeks";

    @Autowired(required = false)
    private SimpMessagingTemplate messagingTemplate;

    public void notifyWeek(WorldSimulation sim, WeekResult week) {
        if (messagingTemplate == null || sim == null || week == null) {
            return;
        }
        try {
            Map<String, Object> event = new LinkedHashMap<>();
            event.put("simulationId", sim.getId());
            event.put("gameId", sim.getGameId());
            event.put("week", week.getWeek());
            event.put("title", chronicleTitle(week));
            event.put("lines", chronicleLines(week));
            event.put("timestamp", System.currentTimeMillis());
            messagingTemplate.convertAndSend(TOPIC_WEEKS, event);
        } catch (RuntimeException e) {
            log.warn("Week chronicle push failed for sim {}: {}", sim.getId(), e.getMessage());
        }
    }

    /** The week's headline, falling back to its number when the engine named nothing. */
    public String chronicleTitle(WeekResult week) {
        if (week == null) {
            return "A week passes";
        }
        return week.getTitle() != null && !week.getTitle().isBlank()
                ? week.getTitle() : "Week " + week.getWeek();
    }

    /**
     * The crier's lines for a week. Public because the durable event log records exactly
     * what the live push says — a reader catching up should not get a different week from
     * the one the table heard.
     */
    public List<String> chronicleLines(WeekResult week) {
        List<String> lines = new ArrayList<>();
        if (week == null) {
            return lines;
        }
        week.getMajorEvents().stream().limit(4)
                .map(WeekResult.VisibleEvent::getSummary)
                .filter(Objects::nonNull)
                .forEach(summary -> lines.add("• " + summary));
        week.getWorldChanges().stream().limit(3).forEach(change -> lines.add("• " + change));
        week.getDeadlineChanges().stream().limit(2).forEach(change -> lines.add("⏳ " + change));
        if (lines.isEmpty()) {
            lines.add("A quiet week — but quiet weeks are when secrets move.");
        }
        return lines;
    }
}

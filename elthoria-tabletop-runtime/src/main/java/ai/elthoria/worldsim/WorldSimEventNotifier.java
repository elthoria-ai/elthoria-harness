package ai.elthoria.worldsim;

import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.model.InboundWorldEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Pushes world events over STOMP the moment they land, between weekly chronicles.
 *
 * <p>{@link WorldSimChronicleNotifier} answers "what happened this week"; this answers
 * "what just happened". A death in combat, a town put to the torch, a party member
 * fallen — the GM surface hears about it in the same breath as the table does, without
 * waiting for the week to turn.
 *
 * <p>Every push is also written to the durable {@link WorldSimEventLogService}, before the
 * push itself is attempted. A push only reaches whoever is connected; the log is for
 * everyone who wasn't — which, with the sim's clock running, is most of the time.
 *
 * <p>Failures never propagate: a dropped push must not roll back the event that caused it.
 */
@Slf4j
@Component
public class WorldSimEventNotifier {

    public static final String TOPIC_EVENTS = "/topic/world-sim/events";

    @Autowired(required = false)
    private SimpMessagingTemplate messagingTemplate;

    @Autowired(required = false)
    private WorldSimEventLogService eventLogService;

    /**
     * Announce a world event that has just been queued.
     *
     * @param applied whether its local truth was written into the world immediately
     */
    public void notifyEvent(WorldSimulation sim, InboundWorldEvent event, boolean applied) {
        if (sim == null || event == null) {
            return;
        }
        String summary = summarize(event);
        // Write the record first — a world with no listener still has a history.
        if (eventLogService != null) {
            eventLogService.recordEvent(sim, event, applied, summary);
        }
        if (messagingTemplate == null) {
            return;
        }
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("simulationId", sim.getId());
            payload.put("gameId", sim.getGameId());
            payload.put("eventId", event.getId());
            payload.put("type", event.getType() != null ? event.getType().name() : "CUSTOM_GM_EVENT");
            payload.put("source", event.getSource() != null ? event.getSource().name() : "API");
            payload.put("severity", event.getSeverity());
            payload.put("week", event.getSubmittedWeek());
            payload.put("summary", summary);
            payload.put("applied", applied);
            payload.put("npcId", event.getNpcId());
            payload.put("characterId", event.getCharacterId());
            payload.put("locationRef", event.getLocationRef());
            payload.put("timestamp", System.currentTimeMillis());
            messagingTemplate.convertAndSend(TOPIC_EVENTS, payload);
        } catch (RuntimeException e) {
            log.warn("World event push failed for sim {}: {}", sim.getId(), e.getMessage());
        }
    }

    /** Announce something the sim did to itself — a hook taken up, lore folded in. */
    public void notifyChange(WorldSimulation sim, String type, String summary,
                             Map<String, Object> details) {
        if (sim == null) {
            return;
        }
        if (eventLogService != null) {
            eventLogService.recordChange(sim, type, summary, details);
        }
        if (messagingTemplate == null) {
            return;
        }
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("simulationId", sim.getId());
            payload.put("gameId", sim.getGameId());
            payload.put("type", type);
            payload.put("source", "SIM");
            payload.put("summary", summary);
            payload.put("applied", true);
            if (details != null) {
                payload.putAll(details);
            }
            payload.put("timestamp", System.currentTimeMillis());
            messagingTemplate.convertAndSend(TOPIC_EVENTS, payload);
        } catch (RuntimeException e) {
            log.warn("World change push failed for sim {}: {}", sim.getId(), e.getMessage());
        }
    }

    /** Human-readable one-liner, falling back to the event's own shape when undescribed. */
    private String summarize(InboundWorldEvent event) {
        if (event.getDescription() != null && !event.getDescription().isBlank()) {
            return event.getDescription();
        }
        if (event.getType() == null) {
            return "Something stirred in the world.";
        }
        return switch (event.getType()) {
            case NPC_DEATH -> "An NPC has died.";
            case NPC_STATUS_CHANGE -> "An NPC is now "
                    + (event.getNpcStatus() != null ? event.getNpcStatus() : "changed") + ".";
            case LOCATION_STATUS_CHANGE -> (event.getLocationRef() != null
                    ? event.getLocationRef() : "A location") + " is now "
                    + (event.getLocationStatus() != null ? event.getLocationStatus() : "changed") + ".";
            case FACTION_EVENT -> "A faction's footing has shifted.";
            case PARTY_MEMBER_DEATH -> (event.getMemberName() != null
                    ? event.getMemberName() : "A party member") + " has fallen.";
            case PARTY_MEMBER_STATUS -> (event.getMemberName() != null
                    ? event.getMemberName() : "A party member") + " is now "
                    + (event.getMemberStatus() != null ? event.getMemberStatus() : "changed") + ".";
            case CUSTOM_GM_EVENT -> "The world receives word from the table.";
        };
    }
}

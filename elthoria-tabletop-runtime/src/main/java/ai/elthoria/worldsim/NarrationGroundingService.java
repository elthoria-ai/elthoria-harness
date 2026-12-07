package ai.elthoria.worldsim;

import ai.elthoria.models.GroundingAlert;
import ai.elthoria.models.Location;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.repositories.GroundingAlertRepository;
import ai.elthoria.repositories.LocationRepository;
import ai.elthoria.repositories.NPCRepository;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.grounding.GroundingEntitySnapshot;
import ai.elthoria.worldsim.grounding.GroundingIssue;
import ai.elthoria.worldsim.grounding.NarrationGroundingPolicy;
import ai.elthoria.worldsim.grounding.NarrationGroundingReport;
import ai.elthoria.worldsim.model.WorldSimState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Post-narration grounding: scans AI GM output for mentions of world entities and flags
 * statements that contradict established truth. Four layers are checked:
 * (1) sim entity status (dead/missing/departed agents, devastated regions, unrest),
 * (2) campaign world state (NPC.worldStatus, Location.worldStatus) so grounding works
 *     without a sim; sim truth wins on name collisions,
 * (3) thread lifecycle (terminal-status quests narrated as ongoing),
 * (4) kompile graph-reasoning outputs: refuted/contested claim verdicts, and
 *     relationship-tone checks — narration that frames two characters as friends or
 *     enemies against the graph-propagated relationship vectors.
 *
 * This is the enforcement half of the sim-first GM protocol — it runs server-side
 * after every assistant message, so it does not depend on the model choosing to
 * validate itself. Findings are surfaced as an SSE event and re-injected into the
 * NEXT turn's context as a one-shot [GROUNDING ALERT] block (persisted per session).
 *
 * Detection is deliberately high-precision/low-recall: names match on word boundaries
 * (full name, or any name token of 4+ chars that is UNAMBIGUOUS across the entities in
 * scope, so "Vane refuses" resolves to Ser Aldric Vane unless a Petra Vane also
 * exists), and only strong signals become issues. Advisory, not blocking.
 */
@Slf4j
@Service
public class NarrationGroundingService {

    @Autowired
    private WorldSimulationService worldSimulationService;

    @Autowired
    private NarrationGroundingPolicy groundingPolicy;

    @Autowired(required = false)
    private NPCRepository npcRepository;

    @Autowired(required = false)
    private LocationRepository locationRepository;

    @Autowired(required = false)
    private GroundingAlertRepository alertRepository;

    /** In-memory fallback (unit tests / repository unavailable). */
    private final Map<Long, String> pendingAlerts = new ConcurrentHashMap<>();

    /**
     * Validate narration against the campaign's primary simulation and, when issues
     * are found, remember a one-shot alert for the session's next turn.
     */
    public Map<String, Object> validateAndTrack(Long sessionId, Long gameId, String narration) {
        Map<String, Object> report = validateNarration(gameId, narration);
        List<?> issues = (List<?>) report.getOrDefault("issues", List.of());
        if (sessionId != null && !issues.isEmpty()) {
            storePendingAlert(sessionId, buildAlert(report));
        }
        return report;
    }

    /** Remove and return the pending grounding alert for a session, if any. */
    public String consumePendingAlert(Long sessionId) {
        if (sessionId == null) {
            return null;
        }
        if (alertRepository != null) {
            try {
                return alertRepository.findById(sessionId)
                        .map(alert -> {
                            alertRepository.deleteById(sessionId);
                            return alert.getAlertText();
                        })
                        .orElse(null);
            } catch (RuntimeException e) {
                log.debug("Grounding alert read failed, using memory fallback: {}", e.getMessage());
            }
        }
        return pendingAlerts.remove(sessionId);
    }

    private void storePendingAlert(Long sessionId, String alertText) {
        String bounded = alertText.length() > 3900 ? alertText.substring(0, 3900) : alertText;
        if (alertRepository != null) {
            try {
                alertRepository.save(GroundingAlert.builder()
                        .sessionId(sessionId)
                        .alertText(bounded)
                        .createdAt(LocalDateTime.now())
                        .build());
                return;
            } catch (RuntimeException e) {
                log.debug("Grounding alert persist failed, using memory fallback: {}", e.getMessage());
            }
        }
        pendingAlerts.put(sessionId, bounded);
    }

    /**
     * Validate against the game's active primary simulation (when one exists) plus
     * the campaign-side world state.
     */
    public Map<String, Object> validateNarration(Long gameId, String narration) {
        if (gameId == null || narration == null || narration.isBlank()) {
            return emptyReport();
        }
        WorldSimulation sim = null;
        try {
            sim = worldSimulationService.activeSimForGame(gameId);
        } catch (RuntimeException ignored) {
            // No sim — campaign-side checks still apply.
        }
        return validate(sim != null ? sim.getId() : null, narration);
    }

    /** Validate against an explicit simulation plus the campaign-side world state. */
    public Map<String, Object> validateAgainstSimulation(Long simulationId, String narration) {
        if (narration == null || narration.isBlank()) {
            return emptyReport();
        }
        return validate(simulationId, narration);
    }

    // ------------------------------------------------------------------

    private Map<String, Object> validate(Long simulationId, String narration) {
        WorldSimState state = null;
        if (simulationId != null) {
            try {
                state = worldSimulationService.getState(simulationId);
            } catch (RuntimeException e) {
                log.debug("Sim grounding skipped: {}", e.getMessage());
            }
        }

        NarrationGroundingReport report = groundingPolicy.validate(
                state,
                state == null ? null : simulationId,
                narration,
                loadCampaignEntities());
        return legacyReport(report);
    }

    private List<GroundingEntitySnapshot> loadCampaignEntities() {
        if (npcRepository == null || locationRepository == null) {
            return List.of();
        }
        try {
            List<GroundingEntitySnapshot> entities = new ArrayList<>();
            for (NPC npc : npcRepository.findByWorldStatusIsNotNull()) {
                entities.add(new GroundingEntitySnapshot(
                        "npc." + npc.getId(),
                        npc.getName(),
                        GroundingEntitySnapshot.Kind.NPC,
                        npc.getWorldStatus()));
            }
            for (Location location : locationRepository.findByWorldStatusIsNotNull()) {
                entities.add(new GroundingEntitySnapshot(
                        "location." + location.getId(),
                        location.getName(),
                        GroundingEntitySnapshot.Kind.LOCATION,
                        location.getWorldStatus()));
            }
            return entities;
        } catch (RuntimeException e) {
            log.debug("Campaign grounding skipped: {}", e.getMessage());
            return List.of();
        }
    }

    private Map<String, Object> emptyReport() {
        return legacyReport(NarrationGroundingReport.empty());
    }

    private Map<String, Object> legacyReport(NarrationGroundingReport report) {
        Map<String, Object> legacy = new LinkedHashMap<>();
        legacy.put("simAvailable", report.simAvailable());

        List<Map<String, Object>> issues = new ArrayList<>();
        report.issues().stream()
                .map(this::legacyIssue)
                .forEach(issues::add);
        legacy.put("issues", issues);
        legacy.put("mentions", new ArrayList<>(report.mentions()));
        legacy.put("mentionCount", report.mentionCount());
        legacy.put("issueCount", report.issueCount());
        if (report.simAvailable()) {
            legacy.put("simulationId", report.simulationId());
            legacy.put("week", report.week());
        }
        return legacy;
    }

    private Map<String, Object> legacyIssue(GroundingIssue issue) {
        Map<String, Object> legacy = new LinkedHashMap<>();
        legacy.put("entityId", issue.entityId());
        legacy.put("name", issue.name());
        legacy.put("kind", issue.kind());
        legacy.put("severity", issue.severity());
        legacy.put("detail", issue.detail());
        return legacy;
    }

    @SuppressWarnings("unchecked")
    private String buildAlert(Map<String, Object> report) {
        StringBuilder sb = new StringBuilder(
                "[GROUNDING ALERT — the previous narration may conflict with the world simulation]\n");
        for (Map<String, Object> issue : (List<Map<String, Object>>) report.get("issues")) {
            sb.append("- ").append(issue.get("detail")).append('\n');
        }
        sb.append("Address these now: weave corrections naturally into the fiction, or justify ")
                .append("the change via fate_check / report_world_event. Never silently ")
                .append("contradict the simulation.");
        return sb.toString();
    }
}

package ai.elthoria.services;

import ai.elthoria.models.JournalEntry;
import ai.elthoria.models.Thread;
import ai.elthoria.models.dto.SceneStartResult;
import ai.elthoria.repositories.JournalEntryRepository;
import ai.elthoria.repositories.ThreadRepository;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.engine.content.NeutralOracleTables;
import ai.elthoria.worldsim.engine.systems.TableOracleSystem;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.model.InboundWorldEvent;
import ai.elthoria.worldsim.model.TableOracleState;
import ai.elthoria.worldsim.model.WorldSimState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Orchestrates a provider-neutral "Begin Scene" / "End Scene" narrative play mode for V2 game sessions.
 *
 * <p>Chaos source: the game's active primary world simulation's Table Oracle (TableOracleSystem).
 * Scene-side randomness (d10 for scene test, table picks) deliberately uses a plain
 * {@link java.util.Random} — NOT the sim's deterministic RNG — matching the documented
 * decision in {@code WorldSimulationService.fateCheck}.
 */
@Slf4j
@Service
public class NarrativeSceneService {

    /** Terminal thread statuses — case-insensitive. */
    private static final Set<String> TERMINAL_STATUSES = new HashSet<>(Arrays.asList(
            "resolved", "closed", "completed", "failed", "abandoned", "done"
    ));

    @Autowired
    private WorldSimulationService worldSimulationService;

    @Autowired
    private ThreadRepository threadRepository;

    @Autowired
    private JournalEntryRepository journalEntryRepository;

    // -------------------------------------------------------------------------
    // Start scene
    // -------------------------------------------------------------------------

    /**
     * POST /api/scenes/narrative/start?gameId={id}
     *
     * <p>Returns {@code NarrativeSceneContext} as a {@code Map<String,Object>}.
     */
    @Transactional
    public Map<String, Object> startScene(Long gameId) {
        // 1. Resolve chaos from sim oracle (or default 5)
        WorldSimulation sim = worldSimulationService.activeSimForGame(gameId);
        int chaosLevel = resolveChaosFactor(sim);

        // 2. Generic scene test — plain Random (scene-side, not deterministic sim RNG)
        Random sceneRng = new Random();
        int d10 = 1 + sceneRng.nextInt(10);

        boolean sceneAltered = false;
        boolean sceneInterrupted = false;
        String sceneAlteration = null;
        String eventFocus = null;
        String eventAction = null;
        String eventSubject = null;

        if (d10 <= chaosLevel) {
            if (d10 % 2 != 0) {
                // Odd roll → altered
                sceneAltered = true;
                sceneAlteration = NeutralOracleTables.pick("scene_alteration", sceneRng);
            } else {
                // Even roll → interrupted
                sceneInterrupted = true;
                eventFocus = NeutralOracleTables.pick("event_focus", sceneRng);
                eventAction = NeutralOracleTables.pick("action", sceneRng);
                eventSubject = NeutralOracleTables.pick("subject", sceneRng);
            }
        }

        // 3. Queue interruption as canon world event when a sim exists
        if (sceneInterrupted && sim != null) {
            String desc = "Scene interrupted: " + eventFocus + " — " + eventAction + " " + eventSubject;
            worldSimulationService.queueWorldEvent(sim.getId(), InboundWorldEvent.builder()
                    .type(InboundWorldEvent.Type.CUSTOM_GM_EVENT)
                    .source(InboundWorldEvent.Source.API)
                    .description(desc)
                    .severity(0.4)
                    .build());
        }

        // 4. Provider-neutral descriptor defaults — imported tables may replace these in the UI.
        SceneStartResult sceneResult = new SceneStartResult(
                NeutralOracleTables.roll("locations", 4, sceneRng),
                NeutralOracleTables.roll("smells", 3, sceneRng),
                NeutralOracleTables.roll("sounds", 5, sceneRng),
                NeutralOracleTables.roll("terrain_descriptors", 5, sceneRng),
                NeutralOracleTables.roll("dungeon_descriptors", 5, sceneRng),
                NeutralOracleTables.roll("scavenging_results", 5, sceneRng),
                sceneAltered, sceneInterrupted,
                sceneAlteration,
                eventFocus, eventAction, eventSubject
        );

        // 5. Active threads — game-scoped, filter out terminal statuses
        List<Map<String, Object>> activeThreads = threadRepository.findByGameId(gameId).stream()
                .filter(t -> t.getStatus() == null
                        || !TERMINAL_STATUSES.contains(t.getStatus().toLowerCase()))
                .map(this::threadToMap)
                .toList();

        // 6. Recent notes — 5 most recent journal entries for the game by id desc
        List<Map<String, Object>> recentNotes = journalEntryRepository
                .findTopByGameIdOrderByIdDesc(gameId, PageRequest.of(0, 5))
                .getContent()
                .stream()
                .map(this::journalEntryToMap)
                .toList();

        // 7. World state
        Map<String, Object> worldState = worldSimulationService.worldStateForGame(gameId);

        // 8. Assemble response
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("gameId", gameId);
        result.put("chaosLevel", chaosLevel);
        result.put("sceneResult", sceneResultToMap(sceneResult));
        result.put("activeThreads", activeThreads);
        result.put("recentNotes", recentNotes);
        result.put("worldState", worldState);
        return result;
    }

    // -------------------------------------------------------------------------
    // End scene
    // -------------------------------------------------------------------------

    /**
     * POST /api/scenes/narrative/end?gameId={id}&chaosAdjust={-1|0|1}
     * Body: { summary?: string }
     *
     * <p>Returns {@code SceneEndResult} as a {@code Map<String,Object>}.
     */
    @Transactional
    public Map<String, Object> endScene(Long gameId, int chaosAdjust, String summary) {
        // Clamp adjust to [-1,1]
        int clampedAdjust = Math.max(-1, Math.min(1, chaosAdjust));

        WorldSimulation sim = worldSimulationService.activeSimForGame(gameId);
        int newChaosLevel;

        if (sim != null) {
            // Read current chaos, apply delta, persist via setOracleChaos (clamps 1..9 internally)
            WorldSimState state = worldSimulationService.getState(sim.getId());
            TableOracleState oracle = TableOracleSystem.ensureOracle(state);
            int currentChaos = oracle.getChaosFactor();
            Map<String, Object> oracleResult = worldSimulationService.setOracleChaos(
                    sim.getId(), currentChaos + clampedAdjust, null);
            newChaosLevel = (Integer) oracleResult.get("chaosFactor");
        } else {
            // Simless: clamp 5+adjust in [1,9]
            newChaosLevel = Math.max(1, Math.min(9, 5 + clampedAdjust));
        }

        // Save journal entry when summary is non-blank
        Long journalEntryId = null;
        if (summary != null && !summary.isBlank()) {
            JournalEntry entry = JournalEntry.builder()
                    .title("Scene Summary")
                    .content(summary)
                    .gameId(gameId)
                    .entryType(JournalEntry.EntryType.SESSION_NOTES)
                    .build();
            entry = journalEntryRepository.save(entry);
            journalEntryId = entry.getId();

            // Queue scene outcome as CUSTOM_GM_EVENT when sim exists
            if (sim != null) {
                worldSimulationService.queueWorldEvent(sim.getId(), InboundWorldEvent.builder()
                        .type(InboundWorldEvent.Type.CUSTOM_GM_EVENT)
                        .source(InboundWorldEvent.Source.API)
                        .description("Scene outcome: " + summary)
                        .severity(0.3)
                        .build());
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("gameId", gameId);
        result.put("newChaosLevel", newChaosLevel);
        result.put("chaosAdjust", clampedAdjust);
        result.put("journalEntryId", journalEntryId);
        return result;
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /** Read chaos from the sim's oracle; fall back to 5 when there is no sim. */
    private int resolveChaosFactor(WorldSimulation sim) {
        if (sim == null) {
            return 5;
        }
        try {
            WorldSimState state = worldSimulationService.getState(sim.getId());
            TableOracleState oracle = TableOracleSystem.ensureOracle(state);
            return oracle.getChaosFactor();
        } catch (RuntimeException e) {
            log.warn("Could not read oracle chaos for sim {}: {}", sim.getId(), e.getMessage());
            return 5;
        }
    }

    private Map<String, Object> sceneResultToMap(SceneStartResult r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("locationDescriptors", r.locationDescriptors);
        m.put("smells", r.smells);
        m.put("sounds", r.sounds);
        m.put("terrainDescriptors", r.terrainDescriptors);
        m.put("dungeonDescriptors", r.dungeonDescriptors);
        m.put("scavengingResults", r.scavengingResults);
        m.put("sceneAltered", r.sceneAltered);
        m.put("sceneInterrupted", r.sceneInterrupted);
        m.put("sceneAlteration", r.sceneAlteration);
        m.put("eventFocus", r.eventFocus);
        m.put("eventAction", r.eventAction);
        m.put("eventSubject", r.eventSubject);
        return m;
    }

    private Map<String, Object> threadToMap(Thread t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("name", t.getName());
        m.put("status", t.getStatus());
        m.put("description", t.getDescription());
        return m;
    }

    private Map<String, Object> journalEntryToMap(JournalEntry e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("title", e.getTitle());
        // Content snippet — first ~200 chars
        String content = e.getContent();
        if (content != null && content.length() > 200) {
            content = content.substring(0, 200);
        }
        m.put("content", content);
        m.put("entryType", e.getEntryType() != null ? e.getEntryType().name() : null);
        return m;
    }
}

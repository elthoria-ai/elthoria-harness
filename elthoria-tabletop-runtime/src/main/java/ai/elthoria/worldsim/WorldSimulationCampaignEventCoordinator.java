package ai.elthoria.worldsim;

import ai.elthoria.repositories.WorldSimulationRepository;
import ai.elthoria.worldsim.engine.systems.IngestionSystem;
import ai.elthoria.worldsim.engine.systems.NpcDevelopmentSystem;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.model.AgentPersonalEvent;
import ai.elthoria.worldsim.model.InboundWorldEvent;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimStatus;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.projection.WorldSimulationProjection;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Host coordinator for live campaign changes entering world simulations.
 *
 * <p>The simulation service remains the public facade, while this component owns the
 * repository-backed event fan-out, immediate ingestion, NPC personal-event mutation, and
 * campaign entity status hooks. The deterministic systems still own state mutation; this
 * coordinator only assembles the host integrations and persistence boundary.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WorldSimulationCampaignEventCoordinator {

    private final WorldSimulationRepository simulationRepository;
    private final WorldSimSeeder seeder;
    private final WorldSimulationQuestSynchronizer questSynchronizer;
    private final WorldSimLoreSync loreSync;
    private final WorldSimArtifactService artifactService;
    private final WorldSimEventNotifier eventNotifier;
    private final IngestionSystem ingestionSystem;
    private final NpcDevelopmentSystem npcDevelopmentSystem;
    private final WorldSimulationProjection simulationProjection;
    private final ObjectMapper objectMapper;

    /**
     * Accept a world event: write its local truth into the world now, hold its
     * consequences for the next tick, persist, and tell every listening surface.
     */
    @Transactional
    public void queueWorldEvent(Long simulationId, InboundWorldEvent event) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        ingestLive(entity, state, event);
    }

    /**
     * Record what has become of a party member — death, dying, missing, retired — in
     * every RUNNING sim of the game. The status lands immediately; grief, rumor, and
     * aftershock follow at the next tick.
     */
    @Transactional
    public void propagatePartyMemberStatus(Long gameId, Long characterId, String memberName,
                                           String status, String description) {
        String clean = status == null ? "" : status.trim().toLowerCase(Locale.ROOT);
        boolean died = "dead".equals(clean);
        for (WorldSimulation entity : simulationRepository
                .findByGameIdAndStatus(gameId, SimStatus.RUNNING)) {
            WorldSimState state = readState(entity);
            String name = memberName;
            if ((name == null || name.isBlank()) && characterId != null
                    && state.getParty() != null) {
                int idx = state.getParty().getMemberCharacterIds().indexOf(characterId);
                if (idx >= 0 && idx < state.getParty().getMemberNames().size()) {
                    name = state.getParty().getMemberNames().get(idx);
                }
            }
            InboundWorldEvent event = InboundWorldEvent.builder()
                    .type(died ? InboundWorldEvent.Type.PARTY_MEMBER_DEATH
                            : InboundWorldEvent.Type.PARTY_MEMBER_STATUS)
                    .source(InboundWorldEvent.Source.AUTO_HOOK)
                    .characterId(characterId)
                    .memberName(name)
                    .memberStatus(clean.isEmpty() ? null : clean)
                    .severity(died ? 0.85 : 0.5)
                    .description(description != null && !description.isBlank() ? description
                            : (name != null ? name : "A party member")
                                    + (died ? " has fallen." : " is now " + clean + "."))
                    .build();
            ingestLive(entity, state, event);
            log.info("World sim {}: party member {} is now {}", entity.getId(),
                    name != null ? name : characterId, clean);
        }
    }

    /** Apply a GM-authored personal event to a persistent/important simulated NPC immediately. */
    @Transactional
    public Map<String, Object> applyNpcPersonalEvent(Long simulationId, String npcQuery,
                                                     AgentPersonalEvent event) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        SimAgent agent = resolveAgent(state, npcQuery);
        if (agent == null) {
            throw new IllegalArgumentException("No simulated NPC matches: " + npcQuery);
        }
        if (event == null) {
            event = new AgentPersonalEvent();
        }
        normalizeNpcPersonalEvent(state, agent, event);
        if (event.isPartyRelated()) {
            agent.setPersistent(true);
            agent.setImportance(Math.max(agent.getImportance(), 0.60));
            addImportanceTag(agent, "party_related");
            addImportanceTag(agent, "persistent");
        }
        if (event.getSeverity() >= 0.55) {
            agent.setImportance(Math.max(agent.getImportance(), 0.55 + event.getSeverity() * 0.25));
        }
        npcDevelopmentSystem.applyPersonalEvent(state, agent, event);
        persistStateAndSyncLore(entity, state);
        eventNotifier.notifyChange(entity, "NPC_PERSONAL_EVENT",
                agent.getName() + ": " + event.getSummary(),
                Map.of("agentId", agent.getId(), "severity", event.getSeverity()));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("simulationId", simulationId);
        result.put("agentId", agent.getId());
        result.put("name", agent.getName());
        result.put("persistent", agent.isPersistent());
        result.put("importance", agent.getImportance());
        result.put("importanceTags", agent.getImportanceTags());
        result.put("skills", agent.getSkills());
        result.put("experience", agent.getExperience());
        result.put("event", event);
        result.put("recentPersonalEvents", simulationProjection.recentPersonalEvents(agent));
        return result;
    }

    /**
     * Mirror a campaign lore-entity change (faction/region/poi from the Lore Editor,
     * REST, or MCP) into every RUNNING sim of the game (auto-hook path). Uses the
     * seed-time mapping, so live-created factions look identical to seeded ones.
     */
    @Transactional
    public void propagateCampaignLoreEntity(String kind, Long gameId, Long entityId, boolean deleted) {
        for (WorldSimulation entity : simulationRepository
                .findByGameIdAndStatus(gameId, SimStatus.RUNNING)) {
            WorldSimState state = readState(entity);
            boolean changed;
            try {
                changed = seeder.applyCampaignEntityChange(state, kind, entityId, deleted);
            } catch (RuntimeException e) {
                log.warn("World sim {}: campaign {} {} propagation failed: {}",
                        entity.getId(), kind, entityId, e.getMessage());
                continue;
            }
            if (changed) {
                persistStateAndSyncLore(entity, state);
                log.info("World sim {}: campaign {} {} {}", entity.getId(), kind, entityId,
                        deleted ? "removed" : "synced");
            }
        }
    }

    /** Enqueue an NPC status change into every RUNNING sim of the game (auto-hook path). */
    @Transactional
    public void propagateNpcStatus(Long gameId, Long npcId, String status) {
        for (WorldSimulation entity : simulationRepository
                .findByGameIdAndStatus(gameId, SimStatus.RUNNING)) {
            WorldSimState state = readState(entity);
            boolean mapped = state.getAgents().values().stream()
                    .anyMatch(agent -> npcId.equals(agent.getSourceNpcId()));
            if (!mapped) {
                continue;
            }
            InboundWorldEvent event = InboundWorldEvent.builder()
                    .type("dead".equalsIgnoreCase(status)
                            ? InboundWorldEvent.Type.NPC_DEATH
                            : InboundWorldEvent.Type.NPC_STATUS_CHANGE)
                    .source(InboundWorldEvent.Source.AUTO_HOOK)
                    .npcId(npcId)
                    .npcStatus(status)
                    .severity("dead".equalsIgnoreCase(status) ? 0.7 : 0.4)
                    .description("Campaign NPC status changed to " + status)
                    .build();
            boolean applied = ingestLive(entity, state, event);
            log.info("World sim {}: {} for NPC {} ({})", entity.getId(), event.getType(), npcId,
                    applied ? "applied now" : "queued");
        }
    }

    /** Enqueue a campaign Location status change into every RUNNING sim of the game (auto-hook path). */
    @Transactional
    public void propagateLocationStatus(Long gameId, Long locationId, String locationName, String status) {
        for (WorldSimulation entity : simulationRepository
                .findByGameIdAndStatus(gameId, SimStatus.RUNNING)) {
            WorldSimState state = readState(entity);
            InboundWorldEvent event = InboundWorldEvent.builder()
                    .type(InboundWorldEvent.Type.LOCATION_STATUS_CHANGE)
                    .source(InboundWorldEvent.Source.AUTO_HOOK)
                    .locationId(locationId)
                    .locationRef(locationName)
                    .locationStatus(status)
                    .severity("destroyed".equalsIgnoreCase(status) ? 0.8
                            : "damaged".equalsIgnoreCase(status) ? 0.5 : 0.3)
                    .description("Location " + locationName + " is now " + status)
                    .build();
            boolean applied = ingestLive(entity, state, event);
            log.info("World sim {}: LOCATION_STATUS_CHANGE for {} ({})", entity.getId(),
                    locationName, applied ? "applied now" : "queued");
        }
    }

    /** Enqueue a campaign Thread/Quest status change into every RUNNING sim of the game (auto-hook path). */
    @Transactional
    public void propagateQuestStatus(Long gameId, Long threadId, String threadName, String status) {
        for (WorldSimulation entity : simulationRepository
                .findByGameIdAndStatus(gameId, SimStatus.RUNNING)) {
            WorldSimState state = readState(entity);
            // A quest taken up or closed changes the sim's own quest board right now —
            // the party should not have to wait a week for the world to know.
            try {
                questSynchronizer.synchronize(entity.getGameId(), state);
            } catch (RuntimeException e) {
                log.warn("World sim {}: quest node sync failed for thread {}: {}",
                        entity.getId(), threadId, e.getMessage());
            }
            InboundWorldEvent event = InboundWorldEvent.builder()
                    .type(InboundWorldEvent.Type.CUSTOM_GM_EVENT)
                    .source(InboundWorldEvent.Source.AUTO_HOOK)
                    .severity(0.4)
                    .description("Quest '" + threadName + "' status changed to: " + status)
                    .build();
            ingestLive(entity, state, event);
            log.info("World sim {}: quest '{}' status={}", entity.getId(), threadName, status);
        }
    }

    private boolean ingestLive(WorldSimulation entity, WorldSimState state, InboundWorldEvent event) {
        if (event.getId() == null) {
            event.setId("we." + state.getWeek() + "." + state.getPendingWorldEvents().size());
        }
        event.setSubmittedWeek(state.getWeek());
        state.getPendingWorldEvents().add(event);

        boolean applied = false;
        try {
            applied = ingestionSystem.applyImmediateEffects(state, event);
        } catch (RuntimeException e) {
            // A bad event must not block the queue; the tick will still see it.
            log.warn("World sim {}: immediate apply failed for {}: {}",
                    entity.getId(), event.getType(), e.getMessage());
        }

        if (applied) {
            persistStateAndSyncLore(entity, state);
        } else {
            entity.setStateJson(writeJson(state));
            simulationRepository.save(entity);
        }
        eventNotifier.notifyEvent(entity, event, applied);
        return applied;
    }

    private void normalizeNpcPersonalEvent(WorldSimState state, SimAgent agent, AgentPersonalEvent event) {
        if (event.getId() == null || event.getId().isBlank()) {
            int index = agent.getPersonalEvents() == null ? 0 : agent.getPersonalEvents().size();
            event.setId("npc_event." + state.getWeek() + "." + agent.getId() + ".gm." + index);
        }
        if (event.getWeek() < 0) {
            event.setWeek(state.getWeek());
        }
        event.setActorId(agent.getId());
        if (event.getSummary() == null || event.getSummary().isBlank()) {
            event.setSummary(agent.getName() + " has a personal development event.");
        }
        if (event.getFactionId() == null) {
            event.setFactionId(agent.getFactionId());
        }
        if (event.getRegionId() == null) {
            event.setRegionId(agent.getLocationId());
        }
        event.setSeverity(clamp01(event.getSeverity()));
        event.setVisibility(clamp01(event.getVisibility()));
        if (event.getSkillDeltas() == null) {
            event.setSkillDeltas(new LinkedHashMap<>());
        }
        if (event.getExperienceDeltas() == null) {
            event.setExperienceDeltas(new LinkedHashMap<>());
        }
        if (event.getTags() == null) {
            event.setTags(new ArrayList<>());
        }
    }

    private void addImportanceTag(SimAgent agent, String tag) {
        if (agent == null || tag == null || tag.isBlank()) {
            return;
        }
        if (agent.getImportanceTags() == null) {
            agent.setImportanceTags(new ArrayList<>());
        }
        String clean = tag.trim();
        if (!agent.getImportanceTags().contains(clean)) {
            agent.getImportanceTags().add(clean);
        }
    }

    private SimAgent resolveAgent(WorldSimState state, String query) {
        if (state == null || query == null || query.isBlank()) {
            return null;
        }
        String needle = query.trim();
        SimAgent byId = state.getAgents().get(needle);
        if (byId != null) {
            return byId;
        }
        try {
            long numericId = Long.parseLong(needle);
            for (String agentId : state.sortedAgentIds()) {
                SimAgent agent = state.getAgents().get(agentId);
                if (agent == null) {
                    continue;
                }
                if (Objects.equals(agent.getSourceNpcId(), numericId)
                        || Objects.equals(agent.getSourceNpcAgentId(), numericId)) {
                    return agent;
                }
            }
        } catch (NumberFormatException ignored) {
            // The selector is not a numeric campaign id.
        }
        String lower = needle.toLowerCase(Locale.ROOT);
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent != null && agent.getName() != null
                    && agent.getName().toLowerCase(Locale.ROOT).equals(lower)) {
                return agent;
            }
        }
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent != null && agent.getName() != null
                    && agent.getName().toLowerCase(Locale.ROOT).contains(lower)) {
                return agent;
            }
        }
        return null;
    }

    private WorldSimulation require(Long simulationId) {
        return simulationRepository.findById(simulationId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown world simulation: " + simulationId));
    }

    private void persistStateAndSyncLore(WorldSimulation entity, WorldSimState state) {
        entity.setStateJson(writeJson(state));
        simulationRepository.save(entity);
        artifactService.persistSimulationState(entity, state);
        if (entity.isPrimary()) {
            loreSync.syncLore(entity, state);
        }
    }

    private WorldSimState readState(WorldSimulation entity) {
        WorldSimState state = readJson(entity.getStateJson(), WorldSimState.class);
        if (state == null) {
            throw new IllegalStateException("Corrupt state for simulation " + entity.getId());
        }
        return state;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            log.error("World sim serialization failed: {}", e.getMessage());
            throw new IllegalStateException("World sim serialization failed", e);
        }
    }

    private <T> T readJson(String json, Class<T> type) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            log.error("World sim deserialization failed: {}", e.getMessage());
            return null;
        }
    }
}

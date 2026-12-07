package ai.elthoria.worldsim.event;

import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.persistence.WorldSimulationRecord;
import ai.elthoria.worldsim.persistence.WorldSimulationStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Campaign -&gt; sim propagation hook: NPC world-status changes made anywhere in the app
 * (GM UI, MCP tools, combat outcomes routed through WorldStateService) are queued into
 * every RUNNING simulation that maps the NPC. One-directional by design: the sim never
 * writes NPC status back, so no feedback loops are possible.
 */
@Slf4j
@Component
public class WorldSimIngestionListener {

    @Autowired
    private WorldSimulationStore simulationStore;

    @Autowired
    private WorldSimulationService worldSimulationService;

    @EventListener
    public void onNpcStatusChanged(NpcWorldStatusChangedEvent event) {
        try {
            simulationStore.findAll().stream()
                    .filter(simulation -> "RUNNING".equals(simulation.status()))
                    .map(WorldSimulationRecord::gameId)
                    .distinct()
                    .forEach(gameId -> worldSimulationService
                            .propagateNpcStatus(gameId, event.npcId(), event.status()));
        } catch (RuntimeException e) {
            log.warn("World-sim ingestion hook failed for NPC {}: {}", event.npcId(), e.getMessage());
        }
    }

    @EventListener
    public void onLocationStatusChanged(LocationWorldStatusChangedEvent event) {
        try {
            simulationStore.findAll().stream()
                    .filter(simulation -> "RUNNING".equals(simulation.status()))
                    .map(WorldSimulationRecord::gameId)
                    .distinct()
                    .forEach(gameId -> worldSimulationService.propagateLocationStatus(
                            gameId, event.locationId(), event.locationName(), event.status()));
        } catch (RuntimeException e) {
            log.warn("World-sim ingestion hook failed for location {}: {}",
                    event.locationId(), e.getMessage());
        }
    }

    @EventListener
    public void onCampaignLoreEntityChanged(CampaignLoreEntityChangedEvent event) {
        try {
            if (event.gameId() == null || event.entityId() == null) {
                log.debug("World-sim ingestion skipped for campaign {} {} — missing ids",
                        event.kind(), event.entityId());
                return;
            }
            worldSimulationService.propagateCampaignLoreEntity(
                    event.kind(), event.gameId(), event.entityId(), event.deleted());
        } catch (RuntimeException e) {
            log.warn("World-sim ingestion hook failed for campaign {} {}: {}",
                    event.kind(), event.entityId(), e.getMessage());
        }
    }

    @EventListener
    public void onPartyMemberStatusChanged(PartyMemberStatusChangedEvent event) {
        try {
            if (event.gameId() != null) {
                worldSimulationService.propagatePartyMemberStatus(event.gameId(),
                        event.characterId(), event.memberName(), event.status(),
                        event.description());
                return;
            }
            // No game context (an ad-hoc encounter): tell every running sim's game.
            simulationStore.findAll().stream()
                    .filter(simulation -> "RUNNING".equals(simulation.status()))
                    .map(WorldSimulationRecord::gameId)
                    .distinct()
                    .forEach(gameId -> worldSimulationService.propagatePartyMemberStatus(
                            gameId, event.characterId(), event.memberName(), event.status(),
                            event.description()));
        } catch (RuntimeException e) {
            log.warn("World-sim ingestion hook failed for party member {}: {}",
                    event.memberName() != null ? event.memberName() : event.characterId(),
                    e.getMessage());
        }
    }

    @EventListener
    public void onThreadStatusChanged(ThreadStatusChangedEvent event) {
        try {
            if (event.gameId() == null) {
                log.debug("World-sim ingestion skipped for thread {} — no gameId", event.threadId());
                return;
            }
            worldSimulationService.propagateQuestStatus(
                    event.gameId(), event.threadId(), event.threadName(), event.status());
        } catch (RuntimeException e) {
            log.warn("World-sim ingestion hook failed for thread {}: {}", event.threadId(), e.getMessage());
        }
    }
}

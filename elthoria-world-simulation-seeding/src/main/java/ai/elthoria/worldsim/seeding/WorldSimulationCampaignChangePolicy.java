package ai.elthoria.worldsim.seeding;

import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.Locale;

/**
 * Framework-neutral classification for live campaign-to-simulation changes.
 *
 * <p>Repository lookup and mutation stay in the application. This policy owns the stable
 * change vocabulary, deletion semantics, and provenance lookup needed to decide whether a
 * host should upsert a campaign entity or retire an existing simulation entity.</p>
 */
public final class WorldSimulationCampaignChangePolicy {

    public enum Action {
        NOOP,
        UPSERT_FACTION,
        UPSERT_REGION,
        UPSERT_POI,
        UPSERT_NPC_AGENT,
        REMOVE_FACTION,
        REMOVE_NPC_AGENT
    }

    public record CampaignChangeInput(
            String kind,
            Long entityId,
            boolean deleted,
            boolean sourcePresent,
            boolean enabled) {
    }

    public record CampaignChangeDecision(
            Action action,
            Long entityId,
            String simulationEntityId) {
    }

    public CampaignChangeDecision decide(WorldSimState state, CampaignChangeInput input) {
        if (state == null || input == null || input.entityId() == null) {
            return noop(input == null ? null : input.entityId());
        }
        String kind = normalizeKind(input.kind());
        if (kind == null) {
            return noop(input.entityId());
        }
        return switch (kind) {
            case "faction" -> input.deleted()
                    ? removeFaction(state, input.entityId())
                    : decision(Action.UPSERT_FACTION, input.entityId(), null);
            case "region" -> input.deleted()
                    ? noop(input.entityId())
                    : decision(Action.UPSERT_REGION, input.entityId(), null);
            case "poi" -> input.deleted()
                    ? noop(input.entityId())
                    : decision(Action.UPSERT_POI, input.entityId(), null);
            case "npc_agent" -> input.deleted() || !input.sourcePresent() || !input.enabled()
                    ? removeNpcAgent(state, input.entityId())
                    : decision(Action.UPSERT_NPC_AGENT, input.entityId(), null);
            default -> noop(input.entityId());
        };
    }

    private CampaignChangeDecision removeFaction(WorldSimState state, Long entityId) {
        String simulationId = state.getFactions().values().stream()
                .filter(faction -> entityId.equals(faction.getSourceFactionOrganizationId()))
                .map(SimFaction::getId)
                .findFirst()
                .orElse(null);
        return simulationId == null
                ? noop(entityId)
                : decision(Action.REMOVE_FACTION, entityId, simulationId);
    }

    private CampaignChangeDecision removeNpcAgent(WorldSimState state, Long entityId) {
        String simulationId = state.getAgents().values().stream()
                .filter(agent -> entityId.equals(agent.getSourceNpcAgentId()))
                .map(SimAgent::getId)
                .findFirst()
                .orElse(null);
        return simulationId == null
                ? noop(entityId)
                : decision(Action.REMOVE_NPC_AGENT, entityId, simulationId);
    }

    private CampaignChangeDecision decision(Action action, Long entityId, String simulationId) {
        return new CampaignChangeDecision(action, entityId, simulationId);
    }

    private CampaignChangeDecision noop(Long entityId) {
        return decision(Action.NOOP, entityId, null);
    }

    private String normalizeKind(String kind) {
        if (kind == null || kind.isBlank()) {
            return null;
        }
        return kind.trim().toLowerCase(Locale.ROOT);
    }
}

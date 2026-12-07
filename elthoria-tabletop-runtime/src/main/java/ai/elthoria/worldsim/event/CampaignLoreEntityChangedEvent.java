package ai.elthoria.worldsim.event;

/**
 * Published when a campaign lore entity (Lore Editor / REST / MCP) is created, updated,
 * or deleted, so RUNNING world simulations can mirror the change immediately instead of
 * only at seed time. kind: faction | region | poi.
 */
public record CampaignLoreEntityChangedEvent(String kind, Long gameId, Long entityId, boolean deleted) {
}

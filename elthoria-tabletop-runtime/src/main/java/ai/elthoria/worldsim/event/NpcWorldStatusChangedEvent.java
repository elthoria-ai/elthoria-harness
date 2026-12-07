package ai.elthoria.worldsim.event;

/** Published when a campaign NPC's world status changes (alive/dead/missing/allied/hostile). */
public record NpcWorldStatusChangedEvent(Long npcId, String status) {
}

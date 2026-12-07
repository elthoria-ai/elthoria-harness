package ai.elthoria.worldsim.event;

/** Published when a campaign Location's world status changes (intact/damaged/destroyed/discovered/hidden). */
public record LocationWorldStatusChangedEvent(Long locationId, String locationName, String status) {
}

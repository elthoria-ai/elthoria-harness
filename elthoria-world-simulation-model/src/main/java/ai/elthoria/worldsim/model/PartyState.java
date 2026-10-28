package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Focal party bookkeeping beyond the party's SimAgent entry. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PartyState {

    /** Agent id of the party's focal SimAgent. */
    private String partyAgentId;

    /** House id of the party base. */
    private String partyHouseId;

    /** Region the party is currently in. */
    private String currentRegionId;

    /** Hex coordinate "x,y" where the party currently is, when a campaign map is bound. */
    private String currentHexCoordinate;

    /** Settlement id where the party is currently based, when known. */
    private String currentSettlementId;

    /** Active overland journey, persisted with the simulation state. */
    private TravelPlan activeTravel;

    /** Completed/cancelled travel plans, newest entries appended. */
    @Builder.Default
    private java.util.List<TravelPlan> travelHistory = new java.util.ArrayList<>();

    /** Campaign RPGCharacter ids of the party members (seeded from the game's characters). */
    @Builder.Default
    private java.util.List<Long> memberCharacterIds = new java.util.ArrayList<>();

    /** Party member display names, aligned with memberCharacterIds. */
    @Builder.Default
    private java.util.List<String> memberNames = new java.util.ArrayList<>();

    /**
     * Live per-member state keyed by campaign RPGCharacter id:
     * alive|dead|dying|missing|retired. Absent means alive — the sim only records a
     * member once something has happened to them.
     */
    @Builder.Default
    private java.util.Map<Long, String> memberStatuses = new java.util.LinkedHashMap<>();

    /** Names of members who have died, in the order they fell. Drives grief and legend. */
    @Builder.Default
    private java.util.List<String> fallenMemberNames = new java.util.ArrayList<>();

    /** Average character level of the party (0 when unknown). */
    @Builder.Default
    private double partyLevel = 0.0;

    @Builder.Default
    private double reputation = 0.5;

    @Builder.Default
    private double notoriety = 0.1;

    @Builder.Default
    private double questProgress = 0.0;

    private PartyAction lastAction;
}

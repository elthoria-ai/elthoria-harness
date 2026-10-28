package ai.elthoria.worldsim.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A procedurally generated quest proposal derived from live world-simulation state
 * (situations, incidents, secrets, NPC goals, collapse pressure, oracle concepts),
 * flavored by the table oracle. Hooks are deterministic per sim week: same state,
 * same hooks. Materializing a hook creates a campaign Thread, which syncs back into
 * the sim as a QuestNode — the generated content becomes part of the world it came from.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class QuestHook {

    /** Deterministic id: "hook.{week}.{sourceKind}.{n}". */
    private String id;

    private String title;

    /**
     * GM-facing pitch. Deliberately mentions giver/target NPC names in prose because
     * quest sync resolves target agents by name-matching the thread description.
     */
    private String summary;

    /** investigate | expose | thwart | relieve | avert | pursue */
    private String questType;

    @Builder.Default
    private double urgency = 0.4;

    @Builder.Default
    private double risk = 0.4;

    /** How hard this hook's source is pressing on the world (drives ranking). */
    @Builder.Default
    private double magnitude = 0.4;

    private String giverAgentId;
    private String giverName;

    private String targetAgentId;
    private String targetName;

    private String regionId;
    private String regionName;

    private String hexCoordinate;

    /** npc | item | place — what kind of thing the party is after. */
    private String objectiveKind;

    /** Player-facing name of the objective (NPC name, item name, place name). */
    private String objectiveLabel;

    /** Oracle-rolled complication woven into the quest. */
    private String twist;

    /** Injected table (or "mythic meaning") the twist came from. */
    private String twistSource;

    /** Table-rolled opening lead — the concrete thing the party can chase first. */
    private String lead;

    /** Table the lead was rolled on (e.g. "cryptic message", "plot twists"). */
    private String leadSource;

    private String rewardHint;

    /** situation | incident | secret | goal | collapse | concept */
    private String sourceKind;

    /** Sim-local id of the source (situation/incident/secret id, agent id, table id). */
    private String sourceId;

    @Builder.Default
    private int expiresInWeeks = 3;
}

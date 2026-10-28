package ai.elthoria.worldsim.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Manual world-building request: add or update a single sim entity. Used by reusable
 * authoring clients, the Builder tab, REST endpoints, and world-sim MCP tools.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorldEntityRequest {

    /** agent | faction | region | settlement | house | rumor | secret | artifact | deity */
    private String kind;

    private String name;

    private String description;

    /** Region link (settlement/agent/house placement; rumor subject fallback). */
    private String regionId;

    /** Faction membership for agents; rumor subject fallback. */
    private String factionId;

    /** "x,y" placement for settlements/regions. */
    private String hexCoordinate;

    /** Agent role: SIDE_NPC (default), ALLY, RIVAL, ANTAGONIST_CANDIDATE, QUEST_TARGET, FACTION_HEAD. */
    private String role;

    /** Mark an agent as a recurring/persistent character in the simulator. */
    private Boolean persistent;

    /** Agent importance 0..1; important agents receive offscreen development. */
    private Double importance;

    /** Freeform labels explaining why an agent matters (party_related, faction_head, rival, etc.). */
    private List<String> importanceTags;

    /** Canonical simulator skill overrides/deltas by SimKeys.SKILLS key, values 0..1. */
    private Map<String, Double> skills;

    /** Cumulative simulator experience buckets such as social, faction, party_alliance. */
    private Map<String, Double> experience;

    /** Faction/house power-ish strength 0..1. */
    private Double power;

    /** Region danger 0..1 (inverse of safety). */
    private Double danger;

    /** Rumor truth value 0..1. */
    private Double truthValue;

    /** Rumor claim text / secret truth text. */
    private String summary;
}

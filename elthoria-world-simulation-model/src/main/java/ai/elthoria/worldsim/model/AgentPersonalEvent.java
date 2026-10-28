package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Persistent character-level event recorded on important NPCs. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AgentPersonalEvent {

    public enum Type {
        FACTION_ASSIGNMENT,
        FACTION_PRESSURE,
        PARTY_ALLY_SUPPORT,
        PARTY_RIVALRY,
        RELATIONSHIP_SHIFT,
        PERSONAL_TRAINING,
        PERSONAL_SETBACK,
        PERSONAL_OPPORTUNITY,
        WORLD_INCIDENT
    }

    public enum Source {
        FACTION,
        PARTY,
        RELATIONSHIP,
        PERSONAL,
        WORLD
    }

    private String id;

    @Builder.Default
    private int week = 0;

    @Builder.Default
    private Type type = Type.PERSONAL_OPPORTUNITY;

    @Builder.Default
    private Source source = Source.PERSONAL;

    private String summary;

    private String actorId;

    private String targetId;

    private String factionId;

    private String regionId;

    @Builder.Default
    private boolean partyRelated = false;

    @Builder.Default
    private double severity = 0.3;

    @Builder.Default
    private double visibility = 0.25;

    @Builder.Default
    private Map<String, Double> skillDeltas = new LinkedHashMap<>();

    @Builder.Default
    private Map<String, Double> experienceDeltas = new LinkedHashMap<>();

    @Builder.Default
    private List<String> tags = new ArrayList<>();
}

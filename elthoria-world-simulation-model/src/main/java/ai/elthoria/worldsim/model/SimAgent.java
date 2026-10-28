package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A simulated NPC (or the party focal agent). All cross-entity references are String ids;
 * traits/needs/resources/skills use canonical SimKeys names so policy search can address
 * them dynamically.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SimAgent {

    private String id;

    private String name;

    @Builder.Default
    private AgentRole role = AgentRole.SIDE_NPC;

    @Builder.Default
    private ActorTier tier = ActorTier.C;

    @Builder.Default
    private AgentStatus status = AgentStatus.ACTIVE;

    /** Campaign linkage: NPC.id when seeded from campaign data. */
    private Long sourceNpcId;

    /** Campaign linkage: NpcAgent.id when seeded from campaign data. */
    private Long sourceNpcAgentId;

    private String houseId;

    private String factionId;

    @Builder.Default
    private List<String> factionIds = new ArrayList<>();

    /** Region id where the agent currently is. */
    private String locationId;

    @Builder.Default
    private Map<String, Double> traits = new LinkedHashMap<>();

    @Builder.Default
    private Map<String, Double> needs = new LinkedHashMap<>();

    @Builder.Default
    private Map<String, Double> resources = new LinkedHashMap<>();

    @Builder.Default
    private Map<String, Double> skills = new LinkedHashMap<>();

    /** True for recurring campaign NPCs and manually promoted characters. */
    @Builder.Default
    private boolean persistent = false;

    /** Character importance in [0,1], used to decide long-term offscreen development. */
    @Builder.Default
    private double importance = 0.1;

    @Builder.Default
    private List<String> importanceTags = new ArrayList<>();

    /** Cumulative experience buckets such as faction, social, party_alliance, survival. */
    @Builder.Default
    private Map<String, Double> experience = new LinkedHashMap<>();

    /** Bounded personal event history for persistent/important NPCs. */
    @Builder.Default
    private List<AgentPersonalEvent> personalEvents = new ArrayList<>();

    @Builder.Default
    private int lastPersonalEventWeek = -1;

    @Builder.Default
    private PublicVector publicVector = new PublicVector();

    @Builder.Default
    private List<AgentGoal> goals = new ArrayList<>();

    @Builder.Default
    private AgentContinuity continuity = new AgentContinuity();

    /** Last policy arbitration snapshot (tier A/B planners). */
    private PolicyArbitration lastArbitration;

    /** Theory-of-mind posteriors from the last MEBN pass, atomKey -> probability. */
    @Builder.Default
    private Map<String, Double> lastPosteriors = new LinkedHashMap<>();

    /**
     * Open-schema narrative profile P^{i,(t)} (EvolvingWorld §3.1.1). Complements the numeric
     * traits/needs/skills above: those drive the planners, this drives how the character reads
     * and speaks, and it evolves on per-dimension timescales.
     */
    @Builder.Default
    private OpenSchemaProfile profile = new OpenSchemaProfile();

    /** Sub-threshold evidence H^{i,(t)} awaiting promotion into {@link #profile}. */
    @Builder.Default
    private HiddenTracker hiddenTracker = new HiddenTracker();

    /** Scene motivation M^{i,(t)} carried into the current scene, if any. */
    private String sceneMotivation;

    /** Scene-level location id (a {@link LocationState}); {@link #locationId} stays the region. */
    private String sceneLocationId;

    public boolean isActive() {
        return status == AgentStatus.ACTIVE;
    }

    public double trait(String key) {
        return traits.getOrDefault(key, 0.5);
    }

    public double need(String key) {
        return needs.getOrDefault(key, 0.5);
    }

    public double resource(String key) {
        return resources.getOrDefault(key, 0.3);
    }

    public double skill(String key) {
        return skills.getOrDefault(key, 0.3);
    }
}

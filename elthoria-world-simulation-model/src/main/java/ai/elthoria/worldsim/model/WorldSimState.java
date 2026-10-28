package ai.elthoria.worldsim.model;

import ai.elthoria.worldsim.settings.GameSettings;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Root world-simulation state, persisted as one JSON document per simulation.
 * Mirrors the otome sim's TieredSimState, generalized for the campaign-builder GM model.
 * All cross-references are String ids; iteration in engine code must use sorted views
 * (see sortedAgentIds etc.) wherever the deterministic RNG is consumed.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorldSimState {

    public static final String SIM_CONFIG_VERSION = "elthoria_world_sim_v1";

    private String runId;

    private String seed;

    @Builder.Default
    private String simConfigVersion = SIM_CONFIG_VERSION;

    @Builder.Default
    private ScaleMode scaleMode = ScaleMode.UNIT_INTERVAL;

    @Builder.Default
    private int week = 0;

    @Builder.Default
    private Season season = Season.SPRING;

    /** Campaign (Game.id) this simulation belongs to. */
    private Long gameId;

    /** HexCampaignMapEntity id the sim world is bound to (seeded from or generated). */
    private Long mapEntityId;

    /**
     * HexCampaignMapEntity ids the simulation keeps refreshed after every advance.
     * This includes sim-created maps and campaign maps explicitly bound/imported into the sim.
     */
    @Builder.Default
    private List<Long> managedMapEntityIds = new ArrayList<>();

    /** Full ANTLR HexMap.g4 projection, persisted so simulator systems can use every map section. */
    @Builder.Default
    private Map<String, Object> mapAttributes = new LinkedHashMap<>();

    /** Coordinate -> derived ANTLR map-layer index for fast simulator/procedural lookups. */
    @Builder.Default
    private Map<String, Map<String, Object>> hexMapAttributes = new LinkedHashMap<>();

    /** Full TTRPGMap.g4 tactical-map projections, keyed by persisted/runtime tactical grid id. */
    @Builder.Default
    private Map<String, Object> tacticalMapAttributes = new LinkedHashMap<>();

    /** Tactical grid cell key -> derived TTRPGMap.g4 cell-layer index for encounter simulation lookups. */
    @Builder.Default
    private Map<String, Map<String, Object>> tacticalCellAttributes = new LinkedHashMap<>();

    /** Maintain the campaign "Living World" lorebook for this sim (primary sims only). */
    @Builder.Default
    private boolean writeLore = true;

    @Builder.Default
    private GameSettings gameSettings = new GameSettings();

    @Builder.Default
    private PartyState party = new PartyState();

    @Builder.Default
    private Map<String, SimAgent> agents = new LinkedHashMap<>();

    @Builder.Default
    private Map<String, SimHouse> houses = new LinkedHashMap<>();

    @Builder.Default
    private Map<String, SimFaction> factions = new LinkedHashMap<>();

    /** Keyed "sourceFactionId->targetFactionId". */
    @Builder.Default
    private Map<String, FactionRelation> factionRelations = new LinkedHashMap<>();

    @Builder.Default
    private Map<String, SimRegion> regions = new LinkedHashMap<>();

    @Builder.Default
    private Map<String, SimSettlement> settlements = new LinkedHashMap<>();

    /** Abstract lore-required artifacts, deities, cultures, and objects referenced by claims. */
    @Builder.Default
    private Map<String, SimLoreObject> loreObjects = new LinkedHashMap<>();

    /**
     * Scene-level physical locations with their tracked entities (EvolvingWorld §3.1.2).
     * Nests below {@link SimRegion}/{@link SimSettlement}, which stay purely macro-economic.
     */
    @Builder.Default
    private Map<String, LocationState> locationStates = new LinkedHashMap<>();

    /** Open-schema narrative counterpart to {@link #macro} (EvolvingWorld §3.1.2). */
    @Builder.Default
    private GlobalWorldState globalWorldState = new GlobalWorldState();

    /** Rolling window of played scenes plus trajectory metrics (EvolvingWorld §3.2). */
    @Builder.Default
    private SceneTrajectory sceneTrajectory = new SceneTrajectory();

    @Builder.Default
    private MacroWorldState macro = new MacroWorldState();

    @Builder.Default
    private List<PressurePacket> pressurePackets = new ArrayList<>();

    @Builder.Default
    private List<CharacterSituation> activeSituations = new ArrayList<>();

    @Builder.Default
    private List<ObservableIncident> activeIncidents = new ArrayList<>();

    @Builder.Default
    private List<ConversationBeat> activeConversations = new ArrayList<>();

    @Builder.Default
    private List<DeadlineState> activeDeadlines = new ArrayList<>();

    @Builder.Default
    private List<DelayedConsequence> delayedConsequences = new ArrayList<>();

    @Builder.Default
    private Map<String, Rumor> rumors = new LinkedHashMap<>();

    /** agentId -> rumorId -> belief. */
    @Builder.Default
    private Map<String, Map<String, RumorBelief>> rumorBeliefs = new LinkedHashMap<>();

    /** fromAgentId -> toAgentId -> relationship vector. */
    @Builder.Default
    private Map<String, Map<String, RelationshipVector>> relationships = new LinkedHashMap<>();

    @Builder.Default
    private List<RelationshipProvenance> relationshipProvenance = new ArrayList<>();

    @Builder.Default
    private Map<String, IntrigueSecret> intrigueSecrets = new LinkedHashMap<>();

    private GraphSnapshot graphSnapshot;

    private PredicamentSnapshot predicamentHierarchy;

    @Builder.Default
    private List<SimEvent> eventLedger = new ArrayList<>();

    @Builder.Default
    private MacroFeedback feedback = new MacroFeedback();

    @Builder.Default
    private DifficultyTuning difficultyTuning = new DifficultyTuning();

    /** Mythic-style table oracle: chaos factor + GM-injected rollable tables. */
    @Builder.Default
    private TableOracleState tableOracle = new TableOracleState();

    @Builder.Default
    private List<InboundWorldEvent> pendingWorldEvents = new ArrayList<>();

    @Builder.Default
    private List<WorldFact> worldFacts = new ArrayList<>();

    /**
     * Quest/thread projections synced from the campaign DB before each engine advance.
     * Keyed "quest.{threadId}". MASKED from the deterministic state hash in
     * WeekResultBuilder.hashState because threadIds are DB-generated and differ per game.
     */
    @Builder.Default
    private Map<String, QuestNode> quests = new LinkedHashMap<>();

    /** Player dispositions for generated candidates, keyed by deterministic candidate id. */
    @Builder.Default
    private Map<String, String> narrativeCandidateDispositions = new LinkedHashMap<>();

    /** Durable progress/risk ledger for the campaign's active quest objective. */
    private ObjectiveLedgerState objectiveLedger;

    /** Last week the KGE foresight pass ran (advisory subsystem). */
    @Builder.Default
    private int lastKgeWeek = -1;

    @Builder.Default
    private List<WeekResult.EmergingTie> emergingTies = new ArrayList<>();

    // ---- deterministic helpers (non-getter names stay out of JSON) ----

    public SimAgent partyAgent() {
        return party != null && party.getPartyAgentId() != null
                ? agents.get(party.getPartyAgentId()) : null;
    }

    public PolityState primaryPolity() {
        if (macro.getPolities().isEmpty()) {
            return null;
        }
        return new TreeMap<>(macro.getPolities()).firstEntry().getValue();
    }

    public List<String> sortedAgentIds() {
        return agents.keySet().stream().sorted().toList();
    }

    public List<String> sortedFactionIds() {
        return factions.keySet().stream().sorted().toList();
    }

    public List<String> sortedHouseIds() {
        return houses.keySet().stream().sorted().toList();
    }

    public List<String> sortedRegionIds() {
        return regions.keySet().stream().sorted().toList();
    }

    public List<String> sortedSettlementIds() {
        return settlements.keySet().stream().sorted().toList();
    }

    public List<String> sortedLoreObjectIds() {
        return loreObjects.keySet().stream().sorted().toList();
    }

    public List<String> sortedRumorIds() {
        return rumors.keySet().stream().sorted().toList();
    }

    public List<String> sortedSecretIds() {
        return intrigueSecrets.keySet().stream().sorted().toList();
    }

    public RelationshipVector relationship(String fromId, String toId) {
        Map<String, RelationshipVector> row = relationships.get(fromId);
        return row != null ? row.get(toId) : null;
    }

    public RelationshipVector relationshipOrCreate(String fromId, String toId) {
        return relationships
                .computeIfAbsent(fromId, k -> new LinkedHashMap<>())
                .computeIfAbsent(toId, k -> RelationshipVector.neutral());
    }

    public RumorBelief rumorBeliefOrCreate(String agentId, String rumorId) {
        return rumorBeliefs
                .computeIfAbsent(agentId, k -> new LinkedHashMap<>())
                .computeIfAbsent(rumorId, k -> new RumorBelief());
    }

    public void appendEvent(SimEvent event) {
        if (event.getId() == null) {
            event.setId("evt." + week + "." + eventLedger.size());
        }
        event.setWeek(week);
        eventLedger.add(event);
    }
}

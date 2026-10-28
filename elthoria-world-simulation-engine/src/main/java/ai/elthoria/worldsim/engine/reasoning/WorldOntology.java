package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.model.AgentStatus;
import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.QuestNode;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimLoreObject;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.kompile.graph.reasoning.mebn.type.TypeRegistry;
import ai.kompile.graph.reasoning.mebn.type.owl.OwlClass;
import ai.kompile.graph.reasoning.mebn.type.owl.OwlObjectProperty;
import ai.kompile.graph.reasoning.mebn.type.owl.OwlOntology;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Canonical world-sim type ontology. Holds a static TypeRegistry singleton that encodes
 * the entity hierarchy, and provides factory methods for per-tick type assignments and
 * OWL ontology construction.
 *
 * <p>Type hierarchy:
 * <pre>
 * Entity
 *   Person           ⊥ Place
 *     PartyMember
 *     FactionHead
 *     QuestTarget
 *     Antagonist
 *     ActiveLeader   ⊥ Dead  (living faction/house heads)
 *     Dead           ⊥ ActiveLeader, FactionHead  (status-DEAD agents)
 *   Organization
 *     Faction
 *     House
     *   Place            ⊥ Person
     *     Region
     *     Settlement
     *   Quest
     *   Event
     *   Artifact
     *   Culture
     *   Deity
     *   Information
     *     Rumor
     *     Secret
     *     SourceText
     *       Lore
     *         NpcLore
     *     Claim
     *       HistoricalClaim
     *       RelationshipClaim
     *       LocationClaim
     *       AllegianceClaim
     *       ContradictionClaim
     * </pre>
 */
public final class WorldOntology {

    private static final TypeRegistry REGISTRY = buildRegistry();

    private static TypeRegistry buildRegistry() {
        return new TypeRegistry()
                .declare("Entity")
                .declare("Person").subtype("Person", "Entity")
                .declare("PartyMember").subtype("PartyMember", "Person")
                .declare("FactionHead").subtype("FactionHead", "Person")
                .declare("QuestTarget").subtype("QuestTarget", "Person")
                .declare("Antagonist").subtype("Antagonist", "Person")
                .declare("ActiveLeader").subtype("ActiveLeader", "Person")
                .declare("Dead").subtype("Dead", "Person")
                .declare("Organization").subtype("Organization", "Entity")
                .declare("Faction").subtype("Faction", "Organization")
                .declare("House").subtype("House", "Organization")
                .declare("Place").subtype("Place", "Entity")
                .declare("Region").subtype("Region", "Place")
                .declare("Settlement").subtype("Settlement", "Place")
                .declare("Quest").subtype("Quest", "Entity")
                .declare("Event").subtype("Event", "Entity")
                .declare("Artifact").subtype("Artifact", "Entity")
                .declare("Culture").subtype("Culture", "Entity")
                .declare("Deity").subtype("Deity", "Entity")
                .declare("Information").subtype("Information", "Entity")
                .declare("Rumor").subtype("Rumor", "Information")
                .declare("Secret").subtype("Secret", "Information")
                .declare("SourceText").subtype("SourceText", "Information")
                .declare("Lore").subtype("Lore", "SourceText")
                .declare("NpcLore").subtype("NpcLore", "Lore")
                .declare("Claim").subtype("Claim", "Information")
                .declare("HistoricalClaim").subtype("HistoricalClaim", "Claim")
                .declare("RelationshipClaim").subtype("RelationshipClaim", "Claim")
                .declare("LocationClaim").subtype("LocationClaim", "Claim")
                .declare("AllegianceClaim").subtype("AllegianceClaim", "Claim")
                .declare("ContradictionClaim").subtype("ContradictionClaim", "Claim");
    }

    /** Singleton TypeRegistry; share across ticks (TypeRegistry is stateless after build). */
    public static TypeRegistry registry() {
        return REGISTRY;
    }

    /**
     * Build the per-tick explicit type assignments: entity-id → Collection&lt;type names&gt;.
     * All iteration uses sorted id views to stay deterministic.
     */
    public static Map<String, Collection<String>> typeAssignments(WorldSimState state) {
        return typeAssignments(state, null);
    }

    public static Map<String, Collection<String>> typeAssignments(WorldSimState state, GraphSnapshot snapshot) {
        Map<String, Collection<String>> assignments = new LinkedHashMap<>();

        // Pre-compute: which agents are faction/house heads (regardless of alive status)
        Set<String> factionHeadIds = new LinkedHashSet<>();
        Set<String> livingFactionHeadIds = new LinkedHashSet<>();
        for (String fid : state.sortedFactionIds()) {
            SimFaction f = state.getFactions().get(fid);
            if (f.getHeadAgentId() != null) {
                factionHeadIds.add(f.getHeadAgentId());
                SimAgent head = state.getAgents().get(f.getHeadAgentId());
                if (head != null && head.isActive()) {
                    livingFactionHeadIds.add(f.getHeadAgentId());
                }
            }
        }
        for (String hid : state.sortedHouseIds()) {
            SimHouse h = state.getHouses().get(hid);
            if (h.getHeadAgentId() != null) {
                factionHeadIds.add(h.getHeadAgentId());
                SimAgent head = state.getAgents().get(h.getHeadAgentId());
                if (head != null && head.isActive()) {
                    livingFactionHeadIds.add(h.getHeadAgentId());
                }
            }
        }

        // Pre-compute: which agents are quest targets (from quests map)
        Set<String> questTargetIds = new LinkedHashSet<>();
        for (String qid : new TreeSet<>(state.getQuests().keySet())) {
            QuestNode q = state.getQuests().get(qid);
            if (q.getTargetAgentId() != null) {
                questTargetIds.add(q.getTargetAgentId());
            }
        }

        // Agents
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            List<String> types = new ArrayList<>();
            types.add("Entity");
            types.add("Person");
            switch (agent.getRole()) {
                case PARTY -> types.add("PartyMember");
                case FACTION_HEAD -> { if (!types.contains("FactionHead")) types.add("FactionHead"); }
                case QUEST_TARGET -> { if (!types.contains("QuestTarget")) types.add("QuestTarget"); }
                case ANTAGONIST_CANDIDATE -> types.add("Antagonist");
                default -> { }
            }
            // Structural: headAgentId check overrides/supplements role-based typing
            if (factionHeadIds.contains(agentId) && !types.contains("FactionHead")) {
                types.add("FactionHead");
            }
            if (questTargetIds.contains(agentId) && !types.contains("QuestTarget")) {
                types.add("QuestTarget");
            }
            // Status typing: mutually exclusive with ActiveLeader
            if (agent.getStatus() == AgentStatus.DEAD) {
                types.add("Dead");
            } else if (livingFactionHeadIds.contains(agentId)) {
                types.add("ActiveLeader");
            }
            assignments.put(agentId, types);
        }

        // Factions
        for (String fid : state.sortedFactionIds()) {
            SimFaction f = state.getFactions().get(fid);
            List<String> types = new ArrayList<>(List.of("Entity", "Organization"));
            // noble_house faction types map to House in the ontology
            if ("noble_house".equalsIgnoreCase(f.getType())) {
                types.add("House");
            } else {
                types.add("Faction");
            }
            assignments.put(fid, types);
        }

        // Houses (always House subtype of Organization)
        for (String hid : state.sortedHouseIds()) {
            assignments.put(hid, List.of("Entity", "Organization", "House"));
        }

        // Regions
        for (String rid : state.sortedRegionIds()) {
            assignments.put(rid, List.of("Entity", "Place", "Region"));
        }

        // Settlements
        for (String sid : state.sortedSettlementIds()) {
            assignments.put(sid, List.of("Entity", "Place", "Settlement"));
        }

        // Abstract lore objects such as artifacts and deities referenced by lore constraints.
        for (String objectId : state.sortedLoreObjectIds()) {
            SimLoreObject object = state.getLoreObjects().get(objectId);
            if (object == null) {
                continue;
            }
            String ontologyType = object.getOntologyType();
            if ("Artifact".equals(ontologyType) || "Culture".equals(ontologyType) || "Deity".equals(ontologyType)) {
                assignments.put(objectId, List.of("Entity", ontologyType));
            } else {
                assignments.put(objectId, List.of("Entity"));
            }
        }

        // Rumors
        for (String rumorId : state.sortedRumorIds()) {
            assignments.put(rumorId, List.of("Information", "Rumor"));
        }

        // Secrets
        for (String secretId : state.sortedSecretIds()) {
            assignments.put(secretId, List.of("Information", "Secret"));
        }

        // Quests
        for (String qid : new TreeSet<>(state.getQuests().keySet())) {
            assignments.put(qid, List.of("Entity", "Quest"));
        }

        if (snapshot != null) {
            for (GraphSnapshot.Node node : snapshot.getNodes()) {
                List<String> nodeTypes = typesForGraphNode(node);
                if (!nodeTypes.isEmpty()) {
                    assignments.put(node.getId(), nodeTypes);
                }
            }
        }

        return assignments;
    }

    private static List<String> typesForGraphNode(GraphSnapshot.Node node) {
        if (node == null || node.getId() == null || node.getType() == null) {
            return List.of();
        }
        String type = node.getType().toLowerCase(Locale.ROOT);
        return switch (type) {
            case "settlement" -> List.of("Entity", "Place", "Settlement");
            case "lore" -> List.of("Entity", "Information", "SourceText", "Lore");
            case "npc_lore" -> List.of("Entity", "Information", "SourceText", "Lore", "NpcLore");
            case "historical_claim" -> List.of("Entity", "Information", "Claim", "HistoricalClaim");
            case "relationship_claim" -> List.of("Entity", "Information", "Claim", "RelationshipClaim");
            case "location_claim" -> List.of("Entity", "Information", "Claim", "LocationClaim");
            case "allegiance_claim" -> List.of("Entity", "Information", "Claim", "AllegianceClaim");
            case "contradiction_claim" -> List.of("Entity", "Information", "Claim", "ContradictionClaim");
            case "quest_story_signal" -> List.of("Entity", "Information", "Event");
            case "event" -> List.of("Entity", "Event");
            case "artifact" -> List.of("Entity", "Artifact");
            case "culture" -> List.of("Entity", "Culture");
            case "deity" -> List.of("Entity", "Deity");
            default -> List.of();
        };
    }

    /**
     * Build a small OWL ontology capturing the type hierarchy with disjointness axioms.
     * Used by OwlRlReasoner for structural consistency checking.
     * Dead ⊥ FactionHead catches the common inconsistency where ingestion cleanup was
     * skipped and a dead agent is still registered as a faction/house head.
     */
    public static OwlOntology buildOwlOntology() {
        return OwlOntology.anonymous()
                .addClass(OwlClass.of("Entity").build())
                .addClass(OwlClass.of("Person").subClassOf("Entity").disjointWith("Place").build())
                .addClass(OwlClass.of("PartyMember").subClassOf("Person").build())
                .addClass(OwlClass.of("FactionHead").subClassOf("Person").build())
                .addClass(OwlClass.of("QuestTarget").subClassOf("Person").build())
                .addClass(OwlClass.of("Antagonist").subClassOf("Person").build())
                .addClass(OwlClass.of("ActiveLeader").subClassOf("Person").disjointWith("Dead").build())
                .addClass(OwlClass.of("Dead").subClassOf("Person")
                        .disjointWith("ActiveLeader").disjointWith("FactionHead").build())
                .addClass(OwlClass.of("Organization").subClassOf("Entity").build())
                .addClass(OwlClass.of("Faction").subClassOf("Organization").build())
                .addClass(OwlClass.of("House").subClassOf("Organization").build())
                .addClass(OwlClass.of("Place").subClassOf("Entity").disjointWith("Person").build())
                .addClass(OwlClass.of("Region").subClassOf("Place").build())
                .addClass(OwlClass.of("Settlement").subClassOf("Place").build())
                .addClass(OwlClass.of("Quest").subClassOf("Entity").build())
                .addClass(OwlClass.of("Event").subClassOf("Entity").build())
                .addClass(OwlClass.of("Artifact").subClassOf("Entity").build())
                .addClass(OwlClass.of("Culture").subClassOf("Entity").build())
                .addClass(OwlClass.of("Deity").subClassOf("Entity").build())
                .addClass(OwlClass.of("Information").subClassOf("Entity").build())
                .addClass(OwlClass.of("Rumor").subClassOf("Information").build())
                .addClass(OwlClass.of("Secret").subClassOf("Information").build())
                .addClass(OwlClass.of("SourceText").subClassOf("Information").build())
                .addClass(OwlClass.of("Lore").subClassOf("SourceText").build())
                .addClass(OwlClass.of("NpcLore").subClassOf("Lore").build())
                .addClass(OwlClass.of("Claim").subClassOf("Information").build())
                .addClass(OwlClass.of("HistoricalClaim").subClassOf("Claim").build())
                .addClass(OwlClass.of("RelationshipClaim").subClassOf("Claim").build())
                .addClass(OwlClass.of("LocationClaim").subClassOf("Claim").build())
                .addClass(OwlClass.of("AllegianceClaim").subClassOf("Claim").build())
                .addClass(OwlClass.of("ContradictionClaim").subClassOf("Claim").build())
                .addObjectProperty(OwlObjectProperty.of("heads")
                        .domain("FactionHead").range("Organization").functional(true).build())
                .addObjectProperty(OwlObjectProperty.of("questTargets")
                        .domain("Quest").range("Person").build())
                .addObjectProperty(OwlObjectProperty.of("claimsAbout")
                        .domain("Claim").range("Entity").build())
                .addObjectProperty(OwlObjectProperty.of("assertsClaim")
                        .domain("SourceText").range("Claim").build())
                .addObjectProperty(OwlObjectProperty.of("locatedIn")
                        .domain("Entity").range("Place").build())
                .addObjectProperty(OwlObjectProperty.of("serves")
                        .domain("Person").range("Organization").build())
                .addObjectProperty(OwlObjectProperty.of("opposes")
                        .domain("Entity").range("Entity").build())
                .addObjectProperty(OwlObjectProperty.of("descendedFrom")
                        .domain("Person").range("House").build())
                .addObjectProperty(OwlObjectProperty.of("worships")
                        .domain("Person").range("Deity").build())
                .addObjectProperty(OwlObjectProperty.of("ownsArtifact")
                        .domain("Entity").range("Artifact").build())
                .addObjectProperty(OwlObjectProperty.of("contradicts")
                        .domain("Claim").range("Entity").build())
                .build();
    }

    private WorldOntology() {
    }
}

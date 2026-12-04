package ai.elthoria.worldsim.engine.policy;

import ai.elthoria.worldsim.engine.reasoning.BeliefWorldService;
import ai.elthoria.worldsim.model.IntrigueSecret;
import ai.elthoria.worldsim.model.PlanGene;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.SecretKnowledge;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.kompile.graph.reasoning.model.GraphRelation;
import ai.kompile.graph.reasoning.subgraph.SubgraphView;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Knowledge gate for information-specific plan genes, ported from the otome sim's
 * propagation-coverage pass (gateInformationSpecificGenesForActor): an NPC can only
 * plan actions like Blackmail, InterceptCourier, or DestroyEvidence when the secrets
 * it actually knows and the rumors it actually believes support that kind of move.
 * Unsupported genes fall back to VerifyEvidence (if the actor knows anything at all)
 * or GatherInformation (if it knows nothing), so plans degrade into investigation
 * instead of omniscient scheming. Pure state-derived and deterministic.
 */
public final class ActorKnowledgeGate {

    public enum Facet {
        ANY, CORRUPTION, COURIER, EVIDENCE, RECORD, DANGER, RUMOR, SCANDAL, SPY, SUCCESSION, WITNESS
    }

    /** Which knowledge facets each information-specific gene needs (any one suffices). */
    private static final Map<PlanGene, List<Facet>> REQUIREMENTS = new EnumMap<>(PlanGene.class);

    static {
        REQUIREMENTS.put(PlanGene.ArchiveTheft, List.of(Facet.RECORD));
        REQUIREMENTS.put(PlanGene.Blackmail, List.of(Facet.ANY));
        REQUIREMENTS.put(PlanGene.CoerceWitness, List.of(Facet.WITNESS));
        REQUIREMENTS.put(PlanGene.CommissionForgery, List.of(Facet.ANY));
        REQUIREMENTS.put(PlanGene.ContestSuccession, List.of(Facet.SUCCESSION));
        REQUIREMENTS.put(PlanGene.DestroyEvidence, List.of(Facet.EVIDENCE));
        REQUIREMENTS.put(PlanGene.DiscreditWitness, List.of(Facet.WITNESS));
        REQUIREMENTS.put(PlanGene.DisinheritRival, List.of(Facet.SUCCESSION));
        REQUIREMENTS.put(PlanGene.DoubleAgentReport, List.of(Facet.SPY));
        REQUIREMENTS.put(PlanGene.ExploitSpyBlowback, List.of(Facet.SPY));
        REQUIREMENTS.put(PlanGene.ExposeCorruptionNetwork, List.of(Facet.CORRUPTION));
        REQUIREMENTS.put(PlanGene.ExposeMonopolyAbuse, List.of(Facet.CORRUPTION, Facet.RECORD));
        REQUIREMENTS.put(PlanGene.FabricateAlibi, List.of(Facet.EVIDENCE, Facet.SCANDAL));
        REQUIREMENTS.put(PlanGene.ForgeDocument, List.of(Facet.ANY));
        REQUIREMENTS.put(PlanGene.ForgeLineageClaim, List.of(Facet.SUCCESSION));
        REQUIREMENTS.put(PlanGene.IntimidateWitness, List.of(Facet.WITNESS));
        REQUIREMENTS.put(PlanGene.InterceptCourier, List.of(Facet.COURIER, Facet.DANGER, Facet.SPY));
        REQUIREMENTS.put(PlanGene.JurisdictionClaim, List.of(Facet.CORRUPTION, Facet.EVIDENCE, Facet.SUCCESSION));
        REQUIREMENTS.put(PlanGene.LeakPartialTruth, List.of(Facet.ANY));
        REQUIREMENTS.put(PlanGene.LeakScandal, List.of(Facet.RUMOR, Facet.SCANDAL));
        REQUIREMENTS.put(PlanGene.PlantEvidence, List.of(Facet.ANY));
        REQUIREMENTS.put(PlanGene.PlantFalseLead, List.of(Facet.ANY));
        REQUIREMENTS.put(PlanGene.PressInheritanceClaim, List.of(Facet.SUCCESSION));
        REQUIREMENTS.put(PlanGene.ProtectInheritanceWitness, List.of(Facet.SUCCESSION, Facet.WITNESS));
        REQUIREMENTS.put(PlanGene.ProtectWitness, List.of(Facet.WITNESS));
        REQUIREMENTS.put(PlanGene.PurgeFactionCell, List.of(Facet.CORRUPTION, Facet.SPY));
        REQUIREMENTS.put(PlanGene.RelocateWitness, List.of(Facet.WITNESS));
        REQUIREMENTS.put(PlanGene.ReplaceOfficial, List.of(Facet.CORRUPTION));
        REQUIREMENTS.put(PlanGene.RootOutDoubleAgent, List.of(Facet.SPY));
        REQUIREMENTS.put(PlanGene.SealEvidence, List.of(Facet.EVIDENCE));
        REQUIREMENTS.put(PlanGene.SecureHeirAcknowledgment, List.of(Facet.SUCCESSION));
        REQUIREMENTS.put(PlanGene.SponsorPretender, List.of(Facet.SUCCESSION));
        REQUIREMENTS.put(PlanGene.SpreadRumor, List.of(Facet.RUMOR, Facet.SCANDAL));
        REQUIREMENTS.put(PlanGene.SuppressRumor, List.of(Facet.RUMOR));
    }

    private ActorKnowledgeGate() {
    }

    /** The actor's current knowledge profile from held/known secrets and believed rumors. */
    public static Profile profileFor(WorldSimState state, SimAgent actor) {
        return profileForTarget(state, actor, null);
    }

    /**
     * Target-scoped epistemic knowledge profile: when {@code targetId} is provided and refers to
     * an entity in the simulation, only secrets and rumors known by {@code actor} that actually
     * implicate {@code targetId} (directly or via the actor's materialized epistemic subgraph)
     * unlock target-directed intrigue genes. This prevents knowing an unrelated rumor about A
     * from authorizing Blackmail or CoerceWitness against B.
     */
    public static Profile profileForTarget(WorldSimState state, SimAgent actor, String targetId) {
        boolean scoped = targetId != null && !targetId.isBlank()
                && !targetId.equals(actor.getId())
                && (state.getAgents().containsKey(targetId)
                || state.getFactions().containsKey(targetId)
                || state.getHouses().containsKey(targetId));
        Set<String> targetNeighborhood = new TreeSet<>();
        if (scoped) {
            targetNeighborhood.add(targetId);
            SubgraphView ego = new BeliefWorldService().materializeEpistemicSubgraph(state, actor.getId(), 2);
            if (ego != null && ego.graph().containsEntity(targetId)) {
                for (GraphRelation rel : ego.graph().incoming(targetId)) {
                    if ("rumor_about".equals(rel.type()) || "secret_about".equals(rel.type())) {
                        targetNeighborhood.add(rel.sourceId());
                    }
                }
            }
        }

        List<String> corpusParts = new ArrayList<>();
        boolean anySecret = false;
        for (String secretId : state.sortedSecretIds()) {
            IntrigueSecret secret = state.getIntrigueSecrets().get(secretId);
            boolean holder = secret.getHolderIds().contains(actor.getId());
            SecretKnowledge knowledge = secret.getKnownBy().get(actor.getId());
            double known = holder ? 1.0
                    : knowledge == null ? 0.0
                    : Math.max(knowledge.getOpinion().expectation(), knowledge.getSuspicion());
            if (known < 0.18) {
                continue;
            }
            if (scoped && !secretConnectsToTarget(secret, targetId, targetNeighborhood)) {
                continue;
            }
            anySecret = true;
            corpusParts.add(secret.getId());
            corpusParts.add(secret.getTitle());
            corpusParts.add(secret.getTruth());
            corpusParts.addAll(secret.getTags());
            corpusParts.addAll(secret.getSubjectIds());
        }
        boolean anyRumor = false;
        Map<String, RumorBelief> beliefs = state.getRumorBeliefs().getOrDefault(actor.getId(), Map.of());
        for (String rumorId : new TreeSet<>(beliefs.keySet())) {
            RumorBelief belief = beliefs.get(rumorId);
            if (belief == null || !belief.isHeard()
                    || Math.max(belief.getBelief(), belief.getCertainty()) < 0.18) {
                continue;
            }
            Rumor rumor = state.getRumors().get(rumorId);
            if (rumor == null) {
                continue;
            }
            if (scoped && !rumorConnectsToTarget(rumor, targetId, targetNeighborhood)) {
                continue;
            }
            anyRumor = true;
            corpusParts.add(rumor.getId());
            corpusParts.add(rumor.getClaimType() == null ? null : rumor.getClaimType().name());
            corpusParts.add(rumor.getSubject());
            corpusParts.add(rumor.getTarget());
            corpusParts.add(rumor.getSummary());
        }

        String corpus = normalize(String.join(" ", corpusParts.stream()
                .filter(part -> part != null && !part.isBlank()).toList()));
        Set<Facet> facets = EnumSet.noneOf(Facet.class);
        if (anySecret || anyRumor) {
            facets.add(Facet.ANY);
        }
        boolean rumorFacet = anyRumor || matches(corpus, "rumou?r|gossip|whisper|hearsay");
        if (rumorFacet) {
            facets.add(Facet.RUMOR);
        }
        if (rumorFacet || matches(corpus, "scandal|accus|disgrace|blackmail|compromis|falsehood")) {
            facets.add(Facet.SCANDAL);
        }
        if (matches(corpus, "corrupt|brib|monopoly|contraband|embezzl|patronage capture|office capture")) {
            facets.add(Facet.CORRUPTION);
        }
        if (matches(corpus, "courier|dispatch|message|letter|correspondence|delivery")) {
            facets.add(Facet.COURIER);
        }
        if (matches(corpus, "evidence|clue|proof|record|ledger|archive|document|seal|witness|testimony|cipher|message|courier")) {
            facets.add(Facet.EVIDENCE);
        }
        if (matches(corpus, "record|ledger|archive|document|account|contract|lineage|seal|cipher")) {
            facets.add(Facet.RECORD);
        }
        if (matches(corpus, "assassin|ambush|poison|escort|protection|danger|threat|safehouse|kidnap|route")) {
            facets.add(Facet.DANGER);
        }
        if (matches(corpus, "spy|double agent|informant|surveillance|counterintelligence|faction cell|agent report|leak")) {
            facets.add(Facet.SPY);
        }
        if (matches(corpus, "inherit|succession|lineage|heir|pretender|birthright|claimant")) {
            facets.add(Facet.SUCCESSION);
        }
        if (matches(corpus, "witness|testimony|deposition|statement|tampering")) {
            facets.add(Facet.WITNESS);
        }
        return new Profile(facets);
    }

    /** Replace genes the actor's knowledge cannot support with an investigation fallback. */
    public static List<PlanGene> gateGenes(WorldSimState state, SimAgent actor, List<PlanGene> genes) {
        Profile profile = profileFor(state, actor);
        return gateGenes(profile, genes);
    }

    /** Target-scoped gating: requires epistemic evidence connected to {@code targetId}. */
    public static List<PlanGene> gateGenesForTarget(WorldSimState state, SimAgent actor,
                                                    String targetId, List<PlanGene> genes) {
        Profile profile = profileForTarget(state, actor, targetId);
        return gateGenes(profile, genes);
    }

    /** Return missing facets required to unlock {@code gene} under {@code profile} (empty if supported). */
    public static List<Facet> missingFacetsFor(Profile profile, PlanGene gene) {
        List<Facet> requirements = REQUIREMENTS.get(gene);
        if (requirements == null || requirements.isEmpty() || supports(profile, gene)) {
            return List.of();
        }
        return requirements;
    }

    private static boolean secretConnectsToTarget(IntrigueSecret secret, String targetId,
                                                  Set<String> targetNeighborhood) {
        return secret.getSubjectIds().contains(targetId)
                || secret.getHolderIds().contains(targetId)
                || targetNeighborhood.contains("secret:" + secret.getId());
    }

    private static boolean rumorConnectsToTarget(Rumor rumor, String targetId,
                                                 Set<String> targetNeighborhood) {
        return targetId.equals(rumor.getSubject())
                || targetId.equals(rumor.getTarget())
                || targetNeighborhood.contains("rumor:" + rumor.getId());
    }

    /** Same as {@link #gateGenes(WorldSimState, SimAgent, List)} with a precomputed profile. */
    public static List<PlanGene> gateGenes(Profile profile, List<PlanGene> genes) {
        PlanGene fallback = profile.any() ? PlanGene.VerifyEvidence : PlanGene.GatherInformation;
        List<PlanGene> gated = new ArrayList<>(genes.size());
        for (PlanGene gene : genes) {
            gated.add(supports(profile, gene) ? gene : fallback);
        }
        return gated;
    }

    /** Zero out selection weight for genes the actor's knowledge cannot support. */
    public static Map<PlanGene, Double> gateWeights(WorldSimState state, SimAgent actor,
                                                    Map<PlanGene, Double> weights) {
        Profile profile = profileFor(state, actor);
        for (Map.Entry<PlanGene, Double> entry : weights.entrySet()) {
            if (!supports(profile, entry.getKey())) {
                entry.setValue(0.0);
            }
        }
        return weights;
    }

    public static boolean supports(Profile profile, PlanGene gene) {
        List<Facet> requirements = REQUIREMENTS.get(gene);
        if (requirements == null || requirements.isEmpty()) {
            return true;
        }
        return requirements.stream().anyMatch(profile::has);
    }

    public record Profile(Set<Facet> facets) {
        public boolean any() {
            return facets.contains(Facet.ANY);
        }

        public boolean has(Facet facet) {
            return facet == Facet.ANY ? any() : facets.contains(facet);
        }
    }

    private static String normalize(String value) {
        return String.valueOf(value)
                .replaceAll("([a-z0-9])([A-Z])", "$1 $2")
                .replaceAll("[._\\-]+", " ")
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }

    private static boolean matches(String corpus, String regex) {
        return Pattern.compile(regex).matcher(corpus).find();
    }
}

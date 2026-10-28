package ai.elthoria.worldsim.engine.policy;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.AgentGoal;
import ai.elthoria.worldsim.model.GeneticSearchResult;
import ai.elthoria.worldsim.model.PlanGene;
import ai.elthoria.worldsim.model.PolicyProfile;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static ai.elthoria.worldsim.engine.SimMath.clamp;
import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Genetic plan search over PlanGene chromosomes — structural port of geneticPlanSearch.ts:
 * tier-scaled budgets, goal-seeded initial population, settings-weighted gene fitness with
 * coherence/novelty/repeat terms, quality-diversity elites, tournament selection, crossover,
 * adaptive mutation (pressure/stagnation/diversity/late-cooling), immigrants, and
 * policy-profile axis perturbation. Fully deterministic through SimRng.
 */
public final class GeneticPlanSearch {

    private static final String MODULE = "sim.search.genetic";

    private GeneticPlanSearch() {
    }

    /** Gate mirroring shouldUseGeneticPlanSearch: expensive search only where it matters. */
    public static boolean shouldUse(SimAgent agent, AgentGoal goal, double pressure) {
        if (agent.getTier() == ActorTier.A) {
            return goal.getPriority() >= 0.35;
        }
        if (agent.getTier() == ActorTier.B) {
            return pressure >= 0.5 && goal.getPriority() >= 0.45;
        }
        return false;
    }

    public static GeneticSearchResult run(WorldSimState state, SimAgent agent, AgentGoal goal,
                                          PolicyProfile baseProfile, SimRng rng, double pressure,
                                          List<PlanGene> previousPlan) {
        GameSettings.Genetic settings = state.getGameSettings().getSearch().getGenetic();
        String tier = agent.getTier().name();
        String entity = agent.getId();
        String scope = goal.getGoalId() == null ? "goal" : goal.getGoalId();

        int population = clampInt(
                settings.getBasePopulation().getOrDefault(tier, 5)
                        + (int) Math.round(pressure * settings.getPressurePopulationScale().getOrDefault(tier, 1)),
                settings.getMinPopulation(),
                settings.getMaxPopulation().getOrDefault(tier, 6));
        int generations = clampInt(
                settings.getBaseGenerations().getOrDefault(tier, 2)
                        + (int) Math.round(pressure * settings.getPressureGenerationScale().getOrDefault(tier, 1)),
                settings.getMinGenerations(),
                settings.getMaxGenerations().getOrDefault(tier, 3));
        int horizon = agent.getTier() == ActorTier.A ? 3 : 2;

        PolicyProfile profile = copyProfile(baseProfile);
        List<String> perturbations = new ArrayList<>();

        // Knowledge gate: this actor can only plan information-specific moves its
        // accumulated secrets/rumor beliefs support (otome propagation-coverage port).
        ActorKnowledgeGate.Profile knowledge = ActorKnowledgeGate.profileFor(state, agent);
        Map<PlanGene, Double> weights = gateWeights(knowledge, geneWeights(state, agent, goal, profile));
        List<List<PlanGene>> pool = new ArrayList<>();
        for (int i = 0; i < population; i++) {
            pool.add(new ArrayList<>(ActorKnowledgeGate.gateGenes(knowledge,
                    seedChromosome(weights, rng, entity, scope + ".seed." + i, horizon))));
        }

        double bestFitness = -Double.MAX_VALUE;
        List<PlanGene> bestChromosome = pool.get(0);
        int stagnation = 0;
        double lastRate = 0.0;
        double lastDiversity = 0.0;

        for (int gen = 0; gen < generations; gen++) {
            // Occasional policy-axis perturbation reshapes gene weights mid-search.
            if (rng.rollFloat(MODULE, entity, scope + ".perturb." + gen) < 0.25) {
                String note = perturbProfile(profile, rng, entity, scope + ".axis." + gen);
                perturbations.add(note);
                weights = gateWeights(knowledge, geneWeights(state, agent, goal, profile));
            }

            List<Scored> scored = new ArrayList<>();
            for (List<PlanGene> genes : pool) {
                scored.add(new Scored(genes, fitness(state, agent, goal, profile, genes, previousPlan, pool)));
            }
            scored.sort(Comparator.comparingDouble((Scored s) -> -s.fitness)
                    .thenComparing(s -> chromosomeKey(s.genes)));

            if (scored.get(0).fitness > bestFitness + 1e-9) {
                bestFitness = scored.get(0).fitness;
                bestChromosome = scored.get(0).genes;
                stagnation = 0;
            } else {
                stagnation++;
            }

            lastDiversity = populationDiversity(pool);
            double rate = settings.getMutationBase().getOrDefault(tier, 0.1)
                    + pressure * settings.getMutationPressureBoost()
                    + profile.getChaosTolerance() * settings.getMutationChaosBoost()
                    + Math.min(stagnation * settings.getStagnationBoostStep(), settings.getStagnationBoostMax());
            if (lastDiversity < settings.getDiversityTarget()) {
                rate += (settings.getDiversityTarget() - lastDiversity) * settings.getDiversityBoostScale();
            }
            if (gen >= Math.ceil(generations * 2.0 / 3.0)) {
                rate *= (1.0 - settings.getLateCoolingScale());
            }
            lastRate = clamp01(rate);

            // Quality-diversity elites: best first, then only sufficiently distinct candidates.
            List<List<PlanGene>> next = new ArrayList<>();
            int eliteTarget = Math.max(2, population / 4);
            for (Scored candidate : scored) {
                if (next.size() >= eliteTarget) {
                    break;
                }
                boolean distinct = next.stream()
                        .allMatch(existing -> distance(existing, candidate.genes) >= 1);
                if (distinct || next.isEmpty()) {
                    next.add(candidate.genes);
                }
            }

            // Offspring via tournament + crossover + mutation.
            int childIndex = 0;
            while (next.size() < population - 1) {
                List<PlanGene> parentA = tournament(scored, rng, entity, scope + ".tA." + gen + "." + childIndex);
                List<PlanGene> parentB = tournament(scored, rng, entity, scope + ".tB." + gen + "." + childIndex);
                List<PlanGene> child = crossover(parentA, parentB, rng, entity, scope + ".x." + gen + "." + childIndex);
                mutate(child, weights, lastRate, rng, entity, scope + ".m." + gen + "." + childIndex);
                next.add(child);
                childIndex++;
            }
            // One fresh immigrant per generation preserves exploration.
            next.add(seedChromosome(weights, rng, entity, scope + ".imm." + gen, horizon));
            next.replaceAll(genes -> new ArrayList<>(ActorKnowledgeGate.gateGenes(knowledge, genes)));
            pool = next;
        }

        GeneCatalog.GeneMeta topMeta = GeneCatalog.meta(bestChromosome.get(0));
        List<String> rationale = new ArrayList<>();
        rationale.add("goal=" + scope);
        rationale.add("leadGroup=" + topMeta.getGroup());
        rationale.add("drive=" + profile.getPrimaryDrive());
        if (!perturbations.isEmpty()) {
            rationale.add("perturbed=" + perturbations.size());
        }

        return GeneticSearchResult.builder()
                .selectedGoalId(goal.getGoalId())
                .chromosome(bestChromosome)
                .fitness(bestFitness)
                .generationCount(generations)
                .populationSize(population)
                .diversityScore(lastDiversity)
                .stagnationCount(stagnation)
                .adaptiveMutationRate(lastRate)
                .policyPerturbations(perturbations)
                .rationale(rationale)
                .build();
    }

    // ------------------------------------------------------------------

    /** Zero out weights for genes the actor's knowledge cannot support. */
    private static Map<PlanGene, Double> gateWeights(ActorKnowledgeGate.Profile knowledge,
                                                     Map<PlanGene, Double> weights) {
        for (Map.Entry<PlanGene, Double> entry : weights.entrySet()) {
            if (!ActorKnowledgeGate.supports(knowledge, entry.getKey())) {
                entry.setValue(0.0);
            }
        }
        return weights;
    }

    /** Per-gene selection weights from goal affinity, profile fit gates, and state relevance. */
    static Map<PlanGene, Double> geneWeights(WorldSimState state, SimAgent agent,
                                             AgentGoal goal, PolicyProfile profile) {
        GameSettings.ProfileFit fit = state.getGameSettings().getSearch().getProfileFit();
        Map<PlanGene, Double> weights = new TreeMap<>();
        for (PlanGene gene : PlanGene.values()) {
            GeneCatalog.GeneMeta meta = GeneCatalog.meta(gene);
            double fitScore = fit.getFitBaseline()
                    + fit.getGeneFitMultiplier() * profileMatch(meta, profile)
                    + goalAffinity(meta.getGroup(), goal) * 0.6
                    + stateRelevance(meta.getGroup(), state, agent) * 0.5;
            double weight = Math.max(0.0001, fit.getGeneBaseMultiplier() * fitScore);
            if (meta.getRisk() > profile.getRiskTolerance() + fit.getGeneRiskGateScale()) {
                weight *= 0.25;
            }
            if (meta.getSecrecy() > profile.getSecrecyBias() + fit.getGeneSecrecyGateScale()) {
                weight *= 0.5;
            }
            weights.put(gene, weight);
        }
        return weights;
    }

    static double profileMatch(GeneCatalog.GeneMeta meta, PolicyProfile profile) {
        double mismatch = Math.abs(meta.getRisk() - profile.getRiskTolerance()) * 0.34
                + Math.abs(meta.getSecrecy() - profile.getSecrecyBias()) * 0.18;
        double alignment = meta.getAggression() * profile.getViolenceTolerance()
                + meta.getCompassion() * profile.getCompassion()
                + meta.getEconomic() * profile.getEconomicBias()
                + meta.getInformation() * profile.getInformationBias()
                + meta.getSocial() * profile.getSocialBias();
        return clamp01(0.5 - mismatch + alignment * 0.2);
    }

    static double goalAffinity(GeneCatalog.Group group, AgentGoal goal) {
        String id = goal.getGoalId() == null ? "" : goal.getGoalId();
        return switch (group) {
            case INFORMATION -> affinity(id, "uncover", "investigate", "quest", "verify");
            case SOCIAL -> affinity(id, "alliance", "status", "court", "befriend");
            case RUMOR -> affinity(id, "undermine", "reputation", "scandal");
            case COERCION -> affinity(id, "undermine", "revenge", "pressure", "rival");
            case FINANCE -> affinity(id, "wealth", "debt", "trade");
            case PROTECTION -> affinity(id, "protect", "survive", "secure");
            case SUBTERFUGE -> affinity(id, "undermine", "conceal", "revenge", "secret");
            case FACTION_POLITICS -> affinity(id, "advance_faction", "office", "influence", "power");
            case RELIEF -> affinity(id, "relief", "reputation", "commoner");
            case SUCCESSION -> affinity(id, "succession", "inheritance", "claim");
            case TIMING -> affinity(id, "deadline", "delay");
        };
    }

    private static double affinity(String goalId, String... needles) {
        for (String needle : needles) {
            if (goalId.contains(needle)) {
                return 1.0;
            }
        }
        return 0.0;
    }

    /** How relevant a gene family is to the current world/agent state. */
    static double stateRelevance(GeneCatalog.Group group, WorldSimState state, SimAgent agent) {
        SimHouse house = agent.getHouseId() != null ? state.getHouses().get(agent.getHouseId()) : null;
        double debt = house != null ? house.getDebt() : 0.2;
        double famine = state.getMacro().getFaminePressure();
        double gossip = averageGossip(state);
        double succession = state.primaryPolity() != null
                ? state.primaryPolity().getSuccessionPressure() : 0.15;
        double collapse = state.primaryPolity() != null
                ? state.primaryPolity().getCollapseRisk() : 0.1;
        return switch (group) {
            case FINANCE -> clamp01(debt * 0.7 + agent.need("wealth") * 0.3);
            case RELIEF -> clamp01(famine * 0.8 + state.getMacro().getRefugeePressure() * 0.2);
            case RUMOR -> clamp01(gossip);
            case PROTECTION -> clamp01(agent.need("security") * 0.6 + collapse * 0.4);
            case SUCCESSION -> clamp01(succession);
            case FACTION_POLITICS -> clamp01(collapse * 0.5 + succession * 0.3 + 0.2);
            case INFORMATION -> clamp01(agent.need("certainty") * 0.5 + gossip * 0.3 + 0.2);
            case COERCION, SUBTERFUGE -> clamp01(agent.need("revenge") * 0.5
                    + (agent.getFactionId() != null
                    && state.getFactions().get(agent.getFactionId()) != null
                    ? state.getFactions().get(agent.getFactionId()).getDesperation() : 0.1) * 0.5);
            case SOCIAL -> clamp01(agent.need("status") * 0.5 + agent.need("affection") * 0.3 + 0.2);
            case TIMING -> clamp01(state.getActiveDeadlines().isEmpty() ? 0.1 : 0.6);
        };
    }

    private static double averageGossip(WorldSimState state) {
        if (state.getRegions().isEmpty()) {
            return 0.2;
        }
        return state.getRegions().values().stream()
                .mapToDouble(r -> r.getLocalGossipHeat())
                .average().orElse(0.2);
    }

    static double fitness(WorldSimState state, SimAgent agent, AgentGoal goal, PolicyProfile profile,
                          List<PlanGene> genes, List<PlanGene> previousPlan, List<List<PlanGene>> population) {
        double total = 0.0;
        GeneCatalog.Group lastGroup = null;
        Map<PlanGene, Integer> seen = new TreeMap<>();
        for (PlanGene gene : genes) {
            GeneCatalog.GeneMeta meta = GeneCatalog.meta(gene);
            double geneScore = profileMatch(meta, profile) * 0.5
                    + goalAffinity(meta.getGroup(), goal) * 0.55
                    + stateRelevance(meta.getGroup(), state, agent) * 0.45
                    + skillFit(agent, meta) * 0.35;
            // coherence bonus for same-group adjacency
            if (lastGroup == meta.getGroup()) {
                geneScore += 0.06;
            }
            // repeated-beat penalty for duplicate genes
            int count = seen.merge(gene, 1, Integer::sum);
            if (count > 1) {
                geneScore -= 0.15 * (count - 1);
            }
            total += geneScore;
            lastGroup = meta.getGroup();
        }
        // novelty vs previous plan
        if (previousPlan != null && !previousPlan.isEmpty()) {
            long fresh = genes.stream().filter(g -> !previousPlan.contains(g)).count();
            total += 0.1 * ((double) fresh / genes.size());
        }
        return total / genes.size();
    }

    static double skillFit(SimAgent agent, GeneCatalog.GeneMeta meta) {
        return clamp01(agent.skill(meta.getPrimarySkill()) * 0.7
                + agent.skill(meta.getSecondarySkill()) * 0.3);
    }

    public static double populationDiversity(List<List<PlanGene>> pool) {
        if (pool.size() < 2) {
            return 0.0;
        }
        double sum = 0.0;
        int pairs = 0;
        for (int i = 0; i < pool.size(); i++) {
            for (int j = i + 1; j < pool.size(); j++) {
                sum += (double) distance(pool.get(i), pool.get(j)) / pool.get(i).size();
                pairs++;
            }
        }
        return pairs == 0 ? 0.0 : sum / pairs;
    }

    static int distance(List<PlanGene> left, List<PlanGene> right) {
        int len = Math.min(left.size(), right.size());
        int diff = Math.abs(left.size() - right.size());
        for (int i = 0; i < len; i++) {
            if (left.get(i) != right.get(i)) {
                diff++;
            }
        }
        return diff;
    }

    // ------------------------------------------------------------------

    private static List<PlanGene> seedChromosome(Map<PlanGene, Double> weights, SimRng rng,
                                                 String entity, String rollScope, int horizon) {
        Map<String, Double> named = new LinkedHashMap<>();
        weights.forEach((gene, weight) -> named.put(gene.name(), weight));
        List<PlanGene> genes = new ArrayList<>();
        for (int i = 0; i < horizon; i++) {
            String picked = rng.pickWeighted(MODULE, entity, rollScope + ".g" + i, named);
            genes.add(PlanGene.valueOf(picked));
        }
        return genes;
    }

    private static List<PlanGene> tournament(List<Scored> scored, SimRng rng, String entity, String rollId) {
        Scored best = null;
        for (int i = 0; i < 3; i++) {
            int index = rng.rollIntInclusive(MODULE, entity, rollId + ".p" + i, 0, scored.size() - 1);
            Scored pick = scored.get(index);
            if (best == null || pick.fitness > best.fitness) {
                best = pick;
            }
        }
        return best.genes;
    }

    private static List<PlanGene> crossover(List<PlanGene> a, List<PlanGene> b, SimRng rng,
                                            String entity, String rollId) {
        int len = Math.min(a.size(), b.size());
        int cut = rng.rollIntInclusive(MODULE, entity, rollId, 1, Math.max(1, len - 1));
        List<PlanGene> child = new ArrayList<>();
        for (int i = 0; i < len; i++) {
            child.add(i < cut ? a.get(i) : b.get(i));
        }
        return child;
    }

    private static void mutate(List<PlanGene> genes, Map<PlanGene, Double> weights, double rate,
                               SimRng rng, String entity, String rollId) {
        Map<String, Double> named = new LinkedHashMap<>();
        weights.forEach((gene, weight) -> named.put(gene.name(), weight));
        for (int i = 0; i < genes.size(); i++) {
            if (rng.rollFloat(MODULE, entity, rollId + ".r" + i) < rate) {
                genes.set(i, PlanGene.valueOf(rng.pickWeighted(MODULE, entity, rollId + ".g" + i, named)));
            }
        }
    }

    private static String perturbProfile(PolicyProfile profile, SimRng rng, String entity, String rollId) {
        List<String> axes = List.of("riskTolerance", "secrecyBias", "violenceTolerance",
                "economicBias", "informationBias", "socialBias");
        String axis = axes.get(rng.rollIntInclusive(MODULE, entity, rollId + ".pick", 0, axes.size() - 1));
        double delta = (rng.rollFloat(MODULE, entity, rollId + ".delta") - 0.5) * 0.2;
        switch (axis) {
            case "riskTolerance" -> {
                profile.setRiskTolerance(clamp01(profile.getRiskTolerance() + delta));
                profile.setSecrecyBias(clamp01(profile.getSecrecyBias() - delta * 0.5));
            }
            case "secrecyBias" -> {
                profile.setSecrecyBias(clamp01(profile.getSecrecyBias() + delta));
                profile.setDirectness(clamp01(profile.getDirectness() - delta * 0.5));
            }
            case "violenceTolerance" -> {
                profile.setViolenceTolerance(clamp01(profile.getViolenceTolerance() + delta));
                profile.setCompassion(clamp01(profile.getCompassion() - delta * 0.5));
            }
            case "economicBias" -> profile.setEconomicBias(clamp01(profile.getEconomicBias() + delta));
            case "informationBias" -> profile.setInformationBias(clamp01(profile.getInformationBias() + delta));
            default -> profile.setSocialBias(clamp01(profile.getSocialBias() + delta));
        }
        return axis + (delta >= 0 ? "+" : "") + String.format(java.util.Locale.ROOT, "%.3f", delta);
    }

    private static PolicyProfile copyProfile(PolicyProfile source) {
        return PolicyProfile.builder()
                .label(source.getLabel())
                .primaryDrive(source.getPrimaryDrive())
                .chaosTolerance(source.getChaosTolerance())
                .compassion(source.getCompassion())
                .directness(source.getDirectness())
                .economicBias(source.getEconomicBias())
                .factionLoyalty(source.getFactionLoyalty())
                .informationBias(source.getInformationBias())
                .pacingBias(source.getPacingBias())
                .partyProtection(source.getPartyProtection())
                .riskTolerance(source.getRiskTolerance())
                .secrecyBias(source.getSecrecyBias())
                .socialBias(source.getSocialBias())
                .violenceTolerance(source.getViolenceTolerance())
                .extendedAxes(new TreeMap<>(source.getExtendedAxes()))
                .rationale(new ArrayList<>(source.getRationale()))
                .build();
    }

    private static int clampInt(int value, int min, int max) {
        return (int) clamp(value, min, max);
    }

    private static String chromosomeKey(List<PlanGene> genes) {
        StringBuilder sb = new StringBuilder();
        for (PlanGene gene : genes) {
            sb.append(gene.name()).append('|');
        }
        return sb.toString();
    }

    private record Scored(List<PlanGene> genes, double fitness) {
    }
}

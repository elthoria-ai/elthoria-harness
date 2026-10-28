package ai.elthoria.worldsim;

import ai.elthoria.worldsim.dto.QuestHook;
import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.engine.content.NeutralOracleTables;
import ai.elthoria.worldsim.engine.systems.TableOracleSystem;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.AgentGoal;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.IntrigueSecret;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.TableOracleState;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Reusable deterministic quest policy over an immutable world-state snapshot.
 *
 * <p>Every hook traces to live simulation truth: active situations, visible incidents,
 * guarded secrets, important NPC goals, realm collapse pressure, graph claims and
 * forecasts, or an injected oracle concept. All rolls use the stable {@code sim.questgen}
 * RNG module, so the same snapshot always produces the same ranked proposals. Host
 * adapters decide how accepted hooks are persisted and published.</p>
 */
@Component
public class WorldQuestGenerator {

    private static final String MODULE = "sim.questgen";
    private static final int MAX_HOOKS = 8;

    /** Generate a bounded, ranked proposal list without persistence or host services. */
    public List<QuestHook> generateHooks(WorldSimState state, int count) {
        SimRng rng = new SimRng(state.getSeed(), state.getSimConfigVersion(), state.getWeek());
        TableOracleState oracle = state.getTableOracle();
        double chaosNorm = oracle != null ? oracle.chaosNorm() : 0.5;
        // Graph centrality: who actually matters in the intrigue web this week.
        Map<String, Double> centrality = graphCentrality(state);

        List<QuestHook> candidates = new ArrayList<>();
        collectSituationHooks(state, candidates);
        collectIncidentHooks(state, candidates);
        collectSecretHooks(state, candidates);
        collectGoalHooks(state, candidates);
        collectCollapseHook(state, candidates);
        collectConceptHooks(state, oracle, rng, candidates);
        collectClaimHooks(state, candidates);
        collectForecastHooks(state, candidates);

        candidates.sort(Comparator.comparingDouble(QuestHook::getMagnitude).reversed()
                .thenComparing(QuestHook::getId));
        int boundedCount = Math.max(1, Math.min(MAX_HOOKS, count));
        List<QuestHook> selected = candidates.stream().limit(boundedCount).toList();

        for (QuestHook hook : selected) {
            applyTwist(oracle, rng, hook);
            applyLead(state, rng, hook);
            assignGiver(state, centrality, hook);
            placeObjective(state, rng, hook);
            double targetCentrality = hook.getTargetAgentId() != null
                    ? centrality.getOrDefault(hook.getTargetAgentId(), 0.0) : 0.0;
            // Touching graph-central figures ripples further — the graph prices the risk.
            hook.setRisk(clamp01(hook.getMagnitude() * 0.45 + chaosNorm * 0.3
                    + targetCentrality * 0.15 + 0.1));
            applyReward(rng, hook);
            hook.setExpiresInWeeks(Math.max(1, 5 - (int) Math.round(hook.getUrgency() * 4)));
        }
        return selected;
    }

    // ------------------------------------------------------------------
    // Candidate sources
    // ------------------------------------------------------------------

    private void collectSituationHooks(WorldSimState state, List<QuestHook> out) {
        List<CharacterSituation> situations = state.getActiveSituations().stream()
                .sorted(Comparator.comparingDouble(CharacterSituation::getIntensity).reversed()
                        .thenComparing(CharacterSituation::getId))
                .limit(4)
                .toList();
        for (CharacterSituation situation : situations) {
            SimAgent target = mostImportantAgent(state, situation.getAffectedCharacterIds());
            String targetId = target != null ? target.getId() : null;
            String regionId = situation.getAffectedRegions().stream().sorted()
                    .findFirst().orElse(null);
            SimRegion region = regionId != null ? state.getRegions().get(regionId) : null;

            StringBuilder summary = new StringBuilder();
            summary.append(situation.getSummary() != null ? situation.getSummary()
                    : "Pressure is mounting.");
            if (target != null && target.getName() != null) {
                summary.append(' ').append(target.getName()).append(" is caught in the middle");
                if (region != null && region.getName() != null) {
                    summary.append(" in ").append(region.getName());
                }
                summary.append('.');
            }
            if (situation.getStakes() != null && !situation.getStakes().isBlank()) {
                summary.append(" At stake: ").append(situation.getStakes());
            }

            out.add(QuestHook.builder()
                    .id("hook." + state.getWeek() + ".situation." + situation.getId())
                    .title("Relieve: " + coreLabel(situation.getTitle(), "the crisis"))
                    .summary(summary.toString())
                    .questType("relieve")
                    .urgency(clamp01(situation.getUrgency()))
                    .magnitude(clamp01(situation.getIntensity()))
                    .targetAgentId(targetId)
                    .targetName(target != null ? target.getName() : null)
                    .regionId(regionId)
                    .regionName(region != null ? region.getName() : null)
                    .rewardHint("standing with those it touches")
                    .sourceKind("situation")
                    .sourceId(situation.getId())
                    .build());
        }
    }

    private void collectIncidentHooks(WorldSimState state, List<QuestHook> out) {
        List<ObservableIncident> incidents = state.getActiveIncidents().stream()
                .filter(incident -> incident.getWeek() == state.getWeek()
                        || incident.getWeek() == state.getWeek() - 1)
                .sorted(Comparator.comparingDouble(ObservableIncident::getSeverity).reversed()
                        .thenComparing(ObservableIncident::getId))
                .limit(3)
                .toList();
        for (ObservableIncident incident : incidents) {
            SimAgent participant = mostImportantAgent(state, incident.getParticipants());
            String participantId = participant != null ? participant.getId() : null;
            SimRegion region = incident.getLocationId() != null
                    ? state.getRegions().get(incident.getLocationId()) : null;

            StringBuilder summary = new StringBuilder("Word spreads of ")
                    .append(humanize(incident.getType()));
            if (region != null && region.getName() != null) {
                summary.append(" in ").append(region.getName());
            }
            if (participant != null && participant.getName() != null) {
                summary.append("; ").append(participant.getName()).append(" was seen at the heart of it");
            }
            summary.append(". Someone should find out what really happened before the trail cools.");

            out.add(QuestHook.builder()
                    .id("hook." + state.getWeek() + ".incident." + incident.getId())
                    .title("Investigate: " + humanize(incident.getType()))
                    .summary(summary.toString())
                    .questType("investigate")
                    .urgency(clamp01(incident.getUrgency()))
                    .magnitude(clamp01(incident.getSeverity()))
                    .targetAgentId(participantId)
                    .targetName(participant != null ? participant.getName() : null)
                    .regionId(incident.getLocationId())
                    .regionName(region != null ? region.getName() : null)
                    .hexCoordinate(incident.getHexCoordinate())
                    .rewardHint("information and local goodwill")
                    .sourceKind("incident")
                    .sourceId(incident.getId())
                    .build());
        }
    }

    private void collectSecretHooks(WorldSimState state, List<QuestHook> out) {
        List<String> secretIds = state.sortedSecretIds();
        List<IntrigueSecret> secrets = secretIds.stream()
                .map(id -> state.getIntrigueSecrets().get(id))
                .filter(secret -> secret != null)
                .sorted(Comparator.comparingDouble(IntrigueSecret::getStakes).reversed()
                        .thenComparing(IntrigueSecret::getId))
                .limit(2)
                .toList();
        for (IntrigueSecret secret : secrets) {
            String subjectId = secret.getSubjectIds().stream().sorted().findFirst().orElse(null);
            SimAgent subject = subjectId != null ? state.getAgents().get(subjectId) : null;
            String holderId = secret.getHolderIds().stream().sorted().findFirst().orElse(null);
            SimAgent holder = holderId != null ? state.getAgents().get(holderId) : null;

            StringBuilder summary = new StringBuilder("Something is being kept buried: ")
                    .append(coreLabel(secret.getTitle(), "a dangerous secret")).append('.');
            if (holder != null && holder.getName() != null) {
                summary.append(' ').append(holder.getName()).append(" guards it closely");
                if (subject != null && subject.getName() != null) {
                    summary.append(", and it concerns ").append(subject.getName());
                }
                summary.append('.');
            }
            summary.append(" Bringing it to light — or keeping it safe — will move the court.");

            out.add(QuestHook.builder()
                    .id("hook." + state.getWeek() + ".secret." + secret.getId())
                    .title("Expose: " + coreLabel(secret.getTitle(), "the buried truth"))
                    .summary(summary.toString())
                    .objectiveKind("item")
                    .objectiveLabel("Proof: " + coreLabel(secret.getTitle(), "the buried truth"))
                    .questType("expose")
                    .urgency(clamp01(secret.getLeakiness() + 0.2))
                    .magnitude(clamp01(secret.getStakes()))
                    .giverAgentId(null)
                    .targetAgentId(subjectId != null ? subjectId : holderId)
                    .targetName(subject != null ? subject.getName()
                            : holder != null ? holder.getName() : null)
                    .rewardHint("leverage over those it names")
                    .sourceKind("secret")
                    .sourceId(secret.getId())
                    .build());
        }
    }

    private void collectGoalHooks(WorldSimState state, List<QuestHook> out) {
        int added = 0;
        for (String agentId : state.sortedAgentIds()) {
            if (added >= 2) {
                break;
            }
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null || !agent.isActive() || agent.getRole() == AgentRole.PARTY
                    || (agent.getTier() != ActorTier.A && agent.getTier() != ActorTier.B)
                    || agent.getName() == null || agent.getGoals().isEmpty()) {
                continue;
            }
            AgentGoal goal = agent.getGoals().stream()
                    .max(Comparator.comparingDouble(AgentGoal::getPriority)
                            .thenComparing(AgentGoal::getGoalId, Comparator.reverseOrder()))
                    .orElse(null);
            if (goal == null || goal.getPriority() < 0.5) {
                continue;
            }
            SimAgent goalTarget = goal.getTargetId() != null
                    ? state.getAgents().get(goal.getTargetId()) : null;

            String pursuit = humanize(goal.getGoalId().replace("goal.", "").replace('.', ' '));
            StringBuilder summary = new StringBuilder(agent.getName())
                    .append(" is moving with purpose: ").append(pursuit).append('.');
            if (goalTarget != null && goalTarget.getName() != null) {
                summary.append(" Their attention is fixed on ").append(goalTarget.getName()).append('.');
            }
            summary.append(" Whether to help or to stand in the way is the party's choice to make.");

            out.add(QuestHook.builder()
                    .id("hook." + state.getWeek() + ".goal." + agentId)
                    .title("Thwart or aid: " + agent.getName() + "'s design")
                    .summary(summary.toString())
                    .questType("thwart")
                    .urgency(clamp01(goal.getPriority() * 0.7))
                    .magnitude(clamp01(goal.getPriority()))
                    .giverAgentId(null)
                    .targetAgentId(agentId)
                    .targetName(agent.getName())
                    .rewardHint("the gratitude of " + agent.getName() + "'s rivals — or of "
                            + agent.getName())
                    .sourceKind("goal")
                    .sourceId(agentId)
                    .build());
            added++;
        }
    }

    private void collectCollapseHook(WorldSimState state, List<QuestHook> out) {
        PolityState polity = state.primaryPolity();
        if (polity == null || polity.getCollapseRisk() < 0.45) {
            return;
        }
        out.add(QuestHook.builder()
                .id("hook." + state.getWeek() + ".collapse.realm")
                .title("Avert: the realm's unraveling")
                .summary("The center is not holding — collapse risk stands at "
                        + Math.round(polity.getCollapseRisk() * 100)
                        + "%. Shoring up the crown's legitimacy, feeding the hungry provinces, "
                        + "or cutting down whoever profits from the slide could still turn it.")
                .questType("avert")
                .urgency(clamp01(polity.getCollapseRisk()))
                .magnitude(clamp01(polity.getCollapseRisk() + 0.1))
                .rewardHint("the realm's favor, if it survives to grant it")
                .sourceKind("collapse")
                .sourceId("polity")
                .build());
    }

    private void collectConceptHooks(WorldSimState state, TableOracleState oracle,
                                     SimRng rng, List<QuestHook> out) {
        if (oracle == null || oracle.getTables().isEmpty()) {
            return;
        }
        // One concept hook per generation pass: weighted table pick, then an entry as the seed.
        Map<String, Double> weights = new TreeMap<>();
        Map<String, TableOracleState.InjectedTable> byId = new TreeMap<>();
        for (TableOracleState.InjectedTable table : oracle.getTables()) {
            if (table.getId() != null && !table.getEntries().isEmpty() && table.getWeight() > 0) {
                weights.put(table.getId(), table.getWeight());
                byId.put(table.getId(), table);
            }
        }
        if (weights.isEmpty()) {
            return;
        }
        String hookId = "hook." + state.getWeek() + ".concept";
        String tableId = rng.pickWeighted(MODULE, hookId, "table", weights);
        TableOracleState.InjectedTable table = byId.get(tableId);
        TableOracleState.InjectedTable.Entry entry = rng.pickOne(MODULE, hookId, "entry",
                table.getEntries());
        String concept = table.getConcept() != null ? table.getConcept() : table.getName();

        out.add(QuestHook.builder()
                .id(hookId + "." + TableOracleSystem.slug(concept))
                .title("Pursue the omen: " + concept)
                .summary("The oracle's theme of " + concept + " keeps surfacing — latest sign: \""
                        + entry.getValue() + "\". Following where the omens point may put the "
                        + "party ahead of whatever is coming.")
                .objectiveKind("item")
                .objectiveLabel(entry.getValue())
                .questType("pursue")
                .urgency(clamp01(0.3 + (oracle.chaosNorm() * 0.4)))
                .magnitude(clamp01(table.getMagnitude() * 0.85))
                .rewardHint("whatever the omen guards")
                .sourceKind("concept")
                .sourceId(table.getId())
                .build());
    }

    /**
     * Graph-reasoned quest source: claims the kompile reasoning pass holds as actively
     * DISPUTED (evidence both for and against, fused score near unknown) become
     * settle-the-truth quests. The graph is the source of truth on what is contested.
     */
    private void collectClaimHooks(WorldSimState state, List<QuestHook> out) {
        GraphSnapshot graph = state.getGraphSnapshot();
        if (graph == null || graph.getClaimDossiers() == null) {
            return;
        }
        List<GraphSnapshot.ClaimDossierInsight> disputed = graph.getClaimDossiers().stream()
                .filter(d -> !d.getSupporting().isEmpty() && !d.getRefuting().isEmpty())
                .filter(d -> Math.abs(d.getFusedScore() - 0.5) < 0.25)
                .sorted(Comparator.comparingInt(
                        (GraphSnapshot.ClaimDossierInsight d) ->
                                d.getSupporting().size() + d.getRefuting().size()).reversed()
                        .thenComparing(d -> String.valueOf(d.getPredicate())))
                .limit(2)
                .toList();
        for (GraphSnapshot.ClaimDossierInsight dossier : disputed) {
            SimAgent subject = dossier.getSubjectId() != null
                    ? state.getAgents().get(dossier.getSubjectId()) : null;
            SimAgent object = dossier.getObjectId() != null
                    ? state.getAgents().get(dossier.getObjectId()) : null;
            if (subject == null || subject.getName() == null) {
                continue;
            }
            int evidence = dossier.getSupporting().size() + dossier.getRefuting().size();
            String claimLabel = humanize(dossier.getPredicate());
            StringBuilder summary = new StringBuilder("The court cannot agree: did ")
                    .append(subject.getName());
            if (object != null && object.getName() != null) {
                summary.append(" truly ").append(claimLabel).append(' ').append(object.getName());
            } else {
                summary.append(" truly ").append(claimLabel);
            }
            summary.append("? ").append(dossier.getSupporting().size())
                    .append(" voices swear to it, ").append(dossier.getRefuting().size())
                    .append(" swear against. Whoever settles the truth will make enemies either way.");

            out.add(QuestHook.builder()
                    .id("hook." + state.getWeek() + ".claim."
                            + TableOracleSystem.slug(dossier.getPredicate() + "_" + dossier.getSubjectId()))
                    .title("Settle the truth: " + claimLabel)
                    .summary(summary.toString())
                    .questType("investigate")
                    .urgency(clamp01(0.35 + evidence * 0.05))
                    .magnitude(clamp01(0.45 + evidence * 0.05))
                    .targetAgentId(subject.getId())
                    .targetName(subject.getName())
                    .rewardHint("the standing of an honest arbiter")
                    .sourceKind("claim")
                    .sourceId(dossier.getPredicate() + "(" + dossier.getSubjectId() + ", "
                            + dossier.getObjectId() + ")")
                    .build());
        }
    }

    /**
     * KGE forecast quest source: high-plausibility BETRAYS/TARGETS link predictions
     * become forestall-it quests — the graph's advisory foresight offered as playable
     * pre-emption before the tie hardens into fact.
     */
    private void collectForecastHooks(WorldSimState state, List<QuestHook> out) {
        List<WeekResult.EmergingTie> ties = state.getEmergingTies();
        if (ties == null || ties.isEmpty()) {
            return;
        }
        List<WeekResult.EmergingTie> hostile = ties.stream()
                .filter(tie -> "BETRAYS".equals(tie.getRelationType())
                        || "TARGETS".equals(tie.getRelationType()))
                .filter(tie -> tie.getPlausibility() > 0.55)
                .sorted(Comparator.comparingDouble(WeekResult.EmergingTie::getPlausibility).reversed()
                        .thenComparing(tie -> String.valueOf(tie.getFromId())))
                .limit(2)
                .toList();
        for (WeekResult.EmergingTie tie : hostile) {
            String fromName = tie.getFromLabel() != null ? tie.getFromLabel() : tie.getFromId();
            String toName = tie.getToLabel() != null ? tie.getToLabel() : tie.getToId();
            String verb = "BETRAYS".equals(tie.getRelationType()) ? "betray" : "move against";

            out.add(QuestHook.builder()
                    .id("hook." + state.getWeek() + ".forecast."
                            + TableOracleSystem.slug(tie.getFromId() + "_" + tie.getToId()))
                    .title("Forestall: " + fromName + " against " + toName)
                    .summary("The pattern of the court points one way: " + fromName
                            + " is likely to " + verb + " " + toName + " ("
                            + Math.round(tie.getPlausibility() * 100)
                            + "% by the graph's reckoning). It has not happened yet — "
                            + "there is still time to warn, to shield, or to profit.")
                    .questType("avert")
                    .urgency(clamp01(tie.getPlausibility() * 0.8))
                    .magnitude(clamp01(tie.getPlausibility() * 0.9))
                    .targetAgentId(tie.getFromId())
                    .targetName(fromName)
                    .rewardHint("the debt of " + toName + ", if the blow never lands")
                    .sourceKind("forecast")
                    .sourceId(tie.getFromId() + "->" + tie.getToId())
                    .build());
        }
    }

    // ------------------------------------------------------------------

    /** Oracle complication: injected tables when present, neutral meaning otherwise. */
    private void applyTwist(TableOracleState oracle, SimRng rng, QuestHook hook) {
        if (oracle != null) {
            Map<String, Double> weights = new TreeMap<>();
            Map<String, TableOracleState.InjectedTable> byId = new TreeMap<>();
            for (TableOracleState.InjectedTable table : oracle.getTables()) {
                if (table.appliesToWorld() && table.getId() != null
                        && !table.getEntries().isEmpty() && table.getWeight() > 0) {
                    weights.put(table.getId(), table.getWeight());
                    byId.put(table.getId(), table);
                }
            }
            if (!weights.isEmpty()) {
                String tableId = rng.pickWeighted(MODULE, hook.getId(), "twist.table", weights);
                TableOracleState.InjectedTable table = byId.get(tableId);
                TableOracleState.InjectedTable.Entry entry =
                        rng.pickOne(MODULE, hook.getId(), "twist.entry", table.getEntries());
                hook.setTwist(entry.getValue());
                hook.setTwistSource(table.getName());
                return;
            }
        }
        String action = rng.pickOne(MODULE, hook.getId(), "twist.action", NeutralOracleTables.ACTION);
        String subject = rng.pickOne(MODULE, hook.getId(), "twist.subject", NeutralOracleTables.SUBJECT);
        hook.setTwist(action + " " + subject);
        hook.setTwistSource("neutral meaning");
    }

    /**
     * Typed opening lead: investigations start from a cryptic-message roll, exposures
     * from a plot-twist roll, thwart/pursue from a vision. Relief and avert hooks get
     * the GRAPH's causal attribution instead — the reasoning pass already knows which
     * past event explains the pressure, and that beats random flavor as a first step.
     */
    private void applyLead(WorldSimState state, SimRng rng, QuestHook hook) {
        List<String> table;
        String source;
        switch (hook.getQuestType()) {
            case "investigate" -> {
                table = NeutralOracleTables.entries("cryptic_message");
                source = "cryptic message";
            }
            case "expose" -> {
                table = NeutralOracleTables.entries("plot_twists");
                source = "plot twists";
            }
            case "thwart", "pursue" -> {
                table = NeutralOracleTables.entries("visions_dreams");
                source = "visions & dreams";
            }
            default -> {
                applyAttributionLead(state, hook);
                return;
            }
        }
        hook.setLead(rng.pickOne(MODULE, hook.getId(), "lead", table));
        hook.setLeadSource(source);
    }

    /** Strongest temporal attribution on the hook's target: the graph's "why". */
    private void applyAttributionLead(WorldSimState state, QuestHook hook) {
        GraphSnapshot graph = state.getGraphSnapshot();
        if (graph == null || graph.getAttributions() == null || hook.getTargetAgentId() == null) {
            return;
        }
        graph.getAttributions().stream()
                .filter(attribution -> hook.getTargetAgentId().equals(attribution.getTargetNodeId()))
                .filter(attribution -> attribution.getDecayedScore() > 0.35)
                .max(Comparator.comparingDouble(GraphSnapshot.Attribution::getDecayedScore)
                        .thenComparing(attribution -> String.valueOf(attribution.getCauseEventId()),
                                Comparator.reverseOrder()))
                .ifPresent(attribution -> {
                    String cause = attribution.getCauseLabel() != null
                            ? attribution.getCauseLabel() : attribution.getCauseEventId();
                    hook.setLead("The pattern traces back to " + cause + ".");
                    hook.setLeadSource("graph attribution");
                });
    }

    /**
     * Tangible reward rolled on the neutral corpus, scaled by risk: dangerous work is
     * promised finer payment. The semantic hint stays — the roll adds the object.
     */
    private void applyReward(SimRng rng, QuestHook hook) {
        String base = hook.getRewardHint() != null ? hook.getRewardHint() : "fair payment";
        if (hook.getRisk() > 0.6) {
            String descriptor = rng.pickOne(MODULE, hook.getId(), "reward.descriptor",
                    NeutralOracleTables.OBJECT_DESCRIPTORS);
            String object = rng.pickOne(MODULE, hook.getId(), "reward.object",
                    NeutralOracleTables.OBJECT_VALUES);
            hook.setRewardHint(base + " — and word of payment speaks of a "
                    + descriptor.toLowerCase(Locale.ROOT) + " " + object.toLowerCase(Locale.ROOT));
        } else if (hook.getRisk() > 0.35) {
            String object = rng.pickOne(MODULE, hook.getId(), "reward.object",
                    NeutralOracleTables.OBJECT_VALUES);
            hook.setRewardHint(base + " — plus a promised " + object.toLowerCase(Locale.ROOT));
        }
    }

    /**
     * Quest-giver selection from the relationship graph: the NPC with the strongest
     * MOTIVATED stance toward the hook's target gets to ask. For thwart/expose that is
     * whoever most suspects or fears the target; for relieve/investigate, whoever most
     * trusts or cares for them. Targetless hooks (avert/pursue) fall to the most
     * prominent active NPC. Prominence always weighs in — nobodies rarely hand out
     * quests. Below a stance floor the hook stays giverless (a rumor, not a request).
     */
    private void assignGiver(WorldSimState state, Map<String, Double> centrality, QuestHook hook) {
        String targetId = hook.getTargetAgentId();
        String bestId = null;
        double bestStance = 0.0;
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null || !agent.isActive() || agent.getRole() == AgentRole.PARTY
                    || agent.getName() == null || agentId.equals(targetId)) {
                continue;
            }
            // Prominence = the better of seeded importance and this week's graph centrality.
            double stance = Math.max(agent.getImportance(),
                    centrality.getOrDefault(agentId, 0.0)) * 0.4;
            if (targetId != null) {
                RelationshipVector toTarget = state.relationship(agentId, targetId);
                if (toTarget != null) {
                    stance += switch (hook.getQuestType()) {
                        case "thwart", "expose" ->
                                toTarget.getSuspicion() * 0.8 + toTarget.getFear() * 0.4;
                        default ->
                                toTarget.getTrust() * 0.6 + toTarget.getAffinity() * 0.5;
                    };
                }
            }
            if (stance > bestStance + 1e-9) {
                bestStance = stance;
                bestId = agentId;
            }
        }
        if (bestId == null || bestStance < 0.35) {
            return;
        }
        SimAgent giver = state.getAgents().get(bestId);
        hook.setGiverAgentId(bestId);
        hook.setGiverName(giver.getName());
        hook.setSummary(hook.getSummary() + " " + giver.getName()
                + " is quietly seeking capable hands for this.");
    }

    /**
     * Anchor the objective to a real hex so it shows up somewhere in the world.
     * Priority: keep a source-supplied hex (incidents); else the target NPC's region;
     * else the hook's own region; else — for spatially unanchored hooks like omens,
     * claims, and forecasts — a hex ADJACENT to the party (nearest non-party hex of
     * the party's region), so the objective manifests where play is happening.
     * Deterministic: nearest-by-distance with lexicographic tie-break, SimRng only
     * when no anchor exists. Also fills objectiveKind/Label for hooks that lack them.
     */
    private void placeObjective(WorldSimState state, SimRng rng, QuestHook hook) {
        if (hook.getObjectiveKind() == null) {
            if (hook.getTargetAgentId() != null && hook.getTargetName() != null) {
                hook.setObjectiveKind("npc");
                hook.setObjectiveLabel(hook.getTargetName());
            } else {
                hook.setObjectiveKind("place");
                hook.setObjectiveLabel(hook.getRegionName() != null
                        ? hook.getRegionName() : "the heart of the trouble");
            }
        }
        if (hook.getHexCoordinate() != null) {
            return; // Source-supplied (incident) placement wins.
        }

        String partyHex = state.getParty() != null
                ? state.getParty().getCurrentHexCoordinate() : null;

        // Candidate hexes: target's region, then hook region, then the party's region.
        List<String> candidates = List.of();
        SimAgent target = hook.getTargetAgentId() != null
                ? state.getAgents().get(hook.getTargetAgentId()) : null;
        if (target != null && target.getLocationId() != null) {
            SimRegion region = state.getRegions().get(target.getLocationId());
            if (region != null && !region.getHexCoordinates().isEmpty()) {
                candidates = region.getHexCoordinates();
                if (hook.getRegionId() == null) {
                    hook.setRegionId(region.getId());
                    hook.setRegionName(region.getName());
                }
            }
        }
        if (candidates.isEmpty() && hook.getRegionId() != null) {
            SimRegion region = state.getRegions().get(hook.getRegionId());
            if (region != null && !region.getHexCoordinates().isEmpty()) {
                candidates = region.getHexCoordinates();
            }
        }
        if (candidates.isEmpty() && state.getParty() != null
                && state.getParty().getCurrentRegionId() != null) {
            SimRegion region = state.getRegions().get(state.getParty().getCurrentRegionId());
            if (region != null && !region.getHexCoordinates().isEmpty()) {
                candidates = region.getHexCoordinates();
                if (hook.getRegionId() == null) {
                    hook.setRegionId(region.getId());
                    hook.setRegionName(region.getName());
                }
            }
        }
        if (candidates.isEmpty()) {
            return; // Hexless world (blank canvas without a map) — objective stays abstract.
        }

        if (partyHex != null) {
            hook.setHexCoordinate(nearestHex(candidates, partyHex));
        } else {
            hook.setHexCoordinate(rng.pickOne(MODULE, hook.getId(), "objective.hex",
                    candidates.stream().sorted().toList()));
        }
    }

    /** Nearest candidate to the anchor, preferring NOT the anchor hex itself; ties by string order. */
    private String nearestHex(List<String> candidates, String anchor) {
        int[] anchorXy = parseHex(anchor);
        String best = null;
        long bestDistance = Long.MAX_VALUE;
        for (String candidate : candidates.stream().sorted().toList()) {
            if (candidate.equals(anchor) && candidates.size() > 1) {
                continue; // "Adjacent to the party", not "under their feet".
            }
            int[] xy = parseHex(candidate);
            long dx = xy[0] - anchorXy[0];
            long dy = xy[1] - anchorXy[1];
            long distance = dx * dx + dy * dy;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return best != null ? best : candidates.get(0);
    }

    private int[] parseHex(String coordinate) {
        try {
            String[] parts = coordinate.split(",");
            return new int[]{Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim())};
        } catch (RuntimeException e) {
            return new int[]{0, 0};
        }
    }

    /** Per-agent centrality scores from this week's reasoning-graph snapshot. */
    private Map<String, Double> graphCentrality(WorldSimState state) {
        Map<String, Double> centrality = new LinkedHashMap<>();
        GraphSnapshot graph = state.getGraphSnapshot();
        if (graph != null && graph.getRankedNodes() != null) {
            for (GraphSnapshot.RankedNode node : graph.getRankedNodes()) {
                if (node.getId() != null) {
                    centrality.put(node.getId(), node.getScore());
                }
            }
        }
        return centrality;
    }

    /** The most prominent named agent among candidates (importance desc, stable id order). */
    private SimAgent mostImportantAgent(WorldSimState state, List<String> candidateIds) {
        SimAgent best = null;
        for (String id : candidateIds.stream().sorted().toList()) {
            SimAgent agent = state.getAgents().get(id);
            if (agent == null || agent.getName() == null) {
                continue;
            }
            if (best == null || agent.getImportance() > best.getImportance() + 1e-9) {
                best = agent;
            }
        }
        return best;
    }

    private static String coreLabel(String value, String fallback) {
        return value != null && !value.isBlank() ? value.trim() : fallback;
    }

    private static String humanize(String raw) {
        if (raw == null || raw.isBlank()) {
            return "strange happenings";
        }
        String spaced = raw.replace('_', ' ').trim().toLowerCase(Locale.ROOT);
        return spaced.isEmpty() ? "strange happenings" : spaced;
    }
}

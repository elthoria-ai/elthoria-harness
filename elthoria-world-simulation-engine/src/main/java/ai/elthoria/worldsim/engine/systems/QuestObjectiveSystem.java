package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.ObjectiveLedgerState;
import ai.elthoria.worldsim.model.PartyAction;
import ai.elthoria.worldsim.model.PartyState;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.QuestNode;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Generalized objective ledger ported from the source simulator's objective tracking.
 * It tracks campaign quest health rather than romance-route state.
 */
@Component
public class QuestObjectiveSystem {

    private static final String FLAGSHIP_ID = "party_campaign_objective";
    private static final double SUCCESS_THRESHOLD = 0.78;
    private static final double FAILURE_THRESHOLD = 0.2;
    private static final double TERMINAL_FAILURE_THRESHOLD = 0.86;
    private static final double OUTCOME_RISK_WEIGHT = 0.72;

    private static final List<ObjectiveDefinition> OBJECTIVES = List.of(
            new ObjectiveDefinition("QuestClarity", "Quest clarity",
                    "The party has leads, clues, and actionable information.", 1.15),
            new ObjectiveDefinition("PartyResources", "Party resources",
                    "The party has coin, influence, reputation, and stamina to act.", 1.0),
            new ObjectiveDefinition("AllyTrust", "Ally trust",
                    "Important NPCs are reachable and inclined to help.", 0.95),
            new ObjectiveDefinition("ThreatContainment", "Threat containment",
                    "Antagonists, deadlines, wars, and hazards are being contained.", 1.2),
            new ObjectiveDefinition("WorldStability", "World stability",
                    "The surrounding region and polity remain stable enough for adventure.", 0.9)
    );

    public void refreshObjectiveLedger(WorldSimState state, PartyAction action) {
        if (state == null) {
            return;
        }
        ObjectiveLedgerState previous = state.getObjectiveLedger();
        String source = action == null || action.getActionId() == null
                || action.getActionId() == PartyAction.ActionId.WaitAndObserve
                ? "WeeklySimulation" : "PlayerAction";
        ObjectiveLedgerState next = buildLedger(state, previous, action, source);
        state.setObjectiveLedger(next);
        ObjectiveLedgerState.ObjectiveOutcomeRecord outcome = lastNewOutcome(previous, next);
        if (outcome != null) {
            appendOutcomeEvent(state, outcome);
        }
    }

    private ObjectiveLedgerState buildLedger(WorldSimState state, ObjectiveLedgerState previous,
                                             PartyAction action, String source) {
        Map<String, ObjectiveLedgerState.ObjectiveSubObjectiveState> subObjectives = new LinkedHashMap<>();
        for (ObjectiveDefinition definition : OBJECTIVES) {
            ObjectiveScore score = evaluate(state, definition.id);
            ObjectiveLedgerState.ObjectiveSubObjectiveState prior = previous == null
                    ? null : previous.getSubObjectives().get(definition.id);
            subObjectives.put(definition.id, ObjectiveLedgerState.ObjectiveSubObjectiveState.builder()
                    .id(definition.id)
                    .label(definition.label)
                    .description(definition.description)
                    .progress(round3(score.progress))
                    .risk(round3(score.risk))
                    .status(status(score.progress, score.risk))
                    .weight(definition.weight)
                    .lastUpdatedWeek(state.getWeek())
                    .lastOutcomeTier(prior == null ? null : prior.getLastOutcomeTier())
                    .build());
        }

        double progress = round3(weightedAverage(subObjectives, true));
        double risk = round3(weightedAverage(subObjectives, false));
        String status = status(progress, risk);
        ObjectiveLedgerState.ObjectiveFlagship flagship = ObjectiveLedgerState.ObjectiveFlagship.builder()
                .id(FLAGSHIP_ID)
                .label(flagshipLabel(state))
                .playerGoalId(primaryQuestId(state))
                .progress(progress)
                .risk(risk)
                .status(status)
                .summary(flagshipSummary(progress, risk, status))
                .successThreshold(SUCCESS_THRESHOLD)
                .failureThreshold(FAILURE_THRESHOLD)
                .terminalFailureThreshold(TERMINAL_FAILURE_THRESHOLD)
                .build();

        ObjectiveLedgerState.ObjectiveOutcomeRecord outcome = previous == null ? null
                : buildOutcomeRecord(state, previous, subObjectives, action, source, progress, risk);
        if (outcome != null) {
            for (ObjectiveLedgerState.ObjectiveSubObjectiveDelta delta : outcome.getSubObjectiveDeltas()) {
                ObjectiveLedgerState.ObjectiveSubObjectiveState objective = subObjectives.get(delta.getSubObjectiveId());
                if (objective != null) {
                    objective.setLastOutcomeTier(outcome.getTier());
                }
            }
        }
        List<ObjectiveLedgerState.ObjectiveOutcomeRecord> history = new ArrayList<>();
        if (previous != null && previous.getOutcomeHistory() != null) {
            history.addAll(previous.getOutcomeHistory());
        }
        if (outcome != null) {
            history.add(outcome);
        }
        if (history.size() > 80) {
            history = new ArrayList<>(history.subList(history.size() - 80, history.size()));
        }

        return ObjectiveLedgerState.builder()
                .flagshipObjective(flagship)
                .generatedWeek(state.getWeek())
                .lastOutcomeTier(outcome == null
                        ? previous == null ? null : previous.getLastOutcomeTier()
                        : outcome.getTier())
                .outcomeHistory(history)
                .subObjectives(subObjectives)
                .build();
    }

    private ObjectiveScore evaluate(WorldSimState state, String id) {
        return switch (id) {
            case "QuestClarity" -> questClarity(state);
            case "PartyResources" -> partyResources(state);
            case "AllyTrust" -> allyTrust(state);
            case "ThreatContainment" -> threatContainment(state);
            case "WorldStability" -> worldStability(state);
            default -> new ObjectiveScore(0.5, 0.5);
        };
    }

    private ObjectiveScore questClarity(WorldSimState state) {
        SimAgent party = state.partyAgent();
        PartyState partyState = state.getParty();
        double information = party == null ? 0.35 : party.resource("information");
        double questProgress = partyState == null ? 0.0 : partyState.getQuestProgress();
        double questInfo = state.getQuests().values().stream()
                .mapToDouble(QuestNode::getInformationPressure)
                .max().orElse(0.0);
        double clueEvents = recentEventTagCount(state, "clue|quest|investigat|information|rumor", 14) * 0.035;
        double storyPressure = topQuestStoryPressure(state);
        return new ObjectiveScore(
                clamp01(information * 0.38 + questProgress * 0.28 + questInfo * 0.24 + clueEvents),
                clamp01((1.0 - information) * 0.24 + storyPressure * 0.32 + topPressure(state, "rumor", "deadline") * 0.2));
    }

    private ObjectiveScore partyResources(WorldSimState state) {
        SimAgent party = state.partyAgent();
        SimHouse house = partyHouse(state);
        double money = party == null ? 0.35 : party.resource("money");
        double influence = party == null ? 0.35 : party.resource("influence");
        double reputation = state.getParty() == null ? 0.5 : state.getParty().getReputation();
        double health = party == null ? 0.55 : 1.0 - party.need("stress");
        double houseWealth = house == null ? 0.45 : house.getWealth();
        double debtRisk = house == null ? 0.35 : house.getDebt();
        return new ObjectiveScore(
                clamp01(money * 0.24 + influence * 0.18 + reputation * 0.18 + health * 0.18 + houseWealth * 0.22),
                clamp01((1.0 - money) * 0.18 + (1.0 - influence) * 0.12 + (1.0 - health) * 0.2 + debtRisk * 0.28
                        + topPressure(state, "debt", "trade_blockade", "famine") * 0.18));
    }

    private ObjectiveScore allyTrust(WorldSimState state) {
        SimAgent party = state.partyAgent();
        if (party == null || state.getRelationships().isEmpty()) {
            return new ObjectiveScore(0.45, 0.38);
        }
        List<RelationshipVector> relevant = new ArrayList<>();
        Map<String, RelationshipVector> outward = state.getRelationships().getOrDefault(party.getId(), Map.of());
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null || !agent.isActive() || Objects.equals(agent.getId(), party.getId())) {
                continue;
            }
            RelationshipVector vector = outward.get(agentId);
            if (vector == null) {
                vector = state.relationship(agentId, party.getId());
            }
            if (vector != null) {
                relevant.add(vector);
            }
        }
        if (relevant.isEmpty()) {
            return new ObjectiveScore(0.45, 0.38);
        }
        double trust = average(relevant.stream().mapToDouble(RelationshipVector::getTrust).toArray());
        double respect = average(relevant.stream().mapToDouble(RelationshipVector::getRespect).toArray());
        double affinity = average(relevant.stream().mapToDouble(RelationshipVector::getAffinity).toArray());
        double suspicion = average(relevant.stream().mapToDouble(RelationshipVector::getSuspicion).toArray());
        double fear = average(relevant.stream().mapToDouble(RelationshipVector::getFear).toArray());
        return new ObjectiveScore(
                clamp01(trust * 0.38 + respect * 0.26 + affinity * 0.22 + (1.0 - suspicion) * 0.14),
                clamp01(suspicion * 0.42 + fear * 0.24 + (1.0 - trust) * 0.22 + topPressure(state, "relationship", "scheme") * 0.12));
    }

    private ObjectiveScore threatContainment(WorldSimState state) {
        double threat = topPressure(state, "scheme", "deadline", "war", "uprising", "collapse", "corruption");
        double severeIncidents = state.getActiveIncidents().stream()
                .mapToDouble(incident -> Math.max(incident.getSeverity(), incident.getUrgency()))
                .max().orElse(0.0);
        double protectiveEvents = recentEventTagCount(state, "protect|fortify|relief|ally|safe|guard|negotiate|suppress", 12) * 0.04;
        double antagonistGoals = state.getAgents().values().stream()
                .filter(agent -> agent.getRole() != AgentRole.PARTY)
                .flatMap(agent -> agent.getGoals().stream())
                .filter(goal -> textMatches(goal.getGoalId() + " " + goal.getTargetId(), "harm|kill|betray|steal|blackmail|sabotage|conquer"))
                .mapToDouble(goal -> clamp01(goal.getPriority()))
                .max().orElse(0.0);
        double risk = clamp01(Math.max(threat, severeIncidents) * 0.68 + antagonistGoals * 0.28);
        return new ObjectiveScore(clamp01(1.0 - risk * 0.72 + protectiveEvents), risk);
    }

    private ObjectiveScore worldStability(WorldSimState state) {
        PolityState polity = state.primaryPolity();
        double polityProgress = polity == null ? 0.55
                : clamp01(polity.getStability() * 0.34 + polity.getLegitimacy() * 0.22
                + polity.getFoodStockpile() * 0.16 + polity.getCommonerSupport() * 0.14
                + polity.getNobleLoyalty() * 0.14);
        double regionSafety = state.getRegions().isEmpty() ? 0.55 : state.getRegions().values().stream()
                .mapToDouble(SimRegion::getSafety).average().orElse(0.55);
        double macroRisk = clamp01(state.getMacro().getWarPrevalence() * 0.28
                + state.getMacro().getFaminePressure() * 0.22
                + state.getMacro().getRefugeePressure() * 0.14
                + state.getMacro().getPlaguePressure() * 0.12
                + state.getMacro().getMagicCatastrophePressure() * 0.16
                + (polity == null ? 0.0 : polity.getCollapseRisk() * 0.3));
        return new ObjectiveScore(clamp01(polityProgress * 0.66 + regionSafety * 0.34), macroRisk);
    }

    private ObjectiveLedgerState.ObjectiveOutcomeRecord buildOutcomeRecord(
            WorldSimState state,
            ObjectiveLedgerState previous,
            Map<String, ObjectiveLedgerState.ObjectiveSubObjectiveState> subObjectives,
            PartyAction action,
            String source,
            double progress,
            double risk) {
        List<ObjectiveLedgerState.ObjectiveSubObjectiveDelta> deltas = new ArrayList<>();
        for (ObjectiveLedgerState.ObjectiveSubObjectiveState objective : subObjectives.values()) {
            ObjectiveLedgerState.ObjectiveSubObjectiveState before = previous.getSubObjectives().get(objective.getId());
            if (before == null) {
                continue;
            }
            double progressDelta = round3(objective.getProgress() - before.getProgress());
            double riskDelta = round3(objective.getRisk() - before.getRisk());
            if (Math.abs(progressDelta) >= 0.01 || Math.abs(riskDelta) >= 0.01) {
                deltas.add(ObjectiveLedgerState.ObjectiveSubObjectiveDelta.builder()
                        .subObjectiveId(objective.getId())
                        .progressDelta(progressDelta)
                        .riskDelta(riskDelta)
                        .rationale(deltaRationale(objective.getLabel(), progressDelta, riskDelta))
                        .build());
            }
        }
        double progressDelta = progress - previous.getFlagshipObjective().getProgress();
        double riskDelta = risk - previous.getFlagshipObjective().getRisk();
        if (deltas.isEmpty() && Math.abs(progressDelta) < 0.01 && Math.abs(riskDelta) < 0.01) {
            return null;
        }
        double net = progressDelta - riskDelta * OUTCOME_RISK_WEIGHT;
        String tier = outcomeTier(net, risk >= TERMINAL_FAILURE_THRESHOLD);
        List<String> tags = new ArrayList<>();
        tags.add("objective." + FLAGSHIP_ID);
        tags.add("tier." + tier);
        tags.add("source." + source);
        if (action != null && action.getActionId() != null) {
            tags.add("action." + action.getActionId().name());
        }
        for (ObjectiveLedgerState.ObjectiveSubObjectiveDelta delta : deltas) {
            tags.add("subObjective." + delta.getSubObjectiveId());
            if (delta.getProgressDelta() > 0.01) tags.add("progress." + delta.getSubObjectiveId());
            if (delta.getRiskDelta() > 0.01) tags.add("risk." + delta.getSubObjectiveId());
            if (delta.getRiskDelta() < -0.01) tags.add("riskReduced." + delta.getSubObjectiveId());
        }
        return ObjectiveLedgerState.ObjectiveOutcomeRecord.builder()
                .id("objective." + state.getWeek() + "." + source + "."
                        + (action == null || action.getActionId() == null ? "world" : action.getActionId().name())
                        + "." + ((previous.getOutcomeHistory() == null ? 0 : previous.getOutcomeHistory().size()) + 1))
                .flagshipObjectiveId(FLAGSHIP_ID)
                .source(source)
                .actionId(action == null || action.getActionId() == null ? null : action.getActionId().name())
                .actorId(state.partyAgent() == null ? null : state.partyAgent().getId())
                .week(state.getWeek())
                .tier(tier)
                .pressureCreated(round3(clamp01(Math.max(0.0, riskDelta) + Math.max(0.0, -progressDelta) * 0.7)))
                .summary(outcomeSummary(tier, progressDelta, riskDelta, deltas))
                .visibility(outcomeVisibility(tier, deltas.size()))
                .tags(tags)
                .subObjectiveDeltas(deltas)
                .build();
    }

    private void appendOutcomeEvent(WorldSimState state, ObjectiveLedgerState.ObjectiveOutcomeRecord outcome) {
        state.appendEvent(SimEvent.builder()
                .type(SimEvent.Type.OBJECTIVE_LEDGER_UPDATED)
                .sourceId(outcome.getId())
                .targetId(outcome.getFlagshipObjectiveId())
                .severity(clamp01(Math.abs(outcome.getPressureCreated()) + 0.25))
                .visibility(outcome.getVisibility())
                .tags(new ArrayList<>(outcome.getTags()))
                .payload(Map.of("summary", outcome.getSummary(), "tier", outcome.getTier()))
                .build());
    }

    private ObjectiveLedgerState.ObjectiveOutcomeRecord lastNewOutcome(ObjectiveLedgerState previous,
                                                                       ObjectiveLedgerState next) {
        int previousSize = previous == null || previous.getOutcomeHistory() == null ? 0 : previous.getOutcomeHistory().size();
        List<ObjectiveLedgerState.ObjectiveOutcomeRecord> history = next.getOutcomeHistory();
        if (history == null || history.size() <= previousSize) {
            return null;
        }
        return history.get(history.size() - 1);
    }

    private double weightedAverage(Map<String, ObjectiveLedgerState.ObjectiveSubObjectiveState> objectives,
                                   boolean progress) {
        double total = objectives.values().stream().mapToDouble(ObjectiveLedgerState.ObjectiveSubObjectiveState::getWeight).sum();
        if (total <= 0.0) {
            return 0.0;
        }
        return objectives.values().stream()
                .mapToDouble(objective -> objective.getWeight() * (progress ? objective.getProgress() : objective.getRisk()))
                .sum() / total;
    }

    private String status(double progress, double risk) {
        if (progress <= FAILURE_THRESHOLD && risk >= 0.78) return "Failed";
        if (progress >= SUCCESS_THRESHOLD && risk <= 0.35) return "Resolved";
        if (risk >= 0.65) return "AtRisk";
        if (progress <= 0.35 && risk >= 0.45) return "Blocked";
        return "Active";
    }

    private String outcomeTier(double net, boolean terminalRisk) {
        if (terminalRisk && net < -0.04) return "TerminalFailure";
        if (net >= 0.12) return "MajorSuccess";
        if (net >= 0.045) return "Success";
        if (net >= -0.025) return "PartialSuccess";
        if (net >= -0.09) return "Complication";
        return "Failure";
    }

    private String flagshipSummary(double progress, double risk, String status) {
        return statusPhrase(status) + " Progress " + Math.round(progress * 100.0)
                + "%, risk " + Math.round(risk * 100.0)
                + "%. Sub-objectives track clues, resources, allies, threats, and world stability.";
    }

    private String statusPhrase(String status) {
        return switch (status) {
            case "Resolved" -> "The campaign objective is close to a clean resolution.";
            case "AtRisk" -> "The campaign objective is under dangerous pressure.";
            case "Blocked" -> "The campaign objective lacks access, resources, or stability.";
            case "Failed" -> "The campaign objective has crossed a failure threshold.";
            default -> "The campaign objective is still in play.";
        };
    }

    private String deltaRationale(String label, double progressDelta, double riskDelta) {
        String direction = progressDelta > 0.015 && riskDelta <= 0 ? "advanced"
                : progressDelta > 0.015 ? "advanced with risk"
                : riskDelta > 0.015 ? "became riskier"
                : progressDelta < -0.015 ? "regressed"
                : "barely moved";
        return label + " " + direction + ".";
    }

    private String outcomeSummary(String tier, double progressDelta, double riskDelta,
                                  List<ObjectiveLedgerState.ObjectiveSubObjectiveDelta> deltas) {
        ObjectiveLedgerState.ObjectiveSubObjectiveDelta strongest = deltas.stream()
                .max(Comparator.comparingDouble(delta -> Math.abs(delta.getProgressDelta()) + Math.abs(delta.getRiskDelta())))
                .orElse(null);
        String strongestText = strongest == null ? "no specific sub-objective moved strongly"
                : strongest.getSubObjectiveId() + ": progress " + signedPercent(strongest.getProgressDelta())
                + ", risk " + signedPercent(strongest.getRiskDelta());
        return tier + " for campaign objective. Flagship progress " + signedPercent(progressDelta)
                + ", risk " + signedPercent(riskDelta) + "; " + strongestText + ".";
    }

    private double outcomeVisibility(String tier, int deltaCount) {
        double base = switch (tier) {
            case "TerminalFailure" -> 0.9;
            case "Failure" -> 0.72;
            case "Complication" -> 0.58;
            case "MajorSuccess" -> 0.62;
            default -> 0.45;
        };
        return clamp01(base + deltaCount * 0.025);
    }

    private String flagshipLabel(WorldSimState state) {
        QuestNode quest = topQuest(state);
        return quest == null ? "Keep the campaign objective moving" : "Resolve: " + questLabel(quest);
    }

    private String primaryQuestId(WorldSimState state) {
        QuestNode quest = topQuest(state);
        return quest == null ? FLAGSHIP_ID : quest.getId();
    }

    private QuestNode topQuest(WorldSimState state) {
        return state.getQuests().values().stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingDouble(QuestNode::getStoryPressure).reversed()
                        .thenComparing(quest -> quest.getId() == null ? "" : quest.getId()))
                .findFirst()
                .orElse(null);
    }

    private String questLabel(QuestNode quest) {
        return quest.getName() == null || quest.getName().isBlank() ? quest.getId() : quest.getName();
    }

    private double topQuestStoryPressure(WorldSimState state) {
        return state.getQuests().values().stream().mapToDouble(QuestNode::getStoryPressure).max().orElse(0.0);
    }

    private double topPressure(WorldSimState state, String... sources) {
        List<String> sourceList = List.of(sources);
        return state.getPressurePackets().stream()
                .filter(packet -> packet != null && packet.getSource() != null)
                .filter(packet -> sourceList.contains(packet.getSource().name()))
                .mapToDouble(PressurePacket::getMagnitude)
                .max().orElse(0.0);
    }

    private int recentEventTagCount(WorldSimState state, String regex, int limit) {
        String pattern = regex.toLowerCase(Locale.ROOT);
        return (int) state.getEventLedger().stream()
                .skip(Math.max(0, state.getEventLedger().size() - limit))
                .filter(event -> textMatches(event.getType().name() + " " + event.getTags(), pattern))
                .count();
    }

    private boolean textMatches(String text, String regex) {
        return text != null && text.toLowerCase(Locale.ROOT).matches(".*(" + regex + ").*");
    }

    private SimHouse partyHouse(WorldSimState state) {
        String houseId = state.getParty() == null ? null : state.getParty().getPartyHouseId();
        return houseId == null ? null : state.getHouses().get(houseId);
    }

    private double average(double[] values) {
        if (values.length == 0) {
            return 0.0;
        }
        double sum = 0.0;
        for (double value : values) {
            sum += value;
        }
        return sum / values.length;
    }

    private String signedPercent(double value) {
        long rounded = Math.round(value * 100.0);
        return (rounded >= 0 ? "+" : "") + rounded + "%";
    }

    private double round3(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }

    private record ObjectiveDefinition(String id, String label, String description, double weight) {
    }

    private record ObjectiveScore(double progress, double risk) {
    }
}

package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.DeadlineState;
import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.IntrigueSecret;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.PartyAction;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.QuestNode;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.SecretKnowledge;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Weekly decision framework port: scores candidate party actions against current pressure,
 * situations, graph context, and relationships; produces gameplay choices with magnitude
 * breakdowns, significant-event forecasts, and a shallow decision tree for the GM.
 */
@Component
public class DecisionSystem {

    /** Candidate actions with the pressure sources and situation types they address. */
    private static final Map<PartyAction.ActionId, List<String>> ACTION_CONTEXT = buildActionContext();

    public void buildDecisions(WorldSimState state, WeekResult result) {
        GameSettings.Decision decision = state.getGameSettings().getDecision();
        GameSettings.Gameplay gameplay = state.getGameSettings().getGameplay();

        double terminalPressure = result.getTerminalForecasts().stream()
                .mapToDouble(WeekResult.TerminalForecast::getPressure).max().orElse(0.2);
        double difficulty = clamp01Range(
                gameplay.getDifficultyBase()
                        + state.getDifficultyTuning().getCounterweight() * gameplay.getDifficultyScale(),
                gameplay.getDifficultyMin(), gameplay.getDifficultyMax());

        List<WeekResult.GameplayChoice> choices = new ArrayList<>();
        PartyInformationView view = partyVisibleInformation(state);
        for (PartyAction.ActionId actionId : PartyAction.ActionId.values()) {
            double context = contextScore(state, actionId, decision);
            double importance = gameplay.getImportanceBase()
                    + context * gameplay.getImportanceScale();
            double magnitude = Math.min(gameplay.getFinalMagnitudeCap(),
                    importance * difficulty
                            * (1.0 + terminalPressure * gameplay.getTerminalCollapseScale()));
            double risk = riskScore(actionId, decision);
            double reward = clamp01(context * decision.getRewardPullWeight() * 2.0);
            ChoiceSource choiceSource = choiceSourceFor(state, actionId);
            WeekResult.ChoiceVisibility visibility = choiceVisibilityFor(state, actionId, view, choiceSource);
            WeekResult.ChoiceContinuity continuity = continuityFor(state, actionId, choiceSource);
            double score = importance * decision.getGameplayImportanceWeight() * 5.0
                    + context * decision.getContextScoreWeight() * 5.0
                    + reward
                    - Math.min(decision.getRiskPenaltyCap(), risk);
            if (context <= 0.02 && actionId != PartyAction.ActionId.WaitAndObserve) {
                continue;
            }
            // Party-knowledge gate: never offer choices the party has no visible lead for.
            if (!"Direct".equals(visibility.getRevealLevel())
                    && !"InvestigativeLead".equals(visibility.getRevealLevel())) {
                continue;
            }
            Map<String, Double> rewards = new LinkedHashMap<>();
            rewards.put("influence", clamp01(context * 0.4));
            rewards.put("information", clamp01(context * 0.3));
            rewards.put("reputation", clamp01(reward * 0.5));
            choices.add(WeekResult.GameplayChoice.builder()
                    .id("choice." + state.getWeek() + "." + actionId.name())
                    .actionId(actionId.name())
                    .label(labelFor(actionId))
                    .description(descriptionFor(state, actionId))
                    .importanceScore(round3(score))
                    .magnitude(round3(magnitude))
                    .relativeBand(band(magnitude, gameplay))
                    .targetId(choiceSource.targetId())
                    .sourceEventIds(choiceSource.sourceEventIds())
                    .sourcePressurePacketIds(choiceSource.sourcePressurePacketIds())
                    .sourceSituationIds(choiceSource.sourceSituationIds())
                    .continuity(continuity)
                    .visibility(visibility)
                    .domains(domainsFor(actionId))
                    .risks(risk > 0.25 ? List.of("May escalate tensions") : List.of())
                    .opportunities(context > 0.4 ? List.of("Addresses active pressure") : List.of())
                    .rewards(rewards)
                    .build());
        }
        choices.sort(Comparator.comparingDouble((WeekResult.GameplayChoice c) -> -c.getImportanceScore())
                .thenComparing(WeekResult.GameplayChoice::getId));
        result.setGameplayChoices(new ArrayList<>(choices.subList(0, Math.min(8, choices.size()))));

        // Significant-event forecasts from maturing consequences and hot situations.
        List<WeekResult.SignificantEvent> significant = new ArrayList<>();
        state.getDelayedConsequences().stream()
                .filter(c -> c.getStatus() == ai.elthoria.worldsim.model.DelayedConsequence.Status.Pending)
                .filter(c -> c.getVisibility() >= 0.20)
                .sorted(Comparator.comparing(c -> c.getId()))
                .limit(4)
                .forEach(consequence -> significant.add(WeekResult.SignificantEvent.builder()
                        .id("sig." + consequence.getId())
                        .title(consequence.getKind().name())
                        .description("Scheduled consequence maturing (scope "
                                + consequence.getScope() + ")")
                        .status(consequence.getMaturesWeek() <= state.getWeek() + 1 ? "Due" : "Forecast")
                        .weekDue(consequence.getMaturesWeek())
                        .importanceScore(round3(consequence.getMagnitude()))
                        .magnitude(round3(consequence.getMagnitude()
                                * (1.0 + consequence.getEscalationLevel() * 0.3)))
                        .horizon(horizonFor(consequence.getMaturesWeek() - state.getWeek()))
                        .domains(List.of(consequence.getScope().name()))
                        .sourceTags(consequence.getTags())
                        .build()));
        state.getActiveSituations().stream()
                .sorted(Comparator.comparingDouble((CharacterSituation s) -> -s.getIntensity())
                        .thenComparing(CharacterSituation::getId))
                .limit(3)
                .forEach(situation -> significant.add(WeekResult.SignificantEvent.builder()
                        .id("sig." + situation.getId())
                        .title(situation.getTitle())
                        .description(situation.getSummary())
                        .status("Forecast")
                        .weekDue(state.getWeek() + 2)
                        .importanceScore(round3(situation.getIntensity()))
                        .magnitude(round3(situation.getIntensity() * (1.0 + situation.getUrgency())))
                        .horizon("OneMonth")
                        .domains(List.of(situation.getSource().name()))
                        .sourceTags(situation.getSourcePressureTags())
                        .build()));
        result.setSignificantEvents(significant);

        // Shallow decision tree: root -> top 3 choices -> immediate effect + linked forecast.
        WeekResult.DecisionTreeNode root = WeekResult.DecisionTreeNode.builder()
                .id("tree.root." + state.getWeek())
                .kind("Root")
                .label("Week " + (state.getWeek() + 1) + " options")
                .summary("Top weekly options by weighted importance")
                .depth(0)
                .build();
        result.getGameplayChoices().stream().limit(3).forEach(choice -> {
            WeekResult.DecisionTreeNode choiceNode = WeekResult.DecisionTreeNode.builder()
                    .id("tree." + choice.getId())
                    .kind("Choice")
                    .label(choice.getLabel())
                    .summary(choice.getDescription())
                    .actionId(choice.getActionId())
                    .depth(1)
                    .score(choice.getImportanceScore())
                    .magnitude(choice.getMagnitude())
                    .build();
            choiceNode.getChildren().add(WeekResult.DecisionTreeNode.builder()
                    .id(choiceNode.getId() + ".effect")
                    .kind("ImmediateEffect")
                    .label("Immediate effect")
                    .summary(choice.getOpportunities().isEmpty()
                            ? "Small positional gain" : choice.getOpportunities().get(0))
                    .depth(2)
                    .score(choice.getImportanceScore() * 0.6)
                    .build());
            significant.stream().findFirst().ifPresent(event ->
                    choiceNode.getChildren().add(WeekResult.DecisionTreeNode.builder()
                            .id(choiceNode.getId() + ".horizon")
                            .kind("HorizonEvent")
                            .label(event.getTitle())
                            .summary("Interacts with: " + event.getDescription())
                            .depth(2)
                            .score(event.getImportanceScore())
                            .magnitude(event.getMagnitude())
                            .build()));
            root.getChildren().add(choiceNode);
        });
        result.setDecisionTree(root);
    }

    // ------------------------------------------------------------------

    private ChoiceSource choiceSourceFor(WorldSimState state, PartyAction.ActionId actionId) {
        List<String> context = ACTION_CONTEXT.getOrDefault(actionId, List.of());
        PressurePacket pressure = state.getPressurePackets().stream()
                .filter(packet -> packet.getSource() != null && context.contains(packet.getSource().name()))
                .sorted(Comparator.comparingDouble(PressurePacket::getMagnitude).reversed()
                        .thenComparing(packet -> packet.getId() == null ? "" : packet.getId()))
                .findFirst().orElse(null);
        CharacterSituation situation = state.getActiveSituations().stream()
                .filter(item -> context.contains(item.getSource().name()))
                .sorted(Comparator.comparingDouble(CharacterSituation::getIntensity).reversed()
                        .thenComparing(item -> item.getId() == null ? "" : item.getId()))
                .findFirst().orElse(null);
        ObservableIncident incident = state.getActiveIncidents().stream()
                .filter(item -> incidentMatches(item, situation, context))
                .sorted(Comparator.comparingDouble((ObservableIncident item) -> Math.max(item.getSeverity(), item.getUrgency())).reversed()
                        .thenComparing(item -> item.getId() == null ? "" : item.getId()))
                .findFirst().orElse(null);
        String targetId = targetForChoice(state, actionId, pressure, situation, incident);
        return new ChoiceSource(
                targetId,
                incident == null || incident.getId() == null ? List.of() : List.of(incident.getId()),
                pressure == null || pressure.getId() == null ? List.of() : List.of(pressure.getId()),
                situation == null || situation.getId() == null ? List.of() : List.of(situation.getId()));
    }

    private boolean incidentMatches(ObservableIncident incident, CharacterSituation situation, List<String> context) {
        if (situation != null && incident.getSourceSituationId() != null
                && incident.getSourceSituationId().equals(situation.getId())) {
            return true;
        }
        return incident.getSourcePressureTags().stream().anyMatch(context::contains);
    }

    private String targetForChoice(WorldSimState state, PartyAction.ActionId actionId, PressurePacket pressure,
                                   CharacterSituation situation, ObservableIncident incident) {
        return switch (actionId) {
            case TravelToRegion -> firstLocation(state, pressure, situation, incident);
            case PetitionTemple -> firstFactionOfType(state, "temple");
            case CourtAudience -> firstFactionOfType(state, "royal_court", "government");
            case NegotiateAlliance -> firstAffectedFaction(state, pressure, situation);
            case ProtectTarget, SocialVisit, SpendTimeWithNpc, RecruitAlly, ConfrontRival ->
                    firstAffectedAgent(state, pressure, situation, incident);
            case HuntQuestClue -> topQuestId(state);
            default -> null;
        };
    }

    private String firstLocation(WorldSimState state, PressurePacket pressure,
                                 CharacterSituation situation, ObservableIncident incident) {
        if (incident != null && incident.getLocationId() != null) return incident.getLocationId();
        if (situation != null && !situation.getAffectedRegions().isEmpty()) return situation.getAffectedRegions().get(0);
        if (pressure != null && !pressure.getAffectedLocations().isEmpty()) return pressure.getAffectedLocations().get(0);
        return state.getParty() == null ? null : state.getParty().getCurrentRegionId();
    }

    private String firstAffectedAgent(WorldSimState state, PressurePacket pressure,
                                      CharacterSituation situation, ObservableIncident incident) {
        if (incident != null) {
            for (String id : incident.getParticipants()) {
                if (state.getAgents().containsKey(id)) return id;
            }
        }
        if (situation != null) {
            for (String id : situation.getAffectedCharacterIds()) {
                if (state.getAgents().containsKey(id)) return id;
            }
        }
        if (pressure != null) {
            for (String id : pressure.getAffectedAgents()) {
                if (state.getAgents().containsKey(id)) return id;
            }
        }
        return null;
    }

    private String firstAffectedFaction(WorldSimState state, PressurePacket pressure, CharacterSituation situation) {
        if (situation != null) {
            for (String id : situation.getAffectedFactionIds()) {
                if (state.getFactions().containsKey(id)) return id;
            }
        }
        if (pressure != null) {
            for (String id : pressure.getAffectedFactions()) {
                if (state.getFactions().containsKey(id)) return id;
            }
        }
        return null;
    }

    private String firstFactionOfType(WorldSimState state, String... types) {
        List<String> desired = List.of(types);
        return state.sortedFactionIds().stream()
                .filter(id -> desired.contains(state.getFactions().get(id).getType()))
                .findFirst().orElse(null);
    }

    private String topQuestId(WorldSimState state) {
        return state.getQuests().values().stream()
                .filter(quest -> quest.getId() != null)
                .sorted(Comparator.comparingDouble(QuestNode::getStoryPressure).reversed()
                        .thenComparing(QuestNode::getId))
                .map(QuestNode::getId)
                .findFirst().orElse(null);
    }

    private double contextScore(WorldSimState state, PartyAction.ActionId actionId,
                                GameSettings.Decision decision) {
        List<String> context = ACTION_CONTEXT.getOrDefault(actionId, List.of());
        double pressure = 0.0;
        for (PressurePacket packet : state.getPressurePackets()) {
            if (context.contains(packet.getSource().name())) {
                pressure = Math.max(pressure, packet.getMagnitude());
            }
        }
        pressure = Math.min(decision.getPressureContextCap() * 4, pressure);
        double situations = 0.0;
        for (CharacterSituation situation : state.getActiveSituations()) {
            if (context.contains(situation.getSource().name())) {
                situations = Math.max(situations, situation.getIntensity());
            }
        }
        situations = Math.min(decision.getIncidentContextCap() * 3, situations);
        // Only information that actually reached the party contributes choice context
        // (otome propagation-coverage pass: no omniscient graph bleed into the choice list).
        double graph = 0.0;
        if (state.getGraphSnapshot() != null) {
            String partyAgentId = state.getParty() == null ? null : state.getParty().getPartyAgentId();
            long partyTargeted = partyAgentId == null ? 0
                    : state.getGraphSnapshot().getInformationUpdates().stream()
                    .filter(info -> partyAgentId.equals(info.getTargetAgentId()))
                    .count();
            graph = Math.min(decision.getGraphContextCap(), partyTargeted * 0.03);
        }
        double questStory = questStoryContextScore(state, actionId);
        double base = actionId == PartyAction.ActionId.WaitAndObserve ? 0.1 : 0.15;
        return clamp01(base + pressure * decision.getPressureContextWeight() * 4
                + situations * decision.getIncidentContextWeight() * 3
                + graph * decision.getGraphContextWeight() * 3
                + questStory * decision.getGraphContextWeight() * 3);
    }

    private double questStoryContextScore(WorldSimState state, PartyAction.ActionId actionId) {
        if (actionId != PartyAction.ActionId.HuntQuestClue
                && actionId != PartyAction.ActionId.InvestigateRumor
                && actionId != PartyAction.ActionId.GatherInformation) {
            return 0.0;
        }
        return state.getQuests().values().stream()
                .mapToDouble(QuestNode::getStoryPressure)
                .max()
                .orElse(0.0);
    }

    private double riskScore(PartyAction.ActionId actionId, GameSettings.Decision decision) {
        return switch (actionId) {
            case ConfrontRival, SpreadRumor, BribeOfficial -> decision.getRiskTagWeight() * 5;
            case TradeVenture, HuntQuestClue, InvestigateRumor -> decision.getRiskTagWeight() * 2;
            default -> 0.02;
        };
    }

    private static Map<PartyAction.ActionId, List<String>> buildActionContext() {
        Map<PartyAction.ActionId, List<String>> map = new LinkedHashMap<>();
        map.put(PartyAction.ActionId.GatherInformation, List.of("rumor", "scheme", "corruption", "court_scandal"));
        map.put(PartyAction.ActionId.InvestigateRumor, List.of("rumor", "court_scandal", "romantic_scandal"));
        map.put(PartyAction.ActionId.SuppressRumor, List.of("rumor", "court_scandal"));
        map.put(PartyAction.ActionId.SpreadRumor, List.of("scheme", "rumor"));
        map.put(PartyAction.ActionId.AidCommoners, List.of("famine", "uprising", "refugees"));
        map.put(PartyAction.ActionId.FundRelief, List.of("famine", "refugees"));
        map.put(PartyAction.ActionId.PayDownDebt, List.of("debt", "family_debt"));
        map.put(PartyAction.ActionId.ManageAssets, List.of("debt", "family_debt"));
        map.put(PartyAction.ActionId.TradeVenture, List.of("trade_blockade", "debt"));
        map.put(PartyAction.ActionId.ProtectTarget, List.of("assassination_threat", "deadline", "scheme"));
        map.put(PartyAction.ActionId.FortifyBase, List.of("war", "uprising", "collapse"));
        map.put(PartyAction.ActionId.PetitionTemple, List.of("temple", "temple_crisis"));
        map.put(PartyAction.ActionId.CourtAudience, List.of("succession", "collapse", "court_scandal"));
        map.put(PartyAction.ActionId.NegotiateAlliance, List.of("war", "succession", "scheme"));
        map.put(PartyAction.ActionId.ConfrontRival, List.of("scheme", "court_scandal"));
        map.put(PartyAction.ActionId.RecruitAlly, List.of("scheme", "relationship"));
        map.put(PartyAction.ActionId.HuntQuestClue, List.of("rumor", "deadline"));
        map.put(PartyAction.ActionId.BribeOfficial, List.of("corruption"));
        map.put(PartyAction.ActionId.TravelToRegion, List.of("war", "famine", "uprising"));
        map.put(PartyAction.ActionId.SocialVisit, List.of("relationship", "romantic_scandal"));
        map.put(PartyAction.ActionId.SpendTimeWithNpc, List.of("relationship"));
        map.put(PartyAction.ActionId.HostGathering, List.of("relationship", "court_scandal"));
        map.put(PartyAction.ActionId.StudyOrTrain, List.of());
        map.put(PartyAction.ActionId.RestAndRecover, List.of());
        map.put(PartyAction.ActionId.WaitAndObserve, List.of());
        return map;
    }

    private String labelFor(PartyAction.ActionId actionId) {
        StringBuilder sb = new StringBuilder();
        for (char c : actionId.name().toCharArray()) {
            if (Character.isUpperCase(c) && sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(c);
        }
        return sb.toString();
    }

    private String descriptionFor(WorldSimState state, PartyAction.ActionId actionId) {
        return switch (actionId) {
            case GatherInformation -> "Work contacts and listen for what moves beneath the surface.";
            case AidCommoners, FundRelief -> "Ease the commons' burden and earn goodwill.";
            case PayDownDebt -> "Reduce the base's debt exposure before creditors circle.";
            case ProtectTarget -> "Put shields around someone the world is closing in on.";
            case CourtAudience -> "Press the party's standing at court while thrones wobble.";
            case ConfrontRival -> "Force the issue with a rival - loudly.";
            case HuntQuestClue -> topQuestStoryBeat(state) == null
                    ? "Chase the thread of the party's quest."
                    : "Chase the clue now moving through the world: " + topQuestStoryBeat(state);
            default -> "A measured use of the week.";
        };
    }

    private String topQuestStoryBeat(WorldSimState state) {
        return state.getQuests().values().stream()
                .filter(quest -> quest.getCurrentStoryBeat() != null && !quest.getCurrentStoryBeat().isBlank())
                .sorted(Comparator.comparingDouble(QuestNode::getStoryPressure).reversed()
                        .thenComparing(quest -> quest.getId() == null ? "" : quest.getId()))
                .map(QuestNode::getCurrentStoryBeat)
                .findFirst()
                .orElse(null);
    }

    private List<String> domainsFor(PartyAction.ActionId actionId) {
        return switch (actionId) {
            case AidCommoners, FundRelief, TradeVenture, ManageAssets, PayDownDebt ->
                    List.of("Economy", "Settlement");
            case GatherInformation, InvestigateRumor, SpreadRumor, SuppressRumor, HuntQuestClue ->
                    List.of("InformationIntrigue");
            case CourtAudience, NegotiateAlliance, PetitionTemple ->
                    List.of("CourtPolitics");
            case ProtectTarget, ConfrontRival, FortifyBase ->
                    List.of("MilitaryWar", "Relationships");
            default -> List.of("Relationships");
        };
    }

    private String band(double magnitude, GameSettings.Gameplay gameplay) {
        if (magnitude >= gameplay.getMajorEventThreshold()) {
            return "Major";
        }
        if (magnitude >= 1.2) {
            return "Significant";
        }
        if (magnitude >= 0.9) {
            return "Notable";
        }
        if (magnitude >= 0.6) {
            return "Local";
        }
        return "Background";
    }

    private String horizonFor(int weeks) {
        if (weeks <= 4) {
            return "OneMonth";
        }
        if (weeks <= 13) {
            return "ThreeMonths";
        }
        if (weeks <= 26) {
            return "SixMonths";
        }
        return "OneYear";
    }

    private double clamp01Range(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private double round3(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }

    private record ChoiceSource(
            String targetId,
            List<String> sourceEventIds,
            List<String> sourcePressurePacketIds,
            List<String> sourceSituationIds) {
    }

    // ------------------------------------------------------------------
    // Party-knowledge gating, ported from the otome sim's propagation-coverage pass
    // (playerVisibleInformationSummary / gameplayActionVisibility / choice continuity).
    // Choices are generated from what the PARTY has actually seen, not from raw state.
    // ------------------------------------------------------------------

    /** Actions the party can always take without any information lead. */
    private static final Set<PartyAction.ActionId> SAFE_ALWAYS_ACTIONS = EnumSet.of(
            PartyAction.ActionId.WaitAndObserve, PartyAction.ActionId.GatherInformation,
            PartyAction.ActionId.RestAndRecover, PartyAction.ActionId.StudyOrTrain,
            PartyAction.ActionId.ManageAssets);

    /** Investigation actions offered as leads while the party only suspects something. */
    private static final Set<PartyAction.ActionId> INFORMATION_LEAD_ACTIONS = EnumSet.of(
            PartyAction.ActionId.InvestigateRumor, PartyAction.ActionId.HuntQuestClue);

    /** Actions that need concrete party-visible evidence before they can be offered. */
    private static final Set<PartyAction.ActionId> DIRECT_EVIDENCE_ACTIONS = EnumSet.of(
            PartyAction.ActionId.SuppressRumor, PartyAction.ActionId.SpreadRumor,
            PartyAction.ActionId.ConfrontRival, PartyAction.ActionId.BribeOfficial,
            PartyAction.ActionId.ProtectTarget);

    record InfoSignal(String label, double score, List<String> tags, String text) {
    }

    record PartyInformationView(List<InfoSignal> signals, List<String> evidenceLabels,
                                int visibleRumorCount, int visibleSecretCount,
                                boolean hasRumorLead, boolean hasSecretLead,
                                boolean hasCorruptionLead, boolean hasDangerLead,
                                boolean hasSchemeLead, boolean hasQuestLead,
                                double maxInformationScore, String visibleText) {
    }

    /** Everything the party can currently see, as scored signals plus derived lead flags. */
    static PartyInformationView partyVisibleInformation(WorldSimState state) {
        String partyAgentId = state.getParty() == null ? null : state.getParty().getPartyAgentId();
        List<InfoSignal> signals = new ArrayList<>();
        List<String> evidenceLabels = new ArrayList<>();
        StringBuilder textParts = new StringBuilder();
        Set<String> rumorIds = new TreeSet<>();
        Set<String> secretIds = new TreeSet<>();

        state.getActiveIncidents().stream()
                .sorted(Comparator.comparing(item -> item.getId() == null ? "" : item.getId()))
                .forEach(incident -> {
                    if (incident.getPresentationMode() == ObservableIncident.PresentationMode.Hidden) {
                        return;
                    }
                    addSignal(signals, evidenceLabels, textParts, incident.getType(),
                            Math.max(incident.getVisibility(), presentationModeScore(incident.getPresentationMode())),
                            incident.getSourcePressureTags(),
                            joinInfoText(incident.getId(), incident.getLocationId(),
                                    incident.getSourceSituationId(), incident.getType()));
                });
        state.getActiveSituations().stream()
                .sorted(Comparator.comparing(item -> item.getId() == null ? "" : item.getId()))
                .forEach(situation -> addSignal(signals, evidenceLabels, textParts,
                        situation.getTitle() != null ? situation.getTitle()
                                : situation.getSource() == null ? "situation" : situation.getSource().name(),
                        situation.getVisibility(), situation.getSourcePressureTags(),
                        joinInfoText(situation.getId(),
                                situation.getSource() == null ? null : situation.getSource().name(),
                                situation.getTitle(), situation.getSummary())));
        state.getPressurePackets().stream()
                .sorted(Comparator.comparing(item -> item.getId() == null ? "" : item.getId()))
                .forEach(packet -> addSignal(signals, evidenceLabels, textParts,
                        packet.getSource() == null ? "pressure" : packet.getSource().name(),
                        packet.getVisibility(), packet.getTags(),
                        joinInfoText(packet.getId(),
                                packet.getSource() == null ? null : packet.getSource().name())));
        for (DeadlineState deadline : state.getActiveDeadlines().stream()
                .sorted(Comparator.comparing(item -> item.getId() == null ? "" : item.getId())).toList()) {
            addSignal(signals, evidenceLabels, textParts, "deadline warning",
                    deadline.getVisibility(), deadline.getTags(),
                    joinInfoText(deadline.getId(), deadline.getTargetId(), "deadline"));
        }
        state.getQuests().values().stream()
                .filter(quest -> quest.getCurrentStoryBeat() != null && !quest.getCurrentStoryBeat().isBlank())
                .sorted(Comparator.comparing(quest -> quest.getId() == null ? "" : quest.getId()))
                .forEach(quest -> addSignal(signals, evidenceLabels, textParts,
                        quest.getCurrentStoryBeat(),
                        Math.max(0.4, quest.getStoryPressure()), List.of("quest", "clue"),
                        joinInfoText(quest.getId(), "quest clue", quest.getCurrentStoryBeat())));

        if (partyAgentId != null) {
            Map<String, RumorBelief> beliefs = state.getRumorBeliefs()
                    .getOrDefault(partyAgentId, Map.of());
            for (String rumorId : new TreeSet<>(beliefs.keySet())) {
                RumorBelief belief = beliefs.get(rumorId);
                if (belief == null || !belief.isHeard()) {
                    continue;
                }
                rumorIds.add(rumorId);
                Rumor rumor = state.getRumors().get(rumorId);
                addSignal(signals, evidenceLabels, textParts, "rumor heard",
                        Math.max(0.34, Math.max(belief.getBelief(), belief.getCertainty())),
                        rumor == null ? List.of("rumor")
                                : List.of("rumor", rumor.getClaimType().name()),
                        rumor == null ? "rumor"
                                : joinInfoText(rumor.getClaimType().name(), "rumor", rumor.getSummary()));
            }
            GraphSnapshot snapshot = state.getGraphSnapshot();
            if (snapshot != null) {
                Map<String, GraphSnapshot.Influence> graphSignals = new LinkedHashMap<>();
                for (GraphSnapshot.Influence influence : snapshot.getInformationUpdates()) {
                    graphSignals.putIfAbsent(influence.getId(), influence);
                }
                for (GraphSnapshot.Influence influence : snapshot.getSecretUpdates()) {
                    graphSignals.putIfAbsent(influence.getId(), influence);
                }
                for (GraphSnapshot.Influence influence : snapshot.getInfluenceResults()) {
                    graphSignals.putIfAbsent(influence.getId(), influence);
                }
                for (String influenceId : new TreeSet<>(graphSignals.keySet())) {
                    GraphSnapshot.Influence result = graphSignals.get(influenceId);
                    if (!partyAgentId.equals(result.getTargetAgentId())) {
                        continue;
                    }
                    double score = Math.max(result.getKnowledge(), result.getAffectedness());
                    if (score < 0.32) {
                        continue;
                    }
                    if (result.getRumorId() != null) {
                        rumorIds.add(result.getRumorId());
                    }
                    if (result.getSecretId() != null) {
                        secretIds.add(result.getSecretId());
                    }
                    addSignal(signals, evidenceLabels, textParts,
                            result.getSecretId() != null ? "secret trace"
                                    : result.getRumorId() != null ? "rumor path" : "information trace",
                            score, result.getTags(),
                            joinInfoText(result.getInformationKind(),
                                    result.getRumorId() != null ? "rumor" : null,
                                    result.getSecretId() != null ? "secret" : null));
                }
            }
            for (String secretId : state.sortedSecretIds()) {
                IntrigueSecret secret = state.getIntrigueSecrets().get(secretId);
                boolean holder = secret.getHolderIds().contains(partyAgentId);
                SecretKnowledge knowledge = secret.getKnownBy().get(partyAgentId);
                double score = holder ? 1.0
                        : knowledge == null ? 0.0
                        : Math.max(knowledge.getOpinion().expectation(), knowledge.getSuspicion());
                if (score < 0.32) {
                    continue;
                }
                secretIds.add(secretId);
                boolean revealed = score >= 0.62;
                List<String> tags = new ArrayList<>();
                tags.add("secret");
                tags.addAll(secret.getTags());
                addSignal(signals, evidenceLabels, textParts,
                        revealed && secret.getTitle() != null ? secret.getTitle() : "secret trace",
                        score, tags,
                        revealed ? joinInfoText(secret.getTitle(), String.join(" ", secret.getTags()))
                                : joinInfoText("secret", String.join(" ", secret.getTags())));
            }
        }

        String visibleText = normalizeInfoText(textParts.toString());
        double maxScore = signals.stream().mapToDouble(InfoSignal::score).max().orElse(0.0);
        boolean hasRumorLead = !rumorIds.isEmpty()
                || infoTextMatches(visibleText, "rumor|gossip|scandal|whisper");
        boolean hasSecretLead = !secretIds.isEmpty()
                || infoTextMatches(visibleText, "secret|intrigue|blackmail|hidden hand");
        return new PartyInformationView(
                List.copyOf(signals),
                List.copyOf(new LinkedHashSet<>(evidenceLabels)),
                rumorIds.size(), secretIds.size(),
                hasRumorLead, hasSecretLead,
                infoTextMatches(visibleText,
                        "corrupt|briber|bribe|embezzle|smuggl|contraband|patronage capture|official corruption"),
                infoTextMatches(visibleText,
                        "assassin|threat|ambush|poison|danger|protect|escort|kidnap|attack"),
                infoTextMatches(visibleText, "scheme|plot|rival|sabotage|betray|feud|treason"),
                infoTextMatches(visibleText, "quest|clue|deadline"),
                maxScore, visibleText);
    }

    private static void addSignal(List<InfoSignal> signals, List<String> evidenceLabels,
                                  StringBuilder textParts, String label, double rawScore,
                                  List<String> tags, String text) {
        double score = clamp01(rawScore);
        if (score < 0.32) {
            return;
        }
        List<String> safeTags = tags == null ? List.of() : List.copyOf(tags);
        if (label != null && !label.isBlank()) {
            evidenceLabels.add(label);
        }
        signals.add(new InfoSignal(label, score, safeTags, text == null ? "" : text));
        textParts.append(' ').append(text == null ? "" : text);
        for (String tag : safeTags) {
            textParts.append(' ').append(tag);
        }
        if (label != null) {
            textParts.append(' ').append(label);
        }
    }

    /** How visible an incident's presentation mode makes it to onlookers. */
    private static double presentationModeScore(ObservableIncident.PresentationMode mode) {
        if (mode == null) {
            return 0.0;
        }
        return switch (mode) {
            case Direct -> 0.92;
            case Report -> 0.64;
            case SecondhandRumor -> 0.48;
            case Trace -> 0.36;
            case DistantTrace -> 0.22;
            case Hidden -> 0.0;
        };
    }

    private static String presentationModeForScore(double score) {
        if (score >= 0.92) {
            return ObservableIncident.PresentationMode.Direct.name();
        }
        if (score >= 0.64) {
            return ObservableIncident.PresentationMode.Report.name();
        }
        if (score >= 0.48) {
            return ObservableIncident.PresentationMode.SecondhandRumor.name();
        }
        if (score >= 0.36) {
            return ObservableIncident.PresentationMode.Trace.name();
        }
        if (score >= 0.22) {
            return ObservableIncident.PresentationMode.DistantTrace.name();
        }
        return ObservableIncident.PresentationMode.Hidden.name();
    }

    /** What the party is allowed to know about offering this action this week. */
    WeekResult.ChoiceVisibility choiceVisibilityFor(WorldSimState state, PartyAction.ActionId actionId,
                                                    PartyInformationView view, ChoiceSource source) {
        boolean safeAlways = SAFE_ALWAYS_ACTIONS.contains(actionId);
        boolean gated = INFORMATION_LEAD_ACTIONS.contains(actionId)
                || DIRECT_EVIDENCE_ACTIONS.contains(actionId);
        List<InfoSignal> matching = matchingSignalsFor(actionId, view);
        double matchingLeadScore = matching.stream().mapToDouble(InfoSignal::score).max().orElse(0.0);
        double sourceScore = sourceVisibilityScore(state, source);
        double leadScore = gated && !matching.isEmpty() ? Math.max(matchingLeadScore, 0.34) : 0.0;
        // Non-gated actions are common-knowledge activities the party can always attempt.
        double base = safeAlways ? 0.78 : gated ? 0.0 : 0.66;
        double score = clamp01(Math.max(base, Math.max(sourceScore, leadScore)));

        String playerKnowledge;
        if (safeAlways || score >= 0.62) {
            playerKnowledge = "Known";
        } else if (score >= 0.32) {
            playerKnowledge = "Suspected";
        } else if (gated) {
            playerKnowledge = "SpoilerLocked";
        } else {
            playerKnowledge = "Unknown";
        }
        String revealLevel;
        if (safeAlways || "Known".equals(playerKnowledge)) {
            revealLevel = "Direct";
        } else if ("Suspected".equals(playerKnowledge)) {
            revealLevel = INFORMATION_LEAD_ACTIONS.contains(actionId) ? "InvestigativeLead"
                    : gated ? "DebugOnly" : "Direct";
        } else if ("SpoilerLocked".equals(playerKnowledge)) {
            revealLevel = "Hidden";
        } else {
            revealLevel = "DebugOnly";
        }

        List<String> reasonTags = new ArrayList<>();
        if (safeAlways) {
            reasonTags.add("visibility.safe_always");
        }
        if (sourceScore > 0) {
            reasonTags.add("visibility.source_linked");
        }
        if (leadScore > 0) {
            reasonTags.add("visibility.player_information_lead");
        }
        if (!matching.isEmpty()) {
            reasonTags.add("visibility.action_matching_lead");
        }

        List<String> labels = new ArrayList<>();
        if ("Known".equals(playerKnowledge)) {
            List<String> pool = matching.isEmpty()
                    ? view.evidenceLabels()
                    : matching.stream().map(InfoSignal::label).filter(label -> label != null && !label.isBlank()).toList();
            labels.addAll(new LinkedHashSet<>(pool).stream().limit(4).toList());
        } else if ("Suspected".equals(playerKnowledge)) {
            labels.addAll(new LinkedHashSet<>(matching.stream()
                    .map(InfoSignal::label)
                    .filter(label -> label != null && !label.isBlank())
                    .map(label -> label.toLowerCase(Locale.ROOT).contains("secret") ? "a secret trace" : label)
                    .toList()).stream().limit(3).toList());
        }

        return WeekResult.ChoiceVisibility.builder()
                .playerKnowledge(playerKnowledge)
                .revealLevel(revealLevel)
                .presentationMode(presentationModeForScore(score))
                .score(round3(score))
                .reasonTags(reasonTags)
                .evidenceLabels(labels)
                .build();
    }

    private List<InfoSignal> matchingSignalsFor(PartyAction.ActionId actionId, PartyInformationView view) {
        if (!INFORMATION_LEAD_ACTIONS.contains(actionId) && !DIRECT_EVIDENCE_ACTIONS.contains(actionId)) {
            return List.of();
        }
        Pattern pattern = leadPatternFor(actionId);
        return view.signals().stream()
                .filter(signal -> pattern.matcher(normalizeInfoText(
                        joinInfoText(signal.label(), signal.text(), String.join(" ", signal.tags())))).find())
                .toList();
    }

    private static Pattern leadPatternFor(PartyAction.ActionId actionId) {
        String regex = switch (actionId) {
            case InvestigateRumor -> "rumor|gossip|scandal|whisper";
            case HuntQuestClue -> "quest|clue|deadline|beat";
            case SuppressRumor, SpreadRumor -> "rumor|gossip|scandal";
            case BribeOfficial -> "corrupt|briber|bribe|official|embezzle";
            case ConfrontRival -> "scheme|plot|rival|sabotage|betray|feud";
            case ProtectTarget -> "assassin|threat|ambush|poison|danger|protect|escort";
            default -> "evidence|clue|secret|record|witness|proof|suspect";
        };
        return Pattern.compile(regex);
    }

    /** Peak visibility over the concrete sources this choice was generated from. */
    private double sourceVisibilityScore(WorldSimState state, ChoiceSource source) {
        double score = 0.0;
        for (ObservableIncident incident : state.getActiveIncidents()) {
            if (source.sourceEventIds().contains(incident.getId())
                    && incident.getPresentationMode() != ObservableIncident.PresentationMode.Hidden) {
                score = Math.max(score, Math.max(incident.getVisibility(),
                        presentationModeScore(incident.getPresentationMode())));
            }
        }
        for (CharacterSituation situation : state.getActiveSituations()) {
            if (source.sourceSituationIds().contains(situation.getId())) {
                score = Math.max(score, situation.getVisibility());
            }
        }
        for (PressurePacket packet : state.getPressurePackets()) {
            if (source.sourcePressurePacketIds().contains(packet.getId())) {
                score = Math.max(score, packet.getVisibility());
            }
        }
        return clamp01(score);
    }

    /** Why this choice follows from its sources, and how well the action fits them. */
    WeekResult.ChoiceContinuity continuityFor(WorldSimState state, PartyAction.ActionId actionId,
                                              ChoiceSource source) {
        boolean hasPacket = !source.sourcePressurePacketIds().isEmpty();
        List<String> packetTags = new ArrayList<>();
        for (PressurePacket packet : state.getPressurePackets()) {
            if (!source.sourcePressurePacketIds().contains(packet.getId())) {
                continue;
            }
            if (packet.getSource() != null) {
                packetTags.add(normalizeContinuityTag(packet.getSource().name()));
            }
            for (String tag : packet.getTags()) {
                packetTags.add(normalizeContinuityTag(tag));
            }
        }

        if (!source.sourceEventIds().isEmpty()) {
            ObservableIncident incident = state.getActiveIncidents().stream()
                    .filter(item -> source.sourceEventIds().contains(item.getId()))
                    .findFirst().orElse(null);
            LinkedHashSet<String> tags = new LinkedHashSet<>();
            if (incident != null) {
                tags.addAll(continuityTokensFor(incident.getType()));
                for (String tag : incident.getSourcePressureTags()) {
                    tags.addAll(continuityTokensFor(tag));
                }
            }
            tags.addAll(packetTags);
            List<String> reasons = new ArrayList<>(List.of("continuity.incident_source"));
            if (hasPacket) {
                reasons.add("continuity.pressure_source");
            }
            return WeekResult.ChoiceContinuity.builder()
                    .source("Incident").score(1.0)
                    .reasonTags(reasons)
                    .sourceTags(new ArrayList<>(tags))
                    .build();
        }
        if (!source.sourceSituationIds().isEmpty()) {
            CharacterSituation situation = state.getActiveSituations().stream()
                    .filter(item -> source.sourceSituationIds().contains(item.getId()))
                    .findFirst().orElse(null);
            if (situation != null) {
                ContinuityFit fit = actionSituationContinuityFit(actionId, situation);
                LinkedHashSet<String> tags = new LinkedHashSet<>(fit.sourceTags());
                tags.addAll(packetTags);
                List<String> reasons = new ArrayList<>(fit.reasonTags());
                if (hasPacket) {
                    reasons.add("continuity.pressure_source");
                }
                return WeekResult.ChoiceContinuity.builder()
                        .source("Situation")
                        .score(round3(clamp01(fit.score() + (hasPacket ? 0.08 : 0.0))))
                        .reasonTags(reasons)
                        .sourceTags(new ArrayList<>(tags))
                        .build();
            }
        }
        if (hasPacket) {
            return WeekResult.ChoiceContinuity.builder()
                    .source("PressurePacket").score(0.08)
                    .reasonTags(new ArrayList<>(List.of("continuity.pressure_source")))
                    .sourceTags(new ArrayList<>(new LinkedHashSet<>(packetTags)))
                    .build();
        }
        return WeekResult.ChoiceContinuity.builder()
                .source("General").score(0.0)
                .reasonTags(new ArrayList<>(List.of("continuity.no_specific_source")))
                .sourceTags(new ArrayList<>(actionContinuityTokens(actionId)))
                .build();
    }

    private record ContinuityFit(double score, List<String> reasonTags, List<String> sourceTags) {
    }

    /** Token/domain overlap between an action and the situation it would answer. */
    private ContinuityFit actionSituationContinuityFit(PartyAction.ActionId actionId,
                                                       CharacterSituation situation) {
        List<String> actionTags = actionContinuityTokens(actionId);
        LinkedHashSet<String> sourceTags = new LinkedHashSet<>();
        if (situation.getSource() != null) {
            sourceTags.addAll(continuityTokensFor(situation.getSource().name()));
        }
        if (situation.getTitle() != null) {
            sourceTags.addAll(continuityTokensFor(situation.getTitle()));
        }
        if (situation.getSummary() != null) {
            sourceTags.addAll(continuityTokensFor(situation.getSummary()));
        }
        for (String tag : situation.getSourcePressureTags()) {
            sourceTags.addAll(continuityTokensFor(tag));
        }
        long overlap = actionTags.stream().filter(sourceTags::contains).count();
        List<String> actionDomains = domainsFor(actionId);
        List<String> situationDomains = situationDomains(situation);
        long domainOverlap = actionDomains.stream().filter(situationDomains::contains).count();
        double score = clamp01(0.24
                + Math.min(0.42, overlap * 0.10)
                + Math.min(0.22, domainOverlap * 0.11)
                + Math.max(situation.getVisibility(),
                Math.max(situation.getIntensity(), situation.getUrgency())) * 0.08);
        List<String> reasons = new ArrayList<>();
        reasons.add("continuity.situation_affordance");
        if (overlap > 0) {
            reasons.add("continuity.tag_fit");
        }
        if (domainOverlap > 0) {
            reasons.add("continuity.domain_fit");
        }
        return new ContinuityFit(score, reasons, new ArrayList<>(sourceTags));
    }

    /** Gameplay domains implied by a situation's source, mirroring domainsFor(actionId). */
    private List<String> situationDomains(CharacterSituation situation) {
        String source = situation.getSource() == null ? ""
                : situation.getSource().name().toLowerCase(Locale.ROOT);
        List<String> domains = new ArrayList<>();
        if (infoTextMatches(source, "rumor|scandal|scheme|corruption")) {
            domains.add("InformationIntrigue");
        }
        if (infoTextMatches(source, "debt|trade|famine")) {
            domains.add("Economy");
        }
        if (infoTextMatches(source, "famine|refugees|trade|uprising")) {
            domains.add("Settlement");
        }
        if (infoTextMatches(source, "war|assassination|collapse")) {
            domains.add("MilitaryWar");
        }
        if (infoTextMatches(source, "succession|court|temple|collapse|corruption")) {
            domains.add("CourtPolitics");
        }
        if (infoTextMatches(source, "relationship|romantic")) {
            domains.add("Relationships");
        }
        return domains;
    }

    private List<String> actionContinuityTokens(PartyAction.ActionId actionId) {
        LinkedHashSet<String> tokens = new LinkedHashSet<>(continuityTokensFor(actionId.name()));
        for (String tag : ACTION_CONTEXT.getOrDefault(actionId, List.of())) {
            tokens.addAll(continuityTokensFor(tag));
        }
        for (String domain : domainsFor(actionId)) {
            tokens.addAll(continuityTokensFor(domain));
        }
        return new ArrayList<>(tokens);
    }

    private static List<String> continuityTokensFor(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        LinkedHashSet<String> tokens = new LinkedHashSet<>();
        String whole = normalizeContinuityTag(value);
        if (!whole.isEmpty()) {
            tokens.add(whole);
        }
        for (String part : value.replaceAll("([a-z0-9])([A-Z])", "$1 $2").split("[^A-Za-z0-9]+")) {
            String token = normalizeContinuityTag(part);
            if (token.length() > 2) {
                tokens.add(token);
            }
        }
        return new ArrayList<>(tokens);
    }

    private static String normalizeContinuityTag(String value) {
        return String.valueOf(value)
                .replaceAll("([a-z0-9])([A-Z])", "$1_$2")
                .replaceAll("[^a-zA-Z0-9]+", "_")
                .replaceAll("^_+|_+$", "")
                .toLowerCase(Locale.ROOT);
    }

    private static String joinInfoText(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part != null && !part.isBlank()) {
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                sb.append(part);
            }
        }
        return sb.toString();
    }

    private static String normalizeInfoText(String value) {
        return String.valueOf(value)
                .replaceAll("([a-z0-9])([A-Z])", "$1 $2")
                .replaceAll("[._\\-]+", " ")
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }

    private static boolean infoTextMatches(String text, String regex) {
        return Pattern.compile(regex).matcher(text).find();
    }
}

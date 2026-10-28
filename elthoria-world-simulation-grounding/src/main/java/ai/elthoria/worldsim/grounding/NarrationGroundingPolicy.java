package ai.elthoria.worldsim.grounding;

import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.AgentStatus;
import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.QuestNode;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * High-precision, low-recall narration grounding over a simulation snapshot and neutral campaign
 * entity snapshots. The policy is stateless and has no persistence, transport, or host dependency.
 */
public final class NarrationGroundingPolicy {

    private static final int MAX_ISSUES = 8;
    private static final int MAX_MENTIONS = 20;
    private static final int MIN_NAME_LENGTH = 3;
    private static final int MIN_TOKEN_LENGTH = 4;

    private static final Set<String> TERMINAL_THREAD_STATUSES = Set.of(
            "resolved", "closed", "completed", "failed", "abandoned", "done");

    private static final Pattern FRIENDLY_CUES = Pattern.compile(
            "\\b(ally|allies|friend|friends|friendship|trusts|trusted|loyal)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern HOSTILE_CUES = Pattern.compile(
            "\\b(enemy|enemies|foe|foes|hates|hated|despises|rival|rivals)\\b",
            Pattern.CASE_INSENSITIVE);

    /**
     * Validate one narration. A non-null state is authoritative over campaign snapshots with the
     * same normalized name.
     */
    public NarrationGroundingReport validate(
            WorldSimState state,
            Long simulationId,
            String narration,
            List<GroundingEntitySnapshot> campaignEntities) {
        if (narration == null || narration.isBlank()) {
            return NarrationGroundingReport.empty();
        }

        List<GroundingIssue> issues = new ArrayList<>();
        List<String> mentions = new ArrayList<>();
        Set<String> simNames = new HashSet<>();

        if (state != null) {
            simChecks(state, narration, issues, mentions, simNames);
        }
        campaignChecks(
                narration,
                simNames,
                issues,
                mentions,
                campaignEntities == null ? List.of() : campaignEntities);

        return new NarrationGroundingReport(
                state != null,
                state == null ? null : simulationId,
                state == null ? null : state.getWeek(),
                issues,
                mentions);
    }

    private void simChecks(
            WorldSimState state,
            String narration,
            List<GroundingIssue> issues,
            List<String> mentions,
            Set<String> simNames) {
        List<String> namesInScope = new ArrayList<>();
        state.getAgents().values().forEach(agent -> namesInScope.add(agent.getName()));
        state.getRegions().values().forEach(region -> namesInScope.add(region.getName()));
        state.getSettlements().values().forEach(settlement -> namesInScope.add(settlement.getName()));
        MentionMatcher matcher = new MentionMatcher(narration, namesInScope);

        Set<String> mentionedAgentIds = new HashSet<>();
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null || agent.getName() == null
                    || agent.getName().trim().length() < MIN_NAME_LENGTH) {
                continue;
            }
            simNames.add(agent.getName().trim().toLowerCase(Locale.ROOT));
            if (agent.getRole() == AgentRole.PARTY || !matcher.mentions(agent.getName())) {
                continue;
            }
            mentionedAgentIds.add(agentId);
            addMention(mentions, agent.getName());
            if (agent.getStatus() == AgentStatus.DEAD) {
                addIssue(issues, agentId, agent.getName(), "agent", "contradiction",
                        agent.getName() + " is DEAD in the world simulation. They cannot appear "
                                + "alive or act; treat any mention as memory, legacy, or remains.");
            } else if (agent.getStatus() == AgentStatus.MISSING) {
                addIssue(issues, agentId, agent.getName(), "agent", "caution",
                        agent.getName() + " is MISSING in the world simulation. They can only "
                                + "appear if the story explains their reappearance (consider a "
                                + "fate_check).");
            } else if (agent.getStatus() == AgentStatus.DEPARTED) {
                addIssue(issues, agentId, agent.getName(), "agent", "caution",
                        agent.getName() + " has DEPARTED the region per the world simulation. "
                                + "They should not be casually present.");
            }
        }

        for (String regionId : state.sortedRegionIds()) {
            SimRegion region = state.getRegions().get(regionId);
            if (region == null || region.getName() == null
                    || region.getName().trim().length() < MIN_NAME_LENGTH) {
                continue;
            }
            simNames.add(region.getName().trim().toLowerCase(Locale.ROOT));
            if (!matcher.mentions(region.getName())) {
                continue;
            }
            addMention(mentions, region.getName());
            if (region.getDevastation() > 0.7) {
                addIssue(issues, regionId, region.getName(), "region", "caution",
                        region.getName() + " is heavily devastated ("
                                + Math.round(region.getDevastation() * 100)
                                + "%) in the world simulation — depict ruin, refugees, and "
                                + "scarcity, not normalcy.");
            }
        }

        for (String settlementId : state.sortedSettlementIds()) {
            SimSettlement settlement = state.getSettlements().get(settlementId);
            if (settlement == null || settlement.getName() == null
                    || settlement.getName().trim().length() < MIN_NAME_LENGTH) {
                continue;
            }
            simNames.add(settlement.getName().trim().toLowerCase(Locale.ROOT));
            if (!matcher.mentions(settlement.getName())) {
                continue;
            }
            addMention(mentions, settlement.getName());
            if (settlement.getUnrestRisk() > 0.8) {
                addIssue(issues, settlementId, settlement.getName(), "settlement", "caution",
                        settlement.getName() + " is on the brink of unrest ("
                                + Math.round(settlement.getUnrestRisk() * 100)
                                + "% risk) in the world simulation — the streets should feel "
                                + "tense, not calm.");
            }
        }

        questChecks(state, narration, issues, mentions);
        claimChecks(state, issues, mentionedAgentIds);
        relationshipToneChecks(state, matcher, issues, mentionedAgentIds);
    }

    private void questChecks(
            WorldSimState state,
            String narration,
            List<GroundingIssue> issues,
            List<String> mentions) {
        for (QuestNode quest : new TreeMap<>(state.getQuests()).values()) {
            if (quest.getName() == null || quest.getName().trim().length() < MIN_TOKEN_LENGTH) {
                continue;
            }
            String status = normalizedStatus(quest.getStatus());
            if (!TERMINAL_THREAD_STATUSES.contains(status)
                    || !MentionMatcher.matchToken(narration, quest.getName().trim())) {
                continue;
            }
            addMention(mentions, quest.getName());
            addIssue(issues, quest.getId(), quest.getName(), "thread", "caution",
                    "The thread \"" + quest.getName() + "\" is "
                            + status.toUpperCase(Locale.ROOT)
                            + " — do not narrate it as ongoing. New developments on it need a "
                            + "new thread or a fate_check justification.");
        }
    }

    private void claimChecks(
            WorldSimState state,
            List<GroundingIssue> issues,
            Set<String> mentionedAgentIds) {
        GraphSnapshot graph = state.getGraphSnapshot();
        if (graph == null || mentionedAgentIds.isEmpty()) {
            return;
        }
        Set<String> flaggedAtoms = new HashSet<>();

        if (graph.getClaimDossiers() != null) {
            for (GraphSnapshot.ClaimDossierInsight dossier : graph.getClaimDossiers()) {
                if (dossier.getSubjectId() == null || dossier.getObjectId() == null
                        || !mentionedAgentIds.contains(dossier.getSubjectId())
                        || !mentionedAgentIds.contains(dossier.getObjectId())) {
                    continue;
                }
                if (dossier.getFusedScore() > 0.3 || dossier.getRefuting().isEmpty()) {
                    continue;
                }
                String atom = dossier.getPredicate() + "(" + dossier.getSubjectId()
                        + ", " + dossier.getObjectId() + ")";
                flaggedAtoms.add(atom);
                addIssue(issues, atom,
                        agentName(state, dossier.getSubjectId())
                                + " / " + agentName(state, dossier.getObjectId()),
                        "claim", "caution",
                        "The world graph holds the claim " + dossier.getPredicate() + "("
                                + agentName(state, dossier.getSubjectId()) + ", "
                                + agentName(state, dossier.getObjectId()) + ") as REFUTED "
                                + "(corroboration " + Math.round(dossier.getFusedScore() * 100)
                                + "%, " + dossier.getRefuting().size() + " refuting) — do not "
                                + "present it as true. Use explain_world_fact for the evidence "
                                + "chain.");
            }
        }

        if (graph.getClaimReports() != null) {
            for (GraphSnapshot.ClaimInconsistencyReport claimReport : graph.getClaimReports()) {
                String atom = claimReport.getClaimAtom();
                if (atom == null || claimReport.getContension() < 0.5
                        || flaggedAtoms.contains(atom)
                        || mentionedAgentIds.stream().noneMatch(atom::contains)) {
                    continue;
                }
                addIssue(issues, atom, atom, "claim", "caution",
                        "The claim " + atom + " is actively CONTESTED in the world graph "
                                + "(contension " + Math.round(claimReport.getContension() * 100)
                                + "%) — narrate it as disputed rumor, not settled fact.");
            }
        }
    }

    private void relationshipToneChecks(
            WorldSimState state,
            MentionMatcher matcher,
            List<GroundingIssue> issues,
            Set<String> mentionedAgentIds) {
        if (mentionedAgentIds.size() < 2) {
            return;
        }
        Set<String> flaggedPairs = new HashSet<>();
        for (String sentence : matcher.sentences()) {
            boolean friendly = FRIENDLY_CUES.matcher(sentence).find();
            boolean hostile = HOSTILE_CUES.matcher(sentence).find();
            if (friendly == hostile) {
                continue;
            }
            List<String> present = new ArrayList<>();
            for (String agentId : new TreeSet<>(mentionedAgentIds)) {
                SimAgent agent = state.getAgents().get(agentId);
                if (agent != null && agent.getName() != null
                        && matcher.mentionsIn(sentence, agent.getName())) {
                    present.add(agentId);
                }
            }
            for (int i = 0; i < present.size(); i++) {
                for (int j = i + 1; j < present.size(); j++) {
                    checkPairTone(
                            state,
                            issues,
                            flaggedPairs,
                            present.get(i),
                            present.get(j),
                            friendly);
                }
            }
        }
    }

    private void checkPairTone(
            WorldSimState state,
            List<GroundingIssue> issues,
            Set<String> flaggedPairs,
            String firstId,
            String secondId,
            boolean friendlyCue) {
        String pairKey = (firstId.compareTo(secondId) < 0
                ? firstId + "|" + secondId
                : secondId + "|" + firstId) + (friendlyCue ? "|f" : "|h");
        if (flaggedPairs.contains(pairKey)) {
            return;
        }
        RelationshipVector firstToSecond = state.relationship(firstId, secondId);
        RelationshipVector secondToFirst = state.relationship(secondId, firstId);
        if (firstToSecond == null && secondToFirst == null) {
            return;
        }
        double maxTrust = Math.max(
                firstToSecond != null ? firstToSecond.getTrust() : 0.0,
                secondToFirst != null ? secondToFirst.getTrust() : 0.0);
        double minTrust = Math.min(
                firstToSecond != null ? firstToSecond.getTrust() : 1.0,
                secondToFirst != null ? secondToFirst.getTrust() : 1.0);
        double maxSuspicion = Math.max(
                firstToSecond != null ? firstToSecond.getSuspicion() : 0.0,
                secondToFirst != null ? secondToFirst.getSuspicion() : 0.0);

        String firstName = agentName(state, firstId);
        String secondName = agentName(state, secondId);
        if (friendlyCue && maxTrust < 0.3 && maxSuspicion > 0.55) {
            flaggedPairs.add(pairKey);
            addIssue(issues, pairKey, firstName + " / " + secondName,
                    "relationship", "caution",
                    "The narration frames " + firstName + " and " + secondName
                            + " warmly, but the world graph holds their relationship as distrustful "
                            + "(trust " + Math.round(maxTrust * 100) + "%, suspicion "
                            + Math.round(maxSuspicion * 100)
                            + "%) — depict wariness, or justify the shift via fate_check / "
                            + "report_world_event.");
        } else if (!friendlyCue && minTrust > 0.7 && maxSuspicion < 0.25) {
            flaggedPairs.add(pairKey);
            addIssue(issues, pairKey, firstName + " / " + secondName,
                    "relationship", "caution",
                    "The narration frames " + firstName + " and " + secondName
                            + " as enemies, but the world graph holds high mutual trust ("
                            + Math.round(minTrust * 100)
                            + "%) — justify the rupture or soften the framing.");
        }
    }

    private void campaignChecks(
            String narration,
            Set<String> simNames,
            List<GroundingIssue> issues,
            List<String> mentions,
            List<GroundingEntitySnapshot> entities) {
        if (entities.isEmpty()) {
            return;
        }
        List<String> namesInScope = entities.stream()
                .map(GroundingEntitySnapshot::name)
                .toList();
        MentionMatcher matcher = new MentionMatcher(narration, namesInScope);

        for (GroundingEntitySnapshot entity : entities) {
            String status = normalizedStatus(entity.worldStatus());
            if (entity.kind() == null || status.isEmpty() || entity.name() == null
                    || entity.name().trim().length() < MIN_NAME_LENGTH
                    || simNames.contains(entity.name().trim().toLowerCase(Locale.ROOT))
                    || !matcher.mentions(entity.name())) {
                continue;
            }
            addMention(mentions, entity.name());
            if (entity.kind() == GroundingEntitySnapshot.Kind.NPC) {
                switch (status) {
                    case "dead" -> addIssue(issues, entity.entityId(), entity.name(),
                            "npc", "contradiction",
                            entity.name() + " is DEAD in the campaign world state. They cannot "
                                    + "appear alive or act; treat any mention as memory, legacy, "
                                    + "or remains.");
                    case "missing" -> addIssue(issues, entity.entityId(), entity.name(),
                            "npc", "caution",
                            entity.name() + " is MISSING in the campaign world state. They can "
                                    + "only appear if the story explains their reappearance.");
                    default -> {
                        // alive/allied/hostile are normal presences.
                    }
                }
            } else if (entity.kind() == GroundingEntitySnapshot.Kind.LOCATION) {
                switch (status) {
                    case "destroyed" -> addIssue(issues, entity.entityId(), entity.name(),
                            "location", "contradiction",
                            entity.name() + " is DESTROYED in the campaign world state — "
                                    + "depict ruins and aftermath, not a functioning place.");
                    case "damaged" -> addIssue(issues, entity.entityId(), entity.name(),
                            "location", "caution",
                            entity.name() + " is DAMAGED in the campaign world state — "
                                    + "show visible harm and disruption.");
                    case "hidden" -> addIssue(issues, entity.entityId(), entity.name(),
                            "location", "caution",
                            entity.name() + " is HIDDEN in the campaign world state — the "
                                    + "party has not discovered it; do not reveal it casually.");
                    default -> {
                        // intact/discovered are normal presences.
                    }
                }
            }
        }
    }

    private String agentName(WorldSimState state, String agentId) {
        SimAgent agent = state.getAgents().get(agentId);
        return agent != null && agent.getName() != null ? agent.getName() : agentId;
    }

    private void addMention(List<String> mentions, String name) {
        if (mentions.size() < MAX_MENTIONS) {
            mentions.add(name);
        }
    }

    private void addIssue(
            List<GroundingIssue> issues,
            String entityId,
            String name,
            String kind,
            String severity,
            String detail) {
        if (issues.size() < MAX_ISSUES) {
            issues.add(new GroundingIssue(entityId, name, kind, severity, detail));
        }
    }

    private static String normalizedStatus(String status) {
        return status == null ? "" : status.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Mention resolution over a set of entity names: matches the full name, or any single name
     * token of four or more characters that is unambiguous across every entity in scope.
     */
    private static final class MentionMatcher {

        private final String narration;
        private final List<String> sentences;
        private final Map<String, Integer> tokenOwners;

        private MentionMatcher(String narration, List<String> namesInScope) {
            this.narration = narration;
            this.sentences = Arrays.asList(narration.split("(?<=[.!?])\\s+"));
            this.tokenOwners = new HashMap<>();
            for (String name : namesInScope) {
                if (name == null) {
                    continue;
                }
                Set<String> distinct = new HashSet<>();
                for (String token : name.trim().split("\\s+")) {
                    if (token.length() >= MIN_TOKEN_LENGTH) {
                        distinct.add(token.toLowerCase(Locale.ROOT));
                    }
                }
                distinct.forEach(token -> tokenOwners.merge(token, 1, Integer::sum));
            }
        }

        private boolean mentions(String name) {
            return mentionsIn(narration, name);
        }

        private boolean mentionsIn(String text, String name) {
            String trimmed = name.trim();
            if (matchToken(text, trimmed)) {
                return true;
            }
            for (String token : trimmed.split("\\s+")) {
                if (token.length() >= MIN_TOKEN_LENGTH
                        && tokenOwners.getOrDefault(token.toLowerCase(Locale.ROOT), 0) == 1
                        && matchToken(text, token)) {
                    return true;
                }
            }
            return false;
        }

        private List<String> sentences() {
            return sentences;
        }

        private static boolean matchToken(String text, String token) {
            return Pattern.compile(
                            "\\b" + Pattern.quote(token) + "\\b",
                            Pattern.CASE_INSENSITIVE)
                    .matcher(text)
                    .find();
        }
    }
}

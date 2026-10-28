package ai.elthoria.worldsim.seeding;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.AgentContinuity;
import ai.elthoria.worldsim.model.AgentGoal;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimKeys;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.List;
import java.util.Locale;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Reusable projection policy for campaign-registered NPC agents.
 *
 * <p>The application adapts persistence entities and NPC bestiary rows into the
 * neutral input record. This module owns role/tier mapping, provenance-stable
 * upsert behavior, continuity defaults, importance/development signals, and
 * deterministic skill-hint projection.</p>
 */
public final class WorldSimulationCampaignNpcProjector {

    public record CampaignNpcInput(
            Long npcId,
            Long sourceNpcAgentId,
            String name,
            String agentType,
            int dispositionToParty,
            String primaryGoal,
            String currentActivity,
            String currentPlan,
            String knownFacts,
            String secrets,
            String relationships,
            String autonomyLevel,
            String decisionFrequency,
            boolean characterSheet,
            boolean companion,
            boolean uniqueMonster,
            boolean mythic,
            int effectiveChallengeRating,
            String skillHints) {
    }

    private final WorldSeedPolicy seedPolicy = new WorldSeedPolicy();

    public SimAgent upsert(WorldSimState state, CampaignNpcInput input, SimRng rng) {
        if (state == null || input == null || input.npcId() == null) {
            return null;
        }
        String id = "agent.npc." + input.npcId();
        AgentRole role = roleFor(input.agentType());
        double disposition = clamp01((input.dispositionToParty() + 100) / 200.0) * 2 - 1;

        SimAgent agent = state.getAgents().get(id);
        if (agent == null) {
            agent = SimAgent.builder()
                    .id(id)
                    .name(input.name() == null || input.name().isBlank()
                            ? "NPC " + input.npcId() : input.name())
                    .role(role)
                    .tier(role == AgentRole.SIDE_NPC ? ActorTier.B : ActorTier.A)
                    .sourceNpcId(input.npcId())
                    .sourceNpcAgentId(input.sourceNpcAgentId())
                    .locationId(firstRegionId(state))
                    .build();
            seedPolicy.initializeAgentVectors(agent, rng);
            seedDevelopment(agent, input);
            state.getAgents().put(id, agent);
        } else {
            agent.setName(input.name() == null || input.name().isBlank()
                    ? "NPC " + input.npcId() : input.name());
            agent.setRole(role);
            agent.setTier(role == AgentRole.SIDE_NPC ? ActorTier.B : ActorTier.A);
            agent.setSourceNpcAgentId(input.sourceNpcAgentId());
        }
        agent.getContinuity().setPartyPredispositionScore(disposition);
        agent.getContinuity().setPartyPredisposition(predispositionFor(disposition));
        if (input.primaryGoal() != null && !input.primaryGoal().isBlank()
                && agent.getGoals().stream().noneMatch(goal ->
                ("goal.custom." + slug(input.primaryGoal())).equals(goal.getGoalId()))) {
            agent.getGoals().add(AgentGoal.builder()
                    .goalId("goal.custom." + slug(input.primaryGoal()))
                    .priority(0.6)
                    .build());
        }
        return agent;
    }

    /**
     * Applies bestiary/profile text to the canonical skill vector. Shared by registered
     * NPC projection and story-NPC promotion so both paths use one policy.
     */
    public static void applySkillHints(SimAgent agent, String skillHints) {
        if (agent == null) {
            return;
        }
        String text = safeText(skillHints).toLowerCase(Locale.ROOT);
        if (text.contains("diplomacy") || text.contains("bluff") || text.contains("intimidate")
                || text.contains("perform") || text.contains("sense motive")) {
            boostSkill(agent, "charisma", 0.12);
        }
        if (text.contains("knowledge") || text.contains("perception") || text.contains("linguistics")) {
            boostSkill(agent, "intelligence", 0.10);
        }
        if (text.contains("nobility") || text.contains("local") || text.contains("society")) {
            boostSkill(agent, "politics", 0.08);
        }
        if (text.contains("stealth") || text.contains("sleight") || text.contains("disable device")) {
            boostSkill(agent, "stealth", 0.12);
        }
        if (text.contains("spell") || text.contains("arcane") || text.contains("sorcerer")
                || text.contains("wizard") || text.contains("witch")) {
            boostSkill(agent, "magic", 0.14);
        }
        if (text.contains("religion") || text.contains("domain") || text.contains("cleric")
                || text.contains("paladin") || text.contains("divine")) {
            boostSkill(agent, "divinePower", 0.12);
        }
        if (text.contains("appraise") || text.contains("profession") || text.contains("craft")
                || text.contains("merchant")) {
            boostSkill(agent, "commerce", 0.10);
        }
        if (text.contains("survival") || text.contains("fortitude") || text.contains("endurance")) {
            boostSkill(agent, "resilience", 0.10);
        }
        if (text.contains("combat") || text.contains("fighter") || text.contains("warrior")
                || text.contains("weapon") || text.contains("attack")) {
            boostSkill(agent, "swordplay", 0.10);
        }
        if (text.contains("etiquette") || text.contains("court") || text.contains("noble")) {
            boostSkill(agent, "etiquette", 0.08);
        }
    }

    public static AgentContinuity.PartyPredisposition predispositionFor(double score) {
        if (score > 0.6) {
            return AgentContinuity.PartyPredisposition.Devoted;
        }
        if (score > 0.25) {
            return AgentContinuity.PartyPredisposition.Friendly;
        }
        if (score > -0.2) {
            return AgentContinuity.PartyPredisposition.Neutral;
        }
        if (score > -0.45) {
            return AgentContinuity.PartyPredisposition.Wary;
        }
        if (score > -0.7) {
            return AgentContinuity.PartyPredisposition.Rivalrous;
        }
        return AgentContinuity.PartyPredisposition.Hostile;
    }

    private void seedDevelopment(SimAgent agent, CampaignNpcInput input) {
        agent.setPersistent(true);
        addImportanceTag(agent, "campaign_npc");
        addImportanceTag(agent, "npc_agent");
        if (input.agentType() != null) {
            addImportanceTag(agent, input.agentType().toLowerCase(Locale.ROOT));
        }

        double importance = 0.45;
        if (agent.getTier() == ActorTier.A) {
            importance += 0.18;
            addImportanceTag(agent, "tier_a");
        } else if (agent.getTier() == ActorTier.B) {
            importance += 0.08;
            addImportanceTag(agent, "tier_b");
        }
        if (agent.getRole() != AgentRole.SIDE_NPC) {
            importance += 0.16;
            addImportanceTag(agent, "important_role");
        }
        importance += Math.min(0.18, Math.abs(input.dispositionToParty()) / 100.0 * 0.18);
        if (Math.abs(input.dispositionToParty()) >= 25) {
            addImportanceTag(agent, "party_related");
        }
        String autonomy = safeText(input.autonomyLevel()).toUpperCase(Locale.ROOT);
        if ("FULLY_AUTONOMOUS".equals(autonomy)) {
            importance += 0.12;
            addImportanceTag(agent, "autonomous");
        } else if ("SEMI_AUTONOMOUS".equals(autonomy)) {
            importance += 0.06;
            addImportanceTag(agent, "semi_autonomous");
        }
        String frequency = safeText(input.decisionFrequency()).toUpperCase(Locale.ROOT);
        if ("EVERY_SCENE".equals(frequency)) {
            importance += 0.08;
            addImportanceTag(agent, "frequent_decisions");
        } else if ("EVERY_ACT".equals(frequency)) {
            importance += 0.04;
        }
        if (input.characterSheet()) {
            importance += 0.08;
            addImportanceTag(agent, "character_sheet");
        }
        if (input.companion()) {
            importance += 0.12;
            addImportanceTag(agent, "companion");
        }
        if (input.uniqueMonster()) {
            importance += 0.10;
            addImportanceTag(agent, "unique");
        }
        if (input.mythic()) {
            importance += 0.10;
            addImportanceTag(agent, "mythic");
        }
        int cr = Math.max(0, input.effectiveChallengeRating());
        if (cr > 0) {
            importance += Math.min(0.10, cr / 80.0);
            agent.getExperience().put("danger", Math.min(10.0, 0.5 + cr / 2.0));
        }
        applySkillHints(agent, input.skillHints());

        if (input.currentActivity() != null && !input.currentActivity().isBlank()) {
            agent.getContinuity().setCurrentActionLabel(trimLabel(input.currentActivity()));
            agent.getContinuity().setCurrentActionState(actionStateFor(input.currentActivity()));
            agent.getContinuity().setStartedWeek(0);
        }
        if (input.primaryGoal() != null && !input.primaryGoal().isBlank()) {
            agent.getExperience().put("goal_driven", 1.0);
        }
        if (input.currentPlan() != null && !input.currentPlan().isBlank()) {
            agent.getExperience().put("planning", 1.0);
            boostSkill(agent, "intelligence", 0.05);
        }
        if (input.knownFacts() != null && !input.knownFacts().isBlank()) {
            agent.getExperience().put("knowledge", 1.0);
            boostSkill(agent, "intelligence", 0.05);
        }
        if (input.secrets() != null && !input.secrets().isBlank()) {
            agent.getExperience().put("secrets", 1.0);
            boostSkill(agent, "stealth", 0.04);
        }
        if (input.relationships() != null && !input.relationships().isBlank()) {
            agent.getExperience().put("social", 1.0);
            boostSkill(agent, "charisma", 0.04);
        }
        double partyDisposition = input.dispositionToParty() / 100.0;
        if (partyDisposition > 0.25) {
            agent.getExperience().put("party_alliance", 1.0 + partyDisposition);
        } else if (partyDisposition < -0.25) {
            agent.getExperience().put("party_rivalry", 1.0 + Math.abs(partyDisposition));
        }
        agent.getExperience().put("campaign_presence", 1.0);
        agent.setImportance(clamp01(importance));
    }

    private AgentRole roleFor(String agentType) {
        String type = safeText(agentType).toUpperCase(Locale.ROOT);
        return switch (type) {
            case "ANTAGONIST" -> AgentRole.ANTAGONIST_CANDIDATE;
            case "FACTION_LEADER" -> AgentRole.FACTION_HEAD;
            case "ALLY" -> AgentRole.ALLY;
            case "QUEST_GIVER" -> AgentRole.QUEST_TARGET;
            case "MERCHANT", "DIALOGUE", "AMBIENT", "" -> AgentRole.SIDE_NPC;
            default -> AgentRole.SIDE_NPC;
        };
    }

    private AgentContinuity.ActionState actionStateFor(String activity) {
        String lower = activity.toLowerCase(Locale.ROOT);
        if (lower.contains("investigat") || lower.contains("study") || lower.contains("research")) {
            return AgentContinuity.ActionState.Investigating;
        }
        if (lower.contains("scheme") || lower.contains("plot") || lower.contains("plan")) {
            return AgentContinuity.ActionState.Scheming;
        }
        if (lower.contains("support") || lower.contains("aid") || lower.contains("help")) {
            return AgentContinuity.ActionState.Supporting;
        }
        if (lower.contains("oppose") || lower.contains("hunt") || lower.contains("block")) {
            return AgentContinuity.ActionState.Opposing;
        }
        if (lower.contains("rumor") || lower.contains("secret") || lower.contains("inform")) {
            return AgentContinuity.ActionState.GatheringRumors;
        }
        if (lower.contains("trade") || lower.contains("merchant") || lower.contains("resource")) {
            return AgentContinuity.ActionState.ManagingResources;
        }
        if (lower.contains("guard") || lower.contains("protect")) {
            return AgentContinuity.ActionState.Guarding;
        }
        if (lower.contains("recover") || lower.contains("heal")) {
            return AgentContinuity.ActionState.Recovering;
        }
        if (lower.contains("social") || lower.contains("court") || lower.contains("noble")) {
            return AgentContinuity.ActionState.SocialPositioning;
        }
        if (lower.contains("quest")) {
            return AgentContinuity.ActionState.QuestWatching;
        }
        return AgentContinuity.ActionState.Idle;
    }

    private String firstRegionId(WorldSimState state) {
        List<String> ids = state.sortedRegionIds();
        return ids.isEmpty() ? null : ids.get(0);
    }

    private static void boostSkill(SimAgent agent, String skill, double amount) {
        if (SimKeys.SKILLS.contains(skill)) {
            agent.getSkills().put(skill, clamp01(agent.skill(skill) + amount));
        }
    }

    private void addImportanceTag(SimAgent agent, String tag) {
        if (tag != null && !tag.isBlank() && !agent.getImportanceTags().contains(tag)) {
            agent.getImportanceTags().add(tag);
        }
    }

    private static String safeText(String value) {
        return value == null ? "" : value;
    }

    private static String trimLabel(String value) {
        String trimmed = value.trim();
        return trimmed.length() <= 120 ? trimmed : trimmed.substring(0, 117) + "...";
    }

    private static String slug(String input) {
        if (input == null) {
            return "unnamed";
        }
        String slug = input.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        return slug.isEmpty() ? "unnamed" : slug;
    }
}

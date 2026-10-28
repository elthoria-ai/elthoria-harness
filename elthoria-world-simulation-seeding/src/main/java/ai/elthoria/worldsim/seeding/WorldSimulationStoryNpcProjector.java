package ai.elthoria.worldsim.seeding;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.AgentStatus;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.List;
import java.util.Locale;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Reusable projection policy for story NPCs promoted from campaign narrative data.
 *
 * <p>The application owns journal and bestiary repository traversal. This module owns
 * deterministic eligibility, role/tier/status mapping, development signals, skill
 * hints, and party disposition for a promoted story NPC. It deliberately accepts a
 * neutral record so the same policy can be used by another campaign host.</p>
 */
public final class WorldSimulationStoryNpcProjector {

    public record StoryNpcInput(
            Long npcId,
            String name,
            String worldStatus,
            boolean hasBackground,
            boolean characterSheet,
            boolean companion,
            boolean uniqueMonster,
            boolean mythic,
            int effectiveChallengeRating,
            String skillHints) {
    }

    private final WorldSeedPolicy seedPolicy = new WorldSeedPolicy();

    /**
     * Promotes one eligible story NPC into the simulation. Returns {@code null} when the
     * input is not eligible, is dead, is incomplete, or already has a stable agent id.
     */
    public SimAgent promote(WorldSimState state, StoryNpcInput input, SimRng rng) {
        if (state == null || input == null || input.npcId() == null) {
            return null;
        }
        String id = "agent.npc." + input.npcId();
        if (state.getAgents().containsKey(id)) {
            return null;
        }
        String name = safeText(input.name()).trim();
        if (name.isBlank()) {
            return null;
        }
        String status = safeText(input.worldStatus()).toLowerCase(Locale.ROOT).trim();
        if (!input.hasBackground() && status.isBlank()
                && !input.companion() && !input.characterSheet()) {
            return null;
        }
        if (status.contains("dead")) {
            return null;
        }

        AgentRole role = roleFor(status, input.companion());
        SimAgent agent = SimAgent.builder()
                .id(id)
                .name(name)
                .role(role)
                .tier(input.hasBackground() || role != AgentRole.SIDE_NPC
                        || input.uniqueMonster() || input.mythic() ? ActorTier.B : ActorTier.C)
                .status(status.contains("missing") ? AgentStatus.MISSING : AgentStatus.ACTIVE)
                .sourceNpcId(input.npcId())
                .locationId(firstRegionId(state))
                .build();
        seedPolicy.initializeAgentVectors(agent, rng);
        seedDevelopment(agent, input);
        double disposition = role == AgentRole.ANTAGONIST_CANDIDATE
                ? -0.6
                : role == AgentRole.ALLY ? 0.55 : input.hasBackground() ? 0.45 : 0.0;
        agent.getContinuity().setPartyPredispositionScore(disposition);
        agent.getContinuity().setPartyPredisposition(
                WorldSimulationCampaignNpcProjector.predispositionFor(disposition));
        state.getAgents().put(id, agent);
        return agent;
    }

    private AgentRole roleFor(String status, boolean companion) {
        if (status.contains("hostile") || status.contains("enemy")) {
            return AgentRole.ANTAGONIST_CANDIDATE;
        }
        if (status.contains("allied") || status.contains("ally") || status.contains("friend")
                || companion) {
            return AgentRole.ALLY;
        }
        return AgentRole.SIDE_NPC;
    }

    private void seedDevelopment(SimAgent agent, StoryNpcInput input) {
        agent.setPersistent(true);
        addImportanceTag(agent, "campaign_npc");
        addImportanceTag(agent, "story_npc");

        double importance = 0.4;
        if (input.hasBackground()) {
            importance += 0.14;
            addImportanceTag(agent, "backstory");
            agent.getExperience().put("backstory_bond", 1.0);
        }
        if (agent.getRole() != AgentRole.SIDE_NPC) {
            importance += 0.14;
            addImportanceTag(agent, "important_role");
        }
        if (!safeText(input.worldStatus()).isBlank()) {
            addImportanceTag(agent, "world_status");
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
        WorldSimulationCampaignNpcProjector.applySkillHints(agent, input.skillHints());
        agent.getExperience().put("campaign_presence", 1.0);
        agent.setImportance(clamp01(importance));
    }

    private String firstRegionId(WorldSimState state) {
        List<String> ids = state.sortedRegionIds();
        return ids.isEmpty() ? null : ids.get(0);
    }

    private void addImportanceTag(SimAgent agent, String tag) {
        if (tag != null && !tag.isBlank() && !agent.getImportanceTags().contains(tag)) {
            agent.getImportanceTags().add(tag);
        }
    }

    private static String safeText(String value) {
        return value == null ? "" : value;
    }
}

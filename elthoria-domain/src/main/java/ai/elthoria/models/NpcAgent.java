package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import javax.persistence.*;

/** An NPC agent associated with a campaign NPC. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "npc_agents")
public class NpcAgent {

    public enum AgentType {
        ANTAGONIST, FACTION_LEADER, ALLY, QUEST_GIVER, MERCHANT, DIALOGUE, AMBIENT
    }

    public enum AutonomyLevel {
        FULLY_AUTONOMOUS, SEMI_AUTONOMOUS, CONTROLLED
    }

    public enum DecisionFrequency {
        EVERY_SCENE, EVERY_ACT, EVERY_SESSION, MANUAL
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Column(name = "npc_id")
    private Long npcId;

    @Column(name = "game_id")
    private Long gameId;

    @Column(name = "campaign_id")
    private Long campaignId;

    @Builder.Default
    @Column(name = "enabled")
    private boolean enabled = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "agent_type")
    @Builder.Default
    private AgentType agentType = AgentType.AMBIENT;

    @Enumerated(EnumType.STRING)
    @Column(name = "autonomy_level")
    @Builder.Default
    private AutonomyLevel autonomyLevel = AutonomyLevel.CONTROLLED;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision_frequency")
    @Builder.Default
    private DecisionFrequency decisionFrequency = DecisionFrequency.MANUAL;

    @Builder.Default
    @Column(name = "disposition_to_party")
    private int dispositionToParty = 0;

    @Column(name = "primary_goal", length = 1000)
    private String primaryGoal;

    @Column(name = "current_activity", length = 1000)
    private String currentActivity;

    @Column(name = "current_plan", length = 2000)
    private String currentPlan;

    @Column(name = "known_facts", length = 2000)
    private String knownFacts;

    @Column(name = "secrets", length = 2000)
    private String secrets;

    @Column(name = "relationships", length = 2000)
    private String relationships;
}

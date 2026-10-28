package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** Week-to-week behavioral continuity of an NPC: what they are doing and why it persists. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AgentContinuity {

    public enum ActionState {
        Idle, Investigating, Scheming, Recovering, Supporting, Opposing,
        GatheringRumors, ManagingResources, SeekingProtection, Guarding,
        SocialPositioning, QuestWatching
    }

    public enum LoyaltyVector {
        PartyAligned, HouseAligned, SelfAligned, FactionAligned, QuestAligned, Unknown
    }

    public enum PartyPredisposition {
        Devoted, Friendly, Neutral, Wary, Rivalrous, Fearful, Hostile, Unknown
    }

    @Builder.Default
    private String currentActionLabel = "Idle";

    @Builder.Default
    private ActionState currentActionState = ActionState.Idle;

    private String previousActionLabel;

    private ActionState previousActionState;

    private String phaseLabel;

    private ActionState phaseState;

    /** Persistence of current behavior, [0,1]. */
    @Builder.Default
    private double momentum = 0.3;

    /** Accumulated resistance to continuing current behavior, [0,1]. */
    @Builder.Default
    private double friction = 0.0;

    @Builder.Default
    private List<String> incentiveTags = new ArrayList<>();

    @Builder.Default
    private List<String> continuityTags = new ArrayList<>();

    @Builder.Default
    private LoyaltyVector loyaltyVector = LoyaltyVector.Unknown;

    @Builder.Default
    private double loyaltyStrength = 0.5;

    @Builder.Default
    private PartyPredisposition partyPredisposition = PartyPredisposition.Unknown;

    @Builder.Default
    private double partyPredispositionScore = 0.0;

    private String currentGoalId;

    private String previousGoalId;

    private String targetId;

    private String lastPlanId;

    @Builder.Default
    private int startedWeek = 0;

    @Builder.Default
    private int weeksInState = 0;

    @Builder.Default
    private int lastUpdatedWeek = 0;
}

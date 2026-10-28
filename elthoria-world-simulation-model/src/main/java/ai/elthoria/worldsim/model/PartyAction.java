package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** The GM-chosen weekly party action. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PartyAction {

    public enum ActionId {
        WaitAndObserve,
        GatherInformation,
        StudyOrTrain,
        RestAndRecover,
        SocialVisit,
        SpendTimeWithNpc,
        HostGathering,
        CourtAudience,
        AidCommoners,
        FundRelief,
        InvestigateRumor,
        SpreadRumor,
        SuppressRumor,
        ProtectTarget,
        ConfrontRival,
        NegotiateAlliance,
        TradeVenture,
        ManageAssets,
        PayDownDebt,
        RecruitAlly,
        TravelToRegion,
        FortifyBase,
        PetitionTemple,
        BribeOfficial,
        HuntQuestClue
    }

    @Builder.Default
    private ActionId actionId = ActionId.WaitAndObserve;

    /** Optional target: agent, faction, house, or region id. */
    private String targetId;

    /** Effort/commitment in [0,1]; scales magnitude of effects. */
    @Builder.Default
    private double intensity = 0.5;

    private String note;

    /** Optional UI/runtime choice identity carried from generated gameplay choices. */
    private String choiceId;

    private String choiceLabel;

    private String branchKey;

    /** Source ids this action is responding to; used for continuity and location transitions. */
    @Builder.Default
    private List<String> sourceEventIds = new ArrayList<>();

    @Builder.Default
    private List<String> sourcePressurePacketIds = new ArrayList<>();

    @Builder.Default
    private List<String> sourceSituationIds = new ArrayList<>();

    @Builder.Default
    private List<String> tags = new ArrayList<>();
}

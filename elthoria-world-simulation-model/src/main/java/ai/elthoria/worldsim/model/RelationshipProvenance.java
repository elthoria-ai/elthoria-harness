package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Why a relationship entry exists (seeding rule or in-play event). */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RelationshipProvenance {

    public enum Reason {
        SameFaction, HostileFaction, SharedHousehold, SharedPartyConnection, QuestLink,
        AntagonistTarget, RecruitableAlly, SharedLocationInstitution, RandomAcquaintance,
        IncidentEffect, PartyActionEffect, WorldEventEffect
    }

    private String fromAgentId;

    private String toAgentId;

    @Builder.Default
    private Reason reason = Reason.RandomAcquaintance;

    private String detail;

    @Builder.Default
    private int week = 0;
}

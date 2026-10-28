package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** A noble house / notable household; the party base is modeled as a house too. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SimHouse {

    private String id;

    private String name;

    private String factionId;

    private String regionId;

    private String headAgentId;

    private String primarySettlementId;

    @Builder.Default
    private List<String> memberAgentIds = new ArrayList<>();

    @Builder.Default
    private double wealth = 0.4;

    @Builder.Default
    private double debt = 0.2;

    @Builder.Default
    private double status = 0.4;

    @Builder.Default
    private double courtAccess = 0.3;

    @Builder.Default
    private double estateSecurity = 0.5;

    @Builder.Default
    private double scandalExposure = 0.1;

    @Builder.Default
    private double servantLoyalty = 0.6;

    @Builder.Default
    private double foodReserve = 0.6;

    @Builder.Default
    private double marriagePressure = 0.2;

    @Builder.Default
    private double militaryObligation = 0.2;

    private CollapseState collapseState;

    /** Active covert scheme intensity, [0,1]; 0 = no scheme running. */
    @Builder.Default
    private double covertSchemeProgress = 0.0;

    private String covertSchemeTargetId;

    /**
     * Open-schema profile for the house as an acting unit (EvolvingWorld §3.1.1). Complements the
     * numeric estate vectors above the same way {@code SimAgent.profile} complements traits: the
     * numbers drive mechanics, this is what the house has become in the telling.
     */
    @Builder.Default
    private OpenSchemaProfile profile = new OpenSchemaProfile();

    /** Sub-threshold evidence about the house, awaiting promotion into {@link #profile}. */
    @Builder.Default
    private HiddenTracker hiddenTracker = new HiddenTracker();
}

package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SimSettlement {

    public enum Type {
        Village, MarketTown, PortCity, FortressTown, TempleTown,
        AcademyDistrict, MiningTown, CapitalWard, MageEnclave, FrontierHamlet
    }

    private String id;

    private String name;

    private String regionId;

    /** Hex coordinate "x,y" on the campaign map, when bound. */
    private String hexCoordinate;

    @Builder.Default
    private Type type = Type.Village;

    @Builder.Default
    private List<String> productionSpecialties = new ArrayList<>();

    @Builder.Default
    private double populationShare = 0.2;

    @Builder.Default
    private double developmentLevel = 0.3;

    @Builder.Default
    private double modernityLevel = 0.3;

    @Builder.Default
    private double productivity = 0.4;

    @Builder.Default
    private double marketAccess = 0.4;

    @Builder.Default
    private double roadAccess = 0.4;

    @Builder.Default
    private double transportCapacity = 0.4;

    @Builder.Default
    private double rawMaterialAccess = 0.4;

    @Builder.Default
    private double educationAccess = 0.3;

    @Builder.Default
    private double literacyRate = 0.3;

    @Builder.Default
    private double guildPresence = 0.3;

    @Builder.Default
    private double templePresence = 0.3;

    @Builder.Default
    private double mageInfrastructure = 0.1;

    @Builder.Default
    private double security = 0.5;

    @Builder.Default
    private double lawOrder = 0.5;

    @Builder.Default
    private double sanitation = 0.4;

    @Builder.Default
    private double costOfLiving = 0.4;

    @Builder.Default
    private double wageLevel = 0.4;

    @Builder.Default
    private double socialMobility = 0.3;

    @Builder.Default
    private double gossipDensity = 0.4;

    @Builder.Default
    private double unrestRisk = 0.15;

    @Builder.Default
    private double administrativeCapacity = 0.4;

    /**
     * Open-schema profile for the settlement as an acting unit (EvolvingWorld §3.1.1). The vectors
     * above stay authoritative for mechanics — the economy, unrest and security systems read those
     * and only those. This is the narrative read of what the town has become, and it evolves off
     * what actually happened in scenes staged there rather than off the numbers.
     */
    @Builder.Default
    private OpenSchemaProfile profile = new OpenSchemaProfile();

    /** Sub-threshold evidence about the settlement, awaiting promotion into {@link #profile}. */
    @Builder.Default
    private HiddenTracker hiddenTracker = new HiddenTracker();
}

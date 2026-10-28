package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MacroWorldState {

    @Builder.Default
    private Map<String, PolityState> polities = new LinkedHashMap<>();

    @Builder.Default
    private Map<String, WarState> activeWars = new LinkedHashMap<>();

    @Builder.Default
    private KingdomEconomy kingdomEconomy = new KingdomEconomy();

    @Builder.Default
    private double continentStability = 0.7;

    @Builder.Default
    private double warPrevalence = 0.1;

    @Builder.Default
    private double faminePressure = 0.1;

    @Builder.Default
    private double plaguePressure = 0.05;

    @Builder.Default
    private double refugeePressure = 0.07;

    @Builder.Default
    private double magicCatastrophePressure = 0.05;

    @Builder.Default
    private double tradeConnectivity = 0.7;
}

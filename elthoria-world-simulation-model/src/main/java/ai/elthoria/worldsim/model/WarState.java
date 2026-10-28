package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WarState {

    private String warId;

    private String attackerPolityId;

    private String defenderPolityId;

    @Builder.Default
    private double intensity = 0.3;

    @Builder.Default
    private double momentum = 0.5;
}

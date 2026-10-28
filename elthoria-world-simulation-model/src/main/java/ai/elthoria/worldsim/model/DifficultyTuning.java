package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Adaptive difficulty state: counterweight softens or hardens world pressure on the party. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DifficultyTuning {

    /** Current counterweight in [-1,1]: negative softens pressure, positive hardens it. */
    @Builder.Default
    private double counterweight = 0.0;

    @Builder.Default
    private double targetCounterweight = 0.0;

    /** Weeks remaining of the "immersive reset" grace period after a difficulty change. */
    @Builder.Default
    private int immersiveResetWeeksRemaining = 0;

    @Builder.Default
    private int lastAdjustedWeek = 0;

    /** Rolling measure of pressure landing on the party, [0,1]. */
    @Builder.Default
    private double recentPartyPressure = 0.0;
}

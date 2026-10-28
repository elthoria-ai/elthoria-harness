package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimMath;
import ai.elthoria.worldsim.model.DifficultyTuning;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Adaptive difficulty: adjusts counterweight based on party pressure and applies
 * immersive reset damping after significant counterweight changes.
 */
@Component
public class DifficultySystem {

    /**
     * Compute and advance the difficulty counterweight toward its target.
     * When pressure is high ({@code >0.75}) the target is softer ({@code -0.3});
     * when pressure is low ({@code <0.25}) it is harder ({@code +0.2});
     * otherwise the target decays by 0.05 toward zero.
     * The counterweight moves at most 0.06 per week.
     * If the absolute change this week exceeded 0.15, an immersive-reset is queued.
     */
    public void advanceDifficultyTuning(WorldSimState state) {
        DifficultyTuning dt = state.getDifficultyTuning();
        double pressure = dt.getRecentPartyPressure();

        // Determine new target
        double target;
        if (pressure > 0.75) {
            target = -0.3; // softer world
        } else if (pressure < 0.25) {
            target = 0.2;  // harder world
        } else {
            // decay existing target toward 0 by 0.05
            double existing = dt.getTargetCounterweight();
            if (existing > 0) {
                target = Math.max(0.0, existing - 0.05);
            } else {
                target = Math.min(0.0, existing + 0.05);
            }
        }
        dt.setTargetCounterweight(target);

        // Move counterweight toward target at max 0.06/week
        double oldWeight = dt.getCounterweight();
        double delta = SimMath.clamp(target - oldWeight, -0.06, 0.06);
        double newWeight = SimMath.clamp(oldWeight + delta, -1.0, 1.0);
        dt.setCounterweight(newWeight);

        // If jump > 0.15 this week, trigger immersive reset
        if (Math.abs(newWeight - oldWeight) > 0.15) {
            dt.setImmersiveResetWeeksRemaining(2);
            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.DIFFICULTY_TUNING_CHANGED)
                    .severity(SimMath.clamp01(Math.abs(newWeight - oldWeight)))
                    .visibility(0.1)
                    .tags(List.of("difficulty", "counterweight"))
                    .build());
        }
    }

    /**
     * If an immersive reset is active, decrement the remaining weeks counter,
     * damp all pressure-packet magnitudes by ×0.85, and append one event.
     */
    public void applyImmersiveDifficultyReset(WorldSimState state) {
        DifficultyTuning dt = state.getDifficultyTuning();
        if (dt.getImmersiveResetWeeksRemaining() <= 0) {
            return;
        }
        dt.setImmersiveResetWeeksRemaining(dt.getImmersiveResetWeeksRemaining() - 1);

        for (PressurePacket p : state.getPressurePackets()) {
            p.setMagnitude(SimMath.clamp01(p.getMagnitude() * 0.85));
        }

        state.appendEvent(SimEvent.builder()
                .type(SimEvent.Type.IMMERSIVE_RESET_APPLIED)
                .severity(0.1)
                .visibility(0.05)
                .tags(List.of("difficulty", "immersive_reset"))
                .build());
    }
}

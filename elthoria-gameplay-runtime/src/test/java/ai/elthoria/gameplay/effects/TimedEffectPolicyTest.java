package ai.elthoria.gameplay.effects;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TimedEffectPolicyTest {
    @Test
    void permanentEffectsDoNotAcquireAClock() {
        assertEquals(new TimedEffectPolicy.Tick(null, false), TimedEffectPolicy.completeRound(null));
    }

    @Test
    void finiteEffectsExpireAtZeroAndNeverBecomeNegative() {
        assertEquals(new TimedEffectPolicy.Tick(1, false), TimedEffectPolicy.completeRound(2));
        assertEquals(new TimedEffectPolicy.Tick(0, true), TimedEffectPolicy.completeRound(1));
        assertEquals(new TimedEffectPolicy.Tick(0, true), TimedEffectPolicy.completeRound(0));
        assertEquals(new TimedEffectPolicy.Tick(Integer.MAX_VALUE - 1, false),
                TimedEffectPolicy.completeRound(Integer.MAX_VALUE));
    }

    @Test
    void malformedDurationIsRejectedRatherThanTreatedAsPermanent() {
        assertThrows(IllegalArgumentException.class, () -> TimedEffectPolicy.completeRound(-1));
    }
}

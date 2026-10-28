package ai.elthoria.worldsim.oracle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FateChartTest {

    @Test
    void usesAnExplicitGenericPercentilePolicy() {
        FateChart.Result likely = FateChart.resolve("Likely", 5, 62);
        FateChart.Result beyondLikely = FateChart.resolve(FateChart.Odds.LIKELY, 5, 63);

        assertEquals(5, likely.chaosFactor());
        assertEquals(62, likely.yesTarget());
        assertTrue(likely.yes());
        assertFalse(beyondLikely.yes());
        assertEquals("NO", beyondLikely.answer());
    }

    @Test
    void clampsInputsAndMarksGenericExtremeBands() {
        FateChart.Result impossible = FateChart.resolve(FateChart.Odds.IMPOSSIBLE, -20, 200);
        FateChart.Result certain = FateChart.resolve("has to be", 20, -5);

        assertEquals(1, impossible.chaosFactor());
        assertEquals(100, impossible.roll());
        assertEquals(0, impossible.yesTarget());
        assertEquals("EXCEPTIONAL_NO", impossible.answer());
        assertTrue(impossible.exceptional());

        assertEquals(9, certain.chaosFactor());
        assertEquals(1, certain.roll());
        assertEquals(100, certain.yesTarget());
        assertEquals("EXCEPTIONAL_YES", certain.answer());
        assertTrue(certain.exceptional());
    }

    @Test
    void usesPercentileMarkersRatherThanDoublesForEventSignals() {
        FateChart.Result marker = FateChart.resolve("50/50", 5, 20);
        FateChart.Result nonMarker = FateChart.resolve(FateChart.Odds.FIFTY_FIFTY, 5, 21);

        assertEquals(marker, FateChart.resolve(FateChart.Odds.FIFTY_FIFTY, 5, 20));
        assertTrue(marker.randomEvent());
        assertFalse(nonMarker.randomEvent());
    }
}

package ai.elthoria.worldsim.realization;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationRealizationModuleTest {

    @Test
    void bandPolicyIsStableAtThresholds() {
        assertEquals("trace", BandPolicy.toBand(0.14));
        assertEquals("low", BandPolicy.toBand(0.15));
        assertEquals("moderate", BandPolicy.toBand(0.35));
        assertEquals("high", BandPolicy.toBand(0.60));
        assertEquals("critical", BandPolicy.toBand(0.80));
        assertEquals(0.5, BandPolicy.safeAvg(Double.NaN, Double.NaN));
    }

    @Test
    void requestSerializesToCanonicalJson() {
        DialogueRealizationRequest request = new DialogueRealizationRequest();
        request.requestId = "request-1";
        request.domain = "campaign";
        request.magnitudes.put("pressure", "high");

        String json = DialogueRealizationSerializer.toCanonicalJson(request);

        assertTrue(json.indexOf("\"schemaVersion\"") < json.indexOf("\"requestId\""));
        assertTrue(json.contains("\"requestId\":\"request-1\""));
        assertTrue(json.contains("\"magnitudes\":{\"pressure\":\"high\"}"));
    }
}

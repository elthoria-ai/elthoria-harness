package ai.elthoria.worldsim.realization;

import ai.elthoria.contracts.simulation.WorldNarrativeCandidate;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NarrativeRealizationTest {

    @Test
    void canonicalRequestIsStableAndValidatorAcceptsOnlySuppliedCitations() {
        WorldNarrativeCandidate candidate = new WorldNarrativeCandidate(
                null,
                "quest.2.border",
                WorldNarrativeCandidate.Kind.QUEST,
                2,
                "The border road",
                "A visible pressure needs a response.",
                "situation",
                "situation.border",
                "agent.envoy",
                "The Envoy",
                "region.frontier",
                "Frontier Pass",
                0.8,
                0.7,
                0.4,
                0.6,
                2,
                List.of("visible character situation"),
                List.of("quest"),
                List.of(new WorldNarrativeCandidate.Choice(
                        "quest.2.border.investigate", "Investigate", null, "investigate",
                        List.of("GATHER_INFORMATION"))));
        NarrativeRealizationRequest request = new NarrativeRealizationRequest();
        request.requestId = "request.1";
        request.candidate = candidate;
        request.allowedEntityIds = List.of("situation.border", "agent.envoy", "region.frontier");

        NarrativeRealizationResponse valid = new NarrativeRealizationResponse();
        valid.requestId = "request.1";
        valid.title = "The road goes quiet";
        valid.summary = "The party finds a fresh lead.";
        valid.citedSourceIds = List.of("situation.border");

        assertTrue(NarrativeRealizationValidator.validate(request, valid).valid());
        assertTrue(NarrativeRealizationSerializer.toCanonicalJson(request)
                .contains("\"requestId\":\"request.1\""));

        NarrativeRealizationResponse invalid = new NarrativeRealizationResponse();
        invalid.requestId = "request.1";
        invalid.title = "The road goes quiet";
        invalid.summary = "The party finds a fresh lead.";
        invalid.citedSourceIds = List.of("hidden.secret");
        assertFalse(NarrativeRealizationValidator.validate(request, invalid).valid());
    }
}

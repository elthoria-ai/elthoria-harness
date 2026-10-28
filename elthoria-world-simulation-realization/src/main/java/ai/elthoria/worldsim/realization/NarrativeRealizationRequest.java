package ai.elthoria.worldsim.realization;

import ai.elthoria.contracts.simulation.WorldNarrativeCandidate;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bounded input envelope for an optional secondary narrative model.
 *
 * <p>The candidate is authoritative; the model may only provide presentation text that is
 * validated against this envelope. Hidden graph facts and mutation commands are deliberately
 * absent.</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({
        "schemaVersion", "requestId", "audience", "candidateSetId", "basisToken", "simulationId",
        "week", "candidate", "requiredFacts", "forbiddenFacts", "allowedEntityIds", "constraints"
})
public class NarrativeRealizationRequest {
    public static final String SCHEMA_VERSION = "elthoria.narrative-realization-request.v1";

    public String schemaVersion = SCHEMA_VERSION;
    public String requestId;
    public String audience = "PLAYER";
    public String candidateSetId;
    public String basisToken;
    public Long simulationId;
    public int week;
    public WorldNarrativeCandidate candidate;
    public List<String> requiredFacts = new ArrayList<>();
    public List<String> forbiddenFacts = new ArrayList<>();
    public List<String> allowedEntityIds = new ArrayList<>();
    public Map<String, Object> constraints = new LinkedHashMap<>();
}

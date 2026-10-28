package ai.elthoria.worldsim.realization;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/** Provider-neutral outcome of one optional secondary narrative realization attempt. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NarrativeRealizationResult(
        boolean available,
        boolean valid,
        List<String> errors,
        NarrativeRealizationResponse response,
        @JsonIgnore String rawAnswer
) {
    public NarrativeRealizationResult {
        errors = errors == null ? List.of() : List.copyOf(errors);
    }

    public static NarrativeRealizationResult unavailable(String reason) {
        return new NarrativeRealizationResult(false, false, List.of(reason), null, null);
    }

    public static NarrativeRealizationResult invalid(List<String> errors, String rawAnswer) {
        return new NarrativeRealizationResult(true, false, errors, null, rawAnswer);
    }

    public static NarrativeRealizationResult accepted(
            NarrativeRealizationResponse response,
            String rawAnswer) {
        return new NarrativeRealizationResult(true, true, List.of(), response, rawAnswer);
    }
}

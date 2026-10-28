package ai.elthoria.worldsim.realization;

import ai.elthoria.contracts.simulation.WorldNarrativeCandidate;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Validates that secondary-model output remains a presentation-only draft. */
public final class NarrativeRealizationValidator {

    private NarrativeRealizationValidator() {
    }

    public record ValidationResult(boolean valid, List<String> errors) {
        public ValidationResult {
            errors = errors == null ? List.of() : List.copyOf(errors);
        }
    }

    public static ValidationResult validate(
            NarrativeRealizationRequest request,
            NarrativeRealizationResponse response) {
        List<String> errors = new ArrayList<>();
        if (request == null) {
            errors.add("request is required");
        }
        if (response == null) {
            errors.add("response is required");
        }
        if (!errors.isEmpty()) {
            return new ValidationResult(false, errors);
        }
        if (request.requestId == null || !request.requestId.equals(response.requestId)) {
            errors.add("requestId does not match");
        }
        if (request.candidate == null) {
            errors.add("candidate is required");
        }
        if (blank(response.title)) {
            errors.add("title must not be blank");
        }
        if (blank(response.summary)) {
            errors.add("summary must not be blank");
        }
        int maxTitleCharacters = maxInt(request, "maxTitleCharacters", 120);
        int maxSummaryCharacters = maxInt(request, "maxSummaryCharacters", 900);
        int maxBeats = maxInt(request, "maxBeats", 5);
        if (response.title != null && response.title.length() > maxTitleCharacters) {
            errors.add("title exceeds the request limit");
        }
        if (response.summary != null && response.summary.length() > maxSummaryCharacters) {
            errors.add("summary exceeds the request limit");
        }
        if (response.beats != null && response.beats.size() > maxBeats) {
            errors.add("beats exceeds the request limit");
        }

        Set<String> allowed = new LinkedHashSet<>();
        if (request.candidate != null) {
            if (request.candidate.sourceId() != null) {
                allowed.add(request.candidate.sourceId());
            }
            allowed.addAll(request.allowedEntityIds == null ? List.of() : request.allowedEntityIds);
        }
        for (String citation : response.citedSourceIds == null ? List.<String>of() : response.citedSourceIds) {
            if (citation == null || !allowed.contains(citation)) {
                errors.add("citedSourceIds contains an id outside the request: " + citation);
            }
        }
        return new ValidationResult(errors.isEmpty(), errors);
    }

    private static int maxInt(NarrativeRealizationRequest request, String key, int fallback) {
        Object value = request.constraints == null ? null : request.constraints.get(key);
        if (value instanceof Number number) {
            return Math.max(1, number.intValue());
        }
        return fallback;
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}

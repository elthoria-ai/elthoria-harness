package ai.elthoria.worldsim.realization;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.ArrayList;
import java.util.List;

/** Presentation-only response accepted from a secondary narrative model. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NarrativeRealizationResponse {
    public String requestId;
    public String title;
    public String summary;
    public List<String> beats = new ArrayList<>();
    public List<String> citedSourceIds = new ArrayList<>();
}

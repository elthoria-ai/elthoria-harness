package ai.elthoria.models.dto;

import java.util.List;

/** Result of a Mythic GME investigation roll. */
public class InvestigationResult {
    public final String trigger;
    public final String detail;
    public final List<String> details;

    public InvestigationResult(String trigger, String detail) {
        this.trigger = trigger;
        this.detail = detail;
        this.details = detail != null ? List.of(detail) : List.of();
    }

    public InvestigationResult(String trigger, List<String> details) {
        this.trigger = trigger;
        this.details = details != null ? details : List.of();
        this.detail = this.details.isEmpty() ? null : this.details.get(0);
    }
}

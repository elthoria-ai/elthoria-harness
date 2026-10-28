package ai.elthoria.worldsim.dto;

import ai.elthoria.worldsim.model.PartyAction;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AdvanceWeekRequest {

    @Builder.Default
    private PartyAction partyAction = new PartyAction();

    /** Number of weeks to advance (1-8). */
    @Builder.Default
    private int weeks = 1;

    /**
     * Who asked for the week to turn — {@code SCHEDULER} when the sim's own clock did it,
     * otherwise the table. Recorded in the world event log so a reader can tell the weeks
     * that passed while they were away from the ones they sat through.
     */
    private String source;
}

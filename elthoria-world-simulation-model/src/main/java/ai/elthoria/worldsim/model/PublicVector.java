package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Publicly visible social standing of an agent. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PublicVector {

    /** How much public attention the agent currently draws. */
    @Builder.Default
    private double attention = 0.2;

    /** Active public scandal load. */
    @Builder.Default
    private double scandal = 0.0;

    /** Publicly perceived virtue. */
    @Builder.Default
    private double virtue = 0.5;
}

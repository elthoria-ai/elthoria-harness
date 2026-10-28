package ai.elthoria.worldsim.oracle;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Host-neutral request to inject a rollable table into a world simulation's oracle.
 *
 * <p>Providers resolve mythic/custom entries in the host. The resolved entries are then
 * snapshotted by {@link WorldOracleTablePolicy}, so later provider edits do not change
 * deterministic replays.</p>
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OracleTableInjectionRequest {

    /** mythic | custom | inline */
    @Builder.Default
    private String source = "inline";

    /** Mythic/custom table name to resolve, or display name for inline tables. */
    private String name;

    /** GM concept this table pushes into the world (defaults to the table name). */
    private String concept;

    /** How hard results from this table hit the world, 0..1. */
    @Builder.Default
    private double magnitude = 0.5;

    /** Selection weight among injected tables. */
    @Builder.Default
    private double weight = 1.0;

    /** world | npc | both */
    @Builder.Default
    private String applyTo = "both";

    /** Optional pressure-domain hints (war, famine, rumor, scheme, ...). */
    @Builder.Default
    private List<String> domains = new ArrayList<>();

    /** Inline entries (used when source=inline; ignored otherwise). */
    @Builder.Default
    private List<Entry> entries = new ArrayList<>();

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Entry {
        private String value;

        @Builder.Default
        private int weight = 1;
    }
}

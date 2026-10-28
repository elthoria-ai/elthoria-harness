package ai.elthoria.worldsim.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** Result of GM adjudication for a lore-vs-world constraint gap. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LoreConstraintResolutionResult {

    private boolean resolved;
    private LoreConstraintResolutionRequest.Action action;
    private String issueType;
    private String constraintKey;
    private String sourceKey;
    private String message;

    @Builder.Default
    private List<String> createdEntityIds = new ArrayList<>();

    @Builder.Default
    private List<String> updatedEntityIds = new ArrayList<>();

    @Builder.Default
    private List<Long> flaggedLoreEntryIds = new ArrayList<>();

    @Builder.Default
    private List<String> removedFactAtomKeys = new ArrayList<>();

    @Builder.Default
    private List<String> remainingIssueKeys = new ArrayList<>();
}

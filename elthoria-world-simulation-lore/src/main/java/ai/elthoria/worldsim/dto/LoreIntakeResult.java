package ai.elthoria.worldsim.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** Outcome of applying a lore-intake proposal to a live world simulation. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LoreIntakeResult {
    @Builder.Default
    private List<String> createdEntityIds = new ArrayList<>();
    @Builder.Default
    private List<String> updatedEntityIds = new ArrayList<>();
    private int appliedRelationCount;
    @Builder.Default
    private List<String> failedRelationKeys = new ArrayList<>();
    @Builder.Default
    private List<String> skippedEntityNames = new ArrayList<>();
    @Builder.Default
    private List<Long> loreEntryIds = new ArrayList<>();
    private String message;
    private LoreConstraintValidationResult validation;
}

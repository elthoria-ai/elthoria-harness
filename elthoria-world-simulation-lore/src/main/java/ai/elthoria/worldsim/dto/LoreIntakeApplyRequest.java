package ai.elthoria.worldsim.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** Confirmed lore-intake proposal to materialize into a world. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LoreIntakeApplyRequest {
    private String sourceText;
    @Builder.Default
    private boolean persistLore = true;
    @Builder.Default
    private List<LoreIntakePreview.Entity> entities = new ArrayList<>();
    @Builder.Default
    private List<LoreIntakePreview.Relation> relations = new ArrayList<>();
}

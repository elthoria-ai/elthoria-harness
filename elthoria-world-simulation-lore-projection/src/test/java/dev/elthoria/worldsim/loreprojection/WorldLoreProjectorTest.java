package dev.elthoria.worldsim.loreprojection;

import ai.elthoria.contracts.simulation.WorldLoreApplyCommand;
import ai.elthoria.contracts.simulation.WorldLoreApplyResult;
import ai.elthoria.contracts.simulation.WorldLoreConstraintResolutionCommand;
import ai.elthoria.contracts.simulation.WorldLoreIntakePreview;
import ai.elthoria.worldsim.dto.LoreConstraintValidationResult;
import ai.elthoria.worldsim.dto.LoreIntakePreview;
import ai.elthoria.worldsim.loreprojection.WorldLoreProjector;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorldLoreProjectorTest {

    @Test
    void projectsLegacyPreviewAndBuildsApplyRequest() {
        LoreIntakePreview preview = LoreIntakePreview.builder()
                .entities(List.of(LoreIntakePreview.Entity.builder()
                        .key("mara").kind("AGENT").name("Mara").confidence(0.9).build()))
                .relations(List.of(LoreIntakePreview.Relation.builder()
                        .relationType("trusts").subjectKey("mara").objectKey("party").confidence(0.8).build()))
                .skippedNames(List.of("old king"))
                .warnings(List.of("ambiguous"))
                .build();

        WorldLoreIntakePreview contract = WorldLoreProjector.preview(preview);
        assertEquals("mara", contract.entities().get(0).key());
        assertEquals("trusts", contract.relations().get(0).relationType());
        assertEquals("old king", contract.skippedNames().get(0));

        WorldLoreApplyCommand command = new WorldLoreApplyCommand(
                null, "text", false, contract.entities(), contract.relations());
        assertEquals("text", WorldLoreProjector.applyRequest(command).getSourceText());
        assertEquals(false, WorldLoreProjector.applyRequest(command).isPersistLore());
        assertEquals("mara", WorldLoreProjector.applyRequest(command).getEntities().get(0).getKey());
    }

    @Test
    void projectsValidationAndNormalizesResolutionDefaults() {
        LoreConstraintValidationResult validation = LoreConstraintValidationResult.builder()
                .consistent(false).entityCount(2).relationCount(1).issueCount(1)
                .issues(List.of(LoreConstraintValidationResult.Issue.builder()
                        .type("MISSING_ENTITY").key("mara").message("missing").confidence(0.5).build()))
                .build();
        assertEquals("MISSING_ENTITY", WorldLoreProjector.validate(validation).issues().get(0).type());

        WorldLoreConstraintResolutionCommand command =
                new WorldLoreConstraintResolutionCommand(null, "mara", null, null, null, null, null);
        assertEquals("RETCON_SIM", WorldLoreProjector.resolutionRequest(command).getAction().name());
    }
}

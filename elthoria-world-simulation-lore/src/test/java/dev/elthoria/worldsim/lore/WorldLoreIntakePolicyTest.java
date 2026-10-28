package dev.elthoria.worldsim.lore;

import ai.elthoria.worldsim.WorldSimManualEditor;
import ai.elthoria.worldsim.dto.LoreIntakePreview;
import ai.elthoria.worldsim.dto.LoreIntakeRequest;
import ai.elthoria.worldsim.engine.lore.LoreConstraintCompiler;
import ai.elthoria.worldsim.engine.lore.LoreConstraintValidator;
import ai.elthoria.worldsim.lore.WorldLoreIntakePolicy;
import ai.elthoria.worldsim.lore.WorldLoreReconciliationPolicy;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldLoreIntakePolicyTest {
    @Test
    void previewRemainsDeterministicAndMatchesExistingEntities() {
        LoreConstraintValidator validator = new LoreConstraintValidator();
        WorldSimState state = WorldSimState.builder().seed("policy").build();
        state.getFactions().put("faction.temple_of_dawn", SimFaction.builder()
                .id("faction.temple_of_dawn").name("Temple of Dawn").build());
        WorldLoreIntakePolicy policy = policy(validator);

        LoreIntakePreview preview = policy.preview(state,
                LoreIntakeRequest.builder().text("Faction: The Vermilion Accord — a spy network\\n"
                        + "The Temple of Dawn opposes the Vermilion Accord.").build());

        assertEquals("faction", preview.getEntities().get(0).getKind());
        assertTrue(preview.getEntities().stream()
                .anyMatch(entity -> "faction.temple_of_dawn".equals(entity.getMatchedEntityId())));
        assertTrue(preview.getRelations().stream().anyMatch(relation -> "opposes".equals(relation.getRelationType())));
    }

    @Test
    void emptyPreviewReportsMissingInputWithoutMutation() {
        WorldLoreIntakePolicy policy = policy(new LoreConstraintValidator());
        LoreIntakePreview preview = policy.preview(WorldSimState.builder().seed("empty").build(),
                LoreIntakeRequest.builder().text(" ").build());
        assertTrue(preview.getEntities().isEmpty());
        assertEquals("No lore text provided.", preview.getWarnings().get(0));
    }

    private WorldLoreIntakePolicy policy(LoreConstraintValidator validator) {
        WorldSimManualEditor editor = new WorldSimManualEditor();
        return new WorldLoreIntakePolicy(new LoreConstraintCompiler(), validator, editor,
                new WorldLoreReconciliationPolicy(validator, editor));
    }
}

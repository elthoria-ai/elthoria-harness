package dev.elthoria.worldsim.loreworkspace;

import ai.elthoria.contracts.simulation.WorldSimulationLoreWorkspace;
import ai.elthoria.worldsim.loreworkspace.WorldSimulationLoreWorkspaceInput;
import ai.elthoria.worldsim.loreworkspace.WorldSimulationLoreWorkspaceProjector;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationLoreWorkspaceProjectorTest {

    @Test
    void mergesBoundsAndSummarizesCampaignAndGlobalLorebooks() {
        WorldSimulationLoreWorkspaceInput.Lorebook campaign = new WorldSimulationLoreWorkspaceInput.Lorebook(
                12L, "Campaign lore", "Current canon", "campaign", 3L, true,
                4, 1200, true, "before", 8);
        WorldSimulationLoreWorkspaceInput.Lorebook global = new WorldSimulationLoreWorkspaceInput.Lorebook(
                22L, "Shared lore", "Inherited canon", "global", null, false,
                -2, -10, false, "after", 2);

        WorldSimulationLoreWorkspace workspace = WorldSimulationLoreWorkspaceProjector.project(
                new WorldSimulationLoreWorkspaceInput(
                        7L, 3L, "Emberfall", 5,
                        List.of(campaign), List.of(global),
                        List.of(
                                new WorldSimulationLoreWorkspaceInput.Entry(12L, true),
                                new WorldSimulationLoreWorkspaceInput.Entry(12L, false),
                                new WorldSimulationLoreWorkspaceInput.Entry(22L, true)
                        )));

        assertEquals(WorldSimulationLoreWorkspace.SCHEMA_VERSION, workspace.schemaVersion());
        assertEquals("Emberfall lore", workspace.title());
        assertEquals(2, workspace.summary().lorebookCount());
        assertEquals(1, workspace.summary().campaignLorebookCount());
        assertEquals(1, workspace.summary().inheritedGlobalLorebookCount());
        assertEquals(3, workspace.summary().entryCount());
        assertEquals(2, workspace.summary().enabledEntryCount());
        assertEquals(1200, workspace.summary().enabledTokenBudget());
        assertEquals(true, workspace.lorebooks().get(0).editable());
        assertEquals(2, workspace.lorebooks().get(0).entryCount());
        assertEquals(4, workspace.lorebooks().get(0).scanDepth());
        assertTrue(workspace.actions().stream().anyMatch(action -> "create_campaign_lorebook".equals(action.actionId())));
    }

    @Test
    void returnsEmptyWorkspaceWhenInputIsMissing() {
        WorldSimulationLoreWorkspace workspace = WorldSimulationLoreWorkspaceProjector.project(null);

        assertEquals(WorldSimulationLoreWorkspace.SCHEMA_VERSION, workspace.schemaVersion());
        assertEquals(0, workspace.week());
        assertTrue(workspace.lorebooks().isEmpty());
        assertTrue(workspace.actions().stream()
                .filter(action -> "create_campaign_lorebook".equals(action.actionId()))
                .allMatch(action -> !action.enabled()));
    }
}

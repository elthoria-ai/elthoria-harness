package dev.elthoria.worldsim;

import ai.elthoria.worldsim.WorldSimManualEditor;
import ai.elthoria.worldsim.dto.WorldEntityRequest;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimManualEditorTest {

    private final WorldSimManualEditor editor = new WorldSimManualEditor();

    @Test
    void externalConsumerCanBuildLinkedWorldEntities() {
        WorldSimState state = state("linked");

        String regionId = editor.addEntity(state, request("region", "Ash Coast"));
        String settlementId = editor.addEntity(state, WorldEntityRequest.builder()
                .kind("settlement")
                .name("Lantern Harbor")
                .regionId(regionId)
                .hexCoordinate("4,7")
                .danger(0.3)
                .build());
        String factionId = editor.addEntity(state, WorldEntityRequest.builder()
                .kind("faction")
                .name("Harbor Watch")
                .power(0.72)
                .build());
        String agentId = editor.addEntity(state, WorldEntityRequest.builder()
                .kind("agent")
                .name("Captain Vey")
                .role("FACTION_HEAD")
                .regionId(settlementId)
                .factionId(factionId)
                .importanceTags(List.of("campaign_anchor"))
                .skills(Map.of("influence", 0.83))
                .build());

        assertEquals(regionId, state.getSettlements().get(settlementId).getRegionId());
        assertTrue(state.getRegions().get(regionId).getSettlementIds().contains(settlementId));
        assertEquals(factionId, state.getAgents().get(agentId).getFactionId());
        assertEquals(agentId, state.getFactions().get(factionId).getHeadAgentId());
        assertEquals(AgentRole.FACTION_HEAD, state.getAgents().get(agentId).getRole());
        assertTrue(state.getAgents().get(agentId).isPersistent());
        assertTrue(state.getAgents().get(agentId).getImportanceTags().contains("campaign_anchor"));
    }

    @Test
    void generatedAgentVectorsAreDeterministicAcrossHosts() {
        WorldEntityRequest request = WorldEntityRequest.builder()
                .kind("agent")
                .name("Mira Vale")
                .role("ALLY")
                .build();
        WorldSimState first = state("stable");
        WorldSimState second = state("stable");

        String firstId = editor.addEntity(first, request);
        String secondId = editor.addEntity(second, request);

        assertEquals(firstId, secondId);
        assertEquals(first.getAgents().get(firstId), second.getAgents().get(secondId));
    }

    @Test
    void updateAndRemoveMaintainCrossEntityLinks() {
        WorldSimState state = state("links");
        String firstRegion = editor.addEntity(state, request("region", "North Reach"));
        String secondRegion = editor.addEntity(state, request("region", "South Reach"));
        String settlement = editor.addEntity(state, WorldEntityRequest.builder()
                .kind("settlement")
                .name("Waystone")
                .regionId(firstRegion)
                .build());
        String faction = editor.addEntity(state, request("faction", "Wayfarers"));
        String agent = editor.addEntity(state, WorldEntityRequest.builder()
                .kind("agent")
                .name("Teren")
                .factionId(faction)
                .build());

        editor.updateEntity(state, settlement, WorldEntityRequest.builder().regionId(secondRegion).build());
        editor.removeEntity(state, faction);

        assertFalse(state.getRegions().get(firstRegion).getSettlementIds().contains(settlement));
        assertTrue(state.getRegions().get(secondRegion).getSettlementIds().contains(settlement));
        assertNull(state.getAgents().get(agent).getFactionId());
        assertFalse(state.getAgents().get(agent).getFactionIds().contains(faction));
    }

    @Test
    void loreRumorAndSecretKindsArePortableAuthoringOperations() {
        WorldSimState state = state("narrative");

        String artifact = editor.addEntity(state, request("artifact", "Crown of Ash"));
        String deity = editor.addEntity(state, request("deity", "Velatha"));
        String rumor = editor.addEntity(state, WorldEntityRequest.builder()
                .kind("rumor")
                .summary("The crown has awakened.")
                .truthValue(1.4)
                .build());
        String secret = editor.addEntity(state, WorldEntityRequest.builder()
                .kind("secret")
                .name("The Ember Oath")
                .summary("The harbor watch serves Velatha.")
                .build());

        assertEquals("Artifact", state.getLoreObjects().get(artifact).getOntologyType());
        assertEquals("Deity", state.getLoreObjects().get(deity).getOntologyType());
        assertEquals(1.0, state.getRumors().get(rumor).getTruthValue(), 1e-9);
        assertNotNull(state.getIntrigueSecrets().get(secret));
    }

    @Test
    void invalidRequestsFailWithStableDiagnostics() {
        WorldSimState state = state("invalid");

        IllegalArgumentException missingName = assertThrows(IllegalArgumentException.class,
                () -> editor.addEntity(state, WorldEntityRequest.builder().kind("agent").build()));
        IllegalArgumentException unknownKind = assertThrows(IllegalArgumentException.class,
                () -> editor.addEntity(state, request("portal", "Moon Gate")));
        IllegalArgumentException missingEntity = assertThrows(IllegalArgumentException.class,
                () -> editor.updateEntity(state, "agent.missing", WorldEntityRequest.builder().build()));

        assertEquals("name is required for kind agent", missingName.getMessage());
        assertTrue(unknownKind.getMessage().contains("unknown kind 'portal'"));
        assertEquals("no entity with id 'agent.missing'", missingEntity.getMessage());
    }

    private WorldSimState state(String seed) {
        return WorldSimState.builder()
                .runId("run." + seed)
                .seed(seed)
                .build();
    }

    private WorldEntityRequest request(String kind, String name) {
        return WorldEntityRequest.builder().kind(kind).name(name).build();
    }
}

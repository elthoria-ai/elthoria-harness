package dev.elthoria.worldsim.lore;

import ai.elthoria.worldsim.WorldSimManualEditor;
import ai.elthoria.worldsim.dto.LoreConstraintResolutionRequest;
import ai.elthoria.worldsim.dto.LoreConstraintResolutionResult;
import ai.elthoria.worldsim.dto.LoreConstraintValidationResult;
import ai.elthoria.worldsim.engine.lore.LoreConstraintManifest;
import ai.elthoria.worldsim.engine.lore.LoreConstraintValidator;
import ai.elthoria.worldsim.lore.WorldLoreReconciliationPolicy;
import ai.elthoria.worldsim.model.FactionRelation;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldFact;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldLoreReconciliationPolicyTest {

    private final WorldLoreReconciliationPolicy policy =
            new WorldLoreReconciliationPolicy(
                    new LoreConstraintValidator(), new WorldSimManualEditor());

    @Test
    void applyManifestProjectsEverySupportedRelationAndRemainsIdempotent() {
        WorldSimState state = WorldSimState.builder().seed("lore_projection").build();
        state.getRegions().put("region.emberfall", SimRegion.builder()
                .id("region.emberfall").name("Emberfall").build());
        state.getSettlements().put("settlement.thornkeep", SimSettlement.builder()
                .id("settlement.thornkeep").name("Thornkeep").build());
        state.getAgents().put("agent.duke_arven", SimAgent.builder()
                .id("agent.duke_arven").name("Duke Arven").build());
        state.getFactions().put("faction.temple_of_dawn", SimFaction.builder()
                .id("faction.temple_of_dawn").name("Temple of Dawn").type("temple").build());
        state.getHouses().put("house.house_veyra", SimHouse.builder()
                .id("house.house_veyra").name("House Veyra").status(0.6).build());

        LoreConstraintManifest manifest = new LoreConstraintManifest(
                List.of(
                        entity("region.emberfall", "Emberfall", "Region"),
                        entity("settlement.thornkeep", "Thornkeep", "Settlement"),
                        entity("agent.duke_arven", "Duke Arven", "Person"),
                        entity("faction.temple_of_dawn", "Temple of Dawn", "Organization"),
                        entity("house.house_veyra", "House Veyra", "House"),
                        entity("artifact.crown_of_ash", "Crown of Ash", "Artifact"),
                        entity("deity.goddess_velatha", "Goddess Velatha", "Deity")),
                List.of(
                        relation("located_in", "settlement.thornkeep", "region.emberfall"),
                        relation("located_in", "agent.duke_arven", "settlement.thornkeep"),
                        relation("serves", "agent.duke_arven", "faction.temple_of_dawn"),
                        relation("opposes", "faction.temple_of_dawn", "house.house_veyra"),
                        relation("descended_from", "agent.duke_arven", "house.house_veyra"),
                        relation("worships", "agent.duke_arven", "deity.goddess_velatha"),
                        relation("owns_artifact", "agent.duke_arven", "artifact.crown_of_ash")));

        LoreConstraintResolutionResult first = policy.applyManifest(state, manifest);
        LoreConstraintResolutionResult second = policy.applyManifest(state, manifest);

        assertTrue(first.isResolved());
        assertTrue(second.isResolved());
        assertTrue(second.getCreatedEntityIds().isEmpty());
        assertTrue(first.getCreatedEntityIds().contains("artifact.crown_of_ash"));
        assertTrue(first.getCreatedEntityIds().contains("deity.goddess_velatha"));
        assertEquals("region.emberfall",
                state.getSettlements().get("settlement.thornkeep").getRegionId());
        assertEquals(1, state.getRegions().get("region.emberfall").getSettlementIds().stream()
                .filter("settlement.thornkeep"::equals).count());
        assertEquals("settlement.thornkeep",
                state.getAgents().get("agent.duke_arven").getLocationId());
        assertEquals("faction.temple_of_dawn",
                state.getAgents().get("agent.duke_arven").getFactionId());
        assertEquals(1, state.getAgents().get("agent.duke_arven").getFactionIds().stream()
                .filter("faction.temple_of_dawn"::equals).count());
        assertEquals("house.house_veyra",
                state.getAgents().get("agent.duke_arven").getHouseId());
        assertEquals(1, state.getHouses().get("house.house_veyra").getMemberAgentIds().stream()
                .filter("agent.duke_arven"::equals).count());
        assertEquals("agent.duke_arven",
                state.getLoreObjects().get("artifact.crown_of_ash").getHolderId());
        assertEquals(1, state.getLoreObjects().get("artifact.crown_of_ash").getClaimantIds().stream()
                .filter("agent.duke_arven"::equals).count());
        assertEquals("agent.duke_arven",
                state.getLoreObjects().get("deity.goddess_velatha").getHolderId());
        assertEquals(1, state.getLoreObjects().get("deity.goddess_velatha").getClaimantIds().stream()
                .filter("agent.duke_arven"::equals).count());
        assertEquals(1, state.getFactionRelations().size());
        assertTrue(state.getFactionRelations().values().stream()
                .allMatch(value -> value.getStance() == FactionRelation.Stance.Hostile));
    }

    @Test
    void resolveRetconMaterializesEntitiesReportsRecoveryAndClearsDiagnostic() {
        LoreConstraintManifest manifest = new LoreConstraintManifest(
                List.of(
                        entity("house.house_veyra", "House Veyra", "House"),
                        entity("faction.temple_of_dawn", "Temple of Dawn", "Faction")),
                List.of(relation(
                        "serves", "house.house_veyra", "faction.temple_of_dawn")));
        WorldSimState state = WorldSimState.builder().seed("lore_retcon").build();
        String relationKey = "house.house_veyra|serves|faction.temple_of_dawn";
        String atomKey = "LoreConstraintMISSING_RELATION(" + relationKey + ")";
        state.getWorldFacts().add(WorldFact.builder()
                .atomKey(atomKey)
                .observed(true)
                .supportingRuleIds(List.of("lore.constraint.validation"))
                .build());

        LoreConstraintValidationResult before = policy.validate(state, manifest);
        LoreConstraintResolutionResult result = policy.resolve(
                state,
                manifest,
                LoreConstraintResolutionRequest.builder()
                        .atomKey(atomKey)
                        .action(LoreConstraintResolutionRequest.Action.RETCON_SIM)
                        .build());

        assertFalse(before.isConsistent());
        assertEquals(2, before.getIssueCount());
        assertEquals(1, before.getRecovery().getExpectedRelationCount());
        assertEquals(0, before.getRecovery().getRecoveredRelationCount());
        assertTrue(result.isResolved());
        assertEquals(2, result.getCreatedEntityIds().size());
        assertTrue(result.getRemainingIssueKeys().isEmpty());
        assertEquals(List.of(atomKey), result.getRemovedFactAtomKeys());
        assertTrue(state.getWorldFacts().isEmpty());
        assertEquals("faction.temple_of_dawn",
                state.getHouses().get("house.house_veyra").getFactionId());
        assertEquals(1, policy.validate(state, manifest)
                .getRecovery().getRecoveredRelationCount());
    }

    @Test
    void unsupportedRelationCannotBeReportedAsDeterministicallyRepaired() {
        LoreConstraintManifest manifest = new LoreConstraintManifest(
                List.of(
                        entity("faction.first", "First Faction", "Faction"),
                        entity("faction.second", "Second Faction", "Faction")),
                List.of(relation("allied_with", "faction.first", "faction.second")));
        WorldSimState state = WorldSimState.builder().seed("unsupported_lore_relation").build();

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> policy.resolve(
                        state,
                        manifest,
                        LoreConstraintResolutionRequest.builder()
                                .constraintKey("faction.first|allied_with|faction.second")
                                .build()));

        assertTrue(error.getMessage().contains("cannot be repaired deterministically"));
    }

    private LoreConstraintManifest.RequiredEntity entity(
            String key, String name, String ontologyType) {
        return new LoreConstraintManifest.RequiredEntity(
                key, name, ontologyType, "lore.entry.1", 1.0);
    }

    private LoreConstraintManifest.RequiredRelation relation(
            String type, String subject, String object) {
        return new LoreConstraintManifest.RequiredRelation(
                type, subject, object, "lore.entry.1", 1.0);
    }
}

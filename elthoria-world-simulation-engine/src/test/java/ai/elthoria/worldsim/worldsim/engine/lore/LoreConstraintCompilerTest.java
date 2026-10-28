package ai.elthoria.worldsim.engine.lore;

import ai.elthoria.models.LorebookEntry;
import ai.elthoria.worldsim.model.FactionRelation;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimLoreObject;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.kompile.graph.reasoning.simulation.GroundTruthManifest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoreConstraintCompilerTest {

    private final LoreConstraintCompiler compiler = new LoreConstraintCompiler();
    private final LoreConstraintValidator validator = new LoreConstraintValidator();

    @Test
    void compilesLorebookEntriesIntoRequiredEntitiesAndGroundTruthEdges() {
        LoreConstraintManifest manifest = compiler.compile(List.of(entry(101L,
                "House Veyra, Marsh Cult",
                "Duchy of Veyra is located in the Blackfen Marsh. "
                        + "House Veyra serves the Temple of Dawn. "
                        + "The Marsh Cult opposes House Veyra.")));

        Set<String> entityKeys = manifest.requiredEntities().stream()
                .map(LoreConstraintManifest.RequiredEntity::key)
                .collect(Collectors.toSet());
        assertTrue(entityKeys.contains("region.duchy_of_veyra"));
        assertTrue(entityKeys.contains("region.blackfen_marsh"));
        assertTrue(entityKeys.contains("house.house_veyra"));
        assertTrue(entityKeys.contains("faction.temple_of_dawn"));
        assertTrue(entityKeys.contains("faction.marsh_cult"));

        Set<String> relationKeys = manifest.requiredRelations().stream()
                .map(LoreConstraintManifest.RequiredRelation::key)
                .collect(Collectors.toSet());
        assertTrue(relationKeys.contains("region.duchy_of_veyra|located_in|region.blackfen_marsh"));
        assertTrue(relationKeys.contains("house.house_veyra|serves|faction.temple_of_dawn"));
        assertTrue(relationKeys.contains("faction.marsh_cult|opposes|house.house_veyra"));

        GroundTruthManifest groundTruth = manifest.toGroundTruthManifest();
        assertEquals(manifest.requiredRelations().size(), groundTruth.expectedInferredEdges().size());
    }

    @Test
    void validationReportsLoreRequiredEntitiesMissingFromWorld() {
        LoreConstraintManifest manifest = compiler.compile(List.of(entry(102L,
                "House Veyra",
                "House Veyra serves the Temple of Dawn.")));

        LoreConstraintManifest.ValidationReport report = validator.validate(
                manifest, WorldSimState.builder().seed("missing_lore_entities").build());

        assertFalse(report.consistent());
        assertEquals(2, report.missingEntities().size());
        assertTrue(report.missingEntities().stream()
                .anyMatch(issue -> issue.key().equals("house.house_veyra")));
        assertTrue(report.missingEntities().stream()
                .anyMatch(issue -> issue.key().equals("faction.temple_of_dawn")));
        assertEquals(1, report.recoveryScore().expectedRelationCount());
        assertEquals(0, report.recoveryScore().recoveredRelationCount());
        assertEquals(0.0, report.recoveryScore().inferredF1());
    }

    @Test
    void commentMarkerSuppressesSpecificConstraint() {
        LorebookEntry entry = entry(104L,
                "House Veyra, Temple of Dawn",
                "House Veyra serves the Temple of Dawn.");
        entry.setComment("[world-sim:ignore-constraint:house.house_veyra|serves|faction.temple_of_dawn]");

        LoreConstraintManifest manifest = compiler.compile(List.of(entry));

        assertTrue(manifest.requiredEntities().stream()
                .anyMatch(entity -> entity.key().equals("house.house_veyra")));
        assertTrue(manifest.requiredRelations().stream()
                .noneMatch(relation -> relation.key().equals("house.house_veyra|serves|faction.temple_of_dawn")));
    }

    @Test
    void validationMatchesConservativeShortAliases() {
        LoreConstraintManifest manifest = compiler.compile(List.of(entry(103L,
                "House Veyra, Temple of Dawn",
                "House Veyra serves the Temple of Dawn.")));
        WorldSimState state = WorldSimState.builder().seed("satisfied_lore_aliases").build();
        state.getFactions().put("faction.dawn", SimFaction.builder()
                .id("faction.dawn")
                .name("Dawn")
                .type("temple")
                .build());
        state.getHouses().put("house.veyra", SimHouse.builder()
                .id("house.veyra")
                .name("Veyra")
                .factionId("faction.dawn")
                .build());

        LoreConstraintManifest.ValidationReport report = validator.validate(manifest, state);

        assertTrue(report.consistent(), () -> "Expected no validation issues but got " + report.issues());
        assertEquals(1, report.recoveryScore().expectedRelationCount());
        assertEquals(1, report.recoveryScore().recoveredRelationCount());
        assertEquals(1.0, report.recoveryScore().inferredF1());
    }

    @Test
    void validationAcceptsSatisfiedLocatedServesAndOpposesRelations() {
        LoreConstraintManifest manifest = compiler.compile(List.of(entry(104L,
                "House Veyra, Marsh Cult",
                "House Veyra is located in the Blackfen Marsh. "
                        + "House Veyra serves the Temple of Dawn. "
                        + "The Marsh Cult opposes the Temple of Dawn.")));
        WorldSimState state = WorldSimState.builder().seed("satisfied_lore_manifest").build();
        state.getRegions().put("region.blackfen_marsh", SimRegion.builder()
                .id("region.blackfen_marsh").name("Blackfen Marsh").build());
        state.getFactions().put("faction.temple_of_dawn", SimFaction.builder()
                .id("faction.temple_of_dawn").name("Temple of Dawn").type("temple").build());
        state.getFactions().put("faction.marsh_cult", SimFaction.builder()
                .id("faction.marsh_cult").name("Marsh Cult").type("cult").build());
        state.getHouses().put("house.house_veyra", SimHouse.builder()
                .id("house.house_veyra")
                .name("House Veyra")
                .regionId("region.blackfen_marsh")
                .factionId("faction.temple_of_dawn")
                .build());
        state.getFactionRelations().put("faction.marsh_cult->faction.temple_of_dawn",
                FactionRelation.builder()
                        .id("faction.marsh_cult->faction.temple_of_dawn")
                        .sourceFactionId("faction.marsh_cult")
                        .targetFactionId("faction.temple_of_dawn")
                        .stance(FactionRelation.Stance.Hostile)
                        .tension(0.7)
                        .build());

        LoreConstraintManifest.ValidationReport report = validator.validate(manifest, state);

        assertTrue(report.consistent(), () -> "Expected no validation issues but got " + report.issues());
        assertEquals(3, report.recoveryScore().expectedRelationCount());
        assertEquals(3, report.recoveryScore().recoveredRelationCount());
        assertEquals(1.0, report.recoveryScore().inferredF1());
    }

    @Test
    void validationAcceptsSatisfiedDescendedFromAndWorshipsRelations() {
        LoreConstraintManifest manifest = compiler.compile(List.of(entry(105L,
                "Duke Arven, House Veyra, Temple of Dawn",
                "Duke Arven descended from House Veyra. "
                        + "Duke Arven worships the Temple of Dawn.")));
        WorldSimState state = WorldSimState.builder().seed("satisfied_lore_lineage_worship").build();
        state.getAgents().put("agent.duke_arven", SimAgent.builder()
                .id("agent.duke_arven")
                .name("Duke Arven")
                .houseId("house.house_veyra")
                .factionId("faction.temple_of_dawn")
                .build());
        state.getHouses().put("house.house_veyra", SimHouse.builder()
                .id("house.house_veyra")
                .name("House Veyra")
                .memberAgentIds(new java.util.ArrayList<>(List.of("agent.duke_arven")))
                .build());
        state.getFactions().put("faction.temple_of_dawn", SimFaction.builder()
                .id("faction.temple_of_dawn")
                .name("Temple of Dawn")
                .type("temple")
                .build());

        LoreConstraintManifest.ValidationReport report = validator.validate(manifest, state);

        assertTrue(report.consistent(), () -> "Expected no validation issues but got " + report.issues());
    }

    @Test
    void validationAcceptsSatisfiedDeityWorshipRelation() {
        LoreConstraintManifest manifest = compiler.compile(List.of(entry(106L,
                "Duke Arven, Goddess Velatha",
                "Duke Arven worships Goddess Velatha.")));
        WorldSimState state = WorldSimState.builder().seed("satisfied_lore_deity").build();
        state.getAgents().put("agent.duke_arven", SimAgent.builder()
                .id("agent.duke_arven")
                .name("Duke Arven")
                .build());
        state.getLoreObjects().put("deity.goddess_velatha", SimLoreObject.builder()
                .id("deity.goddess_velatha")
                .name("Goddess Velatha")
                .ontologyType("Deity")
                .claimantIds(new java.util.ArrayList<>(List.of("agent.duke_arven")))
                .build());

        LoreConstraintManifest.ValidationReport report = validator.validate(manifest, state);

        assertTrue(report.consistent(), () -> "Expected no validation issues but got " + report.issues());
    }

    @Test
    void validationAcceptsSatisfiedOwnsArtifactRelation() {
        LoreConstraintManifest manifest = compiler.compile(List.of(entry(107L,
                "Duke Arven, Crown of Ash",
                "Duke Arven owns the Crown of Ash.")));
        WorldSimState state = WorldSimState.builder().seed("satisfied_lore_artifact").build();
        state.getAgents().put("agent.duke_arven", SimAgent.builder()
                .id("agent.duke_arven")
                .name("Duke Arven")
                .build());
        state.getLoreObjects().put("artifact.crown_of_ash", SimLoreObject.builder()
                .id("artifact.crown_of_ash")
                .name("Crown of Ash")
                .ontologyType("Artifact")
                .holderId("agent.duke_arven")
                .build());

        LoreConstraintManifest.ValidationReport report = validator.validate(manifest, state);

        assertTrue(report.consistent(), () -> "Expected no validation issues but got " + report.issues());
    }

    private LorebookEntry entry(Long id, String keys, String content) {
        return LorebookEntry.builder()
                .id(id)
                .lorebookId(1L)
                .keys(keys)
                .content(content)
                .enabled(true)
                .insertionOrder(10)
                .build();
    }
}

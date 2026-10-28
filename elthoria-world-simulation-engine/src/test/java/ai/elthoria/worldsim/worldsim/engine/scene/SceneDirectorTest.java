package ai.elthoria.worldsim.engine.scene;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.EntityState;
import ai.elthoria.worldsim.model.LocationState;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.OpenSchemaDimension;
import ai.elthoria.worldsim.model.OpenSchemaProfile;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SceneTurn;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.TrajectoryMetrics;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The scene layer (EvolvingWorld, arXiv:2607.17250) has to hold three properties that the rest of
 * this simulator depends on: a week replays identically from its seed, character profiles only
 * change once the hidden tracker has enough evidence, and a scene may only touch the location it
 * was staged at.
 */
class SceneDirectorTest {

    @Test
    void sameSeedReplaysTheSameScenesTurnForTurn() {
        WorldSimState first = sceneReadyState();
        WorldSimState second = sceneReadyState();

        List<Scene> a = director().stageWeek(first, rngFor(first));
        List<Scene> b = director().stageWeek(second, rngFor(second));

        assertFalse(a.isEmpty(), "the fixture's week-3 incident should warrant at least one scene");
        assertEquals(transcript(a), transcript(b));
        // And the scenes actually played out rather than opening and closing empty.
        assertTrue(a.stream().allMatch(scene -> scene.getTurns().size() >= 2));
        assertTrue(a.stream().anyMatch(scene -> !scene.getWorldChanges().isEmpty()));
    }

    @Test
    void everyScenePlayedIsLoggedToTheTrajectoryAndTheLedger() {
        WorldSimState state = sceneReadyState();
        List<Scene> played = director().stageWeek(state, rngFor(state));

        assertEquals(played.size(), state.getSceneTrajectory().getScenes().size());
        assertEquals(played.size(), state.getSceneTrajectory().getTotalScenes());
        assertEquals(state.getWeek(), state.getSceneTrajectory().getLastPlayedWeek());
        assertEquals(played.size(), state.getEventLedger().stream()
                .filter(event -> event.getType() == SimEvent.Type.SCENE_PLAYED).count());
    }

    @Test
    void anchorsNeverMoveAndSlowDimensionsWaitForEvidenceToAccumulate() {
        WorldSimState state = sceneReadyState();
        SceneDirector director = director();

        // A single scene must not be able to rewrite who someone fundamentally is.
        director.stageWeek(state, rngFor(state));
        for (SimAgent agent : state.getAgents().values()) {
            if (agent.getProfile() == null) {
                continue;
            }
            OpenSchemaDimension temperament = agent.getProfile().dimension("temperament");
            if (temperament != null) {
                assertEquals(0, temperament.getRevisions(),
                        "a Slow dimension must not be rewritten off one scene");
            }
        }
        // The evidence is not discarded — it is parked in the tracker.
        assertTrue(state.getAgents().values().stream()
                        .anyMatch(agent -> agent.getHiddenTracker() != null
                                && !agent.getHiddenTracker().pending().isEmpty()),
                "sub-threshold evidence should be buffered rather than dropped");

        // Weeks of the same pressure eventually do change people — but never the anchors.
        for (int week = 4; week < 12; week++) {
            advanceTo(state, week);
            director.stageWeek(state, rngFor(state));
        }
        for (SimAgent agent : state.getAgents().values()) {
            if (agent.getProfile() == null) {
                continue;
            }
            for (OpenSchemaDimension dimension : agent.getProfile().getDimensions().values()) {
                if (!dimension.isEvolvable()) {
                    assertEquals(0, dimension.getRevisions(),
                            "anchor '" + dimension.getKey() + "' must never be rewritten");
                }
            }
        }
        assertTrue(state.getAgents().values().stream()
                        .anyMatch(agent -> agent.getProfile() != null
                                && agent.getProfile().getDimensions().values().stream()
                                        .anyMatch(dimension -> dimension.getRevisions() > 0)),
                "sustained pressure across many weeks should change somebody");
    }

    @Test
    void promotedEvidenceCarriesTheSceneThatJustifiedIt() {
        WorldSimState state = sceneReadyState();
        SceneDirector director = director();
        for (int week = 3; week < 12; week++) {
            advanceTo(state, week);
            director.stageWeek(state, rngFor(state));
        }

        List<String> sceneIds = state.getSceneTrajectory().getScenes().stream()
                .map(Scene::getId).toList();
        for (SimAgent agent : state.getAgents().values()) {
            if (agent.getProfile() == null) {
                continue;
            }
            for (OpenSchemaDimension dimension : agent.getProfile().getDimensions().values()) {
                if (dimension.getRevisions() > 0) {
                    assertFalse(dimension.getProvenance().isEmpty(),
                            "a rewritten dimension must say what justified it");
                    assertTrue(dimension.getProvenance().stream().anyMatch(sceneIds::contains),
                            "provenance should trace to a retained scene");
                }
            }
        }

        // Evidence over the threshold is eligible, not entitled: a character who rewrote three
        // dimensions in one scene is the lurching the buffer exists to stop, so a scene commits
        // at most maxPromotionsPerScene rewrites per character and the rest wait their turn.
        int cap = state.getGameSettings().getSceneLayer().getMaxPromotionsPerScene();
        for (Scene scene : state.getSceneTrajectory().getScenes()) {
            Map<String, Integer> rewritesPerCharacter = new LinkedHashMap<>();
            for (String change : scene.getCharacterChanges()) {
                String who = change.contains(" — ") ? change.substring(0, change.indexOf(" — ")) : change;
                rewritesPerCharacter.merge(who, 1, Integer::sum);
            }
            rewritesPerCharacter.forEach((who, count) -> assertTrue(count <= cap,
                    "scene " + scene.getId() + " rewrote " + count + " dimensions of " + who
                            + " at once, over the cap of " + cap));
        }

        // Whatever waited was still held as evidence rather than dropped on the floor.
        assertTrue(state.getAgents().values().stream()
                        .filter(agent -> agent.getHiddenTracker() != null)
                        .anyMatch(agent -> !agent.getHiddenTracker().getPromotionLog().isEmpty()),
                "nine weeks of granary-fire pressure should have promoted something somewhere");
    }

    @Test
    void aSceneOnlyChangesTheLocationItWasStagedAt() {
        WorldSimState state = sceneReadyState();
        SceneDirector director = director();
        for (int week = 3; week < 8; week++) {
            advanceTo(state, week);
            director.stageWeek(state, rngFor(state));
        }

        Map<String, String> sceneLocations = new LinkedHashMap<>();
        for (Scene scene : state.getSceneTrajectory().getScenes()) {
            sceneLocations.put(scene.getId(), scene.getLocationId());
        }
        assertFalse(sceneLocations.isEmpty());

        for (LocationState location : state.getLocationStates().values()) {
            for (LocationState.LocationChange change : location.getChangeLog()) {
                String stagedAt = sceneLocations.get(change.getSceneId());
                if (stagedAt != null) {
                    assertEquals(stagedAt, location.getId(),
                            "scene " + change.getSceneId() + " wrote to a location it was not staged at");
                }
            }
            for (EntityState entity : location.sortedEntities()) {
                if (entity.getLastChangedSceneId() != null) {
                    String stagedAt = sceneLocations.get(entity.getLastChangedSceneId());
                    if (stagedAt != null) {
                        assertEquals(stagedAt, location.getId(),
                                "entity " + entity.getId() + " was changed by an off-site scene");
                    }
                }
            }
        }
    }

    @Test
    void trajectoryScoresStayInRangeAndFlagNothingStructurallyBroken() {
        WorldSimState state = sceneReadyState();
        SceneDirector director = director();
        for (int week = 3; week < 8; week++) {
            advanceTo(state, week);
            director.stageWeek(state, rngFor(state));
        }

        TrajectoryMetrics metrics = new TrajectoryEvaluator().evaluate(state);
        assertNotNull(metrics);
        assertTrue(metrics.getScenesScored() > 0);
        assertTrue(metrics.getTurnsScored() > 0);
        for (double value : new double[]{
                metrics.getProfileFidelity(), metrics.getSpeakingStyleFidelity(),
                metrics.getMotivationDrivenBehavior(), metrics.getProfileUpdateFidelity(),
                metrics.getProfileEvolutionSmoothness(), metrics.getEnvironmentAwareness(),
                metrics.getEnvironmentalUtilization(), metrics.getContextualResponsiveness(),
                metrics.getNarrativeProgression(), metrics.getMotivationQuality(),
                metrics.getCharacterInstructionCompliance(), metrics.getCastSelectionRationality(),
                metrics.getLocationScenarioRationality(), metrics.getSceneContinuity(),
                metrics.getTurnOrchestration(), metrics.getGlobalUpdateSensitivity(),
                metrics.getGlobalStateAccuracy(), metrics.getLocationUpdateSensitivity(),
                metrics.getLocationStateAccuracy(), metrics.getWorldInstructionCompliance(),
                metrics.getCharacterScore(), metrics.getWorldScore(), metrics.getAverage()}) {
            assertTrue(value >= 0.0 && value <= 100.0, "metric out of 0..100: " + value);
        }
        // Instruction compliance is structural: a well-formed run has no malformed turns or plans.
        assertEquals(100.0, metrics.getCharacterInstructionCompliance(), 1e-9);
        assertEquals(100.0, metrics.getWorldInstructionCompliance(), 1e-9);
        // Scoring is itself deterministic.
        assertEquals(metrics.getAverage(), new TrajectoryEvaluator().evaluate(state).getAverage(), 1e-9);
    }

    @Test
    void disablingTheLayerStagesNothing() {
        WorldSimState state = sceneReadyState();
        state.getGameSettings().getSceneLayer().setEnabled(false);

        assertTrue(director().stageWeek(state, rngFor(state)).isEmpty());
        assertTrue(state.getSceneTrajectory().getScenes().isEmpty());
        assertTrue(state.getLocationStates().isEmpty());
    }

    /**
     * The paper's other acting unit. A faction is not just a label its members carry: what its
     * people do in scenes has to change what the faction has become, on the same evidence terms.
     */
    @Test
    void factionsAndHousesEvolveFromWhatTheirPeopleDidInScenes() {
        WorldSimState state = sceneReadyState();
        SceneDirector director = director();
        for (int week = 3; week < 14; week++) {
            advanceTo(state, week);
            director.stageWeek(state, rngFor(state));
        }

        SimFaction wardens = state.getFactions().get("faction.wardens");
        SimHouse vellis = state.getHouses().get("house.vellis");
        assertTrue(wardens.getProfile().isSeeded(), "a faction in play should have been profiled");
        assertTrue(vellis.getProfile().isSeeded(), "a house in play should have been profiled");
        assertNotNull(wardens.getProfile().valueOf("creed", null), "a faction should stand for something");

        // Eleven weeks of the same fire, with its head in the room every time, has to land.
        assertFalse(wardens.getHiddenTracker().getPromotionLog().isEmpty()
                        && wardens.getHiddenTracker().pending().isEmpty(),
                "the faction should have accumulated evidence about itself");
        assertTrue(state.getSceneTrajectory().getScenes().stream()
                        .anyMatch(scene -> !scene.getGroupChanges().isEmpty()),
                "sustained scene pressure should have rewritten something about a group");

        // Provenance rule holds for groups exactly as it does for characters.
        List<String> sceneIds = state.getSceneTrajectory().getScenes().stream()
                .map(Scene::getId).toList();
        for (OpenSchemaDimension dimension : wardens.getProfile().getDimensions().values()) {
            if (dimension.getRevisions() > 0) {
                assertTrue(dimension.getProvenance().stream().anyMatch(sceneIds::contains),
                        "a rewritten faction dimension must trace to a scene");
            }
        }

        // Anchors are anchors for groups too — a faction never stops being what it is.
        assertEquals(0, wardens.getProfile().dimension("name").getRevisions(),
                "a faction's name is an anchor");
        assertEquals(0, wardens.getProfile().dimension("kind").getRevisions(),
                "a faction's kind is an anchor");
    }

    /**
     * A faction nobody has met yet is still a faction. It gets an identity to be read, and —
     * because it generated no evidence — keeps it unchanged.
     */
    @Test
    void aGroupThatNeverAppearsInASceneIsStillProfiledButNeverRewritten() {
        WorldSimState state = sceneReadyState();
        SceneDirector director = director();
        for (int week = 3; week < 14; week++) {
            advanceTo(state, week);
            director.stageWeek(state, rngFor(state));
        }

        SimFaction silt = state.getFactions().get("faction.silt");
        assertTrue(silt.getProfile().isSeeded(), "a quiet faction should still read as something");
        assertNotNull(silt.getProfile().valueOf("creed", null), "even unmet, it stands for something");
        assertTrue(state.getSceneTrajectory().getScenes().stream()
                        .flatMap(scene -> scene.getGroupChanges().stream())
                        .noneMatch(change -> change.contains("Silt")),
                "a group with nobody in a scene generates no evidence and so never changes");
        for (OpenSchemaDimension dimension : silt.getProfile().getDimensions().values()) {
            assertEquals(0, dimension.getRevisions(),
                    "nothing happened to it, so nothing about it may be rewritten");
        }
    }

    /** The narrative layer must not quietly become a second set of hands on the mechanics. */
    @Test
    void groupEvolutionNeverWritesTheNumericFactionVectors() {
        WorldSimState state = sceneReadyState();
        SimFaction wardens = state.getFactions().get("faction.wardens");
        SimHouse vellis = state.getHouses().get("house.vellis");
        double power = wardens.getPower();
        double legitimacy = wardens.getLegitimacy();
        double cohesion = wardens.getMorale().getCohesion();
        double debt = vellis.getDebt();
        double loyalty = vellis.getServantLoyalty();

        SceneDirector director = director();
        for (int week = 3; week < 14; week++) {
            advanceTo(state, week);
            director.stageWeek(state, rngFor(state));
        }

        assertEquals(power, wardens.getPower(), 1e-9, "power is the faction system's to move");
        assertEquals(legitimacy, wardens.getLegitimacy(), 1e-9, "legitimacy is not the scene layer's");
        assertEquals(cohesion, wardens.getMorale().getCohesion(), 1e-9, "morale is not the scene layer's");
        assertEquals(debt, vellis.getDebt(), 1e-9, "house finances are not the scene layer's");
        assertEquals(loyalty, vellis.getServantLoyalty(), 1e-9, "servant loyalty is not the scene layer's");
    }

    /** Turning the group half off leaves characters evolving and groups untouched. */
    @Test
    void disablingGroupEvolutionLeavesCharactersEvolvingAlone() {
        WorldSimState state = sceneReadyState();
        state.getGameSettings().getSceneLayer().setEvolveGroups(false);
        SceneDirector director = director();
        for (int week = 3; week < 12; week++) {
            advanceTo(state, week);
            director.stageWeek(state, rngFor(state));
        }

        assertFalse(state.getSceneTrajectory().getScenes().isEmpty(), "scenes should still play");
        assertTrue(state.getSceneTrajectory().getScenes().stream()
                        .allMatch(scene -> scene.getGroupChanges().isEmpty()),
                "no group should change when the group half is off");
        assertFalse(state.getFactions().get("faction.wardens").getProfile().isSeeded(),
                "a disabled group layer should not even seed profiles");
        assertTrue(state.getAgents().values().stream()
                        .anyMatch(agent -> agent.getProfile() != null && agent.getProfile().isSeeded()),
                "characters still evolve independently of the group half");
    }

    /**
     * The paper's environment unit at campaign scale. A location state holds the room for the
     * length of a scene; the town and the province have to hold the arc across all of them.
     */
    @Test
    void settlementsAndRegionsEvolveFromWhatHappenedInThem() {
        WorldSimState state = sceneReadyState();
        SceneDirector director = director();
        for (int week = 3; week < 14; week++) {
            advanceTo(state, week);
            director.stageWeek(state, rngFor(state));
        }

        SimSettlement thornkeep = state.getSettlements().get("settlement.thornkeep");
        SimRegion march = state.getRegions().get("region.march");
        assertTrue(thornkeep.getProfile().isSeeded(), "a settlement in play should have been profiled");
        assertTrue(march.getProfile().isSeeded(), "a region in play should have been profiled");
        assertNotNull(thornkeep.getProfile().valueOf("mood", null), "a town is somewhere with a mood");
        assertNotNull(march.getProfile().valueOf("mood", null), "so is a province");

        assertTrue(state.getSceneTrajectory().getScenes().stream()
                        .anyMatch(scene -> !scene.getPlaceChanges().isEmpty()),
                "eleven weeks of scenes in one town should have rewritten something about a place");

        // Provenance rule holds for places exactly as it does for characters and groups.
        List<String> sceneIds = state.getSceneTrajectory().getScenes().stream()
                .map(Scene::getId).toList();
        for (OpenSchemaDimension dimension : thornkeep.getProfile().getDimensions().values()) {
            if (dimension.getRevisions() > 0) {
                assertTrue(dimension.getProvenance().stream().anyMatch(sceneIds::contains),
                        "a rewritten settlement dimension must trace to a scene");
            }
        }

        // Anchors are anchors for places too — a town does not stop being where it is.
        assertEquals(0, thornkeep.getProfile().dimension("name").getRevisions(),
                "a settlement's name is an anchor");
        assertEquals(0, thornkeep.getProfile().dimension("kind").getRevisions(),
                "a settlement's kind is an anchor");
        assertEquals(0, march.getProfile().dimension("terrain").getRevisions(),
                "a region's terrain is an anchor");
    }

    /**
     * A province is not a market square. The same scenes that move the town should move the region
     * around it less, or a single tavern brawl rewrites a whole march.
     */
    @Test
    void aRegionNeedsMoreEvidenceThanTheSettlementInsideIt() {
        WorldSimState state = sceneReadyState();
        SceneDirector director = director();
        for (int week = 3; week < 14; week++) {
            advanceTo(state, week);
            director.stageWeek(state, rngFor(state));
        }

        int townRevisions = revisions(state.getSettlements().get("settlement.thornkeep").getProfile());
        int regionRevisions = revisions(state.getRegions().get("region.march").getProfile());

        assertTrue(townRevisions > 0, "the town the scenes happened in should have changed");
        assertTrue(regionRevisions < townRevisions,
                "the same evidence must move a province no further than the town inside it "
                        + "(town " + townRevisions + " vs region " + regionRevisions + ")");
    }

    /** The narrative layer must not quietly become a second set of hands on the place mechanics. */
    @Test
    void placeEvolutionNeverWritesTheNumericPlaceVectors() {
        WorldSimState state = sceneReadyState();
        SimSettlement thornkeep = state.getSettlements().get("settlement.thornkeep");
        SimRegion march = state.getRegions().get("region.march");
        double security = thornkeep.getSecurity();
        double lawOrder = thornkeep.getLawOrder();
        double unrestRisk = thornkeep.getUnrestRisk();
        double gossipDensity = thornkeep.getGossipDensity();
        double harvest = march.getHarvestQuality();
        double devastation = march.getDevastation();
        double localUnrest = march.getLocalUnrest();

        SceneDirector director = director();
        for (int week = 3; week < 14; week++) {
            advanceTo(state, week);
            director.stageWeek(state, rngFor(state));
        }

        assertEquals(security, thornkeep.getSecurity(), 1e-9, "security is the settlement system's to move");
        assertEquals(lawOrder, thornkeep.getLawOrder(), 1e-9, "law and order is not the scene layer's");
        assertEquals(unrestRisk, thornkeep.getUnrestRisk(), 1e-9, "unrest risk is not the scene layer's");
        assertEquals(gossipDensity, thornkeep.getGossipDensity(), 1e-9, "gossip density is not the scene layer's");
        assertEquals(harvest, march.getHarvestQuality(), 1e-9, "harvest is the economy system's to move");
        assertEquals(devastation, march.getDevastation(), 1e-9, "devastation is not the scene layer's");
        assertEquals(localUnrest, march.getLocalUnrest(), 1e-9, "local unrest is not the scene layer's");
    }

    /** Turning the place half off leaves characters evolving and places untouched. */
    @Test
    void disablingPlaceEvolutionLeavesCharactersEvolvingAlone() {
        WorldSimState state = sceneReadyState();
        state.getGameSettings().getSceneLayer().setEvolvePlaces(false);
        SceneDirector director = director();
        for (int week = 3; week < 12; week++) {
            advanceTo(state, week);
            director.stageWeek(state, rngFor(state));
        }

        assertFalse(state.getSceneTrajectory().getScenes().isEmpty(), "scenes should still play");
        assertTrue(state.getSceneTrajectory().getScenes().stream()
                        .allMatch(scene -> scene.getPlaceChanges().isEmpty()),
                "no place should change when the place half is off");
        assertFalse(state.getSettlements().get("settlement.thornkeep").getProfile().isSeeded(),
                "a disabled place layer should not even seed profiles");
        assertTrue(state.getAgents().values().stream()
                        .anyMatch(agent -> agent.getProfile() != null && agent.getProfile().isSeeded()),
                "characters still evolve independently of the place half");
    }

    // ------------------------------------------------------------------
    // Fixture
    // ------------------------------------------------------------------

    private int revisions(OpenSchemaProfile profile) {
        return profile.getDimensions().values().stream()
                .mapToInt(OpenSchemaDimension::getRevisions).sum();
    }

    private SceneDirector director() {
        SceneStateSeeder seeder = new SceneStateSeeder();
        EvidencePromoter promoter = new EvidencePromoter();
        return new SceneDirector(
                seeder,
                new SceneCastSystem(),
                new SceneScenarioSystem(seeder),
                new SceneMotivationSystem(),
                new TurnOrchestrationSystem(),
                new SceneInteractionSystem(),
                new WorldStateUpdateSystem(),
                new CharacterEvolutionSystem(promoter),
                new GroupEvolutionSystem(seeder, promoter),
                new PlaceEvolutionSystem(seeder, promoter));
    }

    private SimRng rngFor(WorldSimState state) {
        return new SimRng(state.getSeed(), state.getSimConfigVersion(), state.getWeek());
    }

    /** Move the clock forward, re-dating the incident so pressure keeps recurring. */
    private void advanceTo(WorldSimState state, int week) {
        state.setWeek(week);
        state.getActiveIncidents().forEach(incident -> incident.setWeek(week));
    }

    /** Rendering used for the determinism assertion — everything a replay must reproduce. */
    private List<String> transcript(List<Scene> scenes) {
        List<String> out = new ArrayList<>();
        for (Scene scene : scenes) {
            out.add(scene.getId() + "|" + scene.getTitle() + "|" + scene.getLocationId()
                    + "|" + String.join(",", scene.getCastIds())
                    + "|" + scene.getEndReason() + "|" + scene.getScenario());
            out.add("motivations:" + scene.getMotivations());
            for (SceneTurn turn : scene.getTurns()) {
                out.add(turn.getIndex() + "|" + turn.getActorKind() + "|" + turn.getActorId()
                        + "|" + turn.getThought() + "|" + turn.getSpeech() + "|" + turn.getAction()
                        + "|" + turn.getReferencedEntityIds() + "|" + turn.getChangedEntityIds());
            }
            out.addAll(scene.getWorldChanges());
            out.addAll(scene.getCharacterChanges());
            out.addAll(scene.getGroupChanges());
            out.addAll(scene.getPlaceChanges());
            out.addAll(scene.getHiddenSignalNotes());
        }
        return out;
    }

    /**
     * A world with a live week-3 incident naming four co-located, mutually charged characters —
     * enough for the cast system to find a reason to put them in a room together.
     */
    private WorldSimState sceneReadyState() {
        WorldSimState state = WorldSimState.builder()
                .seed("scene-test")
                .runId("run.scene-test")
                .week(3)
                .build();

        state.getRegions().put("region.march", SimRegion.builder()
                .id("region.march").name("Ashen March").build());
        state.getSettlements().put("settlement.thornkeep", SimSettlement.builder()
                .id("settlement.thornkeep").name("Thornkeep")
                .regionId("region.march").hexCoordinate("4,7").build());
        state.getParty().setPartyAgentId("agent.party");
        state.getParty().setCurrentRegionId("region.march");

        // Two things in the march that have their own story: a faction whose head is in the
        // scene, and a house whose steward is.
        state.getFactions().put("faction.wardens", SimFaction.builder()
                .id("faction.wardens").name("Wardens of the March").type("order")
                .headAgentId("agent.captain")
                .power(0.52).legitimacy(0.58).desperation(0.2).opportunity(0.35)
                .build());
        state.getHouses().put("house.vellis", SimHouse.builder()
                .id("house.vellis").name("House Vellis").regionId("region.march")
                .headAgentId("agent.steward")
                .status(0.45).debt(0.5).servantLoyalty(0.6)
                .build());
        // A faction with nobody in the cast — the party has not reached it yet. It still has to
        // read as something rather than as a blank.
        state.getFactions().put("faction.silt", SimFaction.builder()
                .id("faction.silt").name("The Silt Collegium").type("scholarly order")
                .power(0.31).legitimacy(0.66).desperation(0.1).opportunity(0.2)
                .build());

        state.getAgents().put("agent.party", SimAgent.builder()
                .id("agent.party").name("The Party").role(AgentRole.PARTY)
                .locationId("region.march").build());
        state.getAgents().put("agent.steward", agent("agent.steward", "Steward Vellis",
                AgentRole.SIDE_NPC, 0.72, 0.61));
        state.getAgents().put("agent.captain", agent("agent.captain", "Captain Doryn",
                AgentRole.RIVAL, 0.55, 0.48));
        state.getAgents().put("agent.priest", agent("agent.priest", "Brother Anselm",
                AgentRole.ALLY, 0.38, 0.70));

        state.getAgents().get("agent.steward").setHouseId("house.vellis");
        state.getAgents().get("agent.captain").setFactionId("faction.wardens");
        state.getAgents().get("agent.priest").setFactionId("faction.wardens");

        charge(state, "agent.steward", "agent.captain", 0.78, 0.25);
        charge(state, "agent.captain", "agent.steward", 0.66, 0.30);
        charge(state, "agent.priest", "agent.captain", 0.44, 0.40);

        state.getActiveIncidents().add(ObservableIncident.builder()
                .id("incident.granary_fire")
                .type("GranaryFire")
                .week(3)
                .locationId("region.march")
                .hexCoordinate("4,7")
                .participants(List.of("agent.steward", "agent.captain", "agent.priest"))
                .severity(0.72)
                .urgency(0.6)
                .visibility(0.55)
                .emotionalHeat(0.65)
                .build());
        return state;
    }

    private SimAgent agent(String id, String name, AgentRole role, double pride, double stress) {
        SimAgent agent = SimAgent.builder()
                .id(id).name(name).role(role)
                .locationId("region.march")
                .importance(0.6)
                .build();
        agent.getTraits().put("pride", pride);
        agent.getTraits().put("discipline", 0.55);
        agent.getTraits().put("boldness", 0.6);
        agent.getNeeds().put("stress", stress);
        agent.getNeeds().put("status", 0.5);
        agent.getSkills().put("intrigue", 0.62);
        return agent;
    }

    private void charge(WorldSimState state, String fromId, String toId,
                        double suspicion, double trust) {
        RelationshipVector vector = state.relationshipOrCreate(fromId, toId);
        vector.setSuspicion(suspicion);
        vector.setTrust(trust);
        vector.setAffinity(0.3);
        vector.setFear(0.35);
    }
}

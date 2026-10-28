package ai.elthoria.worldsim;

import ai.elthoria.application.port.WorldEventLogReadPort;
import ai.elthoria.application.port.WorldTravelCommandPort;
import ai.elthoria.application.port.WorldTravelStatusPort;
import ai.elthoria.contracts.simulation.SimulationCommandResult;
import ai.elthoria.contracts.simulation.WorldTravelCommandResult;
import ai.elthoria.contracts.simulation.WorldTravelPlan;
import ai.elthoria.contracts.simulation.WorldTravelPlanCommand;
import ai.elthoria.contracts.simulation.WorldTravelStatus;
import ai.elthoria.worldsim.model.PartyAction;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.runtime.port.WorldSimulationCommandQuestPort;
import ai.elthoria.worldsim.runtime.port.WorldSimulationCommandWorldPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Deterministic sim chat commands: parsing and card building, no LLM anywhere. */
class WorldSimCommandServiceTest {

    private WorldSimCommandService commands;
    private WorldSimulationCommandWorldPort worldSimulationService;
    private WorldTravelStatusPort travelStatusPort;
    private WorldTravelCommandPort travelCommandPort;
    private WorldSimulationCommandQuestPort questGenerationService;
    private WorldEventLogReadPort eventLogReadPort;

    @BeforeEach
    void setUp() {
        worldSimulationService = mock(WorldSimulationCommandWorldPort.class);
        travelStatusPort = mock(WorldTravelStatusPort.class);
        travelCommandPort = mock(WorldTravelCommandPort.class);
        questGenerationService = mock(WorldSimulationCommandQuestPort.class);
        eventLogReadPort = mock(WorldEventLogReadPort.class);
        commands = new WorldSimCommandService(
                worldSimulationService,
                travelStatusPort,
                travelCommandPort,
                questGenerationService,
                eventLogReadPort);
    }

    @Test
    void helpListsCommandsAndUnknownCommandFailsSoftly() {
        SimulationCommandResult help = commands.execute(1L, "/help");
        assertFalse(help.error());
        assertTrue(help.lines().stream().anyMatch(line -> line.contains("/fate")));
        assertTrue(help.text().contains("/rumors"));

        SimulationCommandResult unknown = commands.execute(1L, "/summondragon");
        assertTrue(unknown.error());
        assertTrue(unknown.title().contains("/summondragon"));
    }

    @Test
    void catalogPowersAutocompleteAndStaysInLockstepWithHelp() {
        assertFalse(commands.catalog().isEmpty());
        assertTrue(commands.catalog().stream()
                        .anyMatch(spec -> "week".equals(spec.name()) && !spec.argOptions().isEmpty()),
                "/week should offer party-action completions");
        assertTrue(commands.catalog().stream()
                        .anyMatch(spec -> "travel".equals(spec.name())
                                && spec.argOptions().contains("status")),
                "/travel should offer subcommand completions");

        SimulationCommandResult help = commands.execute(1L, "/help");
        for (var spec : commands.catalog()) {
            assertTrue(help.lines().stream().anyMatch(line -> line.startsWith(spec.usage())),
                    "help is missing catalog entry: " + spec.name());
        }
    }

    @Test
    void weekParsesActionAndIntensityAndBuildsChronicleCard() {
        WeekResult week = new WeekResult();
        week.setWeek(7);
        week.setTitle("The Granary Burns");
        WeekResult.VisibleEvent event = new WeekResult.VisibleEvent();
        event.setSummary("Fire consumes the Thornkeep granary");
        week.getMajorEvents().add(event);
        week.getDeadlineChanges().add("The tithe is due in 2 weeks");
        when(worldSimulationService.advance(eq(9L), org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(week));

        SimulationCommandResult result = commands.execute(9L, "/week gather 0.8");

        ArgumentCaptor<PartyAction> captor = ArgumentCaptor.forClass(PartyAction.class);
        verify(worldSimulationService).advance(eq(9L), captor.capture());
        assertEquals(PartyAction.ActionId.GatherInformation, captor.getValue().getActionId());
        assertEquals(0.8, captor.getValue().getIntensity(), 1e-9);

        assertFalse(result.error());
        assertEquals("The Granary Burns", result.title());
        assertTrue(result.lines().stream().anyMatch(line -> line.contains("granary")));
        assertTrue(result.lines().stream().anyMatch(line -> line.contains("tithe")));
        assertTrue(result.chips().contains("Week 7"));
    }

    @Test
    void travelUsesTheReusablePortsAndRendersJourneyProgress() {
        WorldTravelPlan travel = travelPlan();
        WorldTravelStatus status = travelStatus(travel);
        when(travelStatusPort.read(7L)).thenReturn(status);
        when(travelCommandPort.plan(eq(7L), any())).thenReturn(
                new WorldTravelCommandResult(null, status, travel));
        when(travelCommandPort.cancel(7L)).thenReturn(
                new WorldTravelCommandResult(null, travelStatus(null), travel));

        SimulationCommandResult current = commands.execute(7L, "/travel status");
        SimulationCommandResult planned = commands.execute(7L, "/travel 2, 3");
        SimulationCommandResult cancelled = commands.execute(7L, "/travel cancel");

        assertTrue(current.lines().stream().anyMatch(line -> line.contains("1,2 → 2,3")));
        assertTrue(current.lines().stream().anyMatch(line -> line.contains("16.00 travel-hours")));
        assertTrue(current.lines().stream().anyMatch(line -> line.contains("week 6")));
        assertTrue(planned.lines().stream().anyMatch(line -> line.contains("Risk: 25%")));
        assertEquals("Travel cancelled", cancelled.title());

        ArgumentCaptor<WorldTravelPlanCommand> captor =
                ArgumentCaptor.forClass(WorldTravelPlanCommand.class);
        verify(travelCommandPort).plan(eq(7L), captor.capture());
        assertEquals("2,3", captor.getValue().destinationHex());
        assertEquals(true, captor.getValue().start());
        verify(travelStatusPort).read(7L);
        verify(travelCommandPort).cancel(7L);
    }

    @Test
    void rumorsFiltersBySubjectText() {
        WorldSimState state = WorldSimState.builder().seed("cmd_rumors").build();
        state.getRumors().put("r1", Rumor.builder()
                .id("r1").summary("The duke poisoned the old count").createdWeek(3).build());
        state.getRumors().put("r2", Rumor.builder()
                .id("r2").summary("Wolves gather near Thornkeep").createdWeek(5).build());
        when(worldSimulationService.getState(4L)).thenReturn(state);

        SimulationCommandResult filtered = commands.execute(4L, "/rumors thornkeep");
        assertEquals(1, filtered.lines().size());
        assertTrue(filtered.lines().get(0).contains("Wolves"));

        SimulationCommandResult all = commands.execute(4L, "/rumors");
        assertEquals(2, all.lines().size());
        assertTrue(all.lines().get(0).contains("Wolves"), "newest rumor first");
    }

    @Test
    void fateParsesPipedOddsAndRendersVerdict() {
        Map<String, Object> verdict = new LinkedHashMap<>();
        verdict.put("odds", "LIKELY");
        verdict.put("chaosFactor", 5);
        verdict.put("roll", 21);
        verdict.put("yesTarget", 75);
        verdict.put("answer", "EXCEPTIONAL_YES");
        verdict.put("loggedAsCanon", true);
        verdict.put("narration", "Oracle fate ruling: …");
        when(worldSimulationService.fateCheck(eq(2L), eq("Will the guards notice?"), eq("likely"), anyBoolean()))
                .thenReturn(verdict);

        SimulationCommandResult result = commands.execute(2L, "/fate Will the guards notice? | likely");

        assertFalse(result.error());
        assertTrue(result.title().startsWith("Exceptional yes"));
        assertTrue(result.chips().contains("rolled 21 vs 75"));
        assertTrue(result.chips().contains("logged as canon"));
    }

    @Test
    void whoFindsAgentAndFactionsRankByPower() {
        WorldSimState state = WorldSimState.builder().seed("cmd_who").build();
        state.getAgents().put("agent.duke_arven", SimAgent.builder()
                .id("agent.duke_arven").name("Duke Arven").factionId("faction.temple").build());
        state.getFactions().put("faction.temple", SimFaction.builder()
                .id("faction.temple").name("Temple of Dawn").power(0.8).build());
        state.getFactions().put("faction.accord", SimFaction.builder()
                .id("faction.accord").name("The Vermilion Accord").power(0.4).build());
        when(worldSimulationService.getState(6L)).thenReturn(state);

        SimulationCommandResult who = commands.execute(6L, "/who arven");
        assertEquals("Duke Arven", who.title());
        assertTrue(who.lines().stream().anyMatch(line -> line.contains("Temple of Dawn")));

        SimulationCommandResult factions = commands.execute(6L, "/factions");
        assertTrue(factions.lines().get(0).contains("Temple of Dawn"), "strongest first");
        assertEquals(2, factions.lines().size());
    }

    @Test
    void hexWhisperPrefersLocalRumorsAndStaysSilentWhenNoneExist() {
        WorldSimState state = WorldSimState.builder().seed("cmd_whisper").build();
        state.getRegions().put("region.emberfall", ai.elthoria.worldsim.model.SimRegion.builder()
                .id("region.emberfall").name("Emberfall").build());
        state.getRegions().get("region.emberfall").getHexCoordinates().add("2,3");
        state.getRumors().put("r1", Rumor.builder()
                .id("r1").summary("Bandits mass in Emberfall").subject("region.emberfall").createdWeek(1).build());
        state.getRumors().put("r2", Rumor.builder()
                .id("r2").summary("The queen is unwell").createdWeek(2).build());
        when(worldSimulationService.getState(8L)).thenReturn(state);

        SimulationCommandResult local = commands.execute(8L, "/rumors emberfall");
        assertEquals(1, local.lines().size());

        SimulationCommandResult whisper = commands.hexWhisper(8L, "2,3");
        assertFalse(whisper.error());
        assertEquals(1, whisper.lines().size());
        assertTrue(whisper.lines().get(0).contains("Emberfall"));
        assertTrue(whisper.chips().contains("Emberfall"));

        WorldSimState empty = WorldSimState.builder().seed("cmd_whisper_empty").build();
        when(worldSimulationService.getState(9L)).thenReturn(empty);
        SimulationCommandResult silent = commands.hexWhisper(9L, "0,0");
        assertTrue(silent.lines().isEmpty());
    }

    private WorldTravelStatus travelStatus(WorldTravelPlan activeTravel) {
        return new WorldTravelStatus(
                null, 7L, 42L, "region.north", "North Reach", "1,2",
                "settlement.greyhaven", "Greyhaven", Map.of(),
                activeTravel, List.of());
    }

    private WorldTravelPlan travelPlan() {
        return new WorldTravelPlan(
                "travel.4.1", "IN_PROGRESS", "1,2", "2,3",
                "region.north", "region.south", null, "settlement.south",
                "1,2", 0, 8.0, 24.0, 16.0, 12.0,
                0.25, 0.4, 0.25, 4, 6, null, List.of(), List.of());
    }

    @Test
    void commandFailuresBecomeErrorCardsNotExceptions() {
        when(worldSimulationService.getState(3L)).thenThrow(new IllegalStateException("sim missing"));
        SimulationCommandResult result = commands.execute(3L, "/where");
        assertTrue(result.error());
        assertTrue(result.title().contains("sim missing"));
    }
}

package ai.elthoria.worldsim;

import ai.elthoria.application.port.SimulationCommandPort;
import ai.elthoria.application.port.WorldEventLogReadPort;
import ai.elthoria.application.port.WorldTravelCommandPort;
import ai.elthoria.application.port.WorldTravelStatusPort;
import ai.elthoria.contracts.simulation.SimulationCommandResult;
import ai.elthoria.contracts.simulation.SimulationCommandSpec;
import ai.elthoria.contracts.simulation.WorldEventLogEntry;
import ai.elthoria.contracts.simulation.WorldTravelCommandResult;
import ai.elthoria.contracts.simulation.WorldTravelPlan;
import ai.elthoria.contracts.simulation.WorldTravelPlanCommand;
import ai.elthoria.contracts.simulation.WorldTravelStatus;
import ai.elthoria.worldsim.dto.QuestHook;
import ai.elthoria.worldsim.model.EntityState;
import ai.elthoria.worldsim.model.HiddenSignal;
import ai.elthoria.worldsim.model.HiddenTracker;
import ai.elthoria.worldsim.model.LocationState;
import ai.elthoria.worldsim.model.OpenSchemaDimension;
import ai.elthoria.worldsim.model.OpenSchemaProfile;
import ai.elthoria.worldsim.model.PartyAction;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SceneTrajectory;
import ai.elthoria.worldsim.model.SceneTurn;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.TrajectoryMetrics;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.runtime.port.WorldSimulationCommandQuestPort;
import ai.elthoria.worldsim.runtime.port.WorldSimulationCommandWorldPort;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Deterministic sim chat commands: instant, LLM-free interactions with the living
 * world, in the spirit of VTT chat commands (/roll, Chat Commander). Every command
 * maps onto existing simulation operations; results come back as renderable cards.
 */
@Slf4j
public class WorldSimCommandService implements SimulationCommandPort {

    /** Single source for autocomplete and /help — keep in lockstep with execute()'s switch. */
    private static final List<SimulationCommandSpec> CATALOG = List.of(
            spec("week", "/week [action] [0..1]", "A week passes with the party's action (e.g. /week GatherInformation 0.7)",
                    Arrays.stream(PartyAction.ActionId.values()).map(Enum::name).toList()),
            spec("news", "/news", "This week's chronicle", List.of()),
            spec("log", "/log [n]", "What the world did while you were away, newest first", List.of()),
            spec("rumors", "/rumors [filter]", "What people whisper, newest first", List.of()),
            spec("fate", "/fate <question> | <odds>", "Mythic fate check — odds: impossible, unlikely, 50/50, likely, certain…", List.of()),
            spec("oracle", "/oracle", "Oracle state (chaos, injected tables)", List.of()),
            spec("chaos", "/chaos [1-9]", "Show or set the chaos factor",
                    List.of("1", "2", "3", "4", "5", "6", "7", "8", "9")),
            spec("hooks", "/hooks [n]", "Quest hooks forged from world pressure", List.of()),
            spec("hook", "/hook take <n>", "Accept a hook from the last /hooks list", List.of("take")),
            spec("travel", "/travel <place|x,y> · status · cancel", "Send the party traveling, or check the road",
                    List.of("status", "cancel")),
            spec("where", "/where", "Where the party stands", List.of()),
            spec("who", "/who <name>", "An NPC's place in the world", List.of()),
            spec("factions", "/factions", "The powers that be, strongest first", List.of()),
            spec("faction", "/faction <name>", "One faction's power, leader, and standings", List.of()),
            spec("scenes", "/scenes [week]", "Scenes staged this week, cast and outcome", List.of()),
            spec("scene", "/scene [n]", "Play back one scene turn by turn", List.of()),
            spec("profile", "/profile <name>",
                    "Who an NPC — or a faction or house — is now, and what is building against it",
                    List.of()),
            spec("location", "/location <name>", "A place as it currently stands, and what is in it", List.of()),
            spec("trajectory", "/trajectory", "Scene-layer quality scores over recent scenes", List.of()),
            spec("dramatize", "/dramatize", "An AI telling of the last world card (uses the model)", List.of()),
            spec("help", "/help", "This catalog", List.of()));

    private static SimulationCommandSpec spec(String name, String usage,
                                              String description, List<String> argOptions) {
        return new SimulationCommandSpec(name, usage, description, argOptions);
    }

    private static SimulationCommandResult success(
            String command,
            String title,
            List<String> lines,
            List<String> chips) {
        List<String> safeLines = lines == null ? List.of() : List.copyOf(lines);
        List<String> safeChips = chips == null ? List.of() : List.copyOf(chips);
        return new SimulationCommandResult(
                command, title, safeLines, safeChips, false, render(title, safeLines, safeChips));
    }

    private static SimulationCommandResult failure(String command, String message) {
        List<String> chips = List.of("try /help");
        return new SimulationCommandResult(
                command, message, List.of(), chips, true, render(message, List.of(), chips));
    }

    private static String render(String title, List<String> lines, List<String> chips) {
        StringBuilder text = new StringBuilder();
        if (title != null) {
            text.append(title);
        }
        for (String line : lines) {
            text.append('\n').append(line);
        }
        if (!chips.isEmpty()) {
            text.append('\n').append(String.join("  ·  ", chips));
        }
        return text.toString();
    }

    /** Command catalog for chat autocomplete. */
    @Override
    public List<SimulationCommandSpec> catalog() {
        return CATALOG;
    }

    private final WorldSimulationCommandWorldPort worldSimulationService;
    private final WorldTravelStatusPort travelStatusPort;
    private final WorldTravelCommandPort travelCommandPort;
    private final WorldSimulationCommandQuestPort questGenerationService;
    private final WorldEventLogReadPort eventLogService;

    public WorldSimCommandService(
            WorldSimulationCommandWorldPort worldSimulationService,
            WorldTravelStatusPort travelStatusPort,
            WorldTravelCommandPort travelCommandPort,
            WorldSimulationCommandQuestPort questGenerationService,
            WorldEventLogReadPort eventLogService) {
        this.worldSimulationService = Objects.requireNonNull(worldSimulationService, "worldSimulationService");
        this.travelStatusPort = Objects.requireNonNull(travelStatusPort, "travelStatusPort");
        this.travelCommandPort = Objects.requireNonNull(travelCommandPort, "travelCommandPort");
        this.questGenerationService = Objects.requireNonNull(questGenerationService, "questGenerationService");
        this.eventLogService = Objects.requireNonNull(eventLogService, "eventLogService");
    }

    /** Execute a slash command ("/rumors thornkeep", leading slash optional). Never throws. */
    @Override
    public SimulationCommandResult execute(Long simulationId, String rawText) {
        String text = rawText == null ? "" : rawText.trim();
        if (text.startsWith("/")) {
            text = text.substring(1);
        }
        if (text.isBlank()) {
            return help();
        }
        String[] tokens = text.split("\\s+");
        String head = tokens[0].toLowerCase(Locale.ROOT);
        String rest = text.substring(tokens[0].length()).trim();
        try {
            return switch (head) {
                case "help", "commands", "sim" -> help();
                case "week", "advance" -> week(simulationId, rest);
                case "news", "chronicle" -> news(simulationId);
                case "log", "history", "catchup" -> eventLog(simulationId, rest);
                case "rumors", "rumor", "rumours" -> rumors(simulationId, rest);
                case "fate", "ask" -> fate(simulationId, rest);
                case "oracle" -> oracle(simulationId);
                case "chaos" -> chaos(simulationId, rest);
                case "hooks" -> hooks(simulationId, rest);
                case "hook" -> hook(simulationId, rest);
                case "travel" -> travel(simulationId, rest);
                case "where" -> where(simulationId);
                case "who" -> who(simulationId, rest);
                case "factions" -> factions(simulationId);
                case "faction" -> faction(simulationId, rest);
                case "scenes" -> scenes(simulationId, rest);
                case "scene" -> scene(simulationId, rest);
                case "profile" -> profile(simulationId, rest);
                case "location", "place" -> location(simulationId, rest);
                case "trajectory", "scores" -> trajectory(simulationId);
                case "dramatize" -> success("dramatize", "Dramatize runs in the chat surface",
                        List.of("Type /dramatize after a 📜 chronicle or 🎲 card and the AI narrates it."),
                        List.of());
                default -> failure(head, "Unknown command /" + head + ".");
            };
        } catch (Exception e) {
            log.warn("Sim command '/{}' failed for sim {}: {}", head, simulationId, e.getMessage());
            return failure(head, "/" + head + " failed: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Commands
    // ------------------------------------------------------------------

    private SimulationCommandResult help() {
        List<String> lines = CATALOG.stream()
                .map(entry -> entry.usage() + " — " + entry.description())
                .toList();
        return success("help", "World simulation commands", lines,
                List.of("deterministic — no AI involved (except /dramatize)"));
    }

    private SimulationCommandResult week(Long simulationId, String args) {
        PartyAction.ActionId actionId = PartyAction.ActionId.WaitAndObserve;
        double intensity = 0.5;
        for (String token : args.isBlank() ? new String[0] : args.split("\\s+")) {
            Double numeric = parseDouble(token);
            if (numeric != null) {
                intensity = Math.max(0.0, Math.min(1.0, numeric));
                continue;
            }
            PartyAction.ActionId matched = matchAction(token);
            if (matched == null) {
                return failure("week", "Unknown party action '" + token
                        + "'. Try e.g. gather, rest, train, socialvisit, investigaterumor.");
            }
            actionId = matched;
        }
        PartyAction action = PartyAction.builder()
                .actionId(actionId)
                .intensity(intensity)
                .build();
        List<WeekResult> results = worldSimulationService.advance(simulationId, action);
        if (results.isEmpty()) {
            return failure("week", "The week did not advance.");
        }
        return weekCard("week", results.get(results.size() - 1),
                humanize(actionId.name()) + " · intensity " + trim(intensity));
    }

    private SimulationCommandResult news(Long simulationId) {
        List<WeekResult> weeks = worldSimulationService.listWeekResults(simulationId);
        if (weeks.isEmpty()) {
            return success("news", "No weeks have passed yet.",
                    List.of("Advance time with /week to set the world in motion."), List.of());
        }
        return weekCard("news", weeks.get(weeks.size() - 1), null);
    }

    /**
     * The catch-up card. With the world's clock running, weeks turn between sessions —
     * this is how the table finds out what they slept through, marked so an unattended
     * week is visibly not one they played.
     */
    private SimulationCommandResult eventLog(Long simulationId, String args) {
        int limit = 12;
        Double requested = parseDouble(args.isBlank() ? "" : args.split("\\s+")[0]);
        if (requested != null) {
            limit = (int) Math.max(1, Math.min(50, requested));
        }
        List<WorldEventLogEntry> entries = eventLogService.recent(simulationId, limit);
        if (entries.isEmpty()) {
            return success("log", "Nothing has been written down yet.",
                    List.of("The world starts keeping its record the first time something happens."),
                    List.of());
        }
        List<String> lines = new ArrayList<>();
        int unattended = 0;
        for (WorldEventLogEntry entry : entries) {
            boolean fromClock = WorldEventLogReadPort.SOURCE_SCHEDULER.equals(entry.source());
            boolean stuck = WorldEventLogReadPort.TYPE_AUTO_ADVANCE_FAILED.equals(entry.type());
            if (fromClock && !stuck) {
                unattended++;
            }
            String marker = stuck ? "⚠" : fromClock ? "⏱" : "•";
            lines.add(marker + " [w" + entry.week() + "] "
                    + (entry.summary() != null ? entry.summary() : entry.type()));
        }
        List<String> chips = new ArrayList<>();
        chips.add(entries.size() + " of " + eventLogService.count(simulationId) + " recorded");
        if (unattended > 0) {
            chips.add(unattended + " while you were away");
        }
        return success("log", "The world's record, newest first", lines, chips);
    }

    private SimulationCommandResult weekCard(String command, WeekResult week, String actionChip) {
        List<String> lines = new ArrayList<>();
        week.getMajorEvents().stream().limit(4)
                .map(WeekResult.VisibleEvent::getSummary)
                .filter(Objects::nonNull)
                .forEach(summary -> lines.add("• " + summary));
        week.getWorldChanges().stream().limit(3).forEach(change -> lines.add("• " + change));
        week.getDeadlineChanges().stream().limit(2).forEach(change -> lines.add("⏳ " + change));
        if (lines.isEmpty()) {
            lines.add("A quiet week — but quiet weeks are when secrets move.");
        }
        List<String> chips = new ArrayList<>();
        chips.add("Week " + week.getWeek());
        if (actionChip != null) {
            chips.add(actionChip);
        }
        String title = week.getTitle() != null && !week.getTitle().isBlank()
                ? week.getTitle() : "Week " + week.getWeek();
        return success(command, title, lines, chips);
    }

    private SimulationCommandResult rumors(Long simulationId, String filter) {
        WorldSimState state = worldSimulationService.getState(simulationId);
        String needle = filter.toLowerCase(Locale.ROOT);
        List<Rumor> matched = state.getRumors().values().stream()
                .filter(rumor -> rumor.getSummary() != null)
                .filter(rumor -> needle.isBlank()
                        || contains(rumor.getSummary(), needle)
                        || contains(rumor.getSubject(), needle)
                        || contains(rumor.getTarget(), needle))
                .sorted(Comparator.comparingInt(Rumor::getCreatedWeek).reversed())
                .limit(8)
                .toList();
        if (matched.isEmpty()) {
            return success("rumors",
                    needle.isBlank() ? "The taverns are quiet." : "No whispers about '" + filter + "'.",
                    List.of(), List.of());
        }
        List<String> lines = matched.stream()
                .map(rumor -> "• " + rumor.getSummary() + " (first heard week " + rumor.getCreatedWeek() + ")")
                .toList();
        return success("rumors", "You keep an ear to the ground…", lines,
                List.of(state.getRumors().size() + " rumors alive"));
    }

    private SimulationCommandResult fate(Long simulationId, String args) {
        if (args.isBlank()) {
            return failure("fate", "Ask a yes/no question: /fate Will the guards notice? | likely");
        }
        String question = args;
        String odds = "50/50";
        int pipe = args.lastIndexOf('|');
        if (pipe >= 0) {
            question = args.substring(0, pipe).trim();
            String suffix = args.substring(pipe + 1).trim();
            if (!suffix.isBlank()) {
                odds = suffix;
            }
        }
        if (question.isBlank()) {
            return failure("fate", "Ask a yes/no question before the '|'.");
        }
        Map<String, Object> verdict = worldSimulationService.fateCheck(simulationId, question, odds, true);
        List<String> lines = new ArrayList<>();
        Object narration = verdict.get("narration");
        if (narration != null) {
            lines.add(String.valueOf(narration));
        }
        List<String> chips = new ArrayList<>();
        chips.add("odds " + humanize(String.valueOf(verdict.get("odds"))).toLowerCase(Locale.ROOT));
        chips.add("chaos " + verdict.get("chaosFactor"));
        chips.add("rolled " + verdict.get("roll") + " vs " + verdict.get("yesTarget"));
        if (Boolean.TRUE.equals(verdict.get("loggedAsCanon"))) {
            chips.add("logged as canon");
        }
        String answer = humanize(String.valueOf(verdict.get("answer")));
        return success("fate", answer + " — " + question, lines, chips);
    }

    private SimulationCommandResult oracle(Long simulationId) {
        Map<String, Object> oracle = worldSimulationService.oracleState(simulationId);
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Object> entry : oracle.entrySet()) {
            if ("simulationId".equals(entry.getKey()) || entry.getValue() == null) {
                continue;
            }
            lines.add(humanize(entry.getKey()) + ": " + summarizeValue(entry.getValue()));
        }
        return success("oracle", "The oracle stirs.", lines, List.of());
    }

    private SimulationCommandResult chaos(Long simulationId, String args) {
        if (args.isBlank()) {
            Map<String, Object> oracle = worldSimulationService.oracleState(simulationId);
            return success("chaos", "Chaos factor " + oracle.get("chaosFactor"),
                    List.of("Higher chaos makes fate checks swing harder and random events likelier."),
                    List.of("auto-adjust " + (Boolean.TRUE.equals(oracle.get("autoAdjustChaos")) ? "on" : "off")));
        }
        Double level = parseDouble(args.split("\\s+")[0]);
        if (level == null) {
            return failure("chaos", "Usage: /chaos [1-9]");
        }
        Map<String, Object> result = worldSimulationService.setOracleChaos(simulationId, level.intValue(), null);
        return success("chaos", "Chaos factor set to " + result.get("chaosFactor"),
                List.of(), List.of("auto-adjust " + (Boolean.TRUE.equals(result.get("autoAdjustChaos")) ? "on" : "off")));
    }

    private SimulationCommandResult hooks(Long simulationId, String args) {
        int count = 3;
        Double parsed = args.isBlank() ? null : parseDouble(args.split("\\s+")[0]);
        if (parsed != null) {
            count = Math.max(1, Math.min(8, parsed.intValue()));
        }
        List<QuestHook> hooks = questGenerationService.generateHooks(simulationId, count);
        if (hooks.isEmpty()) {
            return success("hooks", "The world offers no hooks this week.",
                    List.of("Advance time or stir trouble — pressure forges quests."), List.of());
        }
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < hooks.size(); i++) {
            QuestHook hook = hooks.get(i);
            StringBuilder line = new StringBuilder((i + 1) + ". " + hook.getTitle());
            if (hook.getSummary() != null) {
                line.append(" — ").append(hook.getSummary());
            }
            if (hook.getGiverName() != null || hook.getRegionName() != null) {
                line.append(" (");
                if (hook.getGiverName() != null) {
                    line.append(hook.getGiverName());
                }
                if (hook.getRegionName() != null) {
                    line.append(hook.getGiverName() != null ? ", " : "").append(hook.getRegionName());
                }
                line.append(')');
            }
            lines.add(line.toString());
        }
        return success("hooks", "Quest hooks forged from world pressure", lines,
                List.of("accept one with /hook take <n>"));
    }

    private SimulationCommandResult hook(Long simulationId, String args) {
        String[] tokens = args.split("\\s+");
        if (tokens.length < 2 || !"take".equalsIgnoreCase(tokens[0]) || parseDouble(tokens[1]) == null) {
            return failure("hook", "Usage: /hook take <n> (after /hooks)");
        }
        int index = parseDouble(tokens[1]).intValue();
        List<QuestHook> hooks = questGenerationService.generateHooks(simulationId, Math.max(index, 3));
        if (index < 1 || index > hooks.size()) {
            return failure("hook", "No hook #" + index + " — run /hooks first.");
        }
        QuestHook hook = hooks.get(index - 1);
        Map<String, Object> result = questGenerationService.materializeHook(simulationId, hook);
        List<String> lines = new ArrayList<>();
        if (hook.getSummary() != null) {
            lines.add(hook.getSummary());
        }
        if (hook.getLead() != null) {
            lines.add("Lead: " + hook.getLead());
        }
        List<String> chips = new ArrayList<>();
        chips.add("quest thread created");
        Object threadId = result.get("threadId");
        if (threadId != null) {
            chips.add("thread " + threadId);
        }
        return success("hook", "Taken: " + hook.getTitle(), lines, chips);
    }

    private SimulationCommandResult travel(Long simulationId, String args) {
        if (args.isBlank() || "status".equalsIgnoreCase(args)) {
            return travelCard(
                    travelStatusPort.read(simulationId), null, "On the road");
        }
        if ("cancel".equalsIgnoreCase(args)) {
            WorldTravelCommandResult result = travelCommandPort.cancel(simulationId);
            return travelCard(result.status(), result.travel(), "Travel cancelled");
        }
        String destinationHex = null;
        String destinationRef = null;
        if (args.matches("-?[0-9]+\\s*,\\s*-?[0-9]+")) {
            destinationHex = args.replaceAll("\\s+", "");
        } else {
            destinationRef = args;
        }
        WorldTravelPlanCommand command = new WorldTravelPlanCommand(
                null, null, null, destinationHex, null, null,
                destinationRef, null, true);
        WorldTravelCommandResult result = travelCommandPort.plan(simulationId, command);
        return travelCard(result.status(), result.travel(),
                "The party sets out for " + args);
    }

    private SimulationCommandResult travelCard(
            WorldTravelStatus status,
            WorldTravelPlan affectedTravel,
            String title
    ) {
        WorldTravelPlan travel = affectedTravel != null
                ? affectedTravel : status.activeTravel();
        List<String> lines = new ArrayList<>();
        if (travel != null) {
            lines.add("Route: " + travel.originHex() + " → " + travel.destinationHex());
            if (travel.currentHex() != null) {
                lines.add("Current hex: " + travel.currentHex());
            }
            lines.add("Progress: " + trim(travel.progressCost()) + " / "
                    + trim(travel.totalCost()) + " travel-hours");
            lines.add("Remaining: " + trim(travel.remainingCost()) + " travel-hours");
            lines.add("ETA: week " + travel.etaWeek());
            lines.add("Risk: " + Math.round(travel.risk() * 100.0) + "%");
            lines.add("Status: " + travel.status());
        } else {
            if (status.currentSettlementName() != null) {
                lines.add("Current location: " + status.currentSettlementName());
            } else if (status.currentRegionName() != null) {
                lines.add("Current region: " + status.currentRegionName());
            } else if (status.currentHexCoordinate() != null) {
                lines.add("Current hex: " + status.currentHexCoordinate());
            }
            lines.add("No journey underway.");
        }
        return success("travel", title, lines, List.of());
    }

    private SimulationCommandResult where(Long simulationId) {
        WorldSimState state = worldSimulationService.getState(simulationId);
        List<String> lines = new ArrayList<>();
        List<String> chips = new ArrayList<>();
        SimSettlement settlement = state.getParty().getCurrentSettlementId() == null ? null
                : state.getSettlements().get(state.getParty().getCurrentSettlementId());
        SimRegion region = state.getParty().getCurrentRegionId() == null ? null
                : state.getRegions().get(state.getParty().getCurrentRegionId());
        if (settlement != null) {
            lines.add("In " + settlement.getName()
                    + (region != null ? ", " + region.getName() : ""));
        } else if (region != null) {
            lines.add("Somewhere in " + region.getName());
        } else {
            lines.add("The party's whereabouts are unrecorded.");
        }
        if (state.getParty().getCurrentHexCoordinate() != null) {
            chips.add("hex " + state.getParty().getCurrentHexCoordinate());
        }
        if (region != null) {
            chips.add("safety " + trim(region.getSafety()));
            if (region.getLocalFear() > 0.5) {
                lines.add("Fear hangs over the region — folk bar their doors early.");
            }
        }
        if (state.getParty().getActiveTravel() != null) {
            lines.add("A journey is underway (/travel status).");
        }
        chips.add("Week " + state.getWeek());
        return success("where", "Where the party stands", lines, chips);
    }

    private SimulationCommandResult who(Long simulationId, String query) {
        if (query.isBlank()) {
            return failure("who", "Usage: /who <name>");
        }
        WorldSimState state = worldSimulationService.getState(simulationId);
        String needle = query.toLowerCase(Locale.ROOT);
        SimAgent agent = state.getAgents().values().stream()
                .filter(candidate -> candidate.getName() != null
                        && candidate.getName().toLowerCase(Locale.ROOT).contains(needle))
                .min(Comparator.comparingInt(candidate -> candidate.getName().length()))
                .orElse(null);
        if (agent == null) {
            return success("who", "No one by that name is known to the world.",
                    List.of(), List.of());
        }
        List<String> lines = new ArrayList<>();
        List<String> chips = new ArrayList<>();
        chips.add(humanize(String.valueOf(agent.getRole())));
        if (agent.getLocationId() != null) {
            String place = placeName(state, agent.getLocationId());
            if (place != null) {
                lines.add("Last seen: " + place);
            }
        }
        if (agent.getFactionId() != null && state.getFactions().containsKey(agent.getFactionId())) {
            lines.add("Faction: " + state.getFactions().get(agent.getFactionId()).getName());
        }
        if (agent.getContinuity() != null && agent.getContinuity().getPartyPredisposition() != null) {
            lines.add("Toward the party: "
                    + humanize(String.valueOf(agent.getContinuity().getPartyPredisposition())).toLowerCase(Locale.ROOT));
        }
        agent.getGoals().stream().limit(2)
                .map(goal -> "Pursuing: " + humanize(goal.getGoalId()
                        .replace("goal.custom.", "").replace("goal.", "").replace('_', ' ')))
                .forEach(lines::add);
        if (lines.isEmpty()) {
            lines.add("They keep their business to themselves.");
        }
        return success("who", agent.getName(), lines, chips);
    }

    private SimulationCommandResult factions(Long simulationId) {
        WorldSimState state = worldSimulationService.getState(simulationId);
        List<SimFaction> top = state.getFactions().values().stream()
                .sorted(Comparator.comparingDouble(SimFaction::getPower).reversed()
                        .thenComparing(SimFaction::getId))
                .limit(8)
                .toList();
        if (top.isEmpty()) {
            return success("factions", "No powers contest this world yet.",
                    List.of(), List.of());
        }
        List<String> lines = top.stream()
                .map(faction -> "• " + faction.getName() + " — power " + bar(faction.getPower())
                        + " " + trim(faction.getPower()))
                .toList();
        return success("factions", "The powers that be", lines,
                List.of(state.getFactions().size() + " factions", "detail: /faction <name>"));
    }

    private SimulationCommandResult faction(Long simulationId, String query) {
        if (query.isBlank()) {
            return failure("faction", "Usage: /faction <name>");
        }
        WorldSimState state = worldSimulationService.getState(simulationId);
        String needle = query.toLowerCase(Locale.ROOT);
        SimFaction faction = state.getFactions().values().stream()
                .filter(candidate -> candidate.getName() != null
                        && candidate.getName().toLowerCase(Locale.ROOT).contains(needle))
                .min(Comparator.comparingInt(candidate -> candidate.getName().length()))
                .orElse(null);
        if (faction == null) {
            return success("faction", "No such power is known.", List.of(), List.of());
        }
        List<String> lines = new ArrayList<>();
        OpenSchemaProfile factionProfile = faction.getProfile();
        if (factionProfile != null && factionProfile.isSeeded()) {
            // What it has become in play, before what the numbers say about it.
            String creed = factionProfile.valueOf("creed", null);
            String cohesion = factionProfile.valueOf("cohesion", null);
            String mood = factionProfile.valueOf("mood", null);
            if (creed != null) {
                lines.add(creed);
            }
            if (cohesion != null) {
                lines.add(cohesion);
            }
            if (mood != null) {
                lines.add("Right now: " + mood);
            }
            if (!lines.isEmpty()) {
                lines.add("");
            }
        }
        lines.add("Power " + bar(faction.getPower()) + " " + trim(faction.getPower()));
        if (faction.getHeadAgentId() != null && state.getAgents().containsKey(faction.getHeadAgentId())) {
            lines.add("Led by " + state.getAgents().get(faction.getHeadAgentId()).getName());
        }
        state.getFactionRelations().values().stream()
                .filter(relation -> faction.getId().equals(relation.getSourceFactionId())
                        || faction.getId().equals(relation.getTargetFactionId()))
                .limit(4)
                .forEach(relation -> {
                    String otherId = faction.getId().equals(relation.getSourceFactionId())
                            ? relation.getTargetFactionId() : relation.getSourceFactionId();
                    SimFaction other = state.getFactions().get(otherId);
                    if (other != null) {
                        lines.add("vs " + other.getName() + ": " + relation.getStance()
                                + " (tension " + trim(relation.getTension()) + ")");
                    }
                });
        List<String> chips = new ArrayList<>();
        if (faction.getType() != null) {
            chips.add(faction.getType());
        }
        return success("faction", faction.getName(), lines, chips);
    }

    // ------------------------------------------------------------------
    // Scene layer (EvolvingWorld, arXiv:2607.17250)
    // ------------------------------------------------------------------

    private SimulationCommandResult scenes(Long simulationId, String arg) {
        WorldSimState state = worldSimulationService.getState(simulationId);
        SceneTrajectory trajectory = state.getSceneTrajectory();
        if (trajectory == null || trajectory.getScenes().isEmpty()) {
            return success("scenes", "No scenes have been staged yet.",
                    List.of("Scenes are played when a week passes — try /week."), List.of());
        }
        Integer requested = arg.isBlank() ? null : parseInt(arg);
        int week = requested != null ? requested
                : (trajectory.getLastPlayedWeek() >= 0 ? trajectory.getLastPlayedWeek() : state.getWeek());
        List<Scene> played = trajectory.scenesForWeek(week);
        if (played.isEmpty()) {
            return success("scenes", "Nothing was staged in week " + week + ".",
                    List.of("Scenes retained: weeks " + trajectory.getScenes().get(0).getWeek()
                            + "–" + trajectory.getLastPlayedWeek() + "."),
                    List.of(trajectory.getTotalScenes() + " scenes all told"));
        }
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < played.size(); i++) {
            Scene scene = played.get(i);
            lines.add((i + 1) + ". " + (scene.getTitle() == null ? "Scene" : scene.getTitle())
                    + " — " + (scene.getLocationName() == null ? scene.getLocationId() : scene.getLocationName()));
            lines.add("   " + String.join(", ", scene.getCastNames())
                    + " · " + scene.getTurns().size() + " turns · tension " + trim(scene.getTension()));
            if (scene.getScenario() != null && !scene.getScenario().isBlank()) {
                lines.add("   " + scene.getScenario());
            }
            for (String change : scene.getWorldChanges()) {
                lines.add("   ▸ " + change);
            }
            for (String change : scene.getCharacterChanges()) {
                lines.add("   ✦ " + change);
            }
        }
        return success("scenes", "Week " + week + " — what played out", lines,
                List.of(played.size() + (played.size() == 1 ? " scene" : " scenes"),
                        "detail: /scene <n>"));
    }

    private SimulationCommandResult scene(Long simulationId, String arg) {
        WorldSimState state = worldSimulationService.getState(simulationId);
        SceneTrajectory trajectory = state.getSceneTrajectory();
        if (trajectory == null || trajectory.getScenes().isEmpty()) {
            return success("scene", "No scenes have been staged yet.",
                    List.of("Scenes are played when a week passes — try /week."), List.of());
        }
        List<Scene> window = trajectory.getScenes();
        int latestWeek = trajectory.getLastPlayedWeek() >= 0
                ? trajectory.getLastPlayedWeek() : window.get(window.size() - 1).getWeek();
        List<Scene> latest = trajectory.scenesForWeek(latestWeek);
        Scene scene;
        Integer index = arg.isBlank() ? null : parseInt(arg);
        if (index == null && !arg.isBlank()) {
            String needle = arg.toLowerCase(Locale.ROOT);
            scene = window.stream()
                    .filter(candidate -> contains(candidate.getId(), needle)
                            || contains(candidate.getTitle(), needle))
                    .reduce((first, second) -> second)
                    .orElse(null);
            if (scene == null) {
                return success("scene", "No scene by that name is remembered.",
                        List.of("Try /scenes to see what is retained."), List.of());
            }
        } else if (index == null) {
            scene = window.get(window.size() - 1);
        } else if (index >= 1 && index <= latest.size()) {
            scene = latest.get(index - 1);
        } else {
            return failure("scene",
                    "Week " + latestWeek + " has " + latest.size() + " scene(s); pick 1–" + latest.size() + ".");
        }
        List<String> lines = new ArrayList<>();
        lines.add((scene.getLocationName() == null ? scene.getLocationId() : scene.getLocationName())
                + " · week " + scene.getWeek());
        if (scene.getScenario() != null && !scene.getScenario().isBlank()) {
            lines.add(scene.getScenario());
        }
        lines.add("");
        for (SceneTurn turn : scene.getTurns()) {
            String name = turn.getActorName() == null ? turn.getActorId() : turn.getActorName();
            if (turn.getSpeech() != null && !turn.getSpeech().isBlank()) {
                lines.add(name + ": “" + turn.getSpeech() + "”");
                if (turn.getAction() != null && !turn.getAction().isBlank()) {
                    lines.add("   ↳ " + turn.getAction());
                }
            } else if (turn.getAction() != null && !turn.getAction().isBlank()) {
                lines.add(name + " — " + turn.getAction());
            } else {
                lines.add(name + " holds their peace.");
            }
            if (turn.isPrivateThought()) {
                lines.add("   · " + name + " thinks: " + turn.getThought());
            }
        }
        if (!scene.getWorldChanges().isEmpty() || !scene.getCharacterChanges().isEmpty()
                || !scene.getGroupChanges().isEmpty() || !scene.getPlaceChanges().isEmpty()
                || !scene.getHiddenSignalNotes().isEmpty()) {
            lines.add("");
        }
        scene.getWorldChanges().forEach(change -> lines.add("▸ " + change));
        scene.getCharacterChanges().forEach(change -> lines.add("✦ " + change));
        scene.getGroupChanges().forEach(change -> lines.add("✧ " + change));
        scene.getPlaceChanges().forEach(change -> lines.add("⌂ " + change));
        scene.getHiddenSignalNotes().forEach(note -> lines.add("⏳ " + note));
        List<String> chips = new ArrayList<>();
        chips.add(scene.getTurns().size() + " turns");
        chips.add(humanize(String.valueOf(scene.getEndReason())).toLowerCase(Locale.ROOT));
        chips.add("tension " + trim(scene.getTension()));
        return success("scene", scene.getTitle() == null ? "Scene" : scene.getTitle(),
                lines, chips);
    }

    private SimulationCommandResult profile(Long simulationId, String query) {
        if (query.isBlank()) {
            return failure("profile", "Usage: /profile <name>");
        }
        WorldSimState state = worldSimulationService.getState(simulationId);
        SimAgent agent = findAgent(state, query);
        if (agent == null) {
            // Factions and houses have their own story too, so /profile answers for them as well.
            SimulationCommandResult group = groupProfile(state, query);
            if (group != null) {
                return group;
            }
            // So do the towns and provinces they happen in — a place is an acting unit here, not
            // a backdrop, and asking after one by name should read the same as asking after a person.
            SimulationCommandResult place = placeProfile(state, query);
            if (place != null) {
                return place;
            }
            return success("profile", "Nothing by that name is known to the world.",
                    List.of(), List.of());
        }
        OpenSchemaProfile profile = agent.getProfile();
        if (profile == null || profile.getDimensions().isEmpty()) {
            return success("profile", agent.getName(),
                    List.of("No narrative profile yet — one is seeded the first time they appear in a scene."),
                    List.of(humanize(String.valueOf(agent.getRole()))));
        }
        List<String> lines = new ArrayList<>();
        if (profile.getShortDescription() != null && !profile.getShortDescription().isBlank()) {
            lines.add(profile.getShortDescription());
            lines.add("");
        }
        for (OpenSchemaDimension dimension : profile.getDimensions().values()) {
            if (dimension == null) {
                continue;
            }
            String suffix = dimension.getRevisions() > 0
                    ? "  (" + dimension.getChangeability() + ", revised " + dimension.getRevisions()
                            + "× — last week " + dimension.getLastChangedWeek() + ")"
                    : "  (" + dimension.getChangeability() + ")";
            lines.add(humanize(dimension.getKey()) + ": " + dimension.getValue() + suffix);
        }
        if (!profile.getSpeechMarkers().isEmpty()) {
            lines.add("");
            lines.add("Speaks: " + String.join(", ", profile.getSpeechMarkers()));
        }
        HiddenTracker tracker = agent.getHiddenTracker();
        List<HiddenSignal> pending = tracker == null ? List.of() : tracker.pending();
        if (!pending.isEmpty()) {
            lines.add("");
            lines.add("Building against them (not yet true of who they are):");
            for (HiddenSignal signal : pending) {
                OpenSchemaDimension target = profile.dimension(signal.getDimensionKey());
                double threshold = target != null ? target.evidenceThreshold()
                        : OpenSchemaDimension.thresholdFor(OpenSchemaDimension.Changeability.Moderate);
                lines.add("⏳ " + humanize(signal.getDimensionKey()) + " — " + signal.getNote()
                        + " [" + trim(signal.getWeight()) + " / " + trim(threshold) + "]");
            }
        }
        if (tracker != null && !tracker.getPromotionLog().isEmpty()) {
            List<String> log = tracker.getPromotionLog();
            lines.add("");
            lines.add("Already changed them:");
            log.subList(Math.max(0, log.size() - 3), log.size()).forEach(entry -> lines.add("✦ " + entry));
        }
        List<String> chips = new ArrayList<>();
        chips.add(humanize(String.valueOf(agent.getRole())));
        if (profile.getLastUpdatedWeek() >= 0) {
            chips.add("updated week " + profile.getLastUpdatedWeek());
        }
        if (!pending.isEmpty()) {
            chips.add(pending.size() + " pending signal" + (pending.size() == 1 ? "" : "s"));
        }
        return success("profile", agent.getName(), lines, chips);
    }

    /**
     * The same reading for a faction or house — what it has become and what is building against
     * it. Returns {@code null} when the query names no group, so /profile can fall through.
     */
    private SimulationCommandResult groupProfile(WorldSimState state, String query) {
        String needle = query.trim().toLowerCase(Locale.ROOT);
        String bestName = null;
        OpenSchemaProfile profile = null;
        HiddenTracker tracker = null;
        String kind = null;

        for (Map.Entry<String, SimFaction> entry : new TreeMap<>(state.getFactions()).entrySet()) {
            SimFaction faction = entry.getValue();
            if (faction == null || faction.getName() == null) {
                continue;
            }
            if (matches(faction.getName(), entry.getKey(), needle)
                    && (bestName == null || faction.getName().length() < bestName.length())) {
                bestName = faction.getName();
                profile = faction.getProfile();
                tracker = faction.getHiddenTracker();
                kind = "faction";
            }
        }
        for (Map.Entry<String, SimHouse> entry : new TreeMap<>(state.getHouses()).entrySet()) {
            SimHouse house = entry.getValue();
            if (house == null || house.getName() == null) {
                continue;
            }
            if (matches(house.getName(), entry.getKey(), needle)
                    && (bestName == null || house.getName().length() < bestName.length())) {
                bestName = house.getName();
                profile = house.getProfile();
                tracker = house.getHiddenTracker();
                kind = "house";
            }
        }
        if (bestName == null) {
            return null;
        }
        return renderUnitProfile(bestName, kind, profile, tracker,
                "No narrative profile yet — one is seeded the first time its people appear in a"
                        + " scene together.",
                "Building against them (not yet true of what they are):", "✧");
    }

    /**
     * The same reading for a settlement or region — what the place has become and what is building
     * against it. Returns {@code null} when the query names no place, so /profile can fall through.
     */
    private SimulationCommandResult placeProfile(WorldSimState state, String query) {
        String needle = query.trim().toLowerCase(Locale.ROOT);
        String bestName = null;
        OpenSchemaProfile profile = null;
        HiddenTracker tracker = null;
        String kind = null;

        for (Map.Entry<String, SimSettlement> entry : new TreeMap<>(state.getSettlements()).entrySet()) {
            SimSettlement settlement = entry.getValue();
            if (settlement == null || settlement.getName() == null) {
                continue;
            }
            if (matches(settlement.getName(), entry.getKey(), needle)
                    && (bestName == null || settlement.getName().length() < bestName.length())) {
                bestName = settlement.getName();
                profile = settlement.getProfile();
                tracker = settlement.getHiddenTracker();
                kind = "settlement";
            }
        }
        for (Map.Entry<String, SimRegion> entry : new TreeMap<>(state.getRegions()).entrySet()) {
            SimRegion region = entry.getValue();
            if (region == null || region.getName() == null) {
                continue;
            }
            if (matches(region.getName(), entry.getKey(), needle)
                    && (bestName == null || region.getName().length() < bestName.length())) {
                bestName = region.getName();
                profile = region.getProfile();
                tracker = region.getHiddenTracker();
                kind = "region";
            }
        }
        if (bestName == null) {
            return null;
        }
        return renderUnitProfile(bestName, kind, profile, tracker,
                "No narrative profile yet — one is seeded the first time the simulation runs a week.",
                "Building against it (not yet true of the place):", "⌂");
    }

    /**
     * Render any acting unit's open-schema profile: the dimensions as they now stand, the evidence
     * that has not yet earned a rewrite, and the rewrites already made. Shared so a character, a
     * faction and a town are all read the same way, because in the model they are the same kind of
     * thing.
     */
    private SimulationCommandResult renderUnitProfile(String title, String kind, OpenSchemaProfile profile,
                                               HiddenTracker tracker, String emptyMessage,
                                               String pendingHeader, String glyph) {
        if (profile == null || profile.getDimensions().isEmpty()) {
            return success("profile", title, List.of(emptyMessage), List.of(kind));
        }

        List<String> lines = new ArrayList<>();
        if (profile.getShortDescription() != null && !profile.getShortDescription().isBlank()) {
            lines.add(profile.getShortDescription());
            lines.add("");
        }
        for (OpenSchemaDimension dimension : profile.getDimensions().values()) {
            if (dimension == null) {
                continue;
            }
            String suffix = dimension.getRevisions() > 0
                    ? "  (" + dimension.getChangeability() + ", revised " + dimension.getRevisions()
                            + "× — last week " + dimension.getLastChangedWeek() + ")"
                    : "  (" + dimension.getChangeability() + ")";
            lines.add(humanize(dimension.getKey()) + ": " + dimension.getValue() + suffix);
        }
        List<HiddenSignal> pending = tracker == null ? List.of() : tracker.pending();
        if (!pending.isEmpty()) {
            lines.add("");
            lines.add(pendingHeader);
            for (HiddenSignal signal : pending) {
                OpenSchemaDimension target = profile.dimension(signal.getDimensionKey());
                double threshold = target != null ? target.evidenceThreshold()
                        : OpenSchemaDimension.thresholdFor(OpenSchemaDimension.Changeability.Moderate);
                lines.add("⏳ " + humanize(signal.getDimensionKey()) + " — " + signal.getNote()
                        + " [" + trim(signal.getWeight()) + " / " + trim(threshold) + "]");
            }
        }
        if (tracker != null && !tracker.getPromotionLog().isEmpty()) {
            List<String> log = tracker.getPromotionLog();
            lines.add("");
            lines.add("Already changed it:");
            log.subList(Math.max(0, log.size() - 3), log.size())
                    .forEach(entry -> lines.add(glyph + " " + entry));
        }
        List<String> chips = new ArrayList<>();
        chips.add(kind);
        if (profile.getLastUpdatedWeek() >= 0) {
            chips.add("updated week " + profile.getLastUpdatedWeek());
        }
        if (!pending.isEmpty()) {
            chips.add(pending.size() + " pending signal" + (pending.size() == 1 ? "" : "s"));
        }
        return success("profile", title, lines, chips);
    }

    private boolean matches(String name, String id, String needle) {
        return name.toLowerCase(Locale.ROOT).contains(needle)
                || id.toLowerCase(Locale.ROOT).contains(needle);
    }

    private SimulationCommandResult location(Long simulationId, String query) {
        if (query.isBlank()) {
            return failure("location", "Usage: /location <name>");
        }
        WorldSimState state = worldSimulationService.getState(simulationId);
        if (state.getLocationStates() == null || state.getLocationStates().isEmpty()) {
            return success("location", "No places have been mapped in detail yet.",
                    List.of("Locations take shape as scenes are staged in them — try /week."), List.of());
        }
        String needle = query.toLowerCase(Locale.ROOT);
        LocationState location = state.getLocationStates().values().stream()
                .filter(Objects::nonNull)
                .filter(candidate -> contains(candidate.getName(), needle) || contains(candidate.getId(), needle))
                .min(Comparator.comparingInt((LocationState candidate) ->
                                candidate.getName() == null ? Integer.MAX_VALUE : candidate.getName().length())
                        .thenComparing(LocationState::getId))
                .orElse(null);
        if (location == null) {
            return success("location", "No such place is mapped.",
                    List.of("Mapped: " + state.getLocationStates().values().stream()
                            .filter(Objects::nonNull)
                            .map(LocationState::getName)
                            .filter(Objects::nonNull)
                            .limit(6)
                            .collect(java.util.stream.Collectors.joining(", "))),
                    List.of());
        }
        List<String> lines = new ArrayList<>();
        if (location.getDescription() != null && !location.getDescription().isBlank()) {
            lines.add(location.getDescription());
        }
        location.getAttributes().forEach((key, value) -> lines.add(humanize(key) + ": " + value));
        List<EntityState> entities = location.sortedEntities();
        if (!entities.isEmpty()) {
            lines.add("");
            for (EntityState entity : entities) {
                lines.add("• " + entity.getName() + " (" + String.valueOf(entity.getKind()).toLowerCase(Locale.ROOT)
                        + ") — " + entity.getState() + " " + bar(entity.getCondition()));
            }
        }
        List<LocationState.LocationChange> log = location.getChangeLog();
        if (!log.isEmpty()) {
            lines.add("");
            log.subList(Math.max(0, log.size() - 4), log.size())
                    .forEach(change -> lines.add("w" + change.getWeek() + " · " + change.getSummary()));
        }
        if (lines.isEmpty()) {
            lines.add("Nothing has happened here worth remembering.");
        }
        List<String> chips = new ArrayList<>();
        if (location.getSettlementId() != null && state.getSettlements().containsKey(location.getSettlementId())) {
            chips.add(state.getSettlements().get(location.getSettlementId()).getName());
        } else if (location.getRegionId() != null && state.getRegions().containsKey(location.getRegionId())) {
            chips.add(state.getRegions().get(location.getRegionId()).getName());
        }
        if (location.getLastUpdatedWeek() >= 0) {
            chips.add("touched week " + location.getLastUpdatedWeek());
        }
        return success("location", location.getName(), lines, chips);
    }

    private SimulationCommandResult trajectory(Long simulationId) {
        WorldSimState state = worldSimulationService.getState(simulationId);
        SceneTrajectory trajectory = state.getSceneTrajectory();
        TrajectoryMetrics metrics = trajectory == null ? null : trajectory.getMetrics();
        if (metrics == null) {
            return success("trajectory", "No scene scores yet.",
                    List.of("Scores are computed after a week is simulated with the scene layer on."),
                    List.of());
        }
        List<String> lines = new ArrayList<>();
        lines.add("Character " + score(metrics.getCharacterScore())
                + " · World " + score(metrics.getWorldScore())
                + " · Overall " + score(metrics.getAverage()));
        lines.add("");
        lines.add("Consistency — profile " + score(metrics.getProfileFidelity())
                + " · style " + score(metrics.getSpeakingStyleFidelity())
                + " · motivation-driven " + score(metrics.getMotivationDrivenBehavior()));
        lines.add("Evolution — update fidelity " + score(metrics.getProfileUpdateFidelity())
                + " · smoothness " + score(metrics.getProfileEvolutionSmoothness()));
        lines.add("Grounding — awareness " + score(metrics.getEnvironmentAwareness())
                + " · utilization " + score(metrics.getEnvironmentalUtilization()));
        lines.add("Interaction — responsiveness " + score(metrics.getContextualResponsiveness())
                + " · progression " + score(metrics.getNarrativeProgression()));
        lines.add("Motivation quality " + score(metrics.getMotivationQuality())
                + " · compliance " + score(metrics.getCharacterInstructionCompliance()));
        lines.add("Planning — cast " + score(metrics.getCastSelectionRationality())
                + " · location/scenario " + score(metrics.getLocationScenarioRationality())
                + " · continuity " + score(metrics.getSceneContinuity()));
        lines.add("Speakers — orchestration " + score(metrics.getTurnOrchestration()));
        lines.add("World state — global " + score(metrics.getGlobalUpdateSensitivity())
                + "/" + score(metrics.getGlobalStateAccuracy())
                + " · location " + score(metrics.getLocationUpdateSensitivity())
                + "/" + score(metrics.getLocationStateAccuracy())
                + " · compliance " + score(metrics.getWorldInstructionCompliance()));
        if (!metrics.getDiagnostics().isEmpty()) {
            lines.add("");
            metrics.getDiagnostics().forEach(note -> lines.add("⚠ " + note));
        }
        return success("trajectory", "Scene layer scores", lines,
                List.of(metrics.getScenesScored() + " scenes", metrics.getTurnsScored() + " turns",
                        "structural, not LLM-judged"));
    }

    private SimAgent findAgent(WorldSimState state, String query) {
        String needle = query.toLowerCase(Locale.ROOT);
        return state.getAgents().values().stream()
                .filter(candidate -> candidate.getName() != null
                        && candidate.getName().toLowerCase(Locale.ROOT).contains(needle))
                .min(Comparator.comparingInt((SimAgent candidate) -> candidate.getName().length())
                        .thenComparing(SimAgent::getId))
                .orElse(null);
    }

    /**
     * Ambient rumor drip for a clicked hex: one deterministic whisper tied to the
     * region/settlement at that coordinate (stable within a week, rotates as weeks
     * pass). Empty lines mean "nothing overheard" — callers stay silent.
     */
    @Override
    public SimulationCommandResult hexWhisper(Long simulationId, String coordinate) {
        try {
            WorldSimState state = worldSimulationService.getState(simulationId);
            String normalized = coordinate == null ? "" : coordinate.replaceAll("\\s+", "");
            SimRegion region = state.getRegions().values().stream()
                    .filter(candidate -> candidate.getHexCoordinates().contains(normalized))
                    .findFirst().orElse(null);
            SimSettlement settlement = state.getSettlements().values().stream()
                    .filter(candidate -> normalized.equals(candidate.getHexCoordinate()))
                    .findFirst().orElse(null);
            List<Rumor> local = state.getRumors().values().stream()
                    .filter(rumor -> rumor.getSummary() != null)
                    .filter(rumor -> matchesPlace(rumor, region, settlement))
                    .sorted(Comparator.comparing(Rumor::getId))
                    .toList();
            List<Rumor> pool = local.isEmpty()
                    ? state.getRumors().values().stream()
                            .filter(rumor -> rumor.getSummary() != null)
                            .sorted(Comparator.comparing(Rumor::getId))
                            .toList()
                    : local;
            if (pool.isEmpty()) {
                return success("whisper", null, List.of(), List.of());
            }
            int pick = Math.floorMod(state.getWeek() * 31 + normalized.hashCode(), pool.size());
            Rumor rumor = pool.get(pick);
            List<String> chips = new ArrayList<>();
            if (settlement != null) {
                chips.add(settlement.getName());
            } else if (region != null) {
                chips.add(region.getName());
            }
            return success("whisper", "You overhear…",
                    List.of(rumor.getSummary()), chips);
        } catch (RuntimeException e) {
            return success("whisper", null, List.of(), List.of());
        }
    }

    private boolean matchesPlace(Rumor rumor, SimRegion region, SimSettlement settlement) {
        if (region == null && settlement == null) {
            return false;
        }
        for (String key : new String[]{rumor.getSubject(), rumor.getTarget()}) {
            if (key == null) {
                continue;
            }
            if (region != null && key.equals(region.getId())) {
                return true;
            }
            if (settlement != null && key.equals(settlement.getId())) {
                return true;
            }
        }
        String summary = rumor.getSummary().toLowerCase(Locale.ROOT);
        return (region != null && summary.contains(region.getName().toLowerCase(Locale.ROOT)))
                || (settlement != null && summary.contains(settlement.getName().toLowerCase(Locale.ROOT)));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private PartyAction.ActionId matchAction(String token) {
        String needle = token.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
        if (needle.isBlank()) {
            return null;
        }
        // Prefix matches beat substring matches ("gather" → GatherInformation, not HostGathering).
        PartyAction.ActionId prefix = Arrays.stream(PartyAction.ActionId.values())
                .filter(action -> action.name().toLowerCase(Locale.ROOT).startsWith(needle))
                .min(Comparator.comparingInt(action -> action.name().length()))
                .orElse(null);
        if (prefix != null) {
            return prefix;
        }
        return Arrays.stream(PartyAction.ActionId.values())
                .filter(action -> action.name().toLowerCase(Locale.ROOT).contains(needle))
                .min(Comparator.comparingInt(action -> action.name().length()))
                .orElse(null);
    }

    private String placeName(WorldSimState state, String locationId) {
        if (state.getSettlements().containsKey(locationId)) {
            return state.getSettlements().get(locationId).getName();
        }
        if (state.getRegions().containsKey(locationId)) {
            return state.getRegions().get(locationId).getName();
        }
        return null;
    }

    private boolean contains(String haystack, String lowerNeedle) {
        return haystack != null && haystack.toLowerCase(Locale.ROOT).contains(lowerNeedle);
    }

    private Double parseDouble(String token) {
        try {
            return Double.parseDouble(token);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parseInt(String token) {
        try {
            return Integer.parseInt(token.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String score(double value) {
        return String.format(Locale.ROOT, "%.0f", value);
    }

    private String bar(double value) {
        int filled = (int) Math.round(Math.max(0, Math.min(1, value)) * 5);
        return "█".repeat(filled) + "░".repeat(5 - filled);
    }

    private String trim(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private String humanize(String raw) {
        if (raw == null) {
            return "";
        }
        String spaced = raw.replace('_', ' ')
                .replaceAll("([a-z])([A-Z])", "$1 $2");
        if (spaced.equals(spaced.toUpperCase(Locale.ROOT))) {
            spaced = spaced.toLowerCase(Locale.ROOT);
        }
        return spaced.isBlank() ? spaced
                : Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }

    private String summarizeValue(Object value) {
        if (value instanceof List<?> list) {
            return list.size() + " entries";
        }
        if (value instanceof Map<?, ?> map) {
            return map.size() + " entries";
        }
        return String.valueOf(value);
    }
}

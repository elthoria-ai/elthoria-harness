package ai.elthoria.worldsim.engine;

import ai.elthoria.worldsim.engine.reasoning.BeliefWorldService;
import ai.elthoria.worldsim.engine.reasoning.ForesightService;
import ai.elthoria.worldsim.engine.reasoning.NarrativeInferenceService;
import ai.elthoria.worldsim.engine.reasoning.TruthMaintenanceService;
import ai.elthoria.worldsim.engine.reasoning.WorldInsightService;
import ai.elthoria.worldsim.engine.scene.CharacterEvolutionSystem;
import ai.elthoria.worldsim.engine.scene.EvidencePromoter;
import ai.elthoria.worldsim.engine.scene.GroupEvolutionSystem;
import ai.elthoria.worldsim.engine.scene.PlaceEvolutionSystem;
import ai.elthoria.worldsim.engine.scene.SceneCastSystem;
import ai.elthoria.worldsim.engine.scene.SceneDirector;
import ai.elthoria.worldsim.engine.scene.SceneInteractionSystem;
import ai.elthoria.worldsim.engine.scene.SceneMotivationSystem;
import ai.elthoria.worldsim.engine.scene.SceneScenarioSystem;
import ai.elthoria.worldsim.engine.scene.SceneStateSeeder;
import ai.elthoria.worldsim.engine.scene.TrajectoryEvaluator;
import ai.elthoria.worldsim.engine.scene.TurnOrchestrationSystem;
import ai.elthoria.worldsim.engine.scene.WorldStateUpdateSystem;
import ai.elthoria.worldsim.engine.systems.CollapseSystem;
import ai.elthoria.worldsim.engine.systems.ConsequenceSystem;
import ai.elthoria.worldsim.engine.systems.ConversationSystem;
import ai.elthoria.worldsim.engine.systems.DecisionSystem;
import ai.elthoria.worldsim.engine.systems.DifficultySystem;
import ai.elthoria.worldsim.engine.systems.EconomySystem;
import ai.elthoria.worldsim.engine.systems.FactionSystem;
import ai.elthoria.worldsim.engine.systems.GraphReasoningSystem;
import ai.elthoria.worldsim.engine.systems.IncidentSystem;
import ai.elthoria.worldsim.engine.systems.IngestionSystem;
import ai.elthoria.worldsim.engine.systems.MacroWorldSystem;
import ai.elthoria.worldsim.engine.systems.NpcBehaviorSystem;
import ai.elthoria.worldsim.engine.systems.NpcDevelopmentSystem;
import ai.elthoria.worldsim.engine.systems.OpeningSituationSystem;
import ai.elthoria.worldsim.engine.systems.PartyActionSystem;
import ai.elthoria.worldsim.engine.systems.PredicamentSystem;
import ai.elthoria.worldsim.engine.systems.PressureSystem;
import ai.elthoria.worldsim.engine.systems.QuestObjectiveSystem;
import ai.elthoria.worldsim.engine.systems.QuestStorySystem;
import ai.elthoria.worldsim.engine.systems.PropagationSystem;
import ai.elthoria.worldsim.engine.systems.RelationshipSystem;
import ai.elthoria.worldsim.engine.systems.RumorSystem;
import ai.elthoria.worldsim.engine.systems.TableOracleSystem;
import ai.elthoria.worldsim.engine.systems.TerminalStateSystem;
import ai.elthoria.worldsim.engine.systems.WeekResultBuilder;
import ai.elthoria.worldsim.model.PartyAction;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.Season;
import ai.elthoria.worldsim.model.TrajectoryMetrics;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.spi.WorldTravelAdvancer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Weekly tick orchestrator. Call order ports the otome sim's simulateWeek pipeline
 * (simulationEngine.ts:137-196) with ingestion first (campaign -&gt; sim propagation) and the
 * reasoning extensions woven in: theory-of-mind + VoI before planning, belief reconciliation
 * and truth maintenance after propagation, foresight/terminal/decision before the result.
 * Collapse states are deliberately evaluated twice (pre-propagation and late-tick).
 */
@Component
public class WorldSimEngine {

    @Autowired
    private IngestionSystem ingestionSystem;
    @Autowired
    private DifficultySystem difficultySystem;
    @Autowired
    private MacroWorldSystem macroWorldSystem;
    @Autowired
    private EconomySystem economySystem;
    @Autowired
    private FactionSystem factionSystem;
    @Autowired
    private CollapseSystem collapseSystem;
    @Autowired
    private PropagationSystem propagationSystem;
    @Autowired
    private PressureSystem pressureSystem;
    @Autowired
    private ConsequenceSystem consequenceSystem;
    @Autowired
    private PartyActionSystem partyActionSystem;
    @Autowired
    private NpcBehaviorSystem npcBehaviorSystem;
    @Autowired
    private NpcDevelopmentSystem npcDevelopmentSystem;
    @Autowired
    private IncidentSystem incidentSystem;
    @Autowired
    private RumorSystem rumorSystem;
    @Autowired
    private GraphReasoningSystem graphReasoningSystem;
    @Autowired
    private PredicamentSystem predicamentSystem;
    @Autowired
    private RelationshipSystem relationshipSystem;
    @Autowired
    private ConversationSystem conversationSystem;
    @Autowired
    private TerminalStateSystem terminalStateSystem;
    @Autowired
    private DecisionSystem decisionSystem;
    @Autowired
    private TableOracleSystem tableOracleSystem;
    @Autowired
    private WeekResultBuilder weekResultBuilder;
    @Autowired
    private BeliefWorldService beliefWorldService;
    @Autowired
    private TruthMaintenanceService truthMaintenanceService;
    @Autowired
    private ForesightService foresightService;
    @Autowired
    private WorldInsightService worldInsightService;
    @Autowired
    private NarrativeInferenceService narrativeInferenceService;
    @Autowired
    private QuestStorySystem questStorySystem;
    @Autowired
    private QuestObjectiveSystem questObjectiveSystem;
    @Autowired
    private OpeningSituationSystem openingSituationSystem;
    @Autowired(required = false)
    private WorldTravelAdvancer travelAdvancer;
    @Autowired
    private SceneDirector sceneDirector;
    @Autowired
    private TrajectoryEvaluator trajectoryEvaluator;

    public WeekResult simulateWeek(WorldSimState state, PartyAction partyAction) {
        long startedAt = System.currentTimeMillis();
        PartyAction action = partyAction != null ? partyAction : new PartyAction();
        SimRng rng = new SimRng(state.getSeed(), state.getSimConfigVersion(), state.getWeek());

        // Campaign -> sim propagation runs before everything else, in submission order.
        ingestionSystem.applyInboundWorldEvents(state);

        difficultySystem.advanceDifficultyTuning(state);
        macroWorldSystem.updateMacroWorld(state, rng);
        economySystem.updateRegionalEconomies(state);
        factionSystem.updateFactionEnvironment(state);
        collapseSystem.evaluateCollapseStates(state);
        propagationSystem.applyDownwardPropagation(state);
        difficultySystem.applyImmersiveDifficultyReset(state);
        pressureSystem.generatePressurePackets(state);
        tableOracleSystem.rollWeeklyOracle(state, rng);
        consequenceSystem.processDelayedConsequences(state, rng);
        pressureSystem.synthesizeCharacterSituations(state);
        openingSituationSystem.ensureOpeningSituationVisible(state);

        partyActionSystem.resolvePartyAction(state, action);
        partyActionSystem.applyPartyActionRelationshipEffects(state, action);
        if (travelAdvancer != null) {
            travelAdvancer.advanceTravel(state);
        }

        // Give goal formation and planners a current graph/Belnap view instead of last week's snapshot.
        graphReasoningSystem.updateIntrigueGraph(state);
        beliefWorldService.inferTheoriesOfMind(state);
        npcBehaviorSystem.updateAgentGoals(state, rng);
        worldInsightService.targetInformationGoals(state);
        npcBehaviorSystem.updateAgentContinuityPhase(state);
        npcBehaviorSystem.runFactionAgentPlanning(state, rng);
        npcBehaviorSystem.runAgentPlanning(state, rng);
        npcBehaviorSystem.advanceCovertNobleSchemes(state, rng);
        npcDevelopmentSystem.updatePersistentNpcDevelopment(state, rng);

        incidentSystem.generateObservableIncidents(state, rng);
        openingSituationSystem.ensureOpeningSituationVisible(state);
        incidentSystem.resolveIncidentVisibility(state, rng);
        rumorSystem.generateRumorsFromIncidents(state, rng);
        consequenceSystem.scheduleDelayedConsequencesFromCurrentWeek(state, rng, action);
        consequenceSystem.correlateConsequenceChains(state, rng);
        rumorSystem.propagateRumorsAndBeliefs(state, rng);

        beliefWorldService.reconcileBeliefs(state);
        truthMaintenanceService.maintainTruth(state);

        graphReasoningSystem.updateIntrigueGraph(state);
        predicamentSystem.buildPredicamentHierarchy(state);
        graphReasoningSystem.applyGraphInfluenceEffects(state);
        graphReasoningSystem.emitGraphEvents(state);
        narrativeInferenceService.runNarrativeInference(state, graphReasoningSystem);
        questStorySystem.updateQuestStorySignals(state);
        questObjectiveSystem.refreshObjectiveLedger(state, action);

        propagationSystem.applyUpwardEventPropagation(state);
        relationshipSystem.updateRelationshipsAndReputation(state);
        macroWorldSystem.applyMacroFeedback(state, rng);
        collapseSystem.evaluateCollapseStates(state);
        tableOracleSystem.adjustChaosFactor(state);
        conversationSystem.generateNpcConversations(state, rng);

        // Scene layer (EvolvingWorld, arXiv:2607.17250) runs last among the world systems: it
        // dramatises the consequences the numeric systems just produced, and co-evolves character
        // profiles and location state off what actually happens in the scenes.
        List<Scene> scenes = sceneDirector.stageWeek(state, rng);
        TrajectoryMetrics trajectoryMetrics = state.getGameSettings().getSceneLayer().isScoreTrajectory()
                ? trajectoryEvaluator.evaluate(state)
                : null;
        if (trajectoryMetrics != null) {
            state.getSceneTrajectory().setMetrics(trajectoryMetrics);
        }

        foresightService.forecastEmergingTies(state, graphReasoningSystem);
        List<WeekResult.TerminalForecast> forecasts = terminalStateSystem.forecast(state);
        WeekResult.WorldSensitivity sensitivity = worldInsightService.computeSensitivity(state);

        WeekResult result = weekResultBuilder.build(state, forecasts, sensitivity);
        result.setScenes(scenes);
        result.setTrajectoryMetrics(trajectoryMetrics);
        decisionSystem.buildDecisions(state, result);
        result.getDebug().setWallTimeMs(System.currentTimeMillis() - startedAt);

        state.setWeek(state.getWeek() + 1);
        state.setSeason(Season.forWeek(state.getWeek()));
        return result;
    }

    /**
     * Construct a self-contained, zero-Spring {@link WorldSimEngine} for embedded, CLI,
     * test, and GraalVM mobile AOT hosts.
     */
    public static WorldSimEngine createStandalone() {
        WorldSimEngine engine = new WorldSimEngine();
        engine.ingestionSystem = new IngestionSystem();
        engine.difficultySystem = new DifficultySystem();
        engine.macroWorldSystem = new MacroWorldSystem();
        engine.economySystem = new EconomySystem();
        engine.factionSystem = new FactionSystem();
        engine.collapseSystem = new CollapseSystem();
        engine.propagationSystem = new PropagationSystem();
        engine.pressureSystem = new PressureSystem();
        engine.consequenceSystem = new ConsequenceSystem();
        engine.partyActionSystem = new PartyActionSystem();
        engine.npcBehaviorSystem = new NpcBehaviorSystem();
        engine.npcDevelopmentSystem = new NpcDevelopmentSystem();
        engine.incidentSystem = new IncidentSystem();
        engine.rumorSystem = new RumorSystem();
        engine.graphReasoningSystem = new GraphReasoningSystem();
        engine.predicamentSystem = new PredicamentSystem();
        engine.relationshipSystem = new RelationshipSystem();
        engine.conversationSystem = new ConversationSystem();
        engine.terminalStateSystem = new TerminalStateSystem();
        engine.decisionSystem = new DecisionSystem();
        engine.tableOracleSystem = new TableOracleSystem();
        engine.weekResultBuilder = new WeekResultBuilder();
        engine.beliefWorldService = new BeliefWorldService();
        engine.truthMaintenanceService = new TruthMaintenanceService();
        engine.foresightService = new ForesightService();
        engine.worldInsightService = new WorldInsightService();
        engine.narrativeInferenceService = new NarrativeInferenceService();
        engine.questStorySystem = new QuestStorySystem();
        engine.questObjectiveSystem = new QuestObjectiveSystem();
        engine.openingSituationSystem = new OpeningSituationSystem();
        engine.travelAdvancer = null;
        SceneStateSeeder seeder = new SceneStateSeeder();
        EvidencePromoter promoter = new EvidencePromoter();
        engine.sceneDirector = new SceneDirector(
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
        engine.trajectoryEvaluator = new TrajectoryEvaluator();
        return engine;
    }
}

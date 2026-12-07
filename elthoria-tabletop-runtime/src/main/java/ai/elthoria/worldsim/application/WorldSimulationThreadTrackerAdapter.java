package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.RuleWeightHistoryReadPort;
import ai.elthoria.application.port.WorldSimulationReferencePort;
import ai.elthoria.application.port.WorldSimulationThreadTrackerPort;
import ai.elthoria.contracts.simulation.RuleWeightVersionHistory;
import ai.elthoria.contracts.simulation.WorldSimulationReference;
import ai.elthoria.contracts.simulation.WorldSimulationThreadTracker;
import ai.elthoria.models.Thread;
import ai.elthoria.repositories.ThreadRepository;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.threadtracker.WorldSimulationThreadTrackerInput;
import ai.elthoria.worldsim.threadtracker.WorldSimulationThreadTrackerProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WorldSimulationThreadTrackerAdapter implements WorldSimulationThreadTrackerPort {

    private final WorldSimulationService simulationService;
    private final WorldSimulationReferencePort simulationReferencePort;
    private final RuleWeightHistoryReadPort weightHistoryReadPort;
    private final ThreadRepository threadRepository;

    @Override
    @Transactional(readOnly = true)
    public WorldSimulationThreadTracker read(Long simulationId) {
        WorldSimulationReference reference = simulationReferencePort.simulation(simulationId);
        var latest = simulationService.latestWeekResult(simulationId).orElse(null);
        RuleWeightVersionHistory weightHistory = weightHistoryReadPort.history(simulationId);
        List<Thread> persistedThreads = reference != null && reference.gameId() != null
                ? threadRepository.findByGameId(reference.gameId())
                : List.of();
        List<WorldSimulationThreadTrackerInput.CampaignThread> campaignThreads =
                persistedThreads == null ? List.of() : persistedThreads.stream()
                        .filter(thread -> thread != null)
                        .map(thread -> new WorldSimulationThreadTrackerInput.CampaignThread(
                                thread.getId(),
                                thread.getName(),
                                thread.getDescription(),
                                thread.getStatus()))
                        .toList();
        return WorldSimulationThreadTrackerProjector.project(
                new WorldSimulationThreadTrackerInput(
                        simulationId,
                        reference == null ? null : reference.gameId(),
                        reference == null ? null : reference.name(),
                        latest == null
                                ? reference == null ? 0 : reference.currentWeek()
                                : latest.getWeek(),
                        latest,
                        weightHistory,
                        campaignThreads));
    }
}

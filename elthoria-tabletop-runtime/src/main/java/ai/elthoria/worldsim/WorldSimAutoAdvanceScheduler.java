package ai.elthoria.worldsim;

import ai.elthoria.application.port.WorldSimulationAdvancePort;
import ai.elthoria.contracts.simulation.WorldSimulationAdvanceCommand;
import ai.elthoria.contracts.simulation.WorldSimulationAdvanceResult;
import ai.elthoria.repositories.WorldSimulationRepository;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.model.SimStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * A clock for the world: turns the week on its own, without waiting for the GM to ask.
 *
 * <p>Controlled by {@code elthoria.worldsim.auto-advance.enabled} and
 * {@code elthoria.worldsim.auto-advance.interval-ms} (default 30 minutes). Only
 * simulations with the {@code auto} tag in their name are advanced when
 * {@code elthoria.worldsim.auto-advance.tagged-only=true}, so a single running sim can
 * opt out of the clock.
 *
 * <p>Because these weeks turn with nobody at the table, every tick — success or failure —
 * is written to the durable {@link WorldSimEventLogService} rather than only pushed over
 * STOMP. A world that advanced eight weeks unattended and a world whose clock jammed both
 * look identical from the outside; the log is what tells them apart.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "elthoria.worldsim.auto-advance.enabled", havingValue = "true")
public class WorldSimAutoAdvanceScheduler {

    @Autowired
    private WorldSimulationRepository simulationRepository;

    @Autowired
    private WorldSimulationAdvancePort advancePort;

    @Autowired
    private WorldSimEventLogService eventLogService;

    @Value("${elthoria.worldsim.auto-advance.tagged-only:false}")
    private boolean taggedOnly;

    @Scheduled(
            initialDelayString = "${elthoria.worldsim.auto-advance.initial-delay-ms:300000}",
            fixedDelayString = "${elthoria.worldsim.auto-advance.interval-ms:1800000}")
    public void advanceRunningSimulations() {
        List<WorldSimulation> running = simulationRepository.findAll().stream()
                .filter(sim -> sim.getStatus() == SimStatus.RUNNING)
                .filter(sim -> !taggedOnly || isAutoTagged(sim))
                .toList();
        if (running.isEmpty()) {
            return;
        }
        WorldSimulationAdvanceCommand command = WorldSimulationAdvanceCommand.singleWeek(
                WorldSimEventLogService.SOURCE_SCHEDULER);
        for (WorldSimulation sim : running) {
            try {
                // advance() writes the week's own log line, stamped SCHEDULER via the command.
                WorldSimulationAdvanceResult result = advancePort.advance(sim.getId(), command);
                log.info("Auto-advanced world sim {} to week {}", sim.getId(), result.toWeek());
            } catch (RuntimeException e) {
                // One stuck world must not stop the others' clocks — but it must not pass
                // for a quiet one either, so the jam is recorded where the weeks are.
                log.warn("Auto-advance failed for world sim {}: {}", sim.getId(), e.getMessage());
                eventLogService.recordSchedulerFailure(sim, e.getMessage());
            }
        }
    }

    private boolean isAutoTagged(WorldSimulation sim) {
        return sim.getName() != null
                && sim.getName().toLowerCase(java.util.Locale.ROOT).contains("[auto]");
    }
}

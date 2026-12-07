package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldOracleCommandPort;
import ai.elthoria.application.port.WorldOracleReadPort;
import ai.elthoria.contracts.simulation.WorldOracleChaosCommand;
import ai.elthoria.contracts.simulation.WorldOracleChaosState;
import ai.elthoria.contracts.simulation.WorldOracleFateCheckCommand;
import ai.elthoria.contracts.simulation.WorldOracleFateResult;
import ai.elthoria.contracts.simulation.WorldOracleSnapshot;
import ai.elthoria.contracts.simulation.WorldOracleTableInjectionCommand;
import ai.elthoria.contracts.simulation.WorldOracleTableResult;
import ai.elthoria.contracts.simulation.WorldOracleTableUpdateCommand;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.oracle.OracleTableInjectionRequest;
import ai.elthoria.worldsim.oracleprojection.WorldOracleProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class WorldOracleAdapter implements WorldOracleReadPort, WorldOracleCommandPort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldOracleSnapshot read(Long simulationId) {
        return WorldOracleProjector.snapshot(simulationService.oracleState(simulationId));
    }

    @Override
    public WorldOracleTableResult injectTable(
            Long simulationId,
            WorldOracleTableInjectionCommand command
    ) {
        WorldOracleTableInjectionCommand value = command == null
                ? new WorldOracleTableInjectionCommand(
                        null, null, null, null, null, null, null, null, null)
                : command;
        OracleTableInjectionRequest request = OracleTableInjectionRequest.builder()
                .source(value.source() == null ? "inline" : value.source())
                .name(value.name())
                .concept(value.concept())
                .magnitude(value.magnitude() == null ? 0.5 : value.magnitude())
                .weight(value.weight() == null ? 1.0 : value.weight())
                .applyTo(value.applyTo() == null ? "both" : value.applyTo())
                .domains(value.domains())
                .entries(value.entries().stream()
                        .map(entry -> new OracleTableInjectionRequest.Entry(
                                entry.value(), entry.weight() == null ? 1 : entry.weight()))
                        .toList())
                .build();
        return WorldOracleProjector.tableResult(
                simulationService.injectOracleTable(simulationId, request));
    }

    @Override
    public WorldOracleTableResult updateTable(
            Long simulationId,
            String tableId,
            WorldOracleTableUpdateCommand command
    ) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (command != null) {
            putIfPresent(body, "concept", command.concept());
            putIfPresent(body, "magnitude", command.magnitude());
            putIfPresent(body, "weight", command.weight());
            putIfPresent(body, "applyTo", command.applyTo());
            putIfPresent(body, "domains", command.domains());
        }
        return WorldOracleProjector.tableResult(
                simulationService.updateOracleTable(simulationId, tableId, body));
    }

    @Override
    public void removeTable(Long simulationId, String tableId) {
        simulationService.removeOracleTable(simulationId, tableId);
    }

    @Override
    public WorldOracleChaosState setChaos(Long simulationId, WorldOracleChaosCommand command) {
        WorldOracleChaosCommand value = command == null
                ? new WorldOracleChaosCommand(null, null, null)
                : command;
        return WorldOracleProjector.chaosState(simulationService.setOracleChaos(
                simulationId, value.level(), value.autoAdjust()));
    }

    @Override
    public WorldOracleFateResult fateCheck(
            Long simulationId,
            WorldOracleFateCheckCommand command
    ) {
        WorldOracleFateCheckCommand value = command == null
                ? new WorldOracleFateCheckCommand(null, null, null, null)
                : command;
        return WorldOracleProjector.fateResult(simulationService.fateCheck(
                simulationId,
                value.question(),
                value.odds() == null ? "50/50" : value.odds(),
                !Boolean.FALSE.equals(value.logAsCanon())));
    }

    private static void putIfPresent(Map<String, Object> target, String key, Object value) {
        if (value != null) {
            target.put(key, value);
        }
    }
}

package ai.elthoria.worldsim;

import ai.elthoria.worldsim.engine.content.NeutralOracleTables;
import ai.elthoria.worldsim.oracle.FateChart;
import ai.elthoria.roller.TableRoller;
import ai.elthoria.roller.TableRollerService;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.model.InboundWorldEvent;
import ai.elthoria.worldsim.model.TableOracleState;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.oracle.OracleTableInjectionRequest;
import ai.elthoria.worldsim.oracle.WorldOracleTablePolicy;
import ai.elthoria.worldsim.engine.systems.TableOracleSystem;
import ai.elthoria.repositories.WorldSimulationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Host coordinator for legacy/custom/inline oracle commands; legacy identifiers resolve only imported tables.
 *
 * <p>The policy owns deterministic table mutation and fate-result shaping; this adapter owns
 * simulation state loading and persistence. Canon fate events are handed back to the facade so
 * they continue through the existing live-event ingestion path.</p>
 */
@Service
@RequiredArgsConstructor
public class WorldSimulationOracleCoordinator {

    private final WorldSimulationRepository simulationRepository;
    private final WorldSimArtifactService artifactService;
    private final WorldSimLoreSync loreSync;
    private final TableRollerService tableRollerService;
    private final WorldOracleTablePolicy worldOracleTablePolicy;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public Map<String, Object> oracleState(Long simulationId) {
        WorldSimState state = readState(require(simulationId));
        TableOracleState oracle = TableOracleSystem.ensureOracle(state);
        return worldOracleTablePolicy.snapshot(simulationId, oracle);
    }

    @Transactional
    public Map<String, Object> injectOracleTable(Long simulationId, OracleTableInjectionRequest request) {
        if (request == null || request.getName() == null || request.getName().isBlank()) {
            throw new IllegalArgumentException("Table injection requires a table name.");
        }
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        TableOracleState oracle = TableOracleSystem.ensureOracle(state);
        String source = WorldOracleTablePolicy.normalizeSource(request.getSource());
        List<TableOracleState.InjectedTable.Entry> entries = resolveOracleEntries(source, request);
        TableOracleState.InjectedTable table = worldOracleTablePolicy.inject(oracle, request, entries);
        persistStateAndSyncLore(entity, state);
        return worldOracleTablePolicy.injectionResult(table, oracle);
    }

    @Transactional
    public Map<String, Object> updateOracleTable(Long simulationId, String tableId,
                                                   Map<String, Object> body) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        TableOracleState oracle = TableOracleSystem.ensureOracle(state);
        TableOracleState.InjectedTable table = worldOracleTablePolicy.update(oracle, tableId, body);
        persistStateAndSyncLore(entity, state);
        return worldOracleTablePolicy.updateResult(table);
    }

    @Transactional
    public void removeOracleTable(Long simulationId, String tableId) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        TableOracleState oracle = TableOracleSystem.ensureOracle(state);
        worldOracleTablePolicy.remove(oracle, tableId);
        persistStateAndSyncLore(entity, state);
    }

    @Transactional
    public Map<String, Object> setOracleChaos(Long simulationId, Integer level, Boolean autoAdjust) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        TableOracleState oracle = TableOracleSystem.ensureOracle(state);
        Map<String, Object> result = worldOracleTablePolicy.chaosResult(oracle, level, autoAdjust);
        persistStateAndSyncLore(entity, state);
        return result;
    }

    @Transactional
    public Map<String, Object> fateCheck(Long simulationId, String question, String odds,
                                          boolean logAsCanon,
                                          Consumer<InboundWorldEvent> canonEventSink) {
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("Fate check requires a question.");
        }
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        TableOracleState oracle = TableOracleSystem.ensureOracle(state);
        int chaos = WorldOracleTablePolicy.clampChaos(oracle.getChaosFactor());

        java.util.Random random = new java.util.Random();
        int roll = 1 + random.nextInt(100);
        FateChart.Result verdict = FateChart.resolve(odds, chaos, roll);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("question", question.trim());
        result.put("odds", verdict.odds().name());
        result.put("chaosFactor", chaos);
        result.put("roll", verdict.roll());
        result.put("yesTarget", verdict.yesTarget());
        result.put("answer", verdict.answer());
        result.put("exceptional", verdict.exceptional());
        result.put("randomEvent", verdict.randomEvent());

        StringBuilder canon = new StringBuilder("Oracle fate ruling: \"")
                .append(question.trim())
                .append("\" — ").append(verdict.answer().replace('_', ' '))
                .append(" (odds ")
                .append(verdict.odds().name().replace('_', ' ').toLowerCase(Locale.ROOT))
                .append(", chaos ").append(chaos)
                .append(", rolled ").append(verdict.roll())
                .append(" vs ").append(verdict.yesTarget()).append(')');

        if (verdict.randomEvent()) {
            String focus = NeutralOracleTables.pick("event_focus", random);
            String meaning = NeutralOracleTables.pick("action", random)
                    + " " + NeutralOracleTables.pick("subject", random);
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("focus", focus);
            detail.put("meaning", meaning);
            detail.putAll(worldOracleTablePolicy.rollInjectedFlavor(oracle, random));
            result.put("randomEventDetail", detail);
            canon.append(". A random event intrudes: ").append(focus)
                    .append(", ").append(meaning);
            if (detail.containsKey("entry")) {
                canon.append(" — \"").append(detail.get("entry")).append('"');
                if (detail.containsKey("table")) {
                    canon.append(" (").append(detail.get("table")).append(')');
                }
            }
        }
        canon.append('.');

        result.put("loggedAsCanon", logAsCanon);
        if (logAsCanon && canonEventSink != null) {
            double severity = Math.min(1.0, 0.2
                    + (verdict.exceptional() ? 0.15 : 0.0)
                    + (verdict.randomEvent() ? 0.25 : 0.0));
            canonEventSink.accept(InboundWorldEvent.builder()
                    .type(InboundWorldEvent.Type.CUSTOM_GM_EVENT)
                    .source(InboundWorldEvent.Source.API)
                    .description(canon.toString())
                    .severity(severity)
                    .build());
        }
        result.put("narration", canon.toString());
        return result;
    }

    private List<TableOracleState.InjectedTable.Entry> resolveOracleEntries(
            String source, OracleTableInjectionRequest request) {
        switch (source) {
            // Keep the historical source identifier as an integration alias, but resolve
            // only user-imported tables. No private catalog or bundled resource is required.
            case "mythic", "custom" -> {
                TableRoller table = tableRollerService.getTableByName(request.getName())
                        .orElseThrow(() -> new IllegalArgumentException(
                                "No custom table named: " + request.getName()));
                return table.getEntries().stream()
                        .filter(entry -> entry.getEntryValue() != null
                                && !entry.getEntryValue().isBlank())
                        .map(entry -> TableOracleState.InjectedTable.Entry.builder()
                                .value(entry.getEntryValue())
                                .weight(Math.max(1, entry.getWeight()))
                                .build())
                        .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
            }
            case "inline" -> {
                if (request.getEntries() == null) {
                    return new ArrayList<>();
                }
                return request.getEntries().stream()
                        .filter(entry -> entry != null && entry.getValue() != null
                                && !entry.getValue().isBlank())
                        .map(entry -> TableOracleState.InjectedTable.Entry.builder()
                                .value(entry.getValue())
                                .weight(Math.max(1, entry.getWeight()))
                                .build())
                        .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
            }
            default -> throw new IllegalArgumentException(
                    "Unknown table source: " + source + " (use custom, inline, or the legacy mythic alias)");
        }
    }

    private WorldSimulation require(Long simulationId) {
        return simulationRepository.findById(simulationId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown world simulation: " + simulationId));
    }

    private void persistStateAndSyncLore(WorldSimulation entity, WorldSimState state) {
        try {
            entity.setStateJson(objectMapper.writeValueAsString(state));
        } catch (Exception e) {
            throw new IllegalStateException("World sim serialization failed", e);
        }
        simulationRepository.save(entity);
        artifactService.persistSimulationState(entity, state);
        if (entity.isPrimary()) {
            loreSync.syncLore(entity, state);
        }
    }

    private WorldSimState readState(WorldSimulation entity) {
        if (entity.getStateJson() == null || entity.getStateJson().isBlank()) {
            throw new IllegalStateException("Corrupt state for simulation " + entity.getId());
        }
        try {
            return objectMapper.readValue(entity.getStateJson(), WorldSimState.class);
        } catch (Exception e) {
            throw new IllegalStateException("Corrupt state for simulation " + entity.getId(), e);
        }
    }
}

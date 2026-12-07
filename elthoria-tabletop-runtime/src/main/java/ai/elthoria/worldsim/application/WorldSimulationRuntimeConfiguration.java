package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldEventLogReadPort;
import ai.elthoria.application.port.WorldTravelCommandPort;
import ai.elthoria.application.port.WorldTravelStatusPort;
import ai.elthoria.repositories.HexCampaignMapRepository;
import ai.elthoria.services.HexCampaignMapService;
import ai.elthoria.worldsim.WorldSimCommandService;
import ai.elthoria.worldsim.WorldSimManualEditor;
import ai.elthoria.worldsim.WorldSimTravelManager;
import ai.elthoria.worldsim.engine.lore.LoreConstraintCompiler;
import ai.elthoria.worldsim.engine.lore.LoreConstraintValidator;
import ai.elthoria.worldsim.grounding.NarrationGroundingPolicy;
import ai.elthoria.worldsim.projection.WorldSimulationContextFormatter;
import ai.elthoria.worldsim.projection.WorldSimulationProjection;
import ai.elthoria.worldsim.lore.WorldLoreIntakePolicy;
import ai.elthoria.worldsim.lore.WorldLoreReconciliationPolicy;
import ai.elthoria.worldsim.oracle.WorldOracleTablePolicy;
import ai.elthoria.worldsim.runtime.WorldSimulationChronicleFormatter;
import ai.elthoria.worldsim.runtime.WorldSimulationStateRetentionPolicy;
import ai.elthoria.worldsim.runtime.port.WorldSimulationCommandQuestPort;
import ai.elthoria.worldsim.runtime.port.WorldSimulationCommandWorldPort;
import ai.elthoria.worldsim.runtime.port.WorldSimulationTravelMapPort;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Composes reusable world-simulation command, travel, and authoring policy with host-owned ports.
 */
@Configuration
public class WorldSimulationRuntimeConfiguration {

    @Bean
    public WorldSimManualEditor worldSimManualEditor() {
        return new WorldSimManualEditor();
    }

    @Bean
    public WorldLoreReconciliationPolicy worldLoreReconciliationPolicy(
            WorldSimManualEditor manualEditor) {
        return new WorldLoreReconciliationPolicy(
                new LoreConstraintValidator(), manualEditor);
    }

    @Bean
    public WorldLoreIntakePolicy worldLoreIntakePolicy(
            LoreConstraintCompiler compiler,
            LoreConstraintValidator validator,
            WorldSimManualEditor manualEditor,
            WorldLoreReconciliationPolicy reconciliationPolicy) {
        return new WorldLoreIntakePolicy(
                compiler, validator, manualEditor, reconciliationPolicy);
    }

    @Bean
    public NarrationGroundingPolicy narrationGroundingPolicy() {
        return new NarrationGroundingPolicy();
    }

    @Bean
    public WorldSimulationProjection worldSimulationProjection() {
        return new WorldSimulationProjection();
    }

    @Bean
    public WorldOracleTablePolicy worldOracleTablePolicy() {
        return new WorldOracleTablePolicy();
    }

    @Bean
    public WorldSimulationContextFormatter worldSimulationContextFormatter() {
        return new WorldSimulationContextFormatter();
    }

    @Bean
    public WorldSimulationChronicleFormatter worldSimulationChronicleFormatter() {
        return new WorldSimulationChronicleFormatter();
    }

    @Bean
    public WorldSimulationStateRetentionPolicy worldSimulationStateRetentionPolicy() {
        return new WorldSimulationStateRetentionPolicy();
    }

    @Bean
    public WorldSimCommandService worldSimCommandService(
            WorldSimulationCommandWorldPort worldPort,
            WorldSimulationCommandQuestPort questPort,
            WorldTravelStatusPort travelStatusPort,
            WorldTravelCommandPort travelCommandPort,
            WorldEventLogReadPort eventLogReadPort) {
        return new WorldSimCommandService(
                worldPort,
                travelStatusPort,
                travelCommandPort,
                questPort,
                eventLogReadPort);
    }

    @Bean
    public WorldSimulationTravelMapPort worldSimulationTravelMapPort(
            HexCampaignMapRepository mapRepository,
            HexCampaignMapService mapService,
            ObjectMapper objectMapper) {
        return new WorldSimulationTravelMapAdapter(mapRepository, mapService, objectMapper);
    }

    @Bean
    public WorldSimTravelManager worldSimTravelManager(WorldSimulationTravelMapPort mapPort) {
        return new WorldSimTravelManager(mapPort);
    }
}

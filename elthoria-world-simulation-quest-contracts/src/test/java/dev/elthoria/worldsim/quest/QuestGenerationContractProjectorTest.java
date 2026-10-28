package dev.elthoria.worldsim.quest;

import ai.elthoria.contracts.simulation.QuestHook;
import ai.elthoria.contracts.simulation.QuestMaterializationResult;
import ai.elthoria.worldsim.quest.QuestGenerationContractProjector;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class QuestGenerationContractProjectorTest {

    @Test
    void roundTripsEngineProposalThroughVersionedContract() {
        ai.elthoria.worldsim.dto.QuestHook legacy =
                ai.elthoria.worldsim.dto.QuestHook.builder()
                        .id("hook.4.goal.1")
                        .title("A Crown in Ash")
                        .summary("Find the missing envoy.")
                        .questType("investigate")
                        .urgency(0.8)
                        .risk(0.6)
                        .magnitude(0.9)
                        .giverAgentId("npc.1")
                        .giverName("Mara")
                        .targetAgentId("npc.2")
                        .targetName("Iven")
                        .regionId("region.1")
                        .regionName("Thornkeep")
                        .hexCoordinate("4,7")
                        .objectiveKind("npc")
                        .objectiveLabel("Iven")
                        .twist("The envoy chose to vanish.")
                        .twistSource("mythic meaning")
                        .lead("A torn seal points east.")
                        .leadSource("cryptic message")
                        .rewardHint("A royal favor")
                        .sourceKind("goal")
                        .sourceId("goal.2")
                        .expiresInWeeks(2)
                        .build();

        QuestHook contract = QuestGenerationContractProjector.toContract(legacy);
        ai.elthoria.worldsim.dto.QuestHook roundTrip =
                QuestGenerationContractProjector.toLegacy(contract);

        assertEquals(QuestHook.SCHEMA_VERSION, contract.schemaVersion());
        assertEquals("A Crown in Ash", contract.title());
        assertEquals(0.9, contract.magnitude());
        assertEquals("4,7", contract.hexCoordinate());
        assertEquals("goal.2", contract.sourceId());
        assertEquals(2, contract.expiresInWeeks());
        assertEquals("A Crown in Ash", roundTrip.getTitle());
        assertEquals("npc", roundTrip.getObjectiveKind());
        assertEquals("Iven", roundTrip.getTargetName());
    }

    @Test
    void normalizesMapResultAndHandlesEmptyInputs() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("threadId", "42");
        result.put("questKey", "quest.42");
        result.put("title", "A Crown in Ash");
        result.put("status", "ongoing");
        result.put("objectiveKind", "item");
        result.put("objectiveLabel", "The Ember Crown");
        result.put("objectiveHexCoordinate", "4,7");
        result.put("objectiveLoreObjectId", "lore.42");

        QuestMaterializationResult projected =
                QuestGenerationContractProjector.toMaterializationResult(result);

        assertEquals(QuestMaterializationResult.SCHEMA_VERSION, projected.schemaVersion());
        assertEquals(42L, projected.threadId());
        assertEquals("quest.42", projected.questKey());
        assertEquals("lore.42", projected.objectiveLoreObjectId());
        assertEquals(List.of(), QuestGenerationContractProjector.toContracts(null));
        assertNull(QuestGenerationContractProjector.toMaterializationResult(null));
    }
}

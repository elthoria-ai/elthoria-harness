package ai.elthoria.mobile;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ElthoriaMobileEngineTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    void fullMobileWorldBuildingSimulationGraphAndBotLifecycleWorksWithoutSpring(@TempDir Path tempDir) throws Exception {
        try (ElthoriaMobileEngine engine = new ElthoriaMobileEngine(tempDir)) {
            JsonNode info = call(engine, "harness.info", "{}");
            assertTrue(info.path("ok").asBoolean());
            assertEquals("elthoria-mobile-aot", info.path("data").path("product").asText());

            JsonNode created = call(engine, "world.create",
                    "{\"worldId\":\"amber-vale\",\"seed\":\"mobile-seed-1\"}");
            assertTrue(created.path("ok").asBoolean());

            JsonNode region = call(engine, "world.entity.add",
                    "{\"worldId\":\"amber-vale\",\"kind\":\"region\",\"name\":\"Northern Vale\"}");
            assertTrue(region.path("ok").asBoolean());
            String regionId = region.path("data").path("entityId").asText();

            JsonNode faction = call(engine, "world.entity.add",
                    "{\"worldId\":\"amber-vale\",\"kind\":\"faction\",\"name\":\"Iron Guild\",\"regionId\":\"" + regionId + "\"}");
            assertTrue(faction.path("ok").asBoolean());
            String factionId = faction.path("data").path("entityId").asText();

            JsonNode agent = call(engine, "world.entity.add",
                    "{\"worldId\":\"amber-vale\",\"kind\":\"agent\",\"name\":\"Duke Arven Voss\",\"role\":\"FACTION_HEAD\","
                            + "\"factionId\":\"" + factionId + "\",\"regionId\":\"" + regionId + "\"}");
            assertTrue(agent.path("ok").asBoolean());
            String agentId = agent.path("data").path("entityId").asText();

            // Advance 1 deterministic week without Spring
            JsonNode advanced = call(engine, "world.advance",
                    "{\"worldId\":\"amber-vale\",\"weeks\":1,\"exportKgraph\":true}");
            assertTrue(advanced.path("ok").asBoolean(), advanced.toString());
            assertEquals(1, advanced.path("data").path("currentWeek").asInt());
            assertTrue(Files.isRegularFile(tempDir.resolve("worlds/amber-vale-week-0.kgraph")));

            // World health diagnostics (Louvain + Brandes + native OwlRlReasoner + sensitivity)
            JsonNode health = call(engine, "world.health", "{\"worldId\":\"amber-vale\"}");
            assertTrue(health.path("ok").asBoolean(), health.toString());
            assertTrue(health.path("data").path("entityCount").asInt() >= 3);

            // Entity admission REUSE check
            JsonNode admission = call(engine, "world.entity.admission",
                    "{\"worldId\":\"amber-vale\",\"candidateName\":\"Duke Arven Voss\",\"entityKind\":\"agent\"}");
            assertTrue(admission.path("ok").asBoolean(), admission.toString());
            assertEquals("REUSE", admission.path("data").path("recommendedAction").asText());
            assertEquals(agentId, admission.path("data").path("matchedEntityId").asText());

            // Live GraphQueryEngine (structure + quantitative SCENARIO)
            JsonNode query = call(engine, "graph.query",
                    "{\"worldId\":\"amber-vale\",\"intent\":\"SCENARIO\",\"targetMetricLabel\":\"Realm stability index\","
                            + "\"interventions\":{\"Crown debt\":0.10}}");
            assertTrue(query.path("ok").asBoolean(), query.toString());
            assertEquals("SCENARIO", query.path("data").path("intent").asText());

            // Bot observation admission + conflict fusion + delta log commit
            JsonNode obs = call(engine, "bot.observe",
                    "{\"worldId\":\"amber-vale\",\"botId\":\"mobile-scout\",\"observerEntityId\":\"" + agentId + "\","
                            + "\"subjectName\":\"Duke Arven Voss\",\"subjectKind\":\"agent\","
                            + "\"claimSummary\":\"Caravan delayed at the north bridge\",\"truthScore\":0.8,"
                            + "\"sourceReliability\":0.9,\"commitToState\":true}");
            assertTrue(obs.path("ok").asBoolean(), obs.toString());
            assertEquals(agentId, obs.path("data").path("resolvedSubjectId").asText());
            assertTrue(obs.path("data").path("committed").asBoolean());

            // Bot action evaluation (epistemic gate + QE QBAF)
            JsonNode eval = call(engine, "bot.evaluate_action",
                    "{\"worldId\":\"amber-vale\",\"botId\":\"mobile-scout\",\"actorEntityId\":\"" + agentId + "\","
                            + "\"actionGene\":\"CoerceWitness\",\"actionLabel\":\"Coerce witness\"}");
            assertTrue(eval.path("ok").asBoolean(), eval.toString());
            assertEquals("BLOCKED_BY_EPISTEMIC_GAP", eval.path("data").path("verdict").asText());

            // Bot delta feed
            JsonNode delta = call(engine, "bot.delta",
                    "{\"worldId\":\"amber-vale\",\"sinceId\":0,\"observerEntityId\":\"" + agentId + "\"}");
            assertTrue(delta.path("ok").asBoolean(), delta.toString());
            assertTrue(delta.path("data").path("entryCount").asInt() >= 2);

            // Tactical QE QBAF combat recommendation
            JsonNode combat = call(engine, "combat.recommend",
                    "{\"candidates\":[{\"id\":\"strike\",\"label\":\"Power Strike\",\"expectedDamage\":0.8,\"successProbability\":0.75},"
                            + "{\"id\":\"guard\",\"label\":\"Defensive Stance\",\"expectedDamage\":0.1,\"allyProtection\":0.7,\"exposureRisk\":0.1}]}");
            assertTrue(combat.path("ok").asBoolean(), combat.toString());
            assertFalse(combat.path("data").path("selectedId").asText().isBlank());

            // On-device 5-ft square board calibration, pixel projection, combat speed check, and world-sim sync
            JsonNode board = call(engine, "board.create",
                    "{\"boardId\":\"tavern-1\",\"width\":8,\"height\":6,\"worldId\":\"amber-vale\","
                            + "\"subjects\":[{\"id\":\"pc-1\",\"kind\":\"CHARACTER\",\"name\":\"Duke Arven Voss\",\"x\":1,\"y\":1,\"speedFeet\":30}]}");
            assertTrue(board.path("ok").asBoolean(), board.toString());

            JsonNode cal = call(engine, "board.calibrate",
                    "{\"boardId\":\"tavern-1\",\"sourceKind\":\"MOBILE_PHONE\",\"feetPerCell\":5,"
                            + "\"corners\":[{\"x\":0,\"y\":0},{\"x\":800,\"y\":0},{\"x\":800,\"y\":600},{\"x\":0,\"y\":600}]}");
            assertTrue(cal.path("ok").asBoolean(), cal.toString());

            JsonNode mini = call(engine, "board.mini.register",
                    "{\"boardId\":\"tavern-1\",\"miniId\":\"mini-voss\",\"subjectId\":\"pc-1\",\"baseColor\":\"blue\","
                            + "\"baseTag\":\"V1\",\"worldSimEntityId\":\"" + agentId + "\"}");
            assertTrue(mini.path("ok").asBoolean(), mini.toString());

            // Pixel (450, 150) -> cell (4,1) -> 15 ft legal move
            JsonNode obsBoard = call(engine, "board.observe",
                    "{\"boardId\":\"tavern-1\",\"mode\":\"COMBAT\",\"replayFrameId\":\"mobile-f01\","
                            + "\"playerUtterance\":\"I advance 15 feet across the tavern\","
                            + "\"occupants\":[{\"pixelX\":450,\"pixelY\":150,\"baseTag\":\"V1\",\"confidence\":0.94}]}");
            assertTrue(obsBoard.path("ok").asBoolean(), obsBoard.toString());
            assertTrue(obsBoard.path("data").path("autoCommitEligible").asBoolean());
            assertEquals(15, obsBoard.path("data").path("deltas").get(0).path("distanceFeet").asInt());

            String proposalId = obsBoard.path("data").path("proposalId").asText();
            JsonNode commitBoard = call(engine, "board.commit",
                    "{\"boardId\":\"tavern-1\",\"proposalId\":\"" + proposalId + "\",\"syncWorldSim\":true}");
            assertTrue(commitBoard.path("ok").asBoolean(), commitBoard.toString());
            assertEquals(1, commitBoard.path("data").path("applied").size());
            assertEquals(1, commitBoard.path("data").path("worldSimObservationsCommitted").asInt());

            JsonNode boardLog = call(engine, "board.session_log", "{\"boardId\":\"tavern-1\"}");
            assertTrue(boardLog.path("ok").asBoolean(), boardLog.toString());
            assertEquals(1, boardLog.path("data").path("entries").size());

            // Canonical self-describing tool catalog + on-demand mcp_tool_search / mcp_tool_call
            JsonNode toolList = call(engine, "tools.list", "{}");
            assertTrue(toolList.path("ok").asBoolean(), toolList.toString());
            assertTrue(toolList.path("data").path("toolCount").asInt() >= 30);

            JsonNode search = call(engine, "mcp_tool_search", "{\"query\":\"oracle fate\"}");
            assertTrue(search.path("ok").asBoolean(), search.toString());
            assertEquals("oracle.fate_check", search.path("data").path("tools").get(0).path("name").asText());

            JsonNode fate = call(engine, "mcp_tool_call",
                    "{\"name\":\"oracle.fate_check\",\"arguments\":{\"question\":\"Are the gates guarded?\",\"likelihood\":\"LIKELY\",\"chaosFactor\":5,\"roll\":22}}");
            assertTrue(fate.path("ok").asBoolean(), fate.toString());
            assertEquals("YES", fate.path("data").path("answer").asText());
            assertTrue(fate.path("data").path("randomEvent").asBoolean());

            JsonNode dice = call(engine, "dice.roll", "{\"expression\":\"4d6kh3+2\",\"label\":\"Strength\",\"seed\":42}");
            assertTrue(dice.path("ok").asBoolean(), dice.toString());
            assertEquals(4, dice.path("data").path("rolls").size());
            assertEquals(3, dice.path("data").path("kept").size());
            assertTrue(dice.path("data").path("total").asInt() >= 5);
        }

        // Verify disk persistence survives engine restart (mobile isolate tear-down/re-init)
        try (ElthoriaMobileEngine reopened = new ElthoriaMobileEngine(tempDir)) {
            JsonNode overview = call(reopened, "world.overview", "{\"worldId\":\"amber-vale\"}");
            assertTrue(overview.path("ok").asBoolean(), overview.toString());
            assertEquals(1, overview.path("data").path("week").asInt());
        }
    }

    private static JsonNode call(ElthoriaMobileEngine engine, String method, String json) throws Exception {
        return MAPPER.readTree(engine.callJson(method, json));
    }
}

package ai.elthoria.ai;

import ai.elthoria.services.agent.ClaudeStreamParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiModuleTest {

    @Test
    void parsesAgentResultStreamsWithoutTheExecutableApplication() {
        ClaudeStreamParser parser = new ClaudeStreamParser();

        ClaudeStreamParser.ParseResult result = parser.parseLine(
                7L,
                "{\"type\":\"result\",\"is_error\":false,\"duration_ms\":125,\"total_cost_usd\":0.01,\"num_turns\":3}"
        );

        assertEquals("result", result.type());
        assertTrue(result.isResult());
        assertFalse(result.isError());
        assertEquals(125, result.durationMs());
        assertEquals(0.01, result.costUsd());
        assertEquals(3, result.numTurns());
    }
}

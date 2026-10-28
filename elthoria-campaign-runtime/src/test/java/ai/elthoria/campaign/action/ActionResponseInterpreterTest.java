package ai.elthoria.campaign.action;

import ai.elthoria.application.port.ActionParsingPort;
import ai.elthoria.application.port.NarrativeExtractionPort;
import ai.elthoria.contracts.chat.ChatActionDefinition;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionResponseInterpreterTest {

    private final ActionResponseInterpreter interpreter =
            new ActionResponseInterpreter(new ObjectMapper());

    @Test
    void implementsBothProviderNeutralResponsePorts() {
        assertTrue(interpreter instanceof ActionParsingPort);
        assertTrue(interpreter instanceof NarrativeExtractionPort);
    }

    @Test
    void parsesOrderedActionsAndFlagsApprovalWithoutPersistenceTypes() {
        String response = """
                The gate splinters.
                ```action
                {"type":"ROLL_DICE","dice":"1d20+4"}
                ```

                The guard staggers.
                ```action
                {"type":"UPDATE_HP","targetId":"guard-1","change":-7}
                ```
                """;

        List<ChatActionDefinition> actions = interpreter.parse(response);

        assertEquals(2, actions.size());
        assertEquals("ROLL_DICE", actions.get(0).actionType());
        assertEquals(0, actions.get(0).orderIndex());
        assertFalse(actions.get(0).requiresApproval());
        assertEquals("PENDING", actions.get(0).status());
        assertEquals("UPDATE_HP", actions.get(1).actionType());
        assertEquals(1, actions.get(1).orderIndex());
        assertTrue(actions.get(1).requiresApproval());
    }

    @Test
    void ignoresMalformedAndUnknownActionsWithoutCreatingOrderGaps() {
        String response = """
                ```action
                not-json
                ```
                ```action
                {"type":"VENDOR_SPECIFIC_ACTION"}
                ```
                ```action
                {"type":"SUGGEST_OPTIONS","options":["Left","Right"]}
                ```
                """;

        List<ChatActionDefinition> actions = interpreter.parse(response);

        assertEquals(1, actions.size());
        assertEquals("SUGGEST_OPTIONS", actions.get(0).actionType());
        assertEquals(0, actions.get(0).orderIndex());
    }

    @Test
    void removesActionBlocksFromNarrativeAndNormalizesWhitespace() {
        String response = """
                The gate splinters.


                ```action
                {"type":"ROLL_DICE","dice":"1d20"}
                ```


                The passage is open.
                """;

        assertEquals("The gate splinters.\n\nThe passage is open.",
                interpreter.extractNarrative(response));
        assertEquals("", interpreter.extractNarrative(null));
    }
}

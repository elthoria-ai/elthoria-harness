package ai.elthoria.campaign.action;

import ai.elthoria.contracts.chat.ChatActionDefinition;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionPayloadValidatorTest {

    private final ActionPayloadValidator validator =
            new ActionPayloadValidator(new ObjectMapper());

    @Test
    void validatesStructuredRequirementsForKnownActions() {
        assertTrue(validator.validate(
                "ROLL_DICE", "{\"type\":\"ROLL_DICE\",\"dice\":\"2d6+3\"}").isValid());

        ActionValidationResult missingCoordinates = validator.validate(
                "PLACE_ENTITY", "{\"type\":\"PLACE_ENTITY\",\"name\":\"Goblin\",\"x\":4}");

        assertFalse(missingCoordinates.isValid());
        assertTrue(missingCoordinates.error().contains("'y'"));
    }

    @Test
    void validatesTheReusableActionContractDirectly() {
        ChatActionDefinition action = new ChatActionDefinition(
                "UPDATE_GRID",
                "{\"type\":\"UPDATE_GRID\",\"cells\":[{\"x\":1,\"y\":2}]}",
                "PENDING",
                0,
                false);

        assertTrue(validator.validate(action).isValid());
    }

    @Test
    void rejectsInvalidJsonAndMissingPayloads() {
        assertFalse(validator.validate("UPDATE_HP", "{").isValid());
        assertFalse(validator.validate("UPDATE_HP", " ").isValid());
        assertFalse(validator.validate((ChatActionDefinition) null).isValid());
    }
}

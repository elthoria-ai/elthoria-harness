package ai.elthoria.application.port;

import ai.elthoria.contracts.chat.ChatActionDefinition;

import java.util.List;

/**
 * Application boundary for extracting structured actions from agent responses.
 */
public interface ActionParsingPort {

    List<ChatActionDefinition> parse(String response);
}

package ai.elthoria.application.port;

import ai.elthoria.contracts.chat.ChatActionState;

import java.util.List;

/**
 * Application boundary for persisted chat action state.
 */
public interface ChatActionStatePort {

    List<ChatActionState> pending(Long sessionId);

    List<ChatActionState> forMessage(Long messageId);

    ChatActionState skip(Long actionId);
}

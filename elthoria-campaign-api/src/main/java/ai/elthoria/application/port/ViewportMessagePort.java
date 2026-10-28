package ai.elthoria.application.port;

import ai.elthoria.contracts.chat.ViewportMessageResponse;

/**
 * Application boundary for efficient viewport-aware chat message reads.
 */
public interface ViewportMessagePort {

    ViewportMessageResponse getViewportMessages(Long sessionId, int viewportCapacity, int charOffset);

    int getTotalCharacterCount(Long sessionId);
}

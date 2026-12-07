package ai.elthoria.application.adapter;

import ai.elthoria.application.port.ViewportMessagePort;
import ai.elthoria.controllers.dto.ViewportMessageRequest;
import ai.elthoria.controllers.dto.ViewportMessageResponse.MessageChunk;
import ai.elthoria.services.agent.ViewportMessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Compatibility adapter that maps the cache-backed viewport service into the
 * provider-neutral chat read port.
 */
@Service
@RequiredArgsConstructor
public class ViewportMessageAdapter implements ViewportMessagePort {

    private final ViewportMessageService viewportService;

    @Override
    public ai.elthoria.contracts.chat.ViewportMessageResponse getViewportMessages(
            Long sessionId, int viewportCapacity, int charOffset) {
        ViewportMessageRequest request = new ViewportMessageRequest();
        request.setSessionId(sessionId);
        request.setViewportCapacity(viewportCapacity);
        request.setCharOffset(charOffset);
        return toContract(viewportService.getViewportMessages(request));
    }

    @Override
    public int getTotalCharacterCount(Long sessionId) {
        return viewportService.getTotalCharacterCount(sessionId);
    }

    static ai.elthoria.contracts.chat.ViewportMessageResponse toContract(
            ai.elthoria.controllers.dto.ViewportMessageResponse response) {
        if (response == null) {
            return new ai.elthoria.contracts.chat.ViewportMessageResponse(
                    List.of(), 0, 0, 0, false, false);
        }
        List<ai.elthoria.contracts.chat.ViewportMessageResponse.MessageChunk> chunks =
                response.getChunks() == null ? List.of() : response.getChunks().stream()
                .map(ViewportMessageAdapter::toContract)
                .toList();
        return new ai.elthoria.contracts.chat.ViewportMessageResponse(
                chunks,
                response.getCharsBeforeViewport(),
                response.getCharsAfterViewport(),
                response.getTotalMessages(),
                response.isHasMoreAbove(),
                response.isHasMoreBelow());
    }

    private static ai.elthoria.contracts.chat.ViewportMessageResponse.MessageChunk toContract(
            MessageChunk chunk) {
        return new ai.elthoria.contracts.chat.ViewportMessageResponse.MessageChunk(
                chunk.getMessageId(),
                chunk.getRole(),
                chunk.getContent(),
                chunk.getOffsetInMessage(),
                chunk.getMessageFullLength(),
                chunk.isMessageStart(),
                chunk.isMessageEnd(),
                chunk.getTimestamp(),
                chunk.getSequenceNumber());
    }
}

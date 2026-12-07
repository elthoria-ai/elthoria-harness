package ai.elthoria.mcp;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pushes MCP-driven state mutations to the frontend over STOMP (see WebSocketConfig,
 * broker prefix /topic, SockJS endpoint /ws). This is how the AI GM's map edits show
 * up live and how encounter proposal sets open the picker dialog. Failures never
 * propagate — a dead socket must not break the tool call that triggered it.
 */
@Slf4j
@Component
public class McpMutationNotifier {

    public static final String TOPIC_MCP_MUTATIONS = "/topic/mcp/mutations";
    public static final String TOPIC_HEX_PROPOSALS = "/topic/hex/proposals";
    public static final String TOPIC_HEX_MUTATIONS = "/topic/hex/mutations";

    @Autowired(required = false)
    private SimpMessagingTemplate messagingTemplate;

    /** Generic MCP mutation broadcast (type + freeform payload). */
    public void notifyMutation(String type, Object payload) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("type", type);
        event.put("payload", payload);
        event.put("timestamp", System.currentTimeMillis());
        send(TOPIC_MCP_MUTATIONS, event);
    }

    /**
     * Notify clients that hex encounter proposals are ready for selection — the
     * frontend opens the proposal picker dialog (HexProposalDialogComponent).
     *
     * @param proposalSetId  unique ID of the proposal set
     * @param summaries      list of proposal summary maps
     * @param hexX           hex x-coordinate
     * @param hexY           hex y-coordinate
     * @param campaignMapId  campaign map the hex belongs to (may be null)
     * @param terrainType    terrain type label (may be null)
     */
    public void notifyHexProposals(String proposalSetId, List<Map<String, Object>> summaries,
                                   int hexX, int hexY, Long campaignMapId, String terrainType) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("proposalSetId", proposalSetId);
        event.put("proposals", summaries);
        event.put("hexX", hexX);
        event.put("hexY", hexY);
        event.put("campaignMapId", campaignMapId);
        event.put("terrainType", terrainType);
        event.put("timestamp", System.currentTimeMillis());
        send(TOPIC_HEX_PROPOSALS, event);
    }

    /**
     * Notify clients of a hex map mutation event so map views refresh.
     *
     * @param eventType      event type identifier
     * @param campaignMapId  the affected campaign map ID (may be null)
     * @param hexX           hex x-coordinate (may be null for map-level events)
     * @param hexY           hex y-coordinate (may be null for map-level events)
     * @param relatedId      related entity ID (e.g. saved grid id), may be null
     * @param relatedKey     related string key/label, may be null
     * @param fullRefresh    whether the client should do a full data refresh
     */
    public void notifyHexMapMutation(String eventType, Long campaignMapId,
                                     Integer hexX, Integer hexY,
                                     Long relatedId, String relatedKey,
                                     boolean fullRefresh) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("eventType", eventType);
        event.put("campaignMapId", campaignMapId);
        event.put("hexX", hexX);
        event.put("hexY", hexY);
        event.put("relatedId", relatedId);
        event.put("relatedKey", relatedKey);
        event.put("fullRefresh", fullRefresh);
        event.put("timestamp", System.currentTimeMillis());
        send(TOPIC_HEX_MUTATIONS, event);
    }

    private void send(String topic, Map<String, Object> event) {
        if (messagingTemplate == null) {
            log.debug("STOMP messaging unavailable; dropping {} event", topic);
            return;
        }
        try {
            messagingTemplate.convertAndSend(topic, event);
        } catch (RuntimeException e) {
            log.warn("Failed to push {} event: {}", topic, e.getMessage());
        }
    }
}

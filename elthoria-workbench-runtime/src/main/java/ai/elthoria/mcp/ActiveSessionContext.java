package ai.elthoria.mcp;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Objects;

/** Holds the active web session context for MCP tool calls. */
@Component
public class ActiveSessionContext {

    public static class SessionState {
        public Long gameId;
        public Long campaignId;
        public Long characterId;
        public String sessionId;
        public String activeGridId;
        public Long activeCampaignMapId;
        public Integer hexX;
        public Integer hexY;
        public String hexTerrainType;
        public String hexClimate;
        public Integer hexDangerLevel;
        public String hexPoiType;
        public String hexPoiName;
        public String hexPoiDescription;
        public Long hexLinkedGridId;
        public Boolean hexExplored;
        public Integer hexExplorationProgress;
        public String hexControllingFaction;

        public Long getCampaignId() { return campaignId != null ? campaignId : gameId; }

        public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
        public void setActiveGridId(String activeGridId) { this.activeGridId = activeGridId; }
        public void setActiveCampaignMapId(Long activeCampaignMapId) { this.activeCampaignMapId = activeCampaignMapId; }
        public void setHexX(Integer hexX) { this.hexX = hexX; }
        public void setHexY(Integer hexY) { this.hexY = hexY; }
        public void setHexTerrainType(String hexTerrainType) { this.hexTerrainType = hexTerrainType; }
        public void setHexClimate(String hexClimate) { this.hexClimate = hexClimate; }
        public void setHexDangerLevel(Integer hexDangerLevel) { this.hexDangerLevel = hexDangerLevel; }
        public void setHexPoiType(String hexPoiType) { this.hexPoiType = hexPoiType; }
        public void setHexPoiName(String hexPoiName) { this.hexPoiName = hexPoiName; }
        public void setHexPoiDescription(String hexPoiDescription) { this.hexPoiDescription = hexPoiDescription; }
        public void setHexLinkedGridId(Long hexLinkedGridId) { this.hexLinkedGridId = hexLinkedGridId; }
        public void setHexExplored(Boolean hexExplored) { this.hexExplored = hexExplored; }
        public void setHexExplorationProgress(Integer hexExplorationProgress) { this.hexExplorationProgress = hexExplorationProgress; }
        public void setHexControllingFaction(String hexControllingFaction) { this.hexControllingFaction = hexControllingFaction; }

        public String getActiveGridId() { return activeGridId; }
        public Long getActiveCampaignMapId() { return activeCampaignMapId; }
        public Integer getHexX() { return hexX; }
        public Integer getHexY() { return hexY; }
        public String getHexTerrainType() { return hexTerrainType; }
        public String getHexClimate() { return hexClimate; }
        public Integer getHexDangerLevel() { return hexDangerLevel; }
        public String getHexPoiType() { return hexPoiType; }
        public String getHexPoiName() { return hexPoiName; }
        public String getHexPoiDescription() { return hexPoiDescription; }
        public Long getHexLinkedGridId() { return hexLinkedGridId; }
        public Boolean getHexExplored() { return hexExplored; }
        public Integer getHexExplorationProgress() { return hexExplorationProgress; }
        public String getHexControllingFaction() { return hexControllingFaction; }
    }

    private final ThreadLocal<SessionState> current = new ThreadLocal<>();

    private final boolean pinnedDefaultSupported;

    /**
     * Process-wide fallback used when the current thread has no per-request state —
     * e.g. external MCP clients that never pass through AgentChatController. Set via
     * the set_session_context MCP tool; per-request state always takes precedence.
     */
    private volatile SessionState defaultState;

    /** Direct construction is used by focused tests and models a per-client stdio server. */
    public ActiveSessionContext() {
        this("stdio");
    }

    @Autowired
    public ActiveSessionContext(@Value("${mcp.server.transport:sse}") String transport) {
        this.pinnedDefaultSupported = "stdio".equalsIgnoreCase(transport);
    }

    public SessionState get() {
        SessionState state = current.get();
        return state != null ? state : pinnedDefaultSupported ? defaultState : null;
    }

    public void set(SessionState state) {
        current.set(state);
    }

    public void clear() {
        current.remove();
    }

    public void setDefault(SessionState state) {
        if (state != null && !pinnedDefaultSupported) {
            throw new IllegalStateException(
                    "Pinned session context is available only on per-client stdio transport; "
                            + "shared transports must pass campaign_id explicitly");
        }
        this.defaultState = state;
    }

    public SessionState getDefault() {
        return pinnedDefaultSupported ? defaultState : null;
    }

    public boolean supportsPinnedDefault() {
        return pinnedDefaultSupported;
    }

    /** Resolve one immutable campaign selection for the duration of a tool invocation. */
    public Long resolveCampaignId(Long requestedCampaignId) {
        SessionState state = get();
        Long activeCampaignId = state == null ? null : state.getCampaignId();
        if (requestedCampaignId != null && activeCampaignId != null
                && !Objects.equals(requestedCampaignId, activeCampaignId)) {
            throw new IllegalArgumentException(
                    "campaign_id does not match the active session campaign");
        }
        return requestedCampaignId != null ? requestedCampaignId : activeCampaignId;
    }
}

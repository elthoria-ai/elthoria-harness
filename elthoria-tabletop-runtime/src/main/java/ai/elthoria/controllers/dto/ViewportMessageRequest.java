package ai.elthoria.controllers.dto;

import lombok.Data;

/**
 * Request for viewport-aware message loading.
 * Frontend sends viewport capacity, backend returns exactly what fits.
 */
@Data
public class ViewportMessageRequest {
    /**
     * Maximum characters that can fit in the viewport.
     * Calculated from: viewportHeight / avgLineHeight * avgCharsPerLine
     */
    private int viewportCapacity;

    /**
     * Offset from the end (0 = start from newest message).
     * Used for scrolling up to load older content.
     */
    private int charOffset;

    /**
     * Session ID to load messages from.
     */
    private Long sessionId;

    // Defaults
    public ViewportMessageRequest() {
        this.viewportCapacity = 5000; // ~50 lines of 100 chars
        this.charOffset = 0;
    }
}

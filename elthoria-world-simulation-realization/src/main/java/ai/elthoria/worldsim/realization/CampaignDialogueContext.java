package ai.elthoria.worldsim.realization;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Caller-supplied context for one dialogue realization request.
 * Specifies the speaker/listener pair, the QuipMove, and optional scene anchors.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CampaignDialogueContext {

    // ---- Required ----

    /** SimAgent id of the speaking character. */
    private String speakerId;

    /** SimAgent id of the listening character. */
    private String listenerId;

    /** PascalCase QuipMove name, e.g. "PartialReveal", "Accuse", "Probe". */
    private String move;

    // ---- Optional scene anchors ----

    /** CharacterSituation id to anchor causal frame (optional). */
    private String situationId;

    /** ObservableIncident id to anchor scene and publicness (optional). */
    private String incidentId;

    /** PressurePacket id for additional pressure context (optional). */
    private String pressureId;

    /** Rumor id for rumor-focused scenes, affects informationQuality (optional). */
    private String rumorId;

    // ---- Dialogue history ----

    /** Chronological prior dialogue lines: "SpeakerName: utterance". Truncated to last 8. */
    @Builder.Default
    private List<String> recentDialogue = new ArrayList<>();

    // ---- Fact overrides ----

    @Builder.Default
    private List<String> additionalRequiredFacts = new ArrayList<>();

    @Builder.Default
    private List<String> additionalForbiddenFacts = new ArrayList<>();

    // ---- Request identity ----

    /**
     * Scope slug used in requestId: "campaign.<scopeSlug>.<move-kebab>.<suffix>".
     * If null, derived from speaker location (lowercase, spaces→hyphens, max 20 chars).
     */
    private String scopeSlug;

    /** Optional explicit requestId suffix. When absent, the adapter derives a stable hash. */
    private String requestSuffix;

    // ---- Output controls ----

    /** Maximum sentences the generator should produce. */
    @Builder.Default
    private int maxSentences = 2;

    /** Style hints merged into constraints.style (sorted). */
    @Builder.Default
    private List<String> styleHints = new ArrayList<>();
}

package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight sim-side projection of a campaign Thread/quest, synced from DB before each
 * engine advance. Stored in WorldSimState.quests (LinkedHashMap keyed "quest.{threadId}").
 * Quest node IDs are DB-derived so the entire map is MASKED from the deterministic
 * state hash in WeekResultBuilder.hashState.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class QuestNode {

    /** "quest.{threadId}" */
    private String id;

    private Long threadId;

    private String name;

    /** Thread.status (e.g. ongoing, resolved). */
    private String status;

    /** Thread.description cached in sim state for deterministic story matching. */
    private String description;

    /** Agent id of the primary quest target (name-resolved from thread description). */
    private String targetAgentId;

    /** Agent id of the quest giver (name-resolved). */
    private String giverAgentId;

    /** Settlement id of the primary quest location. */
    private String locationSettlementId;

    /** Hex "x,y" where the quest objective physically manifests on the campaign map. */
    private String objectiveHexCoordinate;

    /** npc | item | place — what kind of thing the party is after. */
    private String objectiveKind;

    /** Player-facing name of the objective (NPC name, item name, place name). */
    private String objectiveLabel;

    /** SimLoreObject id when the objective is a physical item placed into the world. */
    private String objectiveLoreObjectId;

    @Builder.Default
    private double storyPressure = 0.0;

    @Builder.Default
    private double rumorPressure = 0.0;

    @Builder.Default
    private double informationPressure = 0.0;

    @Builder.Default
    private int lastStoryWeek = -1;

    private String currentStoryBeat;

    @Builder.Default
    private List<String> linkedRumorIds = new ArrayList<>();

    @Builder.Default
    private List<String> linkedInformationIds = new ArrayList<>();

    @Builder.Default
    private List<QuestStorySignal> storySignals = new ArrayList<>();
}

package ai.elthoria.worldsim.realization;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Jackson-serializable DTO matching the fantasy-dialogue-v1 contract exactly.
 * Field order is enforced via @JsonPropertyOrder on each class.
 * Map fields are backed by LinkedHashMap/TreeMap to preserve insertion/sort order.
 */
@JsonPropertyOrder({
    "schemaVersion", "requestId", "domain", "speaker", "listener",
    "relationship", "scene", "causalFrame", "magnitudes",
    "requiredFacts", "forbiddenFacts", "semanticTags", "recentDialogue", "constraints"
})
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DialogueRealizationRequest {

    public String schemaVersion = "fantasy-dialogue-v1";
    public String requestId;
    public String domain;
    public CharacterProfileDto speaker;
    public CharacterProfileDto listener;
    public Map<String, String> relationship = new LinkedHashMap<>();
    public SceneContextDto scene;
    public CausalFrameDto causalFrame;
    public Map<String, String> magnitudes = new LinkedHashMap<>();
    public List<String> requiredFacts = new ArrayList<>();
    public List<String> forbiddenFacts = new ArrayList<>();
    public List<String> semanticTags = new ArrayList<>();
    public List<String> recentDialogue = new ArrayList<>();
    public Map<String, Object> constraints = new LinkedHashMap<>();

    // -----------------------------------------------------------------------
    // Inner DTOs
    // -----------------------------------------------------------------------

    @JsonPropertyOrder({"id", "name", "role", "faction", "location", "traits", "goals", "continuity"})
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CharacterProfileDto {
        public String id;
        public String name;
        public String role;
        public String faction;       // omitted when null
        public String location;
        public List<String> traits = new ArrayList<>();
        public List<String> goals = new ArrayList<>();
        public List<String> continuity = new ArrayList<>();
    }

    @JsonPropertyOrder({"location", "time", "weather", "publicness", "terrain", "nearbyEntities"})
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SceneContextDto {
        public String location;
        public String time;
        public String weather;
        public String publicness;
        public List<String> terrain = new ArrayList<>();
        public List<String> nearbyEntities = new ArrayList<>();
    }

    @JsonPropertyOrder({
        "topic", "pressure", "situation", "move", "intensity", "objective",
        "informationQuality", "sourceTags", "sourceIds"
    })
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CausalFrameDto {
        public String topic;
        public String pressure;
        public String situation;
        public String move;
        public String intensity;
        public String objective;
        public String informationQuality;
        public List<String> sourceTags = new ArrayList<>();
        public List<String> sourceIds = new ArrayList<>();
    }
}

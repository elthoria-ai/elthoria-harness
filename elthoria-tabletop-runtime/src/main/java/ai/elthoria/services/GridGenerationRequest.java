package ai.elthoria.services;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import ai.elthoria.grid.quest.Quest;
import ai.elthoria.grid.story.StoryContext;
import lombok.Data;

/**
 * Request object for grid generation
 */
@Data
public class GridGenerationRequest {
    private int width;
    private int height;
    private String type;
    private long seed;
    private String algorithm;
    private Map<String, Object> parameters;
    
    // Quest configuration
    private String questMode = "none";  // "none", "generate", "custom"
    private int numQuests = 3;  // Used when questMode = "generate"
    private List<Quest> customQuests;  // Used when questMode = "custom"
    
    // Story configuration
    private String storyMode = "none";  // "none", "generate", "custom"
    private int numStoryElements = 5;  // Used when storyMode = "generate"
    private String storyTheme = "classic_dungeon";  // Used when storyMode = "generate"
    private StoryContext customStoryContext;  // Used when storyMode = "custom"
    
    // Default constructor
    public GridGenerationRequest() {
        parameters = new HashMap<>();
    }
    
    // Constructor with fields
    public GridGenerationRequest(int width, int height, String type, long seed, String algorithm, Map<String, Object> parameters) {
        this.width = width;
        this.height = height;
        this.type = type;
        this.seed = seed;
        this.algorithm = algorithm;
        this.parameters = parameters != null ? parameters : new HashMap<>();
    }
    
}

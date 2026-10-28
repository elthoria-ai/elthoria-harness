package ai.elthoria.grid.generation;

import ai.elthoria.grid.builders.DifficultyBuilder;
import ai.elthoria.grid.builders.LayoutBuilder;
import ai.elthoria.grid.builders.QuestBuilder;
import ai.elthoria.grid.builders.StoryBuilder;
import ai.elthoria.grid.model.Grid;
import ai.elthoria.grid.analysis.DungeonFlow;
import ai.elthoria.grid.story.StoryContext;
import ai.elthoria.grid.builders.*;

import java.util.*;

/**
 * Shared context for all generation components.
 * Provides a central place for components to share data and coordinate.
 */
public class GenerationContext {
    private Grid grid;
    private StoryContext storyContext;
    private DungeonFlow dungeonFlow;
    private Map<String, RoomAssignment> roomAssignments;
    private Map<String, Object> parameters;
    private Map<String, Object> metadata;
    
    // Builders for each subsystem
    private LayoutBuilder layoutBuilder;
    private DifficultyBuilder difficultyBuilder;
    private StoryBuilder storyBuilder;
    private QuestBuilder questBuilder;
    
    // Generation state
    private Random random;
    private Set<String> completedComponents;
    private List<String> generationLog;
    
    public GenerationContext(Map<String, Object> parameters) {
        this.parameters = new HashMap<>(parameters);
        this.metadata = new HashMap<>();
        
        // Initialize with theme from parameters or default
        String theme = (String) parameters.getOrDefault("theme", "dungeon");
        this.storyContext = new StoryContext(theme);
        
        this.roomAssignments = new HashMap<>();
        this.completedComponents = new HashSet<>();
        this.generationLog = new ArrayList<>();
        
        // Initialize random with seed if provided
        Object seedParam = parameters.get("seed");
        long seed = seedParam != null ? Long.parseLong(seedParam.toString()) : System.currentTimeMillis();
        this.random = new Random(seed);
        
        // Initialize builders
        this.layoutBuilder = new LayoutBuilder();
        this.difficultyBuilder = new DifficultyBuilder();
        this.storyBuilder = new StoryBuilder(grid.getId());
        this.questBuilder = new QuestBuilder(grid.getId());
    }
    
    // Fluent interface for setting major components
    
    public GenerationContext withGrid(Grid grid) {
        this.grid = grid;
        return this;
    }
    
    public GenerationContext withDungeonFlow(DungeonFlow flow) {
        this.dungeonFlow = flow;
        return this;
    }
    
    public GenerationContext withRoomAssignments(Map<String, RoomAssignment> assignments) {
        this.roomAssignments.clear();
        this.roomAssignments.putAll(assignments);
        return this;
    }
    
    public GenerationContext withStoryContext(StoryContext storyContext) {
        this.storyContext = storyContext;
        return this;
    }
    
    // Component tracking
    
    public void markComponentComplete(String componentName) {
        completedComponents.add(componentName);
        log("Completed component: " + componentName);
    }
    
    public boolean isComponentComplete(String componentName) {
        return completedComponents.contains(componentName);
    }
    
    public Set<String> getCompletedComponents() {
        return new HashSet<>(completedComponents);
    }
    
    // Logging
    
    public void log(String message) {
        String timestamp = new Date().toString();
        generationLog.add(timestamp + " - " + message);
    }
    
    public List<String> getGenerationLog() {
        return new ArrayList<>(generationLog);
    }
    
    // Parameter access
    
    public Object getParameter(String key) {
        return parameters.get(key);
    }
    
    public <T> T getParameter(String key, T defaultValue) {
        Object value = parameters.get(key);
        if (value == null) return defaultValue;
        try {
            return (T) value;
        } catch (ClassCastException e) {
            return defaultValue;
        }
    }
    
    public void setParameter(String key, Object value) {
        parameters.put(key, value);
    }
    
    // Metadata access
    
    public Object getMetadata(String key) {
        return metadata.get(key);
    }
    
    public void setMetadata(String key, Object value) {
        metadata.put(key, value);
    }
    
    public Map<String, Object> getAllMetadata() {
        return new HashMap<>(metadata);
    }
    
    // Common parameter helpers
    
    public int getWidth() {
        return Integer.parseInt(parameters.getOrDefault("width", "50").toString());
    }
    
    public int getHeight() {
        return Integer.parseInt(parameters.getOrDefault("height", "50").toString());
    }
    
    public int getPartyLevel() {
        return Integer.parseInt(parameters.getOrDefault("partyLevel", "1").toString());
    }
    
    public String getDifficulty() {
        return parameters.getOrDefault("difficulty", "normal").toString();
    }
    
    public String getTheme() {
        return parameters.getOrDefault("theme", "dungeon").toString();
    }
    
    public boolean isDebugMode() {
        return Boolean.parseBoolean(parameters.getOrDefault("debug", "false").toString());
    }
    
    // Getters and setters
    
    public Grid getGrid() {
        return grid;
    }
    
    public void setGrid(Grid grid) {
        this.grid = grid;
    }
    
    public StoryContext getStoryContext() {
        return storyContext;
    }
    
    public void setStoryContext(StoryContext storyContext) {
        this.storyContext = storyContext;
    }
    
    public DungeonFlow getDungeonFlow() {
        return dungeonFlow;
    }
    
    public void setDungeonFlow(DungeonFlow dungeonFlow) {
        this.dungeonFlow = dungeonFlow;
    }
    
    public Map<String, RoomAssignment> getRoomAssignments() {
        return new HashMap<>(roomAssignments);
    }
    
    public RoomAssignment getRoomAssignment(String roomId) {
        return roomAssignments.get(roomId);
    }
    
    public void setRoomAssignment(String roomId, RoomAssignment assignment) {
        roomAssignments.put(roomId, assignment);
    }
    
    public Random getRandom() {
        return random;
    }
    
    public LayoutBuilder getLayoutBuilder() {
        return layoutBuilder;
    }
    
    public DifficultyBuilder getDifficultyBuilder() {
        return difficultyBuilder;
    }
    
    public StoryBuilder getStoryBuilder() {
        return storyBuilder;
    }
    
    public QuestBuilder getQuestBuilder() {
        return questBuilder;
    }
    
    /**
     * Creates a summary of the generation context for debugging
     */
    public Map<String, Object> getSummary() {
        Map<String, Object> summary = new HashMap<>();
        summary.put("parameters", parameters);
        summary.put("completedComponents", completedComponents);
        summary.put("roomCount", grid != null ? grid.getRooms().size() : 0);
        summary.put("hasFlow", dungeonFlow != null);
        summary.put("hasStory", storyContext != null);
        summary.put("assignedRooms", roomAssignments.size());
        summary.put("metadata", metadata);
        return summary;
    }
}

package ai.elthoria.grid.generation;

import ai.elthoria.grid.model.*;
import ai.elthoria.grid.story.StoryContext;
import ai.elthoria.grid.story.StoryElement;
import ai.elthoria.grid.model.*;
import ai.elthoria.grid.story.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Component that places story elements in the dungeon.
 */
public class StoryElementComponent extends ComponentDrivenGenerator.GenerationComponent {
    
    @Override
    public String getName() {
        return "Story Elements";
    }
    
    @Override
    public String getDescription() {
        return "Places story elements and narrative content";
    }
    
    @Override
    public boolean canExecute(GenerationContext context) {
        return context.getGrid() != null && 
               context.getStoryContext() != null &&
               !context.getRoomAssignments().isEmpty();
    }

    @Override
    public void execute(GenerationContext context) {
        Grid grid = context.getGrid();
        StoryContext storyContext = context.getStoryContext();
        Map<String, RoomAssignment> assignments = context.getRoomAssignments();
        
        // Place story elements based on type
        placeLocationElements(grid, storyContext, assignments, context);
        placeActorElements(grid, storyContext, assignments, context);
        placeObjectElements(grid, storyContext, assignments, context);
        placeEnvironmentalElements(grid, storyContext, assignments, context);
        
        // Place narrative beats
        placeNarrativeBeats(grid, storyContext, assignments, context);
        
        // Create story connections
        createStoryConnections(grid, storyContext, context);
        
        context.log("Placed " + storyContext.getStoryElements().size() + " story elements");
    }
    
    /**
     * Places location-based story elements
     */
    private void placeLocationElements(Grid grid, StoryContext storyContext,
                                       Map<String, RoomAssignment> assignments,
                                       GenerationContext context) {
        List<StoryElement> locations = storyContext.getElementsByType(StoryElement.ElementType.LOCATION);
        
        for (StoryElement location : locations) {
            // Find appropriate room based on tags and properties
            Room targetRoom = findBestRoomForElement(location, assignments, grid, context);
            
            if (targetRoom != null) {
                // Mark room with story significance
                targetRoom.addProperty("story_location", location.getId());
                targetRoom.addProperty("story_name", location.getName());
                
                // Add environmental description
                String description = location.getDescription();
                if (description != null && !description.isEmpty()) {
                    targetRoom.setDescription(description);
                }
                
                // Apply location effects
                location.applyEffects(storyContext);
                
                context.log("Placed story location '" + location.getName() + "' in room " + targetRoom.getId());
            }
        }
    }
    
    /**
     * Places actor story elements (NPCs, special monsters)
     */
    private void placeActorElements(Grid grid, StoryContext storyContext,
                                    Map<String, RoomAssignment> assignments,
                                    GenerationContext context) {
        List<StoryElement> actors = storyContext.getElementsByType(StoryElement.ElementType.ACTOR);
        
        for (StoryElement actor : actors) {
            Room targetRoom = findBestRoomForElement(actor, assignments, grid, context);
            
            if (targetRoom != null) {
                // Find valid position in room
                List<Position> validPositions = targetRoom.getPositions().stream()
                    .filter(pos -> isValidActorPosition(grid, pos))
                    .collect(Collectors.toList());
                
                if (!validPositions.isEmpty()) {
                    Position actorPos = validPositions.get(
                        context.getRandom().nextInt(validPositions.size())
                    );
                    
                    // Create entity for actor
                    Entity actorEntity = createActorEntity(actor, context);
                    grid.addEntity(actorPos, actorEntity);
                    
                    // Mark as story NPC if applicable
                    if (actor.hasTag("npc") || actor.hasTag("friendly")) {
                        actorEntity.addProperty("story_npc", "true");
                        actorEntity.addProperty("hostile", "false");
                    }
                    
                    context.log("Placed story actor '" + actor.getName() + "' at " + actorPos);
                }
            }
        }
    }
    
    /**
     * Places object story elements (artifacts, quest items)
     */
    private void placeObjectElements(Grid grid, StoryContext storyContext,
                                     Map<String, RoomAssignment> assignments,
                                     GenerationContext context) {
        List<StoryElement> objects = storyContext.getElementsByType(StoryElement.ElementType.OBJECT);
        
        for (StoryElement object : objects) {
            Room targetRoom = findBestRoomForElement(object, assignments, grid, context);
            
            if (targetRoom != null) {
                // Check if it should be in a container or standalone
                if (object.hasTag("artifact") || object.hasTag("quest_item")) {
                    placeInContainer(grid, targetRoom, object, context);
                } else {
                    placeAsInteractiveObject(grid, targetRoom, object, context);
                }
            }
        }
    }
    
    /**
     * Places environmental story elements
     */
    private void placeEnvironmentalElements(Grid grid, StoryContext storyContext,
                                            Map<String, RoomAssignment> assignments,
                                            GenerationContext context) {
        List<StoryElement> environmental = storyContext.getElementsByType(
            StoryElement.ElementType.ENVIRONMENTAL
        );
        
        for (StoryElement element : environmental) {
            // Environmental elements can span multiple rooms
            List<Room> affectedRooms = findRoomsForEnvironmental(element, assignments, grid, context);
            
            for (Room room : affectedRooms) {
                // Add environmental properties
                for (Map.Entry<String, String> prop : element.getProperties().entrySet()) {
                    if (prop.getKey().startsWith("env_")) {
                        room.addProperty(prop.getKey(), prop.getValue());
                    }
                }
                
                // Place visual markers if needed
                if (element.hasTag("visual_marker")) {
                    placeEnvironmentalMarkers(grid, room, element, context);
                }
            }
        }
    }
    
    /**
     * Places narrative beats throughout the dungeon
     */
    private void placeNarrativeBeats(Grid grid, StoryContext storyContext,
                                     Map<String, RoomAssignment> assignments,
                                     GenerationContext context) {
        List<String> narrativeBeats = storyContext.getNarrativeBeats();
        if (narrativeBeats.isEmpty()) return;
        
        // Distribute beats along critical path
        List<String> criticalPath = context.getDungeonFlow().getCriticalPath();
        if (criticalPath.isEmpty()) return;
        
        // Calculate beat positions
        int beatsToPlace = Math.min(narrativeBeats.size(), criticalPath.size() / 2);
        double spacing = (double) criticalPath.size() / (beatsToPlace + 1);
        
        for (int i = 0; i < beatsToPlace; i++) {
            int roomIndex = (int) ((i + 1) * spacing);
            if (roomIndex < criticalPath.size()) {
                String roomId = criticalPath.get(roomIndex);
                Room room = grid.getRooms().get(roomId);
                
                if (room != null) {
                    room.addProperty("narrative_beat", narrativeBeats.get(i));
                    room.addProperty("narrative_index", String.valueOf(i));
                    
                    // Place a lore object to deliver the narrative
                    placeLoreObject(grid, room, narrativeBeats.get(i), context);
                }
            }
        }
    }
    
    /**
     * Creates connections between story elements
     */
    private void createStoryConnections(Grid grid, StoryContext storyContext,
                                        GenerationContext context) {
        // Connect related story elements
        for (StoryElement element : storyContext.getStoryElements().values()) {
            // Check requirements
            for (String requirement : element.getRequirements()) {
                if (requirement.startsWith("near:")) {
                    String targetId = requirement.substring(5);
                    ensureProximity(grid, element, targetId, context);
                }
            }
        }
    }
    
    // Helper methods
    
    private Room findBestRoomForElement(StoryElement element, 
                                        Map<String, RoomAssignment> assignments,
                                        Grid grid,
                                        GenerationContext context) {
        // Priority: matching tags > matching purpose > progress-based
        List<Room> candidates = new ArrayList<>();
        
        // First pass: exact tag matches
        for (Map.Entry<String, RoomAssignment> entry : assignments.entrySet()) {
            Room room = grid.getRooms().get(entry.getKey());
            if (room != null && hasMatchingTags(element, entry.getValue())) {
                candidates.add(room);
            }
        }
        
        // Second pass: purpose matches
        if (candidates.isEmpty()) {
            String preferredPurpose = element.getProperties().get("preferred_purpose");
            if (preferredPurpose != null) {
                for (Map.Entry<String, RoomAssignment> entry : assignments.entrySet()) {
                    if (entry.getValue().getPurpose().name().equalsIgnoreCase(preferredPurpose)) {
                        Room room = grid.getRooms().get(entry.getKey());
                        if (room != null) {
                            candidates.add(room);
                        }
                    }
                }
            }
        }
        
        // Third pass: progress-based
        if (candidates.isEmpty()) {
            double targetProgress = element.hasTag("late_game") ? 0.8 : 
                                   element.hasTag("early_game") ? 0.2 : 0.5;
            
            candidates = assignments.entrySet().stream()
                .filter(e -> Math.abs(e.getValue().getProgress() - targetProgress) < 0.3)
                .map(e -> grid.getRooms().get(e.getKey()))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        }
        
        // Select from candidates
        if (!candidates.isEmpty()) {
            return candidates.get(context.getRandom().nextInt(candidates.size()));
        }
        
        return null;
    }
    
    private boolean hasMatchingTags(StoryElement element, RoomAssignment assignment) {
        Set<String> roomTags = assignment.getTags();
        for (String elementTag : element.getTags()) {
            if (roomTags.contains(elementTag)) {
                return true;
            }
        }
        return false;
    }
    
    private boolean isValidActorPosition(Grid grid, Position pos) {
        return !grid.getEntities().containsKey(pos) &&
               !grid.getTraps().containsKey(pos) &&
               !grid.getPuzzles().containsKey(pos) &&
               !pos.equals(grid.getEntrancePosition()) &&
               !pos.equals(grid.getExitPosition());
    }
    
    private Entity createActorEntity(StoryElement actor, GenerationContext context) {
        String entityType = actor.getProperties().getOrDefault("entity_type", "npc");
        String id = "story_" + actor.getId();
        
        Entity entity = new Entity(id, entityType, actor.getName());
        
        // Store description in properties since Entity doesn't have setDescription
        entity.addProperty("description", actor.getDescription());
        
        // Copy properties
        for (Map.Entry<String, String> prop : actor.getProperties().entrySet()) {
            entity.addProperty(prop.getKey(), prop.getValue());
        }
        
        // Add story marker
        entity.addProperty("story_element", actor.getId());
        
        return entity;
    }
    
    private void placeInContainer(Grid grid, Room room, StoryElement object,
                                  GenerationContext context) {
        // Find or create container
        Map<Position, LootContainer> roomLoot = grid.getLoot().entrySet().stream()
            .filter(e -> room.getPositions().contains(e.getKey()))
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        
        LootContainer targetContainer = null;
        Position containerPos = null;
        
        if (!roomLoot.isEmpty()) {
            // Use existing container
            Map.Entry<Position, LootContainer> entry = roomLoot.entrySet().iterator().next();
            targetContainer = entry.getValue();
            containerPos = entry.getKey();
        } else {
            // Create new container
            List<Position> validPositions = room.getPositions().stream()
                .filter(pos -> !grid.getLoot().containsKey(pos))
                .filter(pos -> !grid.getEntities().containsKey(pos))
                .collect(Collectors.toList());
            
            if (!validPositions.isEmpty()) {
                containerPos = validPositions.get(context.getRandom().nextInt(validPositions.size()));
                targetContainer = new LootContainer("story_container_" + object.getId(), "ornate_chest");
                grid.addLoot(containerPos, targetContainer);
            }
        }
        
        if (targetContainer != null) {
            targetContainer.addItem(object.getName());
            targetContainer.addProperty("contains_story_item", object.getId());
            context.log("Placed story object '" + object.getName() + "' in container at " + containerPos);
        }
    }
    
    private void placeAsInteractiveObject(Grid grid, Room room, StoryElement object,
                                          GenerationContext context) {
        List<Position> validPositions = room.getPositions().stream()
            .filter(pos -> !grid.getObjects().containsKey(pos))
            .filter(pos -> isValidActorPosition(grid, pos))
            .collect(Collectors.toList());
        
        if (!validPositions.isEmpty()) {
            Position objPos = validPositions.get(context.getRandom().nextInt(validPositions.size()));
            
            InteractiveObject interactive = new InteractiveObject(
                "story_obj_" + object.getId(),
                object.getProperties().getOrDefault("object_type", "mysterious_object"),
                object.getDescription()
            );
            
            // Copy properties
            for (Map.Entry<String, String> prop : object.getProperties().entrySet()) {
                interactive.addProperty(prop.getKey(), prop.getValue());
            }
            
            interactive.addProperty("story_element", object.getId());
            grid.addObject(objPos, interactive);
            
            context.log("Placed story object '" + object.getName() + "' at " + objPos);
        }
    }
    
    private List<Room> findRoomsForEnvironmental(StoryElement element,
                                                  Map<String, RoomAssignment> assignments,
                                                  Grid grid,
                                                  GenerationContext context) {
        String scope = element.getProperties().getOrDefault("scope", "single");
        
        if ("all".equals(scope)) {
            return new ArrayList<>(grid.getRooms().values());
        } else if ("critical_path".equals(scope)) {
            return context.getDungeonFlow().getCriticalPath().stream()
                .map(id -> grid.getRooms().get(id))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        } else {
            // Single room
            Room target = findBestRoomForElement(element, assignments, grid, context);
            return target != null ? Collections.singletonList(target) : Collections.emptyList();
        }
    }
    
    private void placeEnvironmentalMarkers(Grid grid, Room room, StoryElement element,
                                           GenerationContext context) {
        String markerType = element.getProperties().getOrDefault("marker_type", "rune");
        int markerCount = Integer.parseInt(element.getProperties().getOrDefault("marker_count", "3"));
        
        List<Position> validPositions = room.getPositions().stream()
            .filter(pos -> isValidMarkerPosition(grid, pos))
            .collect(Collectors.toList());
        
        Collections.shuffle(validPositions, context.getRandom());
        
        for (int i = 0; i < markerCount && i < validPositions.size(); i++) {
            Position pos = validPositions.get(i);
            
            InteractiveObject marker = new InteractiveObject(
                "marker_" + element.getId() + "_" + i,
                markerType,
                "A mystical " + markerType
            );
            
            marker.addProperty("story_element", element.getId());
            marker.addProperty("marker_index", String.valueOf(i));
            grid.addObject(pos, marker);
        }
    }
    
    private void placeLoreObject(Grid grid, Room room, String narrativeBeat,
                                 GenerationContext context) {
        List<Position> validPositions = room.getPositions().stream()
            .filter(pos -> !grid.getObjects().containsKey(pos))
            .filter(pos -> isValidActorPosition(grid, pos))
            .collect(Collectors.toList());
        
        if (!validPositions.isEmpty()) {
            Position lorePos = validPositions.get(context.getRandom().nextInt(validPositions.size()));
            
            InteractiveObject loreObject = new InteractiveObject(
                "lore_" + UUID.randomUUID().toString().substring(0, 8),
                "ancient_inscription",
                narrativeBeat
            );
            
            loreObject.addProperty("readable", "true");
            loreObject.addProperty("lore_text", narrativeBeat);
            grid.addObject(lorePos, loreObject);
        }
    }
    
    private void ensureProximity(Grid grid, StoryElement element, String targetId,
                                 GenerationContext context) {
        // This would ensure two story elements are placed in nearby rooms
        // Implementation would depend on room connectivity graph
        context.log("Ensuring proximity between " + element.getId() + " and " + targetId);
    }
    
    private boolean isValidMarkerPosition(Grid grid, Position pos) {
        // Markers can overlap with some things but not others
        return !grid.getEntities().containsKey(pos) &&
               !grid.getTraps().containsKey(pos);
    }
    
    @Override
    public int getPriority() {
        return 60;
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{"Room Assignment"};
    }
}

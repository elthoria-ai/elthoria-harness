package ai.elthoria.grid.generation;

import java.util.*;

// Add missing import
import ai.elthoria.grid.model.Room;

/**
 * Component that assigns purposes to rooms based on flow analysis.
 */
public class RoomAssignmentComponent extends ComponentDrivenGenerator.GenerationComponent {
    
    @Override
    public String getName() {
        return "Room Assignment";
    }
    
    @Override
    public String getDescription() {
        return "Assigns purposes and difficulty to rooms";
    }
    
    @Override
    public boolean canExecute(GenerationContext context) {
        return context.getGrid() != null && 
               context.getDungeonFlow() != null &&
               !context.getGrid().getRooms().isEmpty();
    }
    
    @Override
    public void execute(GenerationContext context) {
        RoomPurposeAssigner assigner = new RoomPurposeAssigner();
        Map<String, RoomAssignment> assignments = new HashMap<>();
        
        for (Room room : context.getGrid().getRooms().values()) {
            RoomAssignment assignment = new RoomAssignment();
            assignment.setRoomId(room.getId());
            
            // Determine purpose
            RoomPurpose purpose = assigner.determinePurpose(
                room, 
                context.getDungeonFlow(), 
                context
            );
            assignment.setPurpose(purpose);
            
            // Calculate difficulty
            double progress = context.getDungeonFlow().getRoomProgress(room);
            double targetCR = context.getDifficultyBuilder().calculateTargetCR(
                room,
                progress,
                context.getPartyLevel(),
                context.getDifficulty()
            );
            
            assignment.setTargetCR(targetCR);
            assignment.setProgress(progress);
            
            // Check if critical path
            if (context.getDungeonFlow().isOnCriticalPath(room.getId())) {
                assignment.setCriticalPath(true);
            }
            
            assignments.put(room.getId(), assignment);
        }
        
        // Balance room purposes
        assigner.balanceRoomPurposes(assignments, context);
        
        context.withRoomAssignments(assignments);
        
        context.log("Assigned purposes to " + assignments.size() + " rooms");
    }
    
    @Override
    public boolean validate(GenerationContext context) {
        return !context.getRoomAssignments().isEmpty();
    }
    
    @Override
    public int getPriority() {
        return 30; // After flow analysis
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{"Flow Analysis"};
    }
}

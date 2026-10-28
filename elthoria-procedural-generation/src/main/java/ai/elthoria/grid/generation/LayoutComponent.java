package ai.elthoria.grid.generation;

import ai.elthoria.grid.builders.LayoutBuilder;

/**
 * Layout generation component for the component-driven generator.
 */
public class LayoutComponent extends ComponentDrivenGenerator.GenerationComponent {
    
    @Override
    public String getName() {
        return "Layout Generation";
    }
    
    @Override
    public String getDescription() {
        return "Generates the basic room and corridor layout";
    }
    
    @Override
    public boolean canExecute(GenerationContext context) {
        return context.getGrid() != null;
    }
    
    @Override
    public void execute(GenerationContext context) {
        LayoutBuilder builder = context.getLayoutBuilder();
        
        // Configure builder from parameters
        Object minRoomSize = context.getParameter("minRoomSize");
        Object maxRoomSize = context.getParameter("maxRoomSize");
        Object maxRooms = context.getParameter("maxRooms");
        
        if (minRoomSize != null && maxRoomSize != null) {
            builder.withRoomSizeRange(
                Integer.parseInt(minRoomSize.toString()),
                Integer.parseInt(maxRoomSize.toString())
            );
        }
        
        if (maxRooms != null) {
            builder.withMaxRooms(Integer.parseInt(maxRooms.toString()));
        }
        
        // Generate layout
        builder.generateLayout(context);
    }
    
    @Override
    public boolean validate(GenerationContext context) {
        // Check that rooms were created
        return context.getGrid() != null && 
               !context.getGrid().getRooms().isEmpty() &&
               context.getGrid().getEntrancePosition() != null;
    }
    
    @Override
    public int getPriority() {
        return 10; // Very early
    }
    
    @Override
    public boolean isRequired() {
        return true; // Layout is required
    }
}

package ai.elthoria.grid.generation;

import ai.elthoria.grid.IGridGenerator;
import ai.elthoria.grid.model.Grid;

import java.util.*;

/**
 * Flexible, component-driven dungeon generator that allows dynamic composition
 * of generation components without rigid phases.
 */
public class ComponentDrivenGenerator implements IGridGenerator {
    
    private final int width;
    private final int height;
    private final long seed;
    private final Map<String, Object> parameters;
    
    private final List<GenerationComponent> components;
    private final Map<String, GenerationComponent> componentMap;
    private final GenerationContext context;
    
    /**
     * Creates a new component-driven generator
     */
    public ComponentDrivenGenerator(int width, int height, long seed, Map<String, Object> parameters) {
        this.width = width;
        this.height = height;
        this.seed = seed;
        this.parameters = new HashMap<>(parameters);
        
        // Add dimensions to parameters
        this.parameters.put("width", width);
        this.parameters.put("height", height);
        this.parameters.put("seed", seed);
        
        this.components = new ArrayList<>();
        this.componentMap = new HashMap<>();
        this.context = new GenerationContext(this.parameters);
        
        // Register default components
        registerDefaultComponents();
    }
    
    /**
     * Registers a generation component
     */
    public void registerComponent(GenerationComponent component) {
        components.add(component);
        componentMap.put(component.getName(), component);
        context.log("Registered component: " + component.getName());
    }
    
    /**
     * Removes a component by name
     */
    public void removeComponent(String componentName) {
        components.removeIf(c -> c.getName().equals(componentName));
        componentMap.remove(componentName);
        context.log("Removed component: " + componentName);
    }
    
    /**
     * Replaces a component with another
     */
    public void replaceComponent(String oldComponentName, GenerationComponent newComponent) {
        removeComponent(oldComponentName);
        registerComponent(newComponent);
    }
    
    /**
     * Main generation method
     */
    @Override
    public Grid generate() {
        context.log("Starting component-driven generation");
        context.log("Parameters: " + parameters);
        
        // Initialize grid
        Grid grid = new Grid(width, height);
        context.withGrid(grid);
        
        // Sort components by priority and dependencies
        List<GenerationComponent> sortedComponents = sortComponents();
        
        // Execute components
        for (GenerationComponent component : sortedComponents) {
            executeComponent(component);
        }
        
        // Final validation
        validateGeneration();
        
        // Log summary
        logGenerationSummary();
        
        return context.getGrid();
    }
    
    /**
     * Executes a single component
     */
    private void executeComponent(GenerationComponent component) {
        String componentName = component.getName();
        
        // Check if already executed
        if (context.isComponentComplete(componentName)) {
            context.log("Skipping already completed component: " + componentName);
            return;
        }
        
        // Check dependencies
        if (!areDependenciesMet(component)) {
            context.log("Skipping component due to unmet dependencies: " + componentName);
            return;
        }
        
        // Check if component can execute
        if (!component.canExecute(context)) {
            context.log("Component cannot execute in current context: " + componentName);
            return;
        }
        
        try {
            context.log("Executing component: " + componentName);
            long startTime = System.currentTimeMillis();
            
            // Execute the component
            component.execute(context);
            
            // Validate component results
            if (component.validate(context)) {
                context.markComponentComplete(componentName);
                long duration = System.currentTimeMillis() - startTime;
                context.log("Component completed successfully in " + duration + "ms: " + componentName);
            } else {
                context.log("Component validation failed: " + componentName);
                handleComponentFailure(component);
            }
            
        } catch (Exception e) {
            context.log("Component execution failed with error: " + componentName + " - " + e.getMessage());
            handleComponentError(component, e);
        }
    }
    
    /**
     * Sorts components based on priority and dependencies
     */
    private List<GenerationComponent> sortComponents() {
        // First sort by priority
        List<GenerationComponent> sorted = new ArrayList<>(components);
        sorted.sort(Comparator.comparingInt(GenerationComponent::getPriority));
        
        // Then ensure dependencies are respected
        List<GenerationComponent> result = new ArrayList<>();
        Set<String> added = new HashSet<>();
        
        while (result.size() < sorted.size()) {
            boolean progress = false;
            
            for (GenerationComponent component : sorted) {
                if (added.contains(component.getName())) {
                    continue;
                }
                
                // Check if all dependencies are in result
                boolean dependenciesMet = Arrays.stream(component.getDependencies())
                        .allMatch(added::contains);
                
                if (dependenciesMet) {
                    result.add(component);
                    added.add(component.getName());
                    progress = true;
                }
            }
            
            if (!progress) {
                // Circular dependency or missing dependency
                context.log("WARNING: Could not resolve dependencies for some components");
                // Add remaining components without dependency check
                for (GenerationComponent component : sorted) {
                    if (!added.contains(component.getName())) {
                        result.add(component);
                        context.log("Adding component with unresolved dependencies: " + component.getName());
                    }
                }
                break;
            }
        }
        
        return result;
    }
    
    /**
     * Checks if component dependencies are met
     */
    private boolean areDependenciesMet(GenerationComponent component) {
        return Arrays.stream(component.getDependencies())
                .allMatch(dep -> context.isComponentComplete(dep) || !componentMap.containsKey(dep));
    }
    
    /**
     * Handles component execution failure
     */
    private void handleComponentFailure(GenerationComponent component) {
        if (component.isRequired()) {
            throw new RuntimeException("Required component failed: " + component.getName());
        } else {
            context.log("Optional component failed, continuing: " + component.getName());
        }
    }
    
    /**
     * Handles component execution error
     */
    private void handleComponentError(GenerationComponent component, Exception error) {
        if (component.isRequired()) {
            throw new RuntimeException("Required component error: " + component.getName(), error);
        } else {
            context.log("Optional component error, continuing: " + component.getName() + " - " + error.getMessage());
        }
    }
    
    /**
     * Validates the final generation result
     */
    private void validateGeneration() {
        Grid grid = context.getGrid();
        
        // Basic validation
        if (grid.getRooms().isEmpty()) {
            context.log("WARNING: No rooms generated!");
        }
        
        if (grid.getEntrancePosition() == null) {
            context.log("WARNING: No entrance position set!");
        }
        
        if (grid.getExitPosition() == null) {
            context.log("WARNING: No exit position set!");
        }
        
        // Run any registered validators
        for (GenerationComponent component : components) {
            if (component instanceof ValidationComponent) {
                component.validate(context);
            }
        }
    }
    
    /**
     * Logs generation summary
     */
    private void logGenerationSummary() {
        Map<String, Object> summary = context.getSummary();
        context.log("Generation complete. Summary: " + summary);
        
        if (context.isDebugMode()) {
            System.out.println("\n=== Generation Log ===");
            context.getGenerationLog().forEach(System.out::println);
            System.out.println("=== End Log ===\n");
        }
    }
    
    /**
     * Registers default generation components
     */
    private void registerDefaultComponents() {
        // Layout component (highest priority)
        registerComponent(new LayoutComponent());
        
        // Flow analysis
        registerComponent(new FlowAnalysisComponent());
        
        // Room assignment
        registerComponent(new RoomAssignmentComponent());
        
        // Content placement components
        registerComponent(new DifficultyPlacementComponent());
        registerComponent(new TreasurePlacementComponent());
        registerComponent(new StoryElementComponent());
        
        // Final touches
        registerComponent(new ConnectivityValidationComponent());
        registerComponent(new BalancingComponent());
    }
    
    /**
     * Abstract base class for generation components
     */
    public static abstract class GenerationComponent implements GenerationPhase {
        
        @Override
        public boolean canExecute(GenerationContext context) {
            return true; // Default: always can execute
        }
        
        @Override
        public boolean validate(GenerationContext context) {
            return true; // Default: always valid
        }
        
        @Override
        public int getPriority() {
            return 100; // Default priority
        }
        
        @Override
        public boolean isRequired() {
            return false; // Default: optional
        }
        
        @Override
        public String[] getDependencies() {
            return new String[0]; // Default: no dependencies
        }
    }
    
    /**
     * Marker interface for validation components
     */
    public interface ValidationComponent {
        // Marker interface
    }
}

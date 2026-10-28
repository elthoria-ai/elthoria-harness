package ai.elthoria.grid.generation;

/**
 * Interface for generation phases or components.
 * Each component handles a specific aspect of dungeon generation.
 */
public interface GenerationPhase {
    
    /**
     * Gets the name of this generation phase
     */
    String getName();
    
    /**
     * Gets a description of what this phase does
     */
    String getDescription();
    
    /**
     * Checks if this phase can execute given the current context
     */
    boolean canExecute(GenerationContext context);
    
    /**
     * Executes this generation phase
     */
    void execute(GenerationContext context);
    
    /**
     * Validates the results of this phase
     */
    boolean validate(GenerationContext context);
    
    /**
     * Gets the priority of this phase (lower numbers execute first)
     */
    default int getPriority() {
        return 100;
    }
    
    /**
     * Checks if this phase is required (cannot be skipped)
     */
    default boolean isRequired() {
        return false;
    }
    
    /**
     * Gets dependencies - phase names that must complete before this one
     */
    default String[] getDependencies() {
        return new String[0];
    }
}

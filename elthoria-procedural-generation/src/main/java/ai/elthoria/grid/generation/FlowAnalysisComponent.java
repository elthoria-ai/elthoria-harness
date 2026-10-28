package ai.elthoria.grid.generation;

import ai.elthoria.grid.analysis.DungeonFlowAnalyzer;
import ai.elthoria.grid.analysis.DungeonFlow;

/**
 * Flow analysis component that analyzes dungeon topology.
 */
public class FlowAnalysisComponent extends ComponentDrivenGenerator.GenerationComponent {
    
    @Override
    public String getName() {
        return "Flow Analysis";
    }
    
    @Override
    public String getDescription() {
        return "Analyzes dungeon topology and connectivity";
    }
    
    @Override
    public boolean canExecute(GenerationContext context) {
        return context.getGrid() != null && 
               !context.getGrid().getRooms().isEmpty();
    }
    
    @Override
    public void execute(GenerationContext context) {
        DungeonFlowAnalyzer analyzer = new DungeonFlowAnalyzer();
        DungeonFlow flow = analyzer.analyzeFlow(context.getGrid());
        
        context.withDungeonFlow(flow);
        
        // Store analysis metadata
        context.setMetadata("critical_path_length", flow.getCriticalPath().size());
        context.setMetadata("dead_end_count", flow.getDeadEnds().size());
        context.setMetadata("hub_count", flow.getHubs().size());
        
        // Log analysis results
        context.log("Flow analysis complete:");
        context.log("  - Critical path length: " + flow.getCriticalPath().size());
        context.log("  - Dead ends: " + flow.getDeadEnds().size());
        context.log("  - Hubs: " + flow.getHubs().size());
    }
    
    @Override
    public boolean validate(GenerationContext context) {
        return context.getDungeonFlow() != null;
    }
    
    @Override
    public int getPriority() {
        return 20; // After layout
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{"Layout Generation"};
    }
}

package ai.elthoria.util;

import org.springframework.stereotype.Component;

/**
 * Utility for manipulating ANTLR format strings
 */
@Component
public class ANTLRManipulator {
    
    /**
     * Add stat block to ENTITY_STATS section of ANTLR
     */
    public String addStatBlockToANTLR(String antlr, String statBlockLines) {
        if (antlr.contains("## ENTITY_STATS")) {
            int statsIdx = antlr.indexOf("## ENTITY_STATS");
            int nextSectionIdx = antlr.indexOf("##", statsIdx + 15);
            if (nextSectionIdx == -1) nextSectionIdx = antlr.length();
            
            String before = antlr.substring(0, nextSectionIdx);
            String after = antlr.substring(nextSectionIdx);
            if (!before.endsWith("\n")) before += "\n";
            
            return before + statBlockLines + "\n" + after;
        } else {
            if (antlr.contains("## ENTITIES")) {
                return antlr.replace("## ENTITIES", 
                    "## ENTITY_STATS\n" + statBlockLines + "\n## ENTITIES");
            } else {
                return antlr + "\n## ENTITY_STATS\n" + statBlockLines + "\n";
            }
        }
    }
    
    /**
     * Add entity placement to ENTITIES section
     */
    public String addEntityPlacementToANTLR(String antlr, String entityId, 
                                            int x, int y, String statBlockId, String displayName) {
        String entityLine = String.format("%s: %d,%d type=\"%s\"", entityId, x, y, displayName);
        
        if (antlr.contains("## ENTITIES")) {
            int entitiesIdx = antlr.indexOf("## ENTITIES");
            int nextSectionIdx = antlr.indexOf("##", entitiesIdx + 12);
            if (nextSectionIdx == -1) nextSectionIdx = antlr.length();
            
            String before = antlr.substring(0, nextSectionIdx);
            String after = antlr.substring(nextSectionIdx);
            if (!before.endsWith("\n")) before += "\n";
            
            return before + entityLine + "\n" + after;
        } else {
            return antlr + "\n## ENTITIES\n" + entityLine + "\n";
        }
    }
    
    /**
     * Update a cell in the GRID section
     */
    public String updateGridCell(String antlr, int x, int y, char symbol) {
        int gridIdx = antlr.indexOf("## GRID");
        if (gridIdx == -1) return antlr;
        
        int nextSectionIdx = antlr.indexOf("##", gridIdx + 7);
        if (nextSectionIdx == -1) nextSectionIdx = antlr.length();
        
        String gridSection = antlr.substring(gridIdx, nextSectionIdx);
        String[] lines = gridSection.split("\n");
        
        int currentY = 0;
        StringBuilder newGridSection = new StringBuilder();
        
        for (String line : lines) {
            if (line.startsWith("##") || line.contains("Entrance:") || line.contains("Exit:")) {
                newGridSection.append(line).append("\n");
                continue;
            }
            
            if (line.trim().isEmpty()) {
                newGridSection.append(line).append("\n");
                continue;
            }
            
            // This is a grid line
            if (currentY == y && x < line.length()) {
                char[] chars = line.toCharArray();
                chars[x] = symbol;
                newGridSection.append(new String(chars)).append("\n");
            } else {
                newGridSection.append(line).append("\n");
            }
            currentY++;
        }
        
        return antlr.substring(0, gridIdx) + newGridSection.toString() + antlr.substring(nextSectionIdx);
    }
    
    /**
     * Extract stat block ID from ANTLR stat block lines
     */
    public String extractStatBlockId(String statBlockLines) {
        if (statBlockLines == null || statBlockLines.isEmpty()) {
            return null;
        }
        
        String firstLine = statBlockLines.split("\n")[0];
        int colonIdx = firstLine.indexOf(':');
        if (colonIdx > 0) {
            return firstLine.substring(0, colonIdx).trim();
        }
        
        return null;
    }
    
    /**
     * Extract entity name from ANTLR stat block lines
     */
    public String extractEntityName(String statBlockLines) {
        if (statBlockLines == null || statBlockLines.isEmpty()) {
            return null;
        }
        
        String firstLine = statBlockLines.split("\n")[0];
        int start = firstLine.indexOf('"');
        int end = firstLine.indexOf('"', start + 1);
        
        if (start >= 0 && end > start) {
            return firstLine.substring(start + 1, end);
        }
        
        return null;
    }
    
    /**
     * Remove stat block from ENTITY_STATS section
     */
    public String removeStatBlockFromANTLR(String antlr, String statBlockId) {
        if (!antlr.contains("## ENTITY_STATS")) {
            return antlr;
        }
        
        int statsIdx = antlr.indexOf("## ENTITY_STATS");
        int nextSectionIdx = antlr.indexOf("##", statsIdx + 15);
        if (nextSectionIdx == -1) nextSectionIdx = antlr.length();
        
        String statsSection = antlr.substring(statsIdx, nextSectionIdx);
        String[] lines = statsSection.split("\n");
        StringBuilder newStatsSection = new StringBuilder("## ENTITY_STATS\n");
        
        boolean inTargetBlock = false;
        for (String line : lines) {
            if (line.trim().startsWith(statBlockId + ":")) {
                inTargetBlock = true;
                continue;
            }
            
            if (inTargetBlock && line.trim().startsWith("  ")) {
                continue; // Skip indented lines of the stat block
            }
            
            if (inTargetBlock && !line.trim().isEmpty() && !line.trim().startsWith("  ")) {
                inTargetBlock = false;
            }
            
            if (!inTargetBlock && !line.equals("## ENTITY_STATS")) {
                newStatsSection.append(line).append("\n");
            }
        }
        
        return antlr.substring(0, statsIdx) + newStatsSection.toString() + antlr.substring(nextSectionIdx);
    }
    
    /**
     * Remove entity placement from ENTITIES section
     */
    public String removeEntityPlacementFromANTLR(String antlr, String entityId) {
        if (!antlr.contains("## ENTITIES")) {
            return antlr;
        }
        
        int entitiesIdx = antlr.indexOf("## ENTITIES");
        int nextSectionIdx = antlr.indexOf("##", entitiesIdx + 12);
        if (nextSectionIdx == -1) nextSectionIdx = antlr.length();
        
        String entitiesSection = antlr.substring(entitiesIdx, nextSectionIdx);
        String[] lines = entitiesSection.split("\n");
        StringBuilder newEntitiesSection = new StringBuilder("## ENTITIES\n");
        
        for (String line : lines) {
            if (!line.trim().startsWith(entityId + ":") && !line.equals("## ENTITIES")) {
                newEntitiesSection.append(line).append("\n");
            }
        }
        
        return antlr.substring(0, entitiesIdx) + newEntitiesSection.toString() + antlr.substring(nextSectionIdx);
    }
    
    /**
     * Remove marker from MARKERS section
     */
    public String removeMarkerFromANTLR(String antlr, String markerId) {
        if (!antlr.contains("## MARKERS")) {
            return antlr;
        }
        
        int markersIdx = antlr.indexOf("## MARKERS");
        int nextSectionIdx = antlr.indexOf("##", markersIdx + 11);
        if (nextSectionIdx == -1) nextSectionIdx = antlr.length();
        
        String markersSection = antlr.substring(markersIdx, nextSectionIdx);
        String[] lines = markersSection.split("\n");
        StringBuilder newMarkersSection = new StringBuilder("## MARKERS\n");
        
        for (String line : lines) {
            if (!line.trim().startsWith(markerId + ":") && !line.equals("## MARKERS")) {
                newMarkersSection.append(line).append("\n");
            }
        }
        
        return antlr.substring(0, markersIdx) + newMarkersSection.toString() + antlr.substring(nextSectionIdx);
    }
}

package ai.elthoria.util;

import ai.elthoria.models.npc.*;
import ai.elthoria.models.npc.*;

import java.util.*;

/**
 * Utility for converting between stat block formats
 */
public class StatBlockFormatter {
    
    /**
     * Format NPC to Pathfinder text format
     */
    public String npcToPathfinderText(NPC npc) {
        StringBuilder sb = new StringBuilder();
        
        // Header
        sb.append(npc.getName());
        if (npc.getType() != null && !npc.getType().isEmpty()) {
            sb.append(" (").append(npc.getType()).append(")");
        }
        sb.append("\n");
        sb.append(npc.getName()).append(" CR ").append(npc.getChallengeRating()).append("\n");
        sb.append("XP ").append(npc.getXp()).append("\n");
        
        // Type line
        if (npc.getType() != null) {
            sb.append(npc.getType()).append(" ").append(npc.getChallengeRating()).append("\n");
        }
        
        // Alignment, Size, Creature Type
        sb.append(npc.getAlignment() != null ? npc.getAlignment().toUpperCase() : "N").append(" ");
        sb.append(npc.getSize() != null ? npc.getSize() : "Medium").append(" ");
        sb.append(npc.getCreatureType() != null ? npc.getCreatureType() : "humanoid");
        sb.append("\n");
        
        // Init and Senses
        sb.append("Init ").append(npc.getInitiativeModifier() != null ? npc.getInitiativeModifier() : "+0");
        sb.append("; Senses Perception ");
        if (npc.getStatistics() != null && npc.getStatistics().getSkills() != null 
            && npc.getStatistics().getSkills().containsKey("Perception")) {
            sb.append(formatModifier(npc.getStatistics().getSkills().get("Perception")));
        } else {
            sb.append("+0");
        }
        sb.append("\n");
        
        // DEFENSE
        sb.append("DEFENSE\n");
        if (npc.getDefense() != null) {
            Defense def = npc.getDefense();
            sb.append("AC ").append(def.getAc());
            sb.append(", touch ").append(def.getTouchAc());
            sb.append(", flat-footed ").append(def.getFlatFootedAc());
            sb.append("\n");
            
            sb.append("hp ").append(def.getHp()).append("\n");
            
            sb.append("Fort ").append(formatModifier(def.getFortitudeSave()));
            sb.append(", Ref ").append(formatModifier(def.getReflexSave()));
            sb.append(", Will ").append(formatModifier(def.getWillSave()));
            sb.append("\n");
        }
        
        // OFFENSE
        sb.append("OFFENSE\n");
        if (npc.getOffense() != null) {
            Offense off = npc.getOffense();
            sb.append("Speed ").append(off.getSpeed()).append(" ft.\n");
            
            // Melee attacks
            if (off.getMeleeAttacks() != null && !off.getMeleeAttacks().isEmpty()) {
                sb.append("Melee ");
                sb.append(formatAttacks(off.getMeleeAttacks()));
                sb.append("\n");
            }
            
            // Ranged attacks
            if (off.getRangedAttacks() != null && !off.getRangedAttacks().isEmpty()) {
                sb.append("Ranged ");
                sb.append(formatAttacks(off.getRangedAttacks()));
                sb.append("\n");
            }
            
            // Special attacks
            if (off.getSpecialAttacks() != null && !off.getSpecialAttacks().isEmpty()) {
                sb.append("Special Attacks ");
                sb.append(String.join(", ", off.getSpecialAttacks()));
                sb.append("\n");
            }
        }
        
        // STATISTICS
        sb.append("STATISTICS\n");
        if (npc.getStatistics() != null) {
            Statistics stats = npc.getStatistics();
            sb.append("Str ").append(stats.getStrength());
            sb.append(", Dex ").append(stats.getDexterity());
            sb.append(", Con ").append(stats.getConstitution());
            sb.append(", Int ").append(stats.getIntelligence());
            sb.append(", Wis ").append(stats.getWisdom());
            sb.append(", Cha ").append(stats.getCharisma());
            sb.append("\n");
            
            sb.append("Base Atk ").append(formatModifier(stats.getBaseAttackBonus()));
            sb.append("; CMB ").append(formatModifier(stats.getCombatManeuverBonus()));
            sb.append("; CMD ").append(stats.getCombatManeuverDefense());
            sb.append("\n");
            
            // Feats
            if (stats.getFeats() != null && !stats.getFeats().isEmpty()) {
                sb.append("Feats ");
                sb.append(String.join(", ", stats.getFeats()));
                sb.append("\n");
            }
            
            // Skills
            if (stats.getSkills() != null && !stats.getSkills().isEmpty()) {
                sb.append("Skills ");
                List<String> skillEntries = new ArrayList<>();
                stats.getSkills().forEach((skill, bonus) -> 
                    skillEntries.add(skill + " " + formatModifier(bonus))
                );
                sb.append(String.join(", ", skillEntries));
                sb.append("\n");
            }
        }
        
        // Languages
        if (npc.getLanguages() != null && !npc.getLanguages().isEmpty()) {
            sb.append("Languages ");
            sb.append(String.join(", ", npc.getLanguages()));
            sb.append("\n");
        }
        
        // Combat Gear
        if (npc.getCombatGear() != null && !npc.getCombatGear().isEmpty()) {
            sb.append("Combat Gear ");
            sb.append(String.join(", ", npc.getCombatGear()));
            if (npc.getOtherGear() != null && !npc.getOtherGear().isEmpty()) {
                sb.append("; ");
            } else {
                sb.append("\n");
            }
        }
        
        // Other Gear
        if (npc.getOtherGear() != null && !npc.getOtherGear().isEmpty()) {
            sb.append("Other Gear ");
            sb.append(String.join(", ", npc.getOtherGear()));
            sb.append("\n");
        }
        
        return sb.toString();
    }
    
    /**
     * Format NPC to ANTLR format
     */
    public String npcToANTLRFormat(NPC npc) {
        StringBuilder sb = new StringBuilder();
        
        // Generate ID from name
        String id = "stat_" + npc.getName().toLowerCase()
            .replaceAll("[^a-z0-9]+", "_")
            .replaceAll("^_|_$", "");
        
        // First line
        sb.append(id).append(": \"").append(npc.getName()).append("\" ");
        sb.append("cr=").append(npc.getChallengeRating()).append(" ");
        
        if (npc.getDefense() != null) {
            sb.append("hp=").append(npc.getDefense().getHp()).append(" ");
            sb.append("ac=").append(npc.getDefense().getAc()).append(" ");
        }
        
        sb.append("size=").append(npc.getSize() != null ? npc.getSize().toLowerCase() : "medium").append(" ");
        sb.append("type=").append(npc.getCreatureType() != null ? npc.getCreatureType() : "humanoid").append(" ");
        sb.append("alignment=").append(npc.getAlignment() != null ? npc.getAlignment().toLowerCase() : "n");
        sb.append("\n");
        
        // Abilities line
        if (npc.getStatistics() != null) {
            Statistics stats = npc.getStatistics();
            sb.append("  abilities=[");
            sb.append("STR=").append(stats.getStrength()).append(",");
            sb.append("DEX=").append(stats.getDexterity()).append(",");
            sb.append("CON=").append(stats.getConstitution()).append(",");
            sb.append("INT=").append(stats.getIntelligence()).append(",");
            sb.append("WIS=").append(stats.getWisdom()).append(",");
            sb.append("CHA=").append(stats.getCharisma());
            sb.append("]\n");
        }
        
        // Saves line
        if (npc.getDefense() != null) {
            Defense def = npc.getDefense();
            sb.append("  saves=[");
            sb.append("fort").append(formatModifier(def.getFortitudeSave())).append(",");
            sb.append("ref").append(formatModifier(def.getReflexSave())).append(",");
            sb.append("will").append(formatModifier(def.getWillSave()));
            sb.append("]\n");
        }
        
        // Speed line
        if (npc.getOffense() != null) {
            sb.append("  speed=").append(npc.getOffense().getSpeed()).append("ft\n");
        }
        
        // Attacks line
        if (npc.getOffense() != null) {
            List<String> allAttacks = new ArrayList<>();
            if (npc.getOffense().getMeleeAttacks() != null) {
                npc.getOffense().getMeleeAttacks().forEach(atk -> 
                    allAttacks.add(formatAttackForANTLR(atk))
                );
            }
            if (npc.getOffense().getRangedAttacks() != null) {
                npc.getOffense().getRangedAttacks().forEach(atk -> 
                    allAttacks.add(formatAttackForANTLR(atk))
                );
            }
            
            if (!allAttacks.isEmpty()) {
                sb.append("  attacks=[");
                for (int i = 0; i < allAttacks.size(); i++) {
                    if (i > 0) sb.append(",");
                    sb.append("\"").append(allAttacks.get(i)).append("\"");
                }
                sb.append("]\n");
            }
        }
        
        // Gear lines
        if (npc.getCombatGear() != null && !npc.getCombatGear().isEmpty()) {
            sb.append("  combatGear=[");
            List<String> gear = new ArrayList<>(npc.getCombatGear());
            for (int i = 0; i < gear.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append("\"").append(gear.get(i)).append("\"");
            }
            sb.append("]\n");
        }
        
        if (npc.getOtherGear() != null && !npc.getOtherGear().isEmpty()) {
            sb.append("  otherGear=[");
            List<String> gear = new ArrayList<>(npc.getOtherGear());
            for (int i = 0; i < gear.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append("\"").append(gear.get(i)).append("\"");
            }
            sb.append("]\n");
        }
        
        return sb.toString();
    }
    
    // Helper methods
    private String formatModifier(int value) {
        return value >= 0 ? "+" + value : String.valueOf(value);
    }

    private String formatModifier(String value) {
        if (value == null || value.isEmpty()) {
            return "+0";
        }
        // If it already has a sign, return as-is
        if (value.startsWith("+") || value.startsWith("-")) {
            return value;
        }
        // Try to parse and format
        try {
            int intValue = Integer.parseInt(value);
            return intValue >= 0 ? "+" + intValue : String.valueOf(intValue);
        } catch (NumberFormatException e) {
            return value;  // Return as-is if not a number
        }
    }
    
    private String formatAttacks(List<Attack> attacks) {
        List<String> formatted = new ArrayList<>();
        for (Attack atk : attacks) {
            StringBuilder atkStr = new StringBuilder();
            atkStr.append(atk.getName()).append(" ");
            atkStr.append(atk.getAttackBonus()).append(" ");
            atkStr.append("(").append(atk.getDamage());
            if (atk.getCriticalRange() != null && !atk.getCriticalRange().isEmpty() 
                && !"20".equals(atk.getCriticalRange())) {
                atkStr.append("/").append(atk.getCriticalRange());
            }
            atkStr.append(")");
            formatted.add(atkStr.toString());
        }
        return String.join(" or ", formatted);
    }
    
    private String formatAttackForANTLR(Attack atk) {
        StringBuilder sb = new StringBuilder();
        sb.append(atk.getName()).append(" ");
        sb.append(atk.getAttackBonus()).append(" ");
        sb.append("(").append(atk.getDamage());
        if (atk.getCriticalRange() != null && !atk.getCriticalRange().isEmpty() 
            && !"20".equals(atk.getCriticalRange())) {
            sb.append("/").append(atk.getCriticalRange());
        }
        sb.append(")");
        return sb.toString();
    }
}

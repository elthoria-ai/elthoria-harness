package ai.elthoria.grid.difficulty;

import ai.elthoria.models.dto.ParsedAntlrData;

import java.util.*;

/**
 * Generates complete entity stat blocks based on Challenge Rating (CR)
 * using Pathfinder 1e statistics guidelines.
 * 
 * Reference: Pathfinder 1e Monster Creation guidelines
 */
public class CRStatCalculator {
    
    // Pathfinder 1e CR to stat conversion tables
    private static final Map<String, StatProfile> CR_STAT_PROFILES = new HashMap<>();
    
    static {
        // CR 0 to CR 25+ stat profiles based on Pathfinder 1e
        CR_STAT_PROFILES.put("1/8", new StatProfile(2, 5, 11, 10, 9, 3, 9, 0));
        CR_STAT_PROFILES.put("1/6", new StatProfile(3, 7, 11, 10, 10, 3, 10, 0));
        CR_STAT_PROFILES.put("1/4", new StatProfile(4, 10, 11, 11, 11, 4, 11, 0));
        CR_STAT_PROFILES.put("1/3", new StatProfile(5, 13, 12, 11, 11, 4, 11, 0));
        CR_STAT_PROFILES.put("1/2", new StatProfile(6, 17, 12, 12, 12, 5, 12, 1));
        CR_STAT_PROFILES.put("1", new StatProfile(9, 20, 13, 13, 13, 6, 13, 2));
        CR_STAT_PROFILES.put("2", new StatProfile(13, 30, 14, 14, 14, 7, 14, 3));
        CR_STAT_PROFILES.put("3", new StatProfile(17, 40, 15, 15, 15, 8, 15, 4));
        CR_STAT_PROFILES.put("4", new StatProfile(23, 50, 16, 16, 16, 9, 16, 6));
        CR_STAT_PROFILES.put("5", new StatProfile(30, 65, 17, 17, 17, 10, 17, 8));
        CR_STAT_PROFILES.put("6", new StatProfile(38, 80, 18, 18, 18, 11, 18, 10));
        CR_STAT_PROFILES.put("7", new StatProfile(48, 95, 19, 19, 19, 12, 19, 12));
        CR_STAT_PROFILES.put("8", new StatProfile(59, 110, 20, 20, 20, 13, 20, 15));
        CR_STAT_PROFILES.put("9", new StatProfile(72, 125, 21, 21, 21, 14, 21, 18));
        CR_STAT_PROFILES.put("10", new StatProfile(86, 140, 22, 22, 22, 15, 22, 21));
        CR_STAT_PROFILES.put("11", new StatProfile(102, 160, 23, 23, 23, 16, 23, 24));
        CR_STAT_PROFILES.put("12", new StatProfile(119, 180, 24, 24, 24, 17, 24, 28));
        CR_STAT_PROFILES.put("13", new StatProfile(138, 200, 25, 25, 25, 18, 25, 32));
        CR_STAT_PROFILES.put("14", new StatProfile(158, 220, 26, 26, 26, 19, 26, 36));
        CR_STAT_PROFILES.put("15", new StatProfile(180, 240, 27, 27, 27, 20, 27, 41));
        CR_STAT_PROFILES.put("16", new StatProfile(203, 270, 28, 28, 28, 21, 28, 46));
        CR_STAT_PROFILES.put("17", new StatProfile(228, 300, 29, 29, 29, 22, 29, 52));
        CR_STAT_PROFILES.put("18", new StatProfile(255, 330, 30, 30, 30, 23, 30, 58));
        CR_STAT_PROFILES.put("19", new StatProfile(284, 360, 31, 31, 31, 24, 31, 65));
        CR_STAT_PROFILES.put("20", new StatProfile(315, 390, 32, 32, 32, 25, 32, 72));
    }
    
    /**
     * Generates a complete EntityStatBlock for a given CR
     */
    public static ParsedAntlrData.EntityStatBlock generateStatBlock(String cr, String entityId, Random random) {
        ParsedAntlrData.EntityStatBlock statBlock = new ParsedAntlrData.EntityStatBlock();
        
        // Normalize CR string
        String normalizedCR = normalizeCR(cr);
        StatProfile profile = CR_STAT_PROFILES.getOrDefault(normalizedCR, 
            CR_STAT_PROFILES.get("1")); // Default to CR 1
        
        statBlock.setId(entityId);
        statBlock.setName("CR " + cr + " Creature");
        statBlock.setCr(cr);
        statBlock.setHp(profile.hp + random.nextInt(10) - 5); // Slight variance
        statBlock.setAc(profile.ac);
        
        // Set size based on CR
        statBlock.setSize(determineSizeForCR(cr, random));
        
        // Set type (generic for now, can be themed later)
        statBlock.setType(determineTypeForCR(cr, random));
        
        // Set alignment
        statBlock.setAlignment(determineAlignment(random));
        
        // Generate ability scores
        Map<String, Integer> abilities = generateAbilityScores(profile, random);
        statBlock.setAbilities(abilities);
        
        // Generate saves
        Map<String, Integer> saves = generateSaves(profile, abilities);
        statBlock.setSaves(saves);
        
        // Set speed
        statBlock.setSpeed(determineSpeed(statBlock.getSize(), random));
        
        // Generate attacks
        List<String> attacks = generateAttacks(profile, abilities, random);
        statBlock.setAttacks(attacks);
        
        // Generate skills (based on creature type and abilities)
        List<String> skills = generateSkills(profile, abilities, random);
        statBlock.setSkills(skills);
        
        // Generate traits
        List<String> traits = generateTraits(cr, random);
        statBlock.setTraits(traits);
        
        // Generate actions
        List<String> actions = generateActions(profile, abilities, random);
        statBlock.setActions(actions);
        
        // Add additional properties
        statBlock.addProperty("bab", calculateBAB(cr));
        statBlock.addProperty("cmb", profile.attackBonus);
        statBlock.addProperty("cmd", 10 + profile.attackBonus);
        
        return statBlock;
    }
    
    /**
     * Converts numeric CR to symbol for grid display ('0'-'9')
     */
    public static char crToSymbol(String cr) {
        double crValue = parseCRToDouble(cr);
        
        if (crValue < 1.0) return '0';
        if (crValue < 2.0) return '1';
        if (crValue < 3.0) return '2';
        if (crValue < 4.0) return '3';
        if (crValue < 5.0) return '4';
        if (crValue < 6.0) return '5';
        if (crValue < 7.0) return '6';
        if (crValue < 8.0) return '7';
        if (crValue < 9.0) return '8';
        return '9'; // CR 9+
    }
    
    /**
     * Parses CR string to double value
     */
    public static double parseCRToDouble(String cr) {
        if (cr.contains("/")) {
            String[] parts = cr.split("/");
            return Double.parseDouble(parts[0]) / Double.parseDouble(parts[1]);
        }
        return Double.parseDouble(cr);
    }
    
    /**
     * Normalizes CR string format
     */
    private static String normalizeCR(String cr) {
        // Handle common formats: "0.5", "1/2", "1", etc.
        if (cr.contains(".")) {
            double value = Double.parseDouble(cr);
            if (value == 0.125) return "1/8";
            if (value == 0.25) return "1/4";
            if (value == 0.5) return "1/2";
        }
        return cr;
    }
    
    /**
     * Determines appropriate size for CR
     */
    private static String determineSizeForCR(String cr, Random random) {
        double crValue = parseCRToDouble(cr);
        
        if (crValue < 1) {
            return random.nextBoolean() ? "tiny" : "small";
        } else if (crValue < 5) {
            String[] options = {"small", "medium", "medium", "medium"}; // Weighted toward medium
            return options[random.nextInt(options.length)];
        } else if (crValue < 10) {
            String[] options = {"medium", "medium", "large", "large"};
            return options[random.nextInt(options.length)];
        } else if (crValue < 15) {
            String[] options = {"large", "large", "huge"};
            return options[random.nextInt(options.length)];
        } else {
            return random.nextBoolean() ? "huge" : "gargantuan";
        }
    }
    
    /**
     * Determines creature type
     */
    private static String determineTypeForCR(String cr, Random random) {
        String[] types = {
            "humanoid", "beast", "undead", "construct", "dragon",
            "elemental", "aberration", "monstrosity", "fey", "outsider"
        };
        return types[random.nextInt(types.length)];
    }
    
    /**
     * Determines alignment
     */
    private static String determineAlignment(Random random) {
        String[] alignments = {"lg", "ng", "cg", "ln", "n", "cn", "le", "ne", "ce"};
        return alignments[random.nextInt(alignments.length)];
    }
    
    /**
     * Generates ability scores based on CR profile
     */
    private static Map<String, Integer> generateAbilityScores(StatProfile profile, Random random) {
        Map<String, Integer> abilities = new HashMap<>();
        
        // Base scores around profile value with variance
        int baseScore = 10 + (profile.attackBonus / 2);
        
        abilities.put("STR", baseScore + random.nextInt(5));
        abilities.put("DEX", baseScore + random.nextInt(5));
        abilities.put("CON", baseScore + random.nextInt(5));
        abilities.put("INT", Math.max(3, 8 + random.nextInt(6)));
        abilities.put("WIS", Math.max(3, 10 + random.nextInt(6)));
        abilities.put("CHA", Math.max(3, 8 + random.nextInt(6)));
        
        return abilities;
    }
    
    /**
     * Generates saving throws (Pathfinder 1e: Fort, Ref, Will)
     */
    private static Map<String, Integer> generateSaves(StatProfile profile, Map<String, Integer> abilities) {
        Map<String, Integer> saves = new HashMap<>();
        
        int baseSave = profile.saveBonus;
        
        // Fort = base + CON mod
        saves.put("fort", baseSave + getAbilityModifier(abilities.get("CON")));
        
        // Ref = base + DEX mod
        saves.put("ref", baseSave + getAbilityModifier(abilities.get("DEX")));
        
        // Will = base + WIS mod
        saves.put("will", baseSave + getAbilityModifier(abilities.get("WIS")));
        
        return saves;
    }
    
    /**
     * Calculates ability modifier
     */
    private static int getAbilityModifier(int abilityScore) {
        return (int) Math.floor((abilityScore - 10) / 2.0);
    }
    
    /**
     * Determines speed based on size
     */
    private static String determineSpeed(String size, Random random) {
        switch (size.toLowerCase()) {
            case "tiny":
            case "small":
                return "20 ft";
            case "medium":
                return random.nextBoolean() ? "30 ft" : "40 ft";
            case "large":
                return "40 ft";
            case "huge":
            case "gargantuan":
                return "50 ft";
            default:
                return "30 ft";
        }
    }
    
    /**
     * Generates attack descriptions
     */
    private static List<String> generateAttacks(StatProfile profile, Map<String, Integer> abilities, Random random) {
        List<String> attacks = new ArrayList<>();
        
        int strMod = getAbilityModifier(abilities.get("STR"));
        int attackBonus = profile.attackBonus + strMod;
        int damageBonus = strMod;
        
        // Primary attack
        String attackType = random.nextBoolean() ? "bite" : (random.nextBoolean() ? "claw" : "slam");
        String damage = getDamageForCR(profile.damage);
        attacks.add(attackType + " +" + attackBonus + " (" + damage + "+" + damageBonus + ")");
        
        // Possible secondary attack for higher CR
        if (profile.damage > 15 && random.nextBoolean()) {
            String secondaryType = attackType.equals("claw") ? "bite" : "claw";
            attacks.add(secondaryType + " +" + (attackBonus - 5) + " (" + damage + "+" + damageBonus + ")");
        }
        
        return attacks;
    }
    
    /**
     * Converts damage number to dice notation
     */
    private static String getDamageForCR(int damageValue) {
        if (damageValue <= 5) return "1d4";
        if (damageValue <= 10) return "1d6";
        if (damageValue <= 15) return "1d8";
        if (damageValue <= 20) return "2d6";
        if (damageValue <= 30) return "2d8";
        if (damageValue <= 40) return "3d8";
        if (damageValue <= 50) return "4d8";
        if (damageValue <= 60) return "5d8";
        return "6d8";
    }
    
    /**
     * Generates skill list
     */
    private static List<String> generateSkills(StatProfile profile, Map<String, Integer> abilities, Random random) {
        List<String> skills = new ArrayList<>();
        
        int skillBonus = profile.attackBonus / 2;
        
        String[] possibleSkills = {
            "Perception", "Stealth", "Climb", "Swim", "Acrobatics", 
            "Intimidate", "Survival", "Knowledge (nature)"
        };
        
        // Add 2-4 skills
        int numSkills = 2 + random.nextInt(3);
        Set<String> chosen = new HashSet<>();
        
        while (chosen.size() < numSkills && chosen.size() < possibleSkills.length) {
            String skill = possibleSkills[random.nextInt(possibleSkills.length)];
            if (!chosen.contains(skill)) {
                skills.add(skill + " +" + (skillBonus + random.nextInt(5)));
                chosen.add(skill);
            }
        }
        
        return skills;
    }
    
    /**
     * Generates special traits
     */
    private static List<String> generateTraits(String cr, Random random) {
        List<String> traits = new ArrayList<>();
        
        double crValue = parseCRToDouble(cr);
        
        if (crValue >= 3 && random.nextBoolean()) {
            traits.add("Darkvision 60 ft");
        }
        
        if (crValue >= 5 && random.nextDouble() < 0.3) {
            traits.add("Damage Resistance 5/magic");
        }
        
        if (crValue >= 8 && random.nextDouble() < 0.25) {
            traits.add("Spell Resistance " + (int)(10 + crValue));
        }
        
        if (crValue >= 10 && random.nextDouble() < 0.2) {
            traits.add("Fast Healing 5");
        }
        
        return traits;
    }
    
    /**
     * Generates action descriptions
     */
    private static List<String> generateActions(StatProfile profile, Map<String, Integer> abilities, Random random) {
        List<String> actions = new ArrayList<>();
        
        // Standard action
        actions.add("Full Attack: Use all natural attacks");
        
        double crValue = parseCRToDouble(profile.damage + ""); // Approximate
        
        if (crValue >= 5 && random.nextBoolean()) {
            actions.add("Special Attack: Power Attack (-2 to hit, +4 damage)");
        }
        
        if (crValue >= 8 && random.nextDouble() < 0.3) {
            int dc = 10 + profile.saveBonus + getAbilityModifier(abilities.get("CON"));
            actions.add("Breath Weapon (Recharge 5-6): DC " + dc + " Reflex save");
        }
        
        return actions;
    }
    
    /**
     * Calculates Base Attack Bonus (BAB) for CR
     */
    private static int calculateBAB(String cr) {
        double crValue = parseCRToDouble(cr);
        return (int) Math.ceil(crValue * 0.75); // Approximate BAB progression
    }
    
    /**
     * Inner class to hold stat profile for a CR
     */
    private static class StatProfile {
        int damage;
        int hp;
        int ac;
        int attackBonus;
        int primaryAbility;
        int secondaryAbility;
        int goodSave;
        int saveBonus;
        
        StatProfile(int damage, int hp, int ac, int attackBonus, int primaryAbility, 
                   int secondaryAbility, int goodSave, int saveBonus) {
            this.damage = damage;
            this.hp = hp;
            this.ac = ac;
            this.attackBonus = attackBonus;
            this.primaryAbility = primaryAbility;
            this.secondaryAbility = secondaryAbility;
            this.goodSave = goodSave;
            this.saveBonus = saveBonus;
        }
    }
}

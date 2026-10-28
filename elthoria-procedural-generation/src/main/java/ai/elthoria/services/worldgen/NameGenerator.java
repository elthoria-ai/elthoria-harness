package ai.elthoria.services.worldgen;

import java.util.*;

/**
 * Generates fantasy names for locations, regions, NPCs, etc.
 */
public class NameGenerator {
    
    private final Random random;
    
    // Name generation components
    private static final String[] PREFIXES = {
        "Ald", "Bran", "Cor", "Dun", "Eth", "Fen", "Gor", "Hel", "Kaz", "Lor",
        "Mor", "Nev", "Ox", "Pend", "Raven", "Sil", "Thorn", "Val", "Wind", "Yor"
    };
    
    private static final String[] MIDDLES = {
        "ar", "en", "il", "or", "an", "dar", "wyn", "mar", "del", "rin",
        "shaw", "brook", "field", "wood", "stone", "vale", "ridge", "haven"
    };
    
    private static final String[] SUFFIXES = {
        "ton", "burg", "dale", "ford", "ham", "ley", "mere", "port", "shire", "wick",
        "hold", "keep", "guard", "rest", "watch", "fall", "crest", "spire", "point"
    };
    
    private static final String[] REGION_PREFIXES = {
        "North", "South", "East", "West", "High", "Low", "Green", "Dark", "Storm",
        "Iron", "Silver", "Golden", "Shadow", "Crystal", "Dragon", "Wolf", "Bear"
    };
    
    private static final String[] REGION_SUFFIXES = {
        "lands", "march", "reach", "vale", "wood", "moor", "waste", "peaks", "hills",
        "plains", "coast", "frontier", "wilds", "domain", "territory", "expanse"
    };
    
    private static final String[] GIVEN_NAMES = {
        "Aldric", "Branwen", "Cedric", "Dara", "Elara", "Finn", "Giselle", "Hector",
        "Isolde", "Jasper", "Kira", "Leon", "Mira", "Nolan", "Ophelia", "Pierce",
        "Quinn", "Rowan", "Sera", "Theron", "Uma", "Victor", "Wren", "Xavier", "Yara"
    };
    
    private static final String[] SURNAMES = {
        "Blackwood", "Brightblade", "Copperfield", "Darkwater", "Emberstone", "Fairwind",
        "Goldleaf", "Hawthorne", "Ironforge", "Kingsley", "Lightbringer", "Moonwhisper",
        "Nightshade", "Oakenshield", "Proudfoot", "Quicksilver", "Ravenwood", "Starling",
        "Thornheart", "Underhill", "Valorheart", "Wintermere", "Wyrmwood"
    };
    
    private static final String[] FACTION_TYPES = {
        "Order", "Guild", "Brotherhood", "Sisterhood", "Council", "Circle", "League",
        "Alliance", "Covenant", "Conclave", "Assembly", "Company", "Syndicate"
    };
    
    private static final String[] FACTION_DESCRIPTORS = {
        "Silver", "Golden", "Crimson", "Azure", "Obsidian", "Emerald", "Eternal",
        "Ancient", "Sacred", "Hidden", "Glorious", "Righteous", "Shadow", "Iron"
    };
    
    public NameGenerator(long seed) {
        this.random = new Random(seed);
    }
    
    /**
     * Generate a settlement name
     */
    public String generateSettlementName() {
        int type = random.nextInt(3);
        
        switch (type) {
            case 0: // Prefix + Suffix
                return PREFIXES[random.nextInt(PREFIXES.length)] +
                       SUFFIXES[random.nextInt(SUFFIXES.length)];
            case 1: // Prefix + Middle + Suffix
                return PREFIXES[random.nextInt(PREFIXES.length)] +
                       MIDDLES[random.nextInt(MIDDLES.length)] +
                       SUFFIXES[random.nextInt(SUFFIXES.length)];
            default: // Middle + Suffix
                String middle = MIDDLES[random.nextInt(MIDDLES.length)];
                return capitalize(middle) + SUFFIXES[random.nextInt(SUFFIXES.length)];
        }
    }
    
    /**
     * Generate a region name
     */
    public String generateRegionName() {
        if (random.nextDouble() < 0.3) {
            // Single word names
            return REGION_PREFIXES[random.nextInt(REGION_PREFIXES.length)] +
                   REGION_SUFFIXES[random.nextInt(REGION_SUFFIXES.length)];
        } else {
            // Compound names
            return REGION_PREFIXES[random.nextInt(REGION_PREFIXES.length)] + " " +
                   REGION_SUFFIXES[random.nextInt(REGION_SUFFIXES.length)];
        }
    }
    
    /**
     * Generate a kingdom/nation name
     */
    public String generateKingdomName() {
        int type = random.nextInt(3);
        
        switch (type) {
            case 0:
                return "Kingdom of " + generateSettlementName();
            case 1:
                return "Realm of " + PREFIXES[random.nextInt(PREFIXES.length)] + "ar";
            default:
                return REGION_PREFIXES[random.nextInt(REGION_PREFIXES.length)] + " Kingdom";
        }
    }
    
    /**
     * Generate an NPC name
     */
    public String generateNpcName() {
        return GIVEN_NAMES[random.nextInt(GIVEN_NAMES.length)] + " " +
               SURNAMES[random.nextInt(SURNAMES.length)];
    }
    
    /**
     * Generate a faction name
     */
    public String generateFactionName() {
        if (random.nextDouble() < 0.5) {
            // "The X Order/Guild/etc."
            return "The " + FACTION_DESCRIPTORS[random.nextInt(FACTION_DESCRIPTORS.length)] +
                   " " + FACTION_TYPES[random.nextInt(FACTION_TYPES.length)];
        } else {
            // "Order of the X Y"
            return FACTION_TYPES[random.nextInt(FACTION_TYPES.length)] + " of the " +
                   FACTION_DESCRIPTORS[random.nextInt(FACTION_DESCRIPTORS.length)] + " " +
                   SUFFIXES[random.nextInt(SUFFIXES.length / 2)];
        }
    }
    
    /**
     * Generate a point of interest name
     */
    public String generatePoiName(String type) {
        switch (type) {
            case "landmark-natural":
                return REGION_PREFIXES[random.nextInt(REGION_PREFIXES.length)] + " " +
                       pickRandom("Peak", "Summit", "Crag", "Spire", "Falls", "Grove");
            case "ruin-ancient":
                return "Ruins of " + PREFIXES[random.nextInt(PREFIXES.length)] +
                       MIDDLES[random.nextInt(MIDDLES.length)];
            case "structure-tower":
                return PREFIXES[random.nextInt(PREFIXES.length)] + "'s Tower";
            case "natural-cave":
                return REGION_PREFIXES[random.nextInt(REGION_PREFIXES.length)] + " Caves";
            case "structure-shrine":
                return "Shrine of " + GIVEN_NAMES[random.nextInt(GIVEN_NAMES.length)];
            case "resource-mine":
                return PREFIXES[random.nextInt(PREFIXES.length)] + " Mine";
            default:
                return generateSettlementName();
        }
    }
    
    /**
     * Generate a river name
     */
    public String generateRiverName() {
        return PREFIXES[random.nextInt(PREFIXES.length)] +
               pickRandom(" River", " Stream", " Brook", " Creek");
    }
    
    /**
     * Generate a road name
     */
    public String generateRoadName(String from, String to) {
        if (random.nextDouble() < 0.7 && from != null && to != null) {
            return from + "-" + to + " Road";
        } else {
            return REGION_PREFIXES[random.nextInt(REGION_PREFIXES.length)] +
                   pickRandom(" Road", " Highway", " Path", " Way");
        }
    }
    
    /**
     * Generate a ruler/leader name
     */
    public String generateRulerName() {
        String title = pickRandom("King", "Queen", "Duke", "Duchess", "Baron", "Lord", "Lady");
        return title + " " + GIVEN_NAMES[random.nextInt(GIVEN_NAMES.length)] + " " +
               SURNAMES[random.nextInt(SURNAMES.length)];
    }
    
    /**
     * Generate a tavern/inn name
     */
    public String generateTavernName() {
        String adj = pickRandom("Prancing", "Dancing", "Sleeping", "Golden", "Silver",
                                "Red", "Green", "Merry", "Lonely", "Drunken");
        String noun = pickRandom("Pony", "Dragon", "Lion", "Bear", "Fox", "Stag",
                                 "Rooster", "Goose", "Wolf", "Boar");
        return "The " + adj + " " + noun;
    }
    
    // Helper methods
    
    private String capitalize(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }
    
    private String pickRandom(String... options) {
        return options[random.nextInt(options.length)];
    }
    
    /**
     * Generate a list of unique settlement names
     */
    public List<String> generateUniqueSettlementNames(int count) {
        Set<String> names = new HashSet<>();
        int attempts = 0;
        int maxAttempts = count * 10;
        
        while (names.size() < count && attempts < maxAttempts) {
            names.add(generateSettlementName());
            attempts++;
        }
        
        return new ArrayList<>(names);
    }
    
    /**
     * Generate a list of unique NPC names
     */
    public List<String> generateUniqueNpcNames(int count) {
        Set<String> names = new HashSet<>();
        int attempts = 0;
        int maxAttempts = count * 10;
        
        while (names.size() < count && attempts < maxAttempts) {
            names.add(generateNpcName());
            attempts++;
        }
        
        return new ArrayList<>(names);
    }
}

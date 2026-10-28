package ai.elthoria.grid.themes;

import lombok.Getter;
import lombok.Setter;

import java.util.*;

/**
 * Generates themed NPCs with personalities, motivations, and backstories
 */
public class NPCThemeGenerator {
    private Random random;
    
    // Theme-specific name components
    private static final Map<ThemeCategory, List<String>> THEME_NAME_PREFIXES = new HashMap<>();
    private static final Map<ThemeCategory, List<String>> THEME_NAME_SUFFIXES = new HashMap<>();
    
    // Theme-specific titles
    private static final Map<ThemeCategory, List<String>> THEME_TITLES = new HashMap<>();
    
    static {
        initializeThemeData();
    }
    
    public NPCThemeGenerator(Random random) {
        this.random = random;
    }
    
    /**
     * Generate a complete NPC profile
     */
    public NPCProfile generateNPC(NPCArchetype archetype, ThemeConfiguration themeConfig) {
        ThemeCategory selectedTheme = selectThemeForNPC(themeConfig);
        
        NPCProfile profile = new NPCProfile();
        profile.setArchetype(archetype);
        profile.setTheme(selectedTheme);
        profile.setName(generateNPCName(selectedTheme, archetype));
        profile.setPersonality(selectPersonality(archetype));
        profile.setMotivation(selectMotivation(archetype, selectedTheme));
        profile.setBackstory(generateBackstory(archetype, profile.getPersonality(), 
                                                profile.getMotivation(), selectedTheme));
        profile.setDialogueHook(generateDialogueHook(archetype, profile.getPersonality(), selectedTheme));
        profile.setSecrets(generateSecrets(archetype, selectedTheme));
        
        return profile;
    }
    
    /**
     * Generate NPC name based on theme
     */
    public String generateNPCName(ThemeCategory theme, NPCArchetype archetype) {
        StringBuilder name = new StringBuilder();
        
        // Add title for some archetypes
        if (shouldHaveTitle(archetype) && THEME_TITLES.containsKey(theme)) {
            name.append(selectRandom(THEME_TITLES.get(theme))).append(" ");
        }
        
        // Generate name
        if (THEME_NAME_PREFIXES.containsKey(theme) && THEME_NAME_SUFFIXES.containsKey(theme)) {
            name.append(selectRandom(THEME_NAME_PREFIXES.get(theme)));
            name.append(selectRandom(THEME_NAME_SUFFIXES.get(theme)));
        } else {
            // Fallback generic name
            name.append(generateGenericName());
        }
        
        return name.toString();
    }
    
    /**
     * Select appropriate personality for archetype
     */
    private NPCPersonality selectPersonality(NPCArchetype archetype) {
        List<NPCPersonality> suitable = new ArrayList<>();
        
        switch (archetype) {
            case MERCHANT:
                suitable.addAll(Arrays.asList(NPCPersonality.GREEDY, NPCPersonality.SLY, 
                                              NPCPersonality.PRAGMATIC, NPCPersonality.CHEERFUL));
                break;
            case SCHOLAR:
                suitable.addAll(Arrays.asList(NPCPersonality.WISE, NPCPersonality.ECCENTRIC, 
                                              NPCPersonality.CAUTIOUS));
                break;
            case PRISONER:
                suitable.addAll(Arrays.asList(NPCPersonality.COWARDLY, NPCPersonality.BRAVE, 
                                              NPCPersonality.MELANCHOLIC));
                break;
            case TRAITOR:
                suitable.addAll(Arrays.asList(NPCPersonality.DECEITFUL, NPCPersonality.AMBITIOUS, 
                                              NPCPersonality.GREEDY, NPCPersonality.SLY));
                break;
            case GUARD:
                suitable.addAll(Arrays.asList(NPCPersonality.LOYAL, NPCPersonality.BRAVE, 
                                              NPCPersonality.CAUTIOUS, NPCPersonality.PRAGMATIC));
                break;
            case HERMIT:
                suitable.addAll(Arrays.asList(NPCPersonality.WISE, NPCPersonality.ECCENTRIC, 
                                              NPCPersonality.CYNICAL, NPCPersonality.MYSTERIOUS));
                break;
            case QUEST_GIVER:
                suitable.addAll(Arrays.asList(NPCPersonality.WISE, NPCPersonality.NOBLE,
                                              NPCPersonality.MYSTERIOUS, NPCPersonality.PRAGMATIC));
                break;
            case HEALER:
                suitable.addAll(Arrays.asList(NPCPersonality.GENEROUS, NPCPersonality.WISE,
                                              NPCPersonality.CAUTIOUS, NPCPersonality.CHEERFUL));
                break;
            default:
                // Random for others
                return NPCPersonality.values()[random.nextInt(NPCPersonality.values().length)];
        }
        
        return suitable.get(random.nextInt(suitable.size()));
    }
    
    /**
     * Select appropriate motivation for archetype and theme
     */
    private NPCMotivation selectMotivation(NPCArchetype archetype, ThemeCategory theme) {
        List<NPCMotivation> suitable = new ArrayList<>();
        
        // Archetype influences
        switch (archetype) {
            case MERCHANT:
                suitable.add(NPCMotivation.WEALTH);
                break;
            case SCHOLAR:
                suitable.add(NPCMotivation.KNOWLEDGE);
                suitable.add(NPCMotivation.DISCOVERY);
                break;
            case PRISONER:
                suitable.add(NPCMotivation.FREEDOM);
                suitable.add(NPCMotivation.SURVIVAL);
                break;
            case PRIEST:
            case HEALER:
                suitable.add(NPCMotivation.FAITH);
                suitable.add(NPCMotivation.DUTY);
                break;
            case TRAITOR:
                suitable.add(NPCMotivation.POWER);
                suitable.add(NPCMotivation.REVENGE);
                suitable.add(NPCMotivation.WEALTH);
                break;
            case GUARD:
            case CAPTAIN:
                suitable.add(NPCMotivation.DUTY);
                suitable.add(NPCMotivation.JUSTICE);
                suitable.add(NPCMotivation.PROTECTION);
                break;
            case QUEST_GIVER:
                suitable.add(NPCMotivation.JUSTICE);
                suitable.add(NPCMotivation.PROTECTION);
                suitable.add(NPCMotivation.LEGACY);
                break;
        }
        
        // Theme influences
        switch (theme) {
            case DEATH:
                suitable.add(NPCMotivation.REDEMPTION);
                suitable.add(NPCMotivation.LEGACY);
                break;
            case DIVINE:
            case LIGHT:
                suitable.add(NPCMotivation.FAITH);
                suitable.add(NPCMotivation.JUSTICE);
                suitable.add(NPCMotivation.PROTECTION);
                break;
            case FORBIDDEN:
            case DARKNESS:
                suitable.add(NPCMotivation.POWER);
                suitable.add(NPCMotivation.REVENGE);
                break;
            case SCHOLARLY:
            case ARCANE:
                suitable.add(NPCMotivation.KNOWLEDGE);
                suitable.add(NPCMotivation.DISCOVERY);
                break;
            case ORDER:
                suitable.add(NPCMotivation.DUTY);
                suitable.add(NPCMotivation.JUSTICE);
                break;
            case CHAOS:
                suitable.add(NPCMotivation.CHAOS);
                suitable.add(NPCMotivation.FREEDOM);
                break;
            case LIFE:
                suitable.add(NPCMotivation.PROTECTION);
                suitable.add(NPCMotivation.LOVE);
                break;
            case TIME:
                suitable.add(NPCMotivation.LEGACY);
                suitable.add(NPCMotivation.KNOWLEDGE);
                break;
            case MARTIAL:
                suitable.add(NPCMotivation.DUTY);
                suitable.add(NPCMotivation.LEGACY);
                break;
            case MERCANTILE:
                suitable.add(NPCMotivation.WEALTH);
                break;
        }
        
        if (suitable.isEmpty()) {
            // Random if no specific motivations
            return NPCMotivation.values()[random.nextInt(NPCMotivation.values().length)];
        }
        
        return suitable.get(random.nextInt(suitable.size()));
    }
    
    /**
     * Generate backstory combining archetype, personality, motivation, and theme
     */
    private String generateBackstory(NPCArchetype archetype, NPCPersonality personality, 
                                      NPCMotivation motivation, ThemeCategory theme) {
        StringBuilder backstory = new StringBuilder();
        
        // Opening based on archetype
        backstory.append("A ").append(personality.getDisplayName().toLowerCase())
                 .append(" ").append(archetype.getDisplayName().toLowerCase());
        
        // Add theme flavor
        backstory.append(" from ").append(getThemeLocation(theme));
        
        // Add motivation
        backstory.append(", driven by ").append(motivation.getDisplayName().toLowerCase());
        
        // Add specific detail based on archetype
        backstory.append(". ").append(getArchetypeDetail(archetype, theme));
        
        return backstory.toString();
    }
    
    /**
     * Generate dialogue hook - first thing NPC might say
     */
    private String generateDialogueHook(NPCArchetype archetype, NPCPersonality personality, 
                                         ThemeCategory theme) {
        List<String> hooks = new ArrayList<>();
        
        // Personality-based greetings
        switch (personality) {
            case CHEERFUL:
                hooks.add("Well met, friend! What brings you to these parts?");
                hooks.add("Greetings! It's good to see a friendly face!");
                break;
            case CAUTIOUS:
                hooks.add("Who goes there? State your business.");
                hooks.add("I don't know you... what do you want?");
                break;
            case COWARDLY:
                hooks.add("Please don't hurt me! I'll tell you anything!");
                hooks.add("Stay back! I... I'm not worth robbing!");
                break;
            case MYSTERIOUS:
                hooks.add("I've been expecting you...");
                hooks.add("Curious. Very curious indeed...");
                break;
            case GREEDY:
                hooks.add("You look like someone with coin. Care to trade?");
                hooks.add("Everything has a price. What do you need?");
                break;
            case SLY:
                hooks.add("Ah, a newcomer. Perhaps we can help each other?");
                hooks.add("You have the look of someone who appreciates... discretion.");
                break;
        }
        
        // Archetype-specific
        switch (archetype) {
            case MERCHANT:
                hooks.add("Welcome! I have the finest goods available!");
                break;
            case PRISONER:
                hooks.add("Thank the heavens! Please, you have to help me!");
                break;
            case HERMIT:
                hooks.add("Visitors? Here? Most unusual...");
                break;
            case GUARD:
                hooks.add("Halt! This area is restricted.");
                break;
            case SCHOLAR:
                hooks.add("Fascinating! You must tell me of your travels.");
                break;
        }
        
        return hooks.isEmpty() ? "..." : hooks.get(random.nextInt(hooks.size()));
    }
    
    /**
     * Generate secrets the NPC might know
     */
    private List<String> generateSecrets(NPCArchetype archetype, ThemeCategory theme) {
        List<String> secrets = new ArrayList<>();
        
        // Archetype-based secrets
        switch (archetype) {
            case INFORMANT:
            case SPY:
                secrets.add("Knows the true identity of a disguised enemy");
                secrets.add("Has information about hidden treasure");
                secrets.add("Knows secret passages through the area");
                break;
            case PRISONER:
                secrets.add("Witnessed who the real traitor is");
                secrets.add("Knows why they were imprisoned");
                break;
            case SCHOLAR:
                secrets.add("Has deciphered ancient texts about this place");
                secrets.add("Knows the weakness of the area's master");
                break;
            case TRAITOR:
                secrets.add("Working for the enemy");
                secrets.add("Plans to betray at a critical moment");
                break;
            case HERMIT:
                secrets.add("Has observed the area for years");
                secrets.add("Knows of hidden dangers");
                break;
        }
        
        // Theme-based secrets
        switch (theme) {
            case FORBIDDEN:
                secrets.add("Knows of a terrible curse affecting this place");
                break;
            case TIME:
                secrets.add("Remembers events from long ago");
                break;
            case CHAOS:
                secrets.add("Has seen reality fracture here");
                break;
            case ORDER:
                secrets.add("Knows the exact pattern to unlock something");
                break;
        }
        
        // Add 1-2 secrets randomly
        int numSecrets = secrets.isEmpty() ? 0 : 1 + random.nextInt(Math.min(2, secrets.size()));
        List<String> selected = new ArrayList<>();
        Collections.shuffle(secrets, random);
        for (int i = 0; i < numSecrets && i < secrets.size(); i++) {
            selected.add(secrets.get(i));
        }
        
        return selected;
    }
    
    // Helper methods
    
    private ThemeCategory selectThemeForNPC(ThemeConfiguration themeConfig) {
        double roll = random.nextDouble();
        double cumulative = themeConfig.getThemeWeight(themeConfig.getPrimaryTheme());
        
        if (roll < cumulative) {
            return themeConfig.getPrimaryTheme();
        }
        
        for (ThemeCategory theme : themeConfig.getSecondaryThemes()) {
            cumulative += themeConfig.getThemeWeight(theme);
            if (roll < cumulative) {
                return theme;
            }
        }
        
        return themeConfig.getPrimaryTheme();
    }
    
    private boolean shouldHaveTitle(NPCArchetype archetype) {
        return archetype == NPCArchetype.NOBLE || 
               archetype == NPCArchetype.CAPTAIN ||
               archetype == NPCArchetype.PRIEST ||
               archetype == NPCArchetype.OVERSEER ||
               archetype == NPCArchetype.BLACKSMITH;
    }
    
    private String getThemeLocation(ThemeCategory theme) {
        switch (theme) {
            case DEATH: return "the silent tombs";
            case STONE: return "the carved halls";
            case METAL: return "the forged chambers";
            case ICE: return "the frozen wastes";
            case FIRE: return "the burning depths";
            case DARKNESS: return "the shadowed realm";
            case LIGHT: return "the illuminated sanctum";
            case DIVINE: return "the sacred temple";
            case FORBIDDEN: return "the cursed grounds";
            case TIME: return "the ancient ruins";
            case CHAOS: return "the twisted labyrinth";
            case ORDER: return "the perfect halls";
            case LIFE: return "the verdant sanctuary";
            case ARCANE: return "the mystical towers";
            case MARTIAL: return "the disciplined fortress";
            case SCHOLARLY: return "the libraries of knowledge";
            case CRIMINAL: return "the hidden underground";
            default: return "distant lands";
        }
    }
    
    private String getArchetypeDetail(NPCArchetype archetype, ThemeCategory theme) {
        switch (archetype) {
            case MERCHANT:
                return "They've traveled far to trade rare goods.";
            case PRISONER:
                return "They've been held captive for reasons unknown.";
            case SCHOLAR:
                return "Their research brought them to this dangerous place.";
            case TRAITOR:
                return "Their true loyalties remain hidden.";
            case GUARD:
                return "They stand watch over something important.";
            case HERMIT:
                return "They've chosen solitude for their own reasons.";
            case QUEST_GIVER:
                return "They seek heroes to help with a dire situation.";
            default:
                return "Their story is yet to unfold.";
        }
    }
    
    private String generateGenericName() {
        String[] prefixes = {"Ald", "Bel", "Cor", "Dar", "El", "Fal", "Gar", "Hal", "Ith", "Jor", "Kal", "Lor", "Mor", "Nal", "Or", "Pel", "Ral", "Sil", "Tal", "Ul", "Val", "Wil", "Xan", "Yor", "Zel"};
        String[] suffixes = {"ric", "win", "dor", "ian", "mir", "wen", "beth", "ara", "iel", "on", "is", "us", "a", "en", "or"};
        return prefixes[random.nextInt(prefixes.length)] + 
               suffixes[random.nextInt(suffixes.length)];
    }
    
    private String selectRandom(List<String> list) {
        if (list.isEmpty()) return "";
        return list.get(random.nextInt(list.size()));
    }
    
    private static void initializeThemeData() {
        // DEATH theme names
        THEME_NAME_PREFIXES.put(ThemeCategory.DEATH, Arrays.asList(
            "Mor", "Grim", "Pale", "Silent", "Final", "Grave", "Ash"
        ));
        THEME_NAME_SUFFIXES.put(ThemeCategory.DEATH, Arrays.asList(
            "mort", "grim", "shade", "end", "bone", "grave"
        ));
        THEME_TITLES.put(ThemeCategory.DEATH, Arrays.asList(
            "Keeper", "Watcher", "Guardian", "Harbinger"
        ));
        
        // STONE theme names
        THEME_NAME_PREFIXES.put(ThemeCategory.STONE, Arrays.asList(
            "Rok", "Gran", "Ston", "Crag", "Boulder", "Quarr", "Slab"
        ));
        THEME_NAME_SUFFIXES.put(ThemeCategory.STONE, Arrays.asList(
            "hard", "strong", "solid", "firm", "hewn", "carved"
        ));
        THEME_TITLES.put(ThemeCategory.STONE, Arrays.asList(
            "Mason", "Builder", "Carver", "Shaper"
        ));
        
        // METAL theme names
        THEME_NAME_PREFIXES.put(ThemeCategory.METAL, Arrays.asList(
            "Fer", "Steel", "Iron", "Bron", "Alloy", "Forg"
        ));
        THEME_NAME_SUFFIXES.put(ThemeCategory.METAL, Arrays.asList(
            "smith", "forge", "steel", "iron", "metal"
        ));
        THEME_TITLES.put(ThemeCategory.METAL, Arrays.asList(
            "Smith", "Forgemaster", "Craftsman", "Maker"
        ));
        
        // LIGHT theme names
        THEME_NAME_PREFIXES.put(ThemeCategory.LIGHT, Arrays.asList(
            "Lux", "Ray", "Bril", "Lum", "Glow", "Shin", "Dawn"
        ));
        THEME_NAME_SUFFIXES.put(ThemeCategory.LIGHT, Arrays.asList(
            "bright", "shine", "glow", "beam", "radiant"
        ));
        THEME_TITLES.put(ThemeCategory.LIGHT, Arrays.asList(
            "Lightbringer", "Illuminator", "Beacon", "Radiant"
        ));
        
        // DARKNESS theme names
        THEME_NAME_PREFIXES.put(ThemeCategory.DARKNESS, Arrays.asList(
            "Shad", "Dark", "Nox", "Void", "Murk", "Dim", "Gloom"
        ));
        THEME_NAME_SUFFIXES.put(ThemeCategory.DARKNESS, Arrays.asList(
            "shade", "dark", "night", "shadow", "void", "murk"
        ));
        THEME_TITLES.put(ThemeCategory.DARKNESS, Arrays.asList(
            "Shadowmaster", "Veiled", "Hidden", "Lurker"
        ));
        
        // FIRE theme names
        THEME_NAME_PREFIXES.put(ThemeCategory.FIRE, Arrays.asList(
            "Blaz", "Ember", "Pyro", "Ignis", "Flam", "Scorch", "Burn"
        ));
        THEME_NAME_SUFFIXES.put(ThemeCategory.FIRE, Arrays.asList(
            "flame", "burn", "blaze", "fire", "heat", "ember"
        ));
        THEME_TITLES.put(ThemeCategory.FIRE, Arrays.asList(
            "Firebrand", "Scorcher", "Burner", "Kindler"
        ));
        
        // ICE theme names
        THEME_NAME_PREFIXES.put(ThemeCategory.ICE, Arrays.asList(
            "Frost", "Glac", "Cryo", "Chill", "Freez", "Nival"
        ));
        THEME_NAME_SUFFIXES.put(ThemeCategory.ICE, Arrays.asList(
            "frost", "ice", "cold", "freeze", "chill", "winter"
        ));
        THEME_TITLES.put(ThemeCategory.ICE, Arrays.asList(
            "Frostkeeper", "Chiller", "Winterborn", "Frozen"
        ));
        
        // ARCANE theme names
        THEME_NAME_PREFIXES.put(ThemeCategory.ARCANE, Arrays.asList(
            "Myst", "Arcan", "Spell", "Rune", "Glyph", "Sigil"
        ));
        THEME_NAME_SUFFIXES.put(ThemeCategory.ARCANE, Arrays.asList(
            "weaver", "caster", "mage", "mystic", "sage"
        ));
        THEME_TITLES.put(ThemeCategory.ARCANE, Arrays.asList(
            "Mage", "Wizard", "Mystic", "Arcanist"
        ));
        
        // DIVINE theme names
        THEME_NAME_PREFIXES.put(ThemeCategory.DIVINE, Arrays.asList(
            "Sanct", "Bless", "Sacr", "Hallow", "Pur", "Devout"
        ));
        THEME_NAME_SUFFIXES.put(ThemeCategory.DIVINE, Arrays.asList(
            "blessed", "holy", "pure", "sacred", "hallowed"
        ));
        THEME_TITLES.put(ThemeCategory.DIVINE, Arrays.asList(
            "Priest", "Blessed", "Holy", "Sacred"
        ));
        
        // CHAOS theme names
        THEME_NAME_PREFIXES.put(ThemeCategory.CHAOS, Arrays.asList(
            "Twist", "Warp", "Flux", "Wild", "Mad", "Errat"
        ));
        THEME_NAME_SUFFIXES.put(ThemeCategory.CHAOS, Arrays.asList(
            "twisted", "wild", "mad", "chaotic", "warped"
        ));
        THEME_TITLES.put(ThemeCategory.CHAOS, Arrays.asList(
            "Chaosweaver", "Wildborn", "Unpredictable", "Erratic"
        ));
        
        // ORDER theme names
        THEME_NAME_PREFIXES.put(ThemeCategory.ORDER, Arrays.asList(
            "Perf", "Ord", "Bal", "Symm", "Precis", "Law"
        ));
        THEME_NAME_SUFFIXES.put(ThemeCategory.ORDER, Arrays.asList(
            "ordered", "balanced", "precise", "perfect", "measured"
        ));
        THEME_TITLES.put(ThemeCategory.ORDER, Arrays.asList(
            "Ordainer", "Lawkeeper", "Balancer", "Perfectionist"
        ));
        
        // LIFE theme names
        THEME_NAME_PREFIXES.put(ThemeCategory.LIFE, Arrays.asList(
            "Verd", "Bloom", "Vit", "Grow", "Fert", "Thrive"
        ));
        THEME_NAME_SUFFIXES.put(ThemeCategory.LIFE, Arrays.asList(
            "bloom", "green", "vital", "living", "growing"
        ));
        THEME_TITLES.put(ThemeCategory.LIFE, Arrays.asList(
            "Lifebringer", "Nurturer", "Gardener", "Cultivator"
        ));
        
        // TIME theme names
        THEME_NAME_PREFIXES.put(ThemeCategory.TIME, Arrays.asList(
            "Anc", "Etern", "Temp", "Chron", "Age", "Eon"
        ));
        THEME_NAME_SUFFIXES.put(ThemeCategory.TIME, Arrays.asList(
            "old", "ancient", "eternal", "timeless", "aged"
        ));
        THEME_TITLES.put(ThemeCategory.TIME, Arrays.asList(
            "Timekeeper", "Historian", "Chronicler", "Ancient"
        ));
    }
    
    /**
     * NPC Profile data class
     */
    @Getter
    @Setter
    public static class NPCProfile {
        private NPCArchetype archetype;
        private ThemeCategory theme;
        private String name;
        private NPCPersonality personality;
        private NPCMotivation motivation;
        private String backstory;
        private String dialogueHook;
        private List<String> secrets;
        
        public NPCProfile() {
            this.secrets = new ArrayList<>();
        }
        
        @Override
        public String toString() {
            return String.format("%s - %s %s (Motivated by %s)", 
                name, personality.getDisplayName(), archetype.getDisplayName(), 
                motivation.getDisplayName());
        }
    }
}

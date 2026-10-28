package ai.elthoria.grid.themes;

import lombok.Getter;
import lombok.Setter;

import java.util.*;

/**
 * Generates themed quests by combining archetypes with themes and complications
 */
public class QuestThemeGenerator {
    private Random random;
    
    // Theme-specific quest names
    private static final Map<ThemeCategory, List<String>> THEME_QUEST_VERBS = new HashMap<>();
    private static final Map<ThemeCategory, List<String>> THEME_QUEST_OBJECTS = new HashMap<>();
    
    static {
        initializeThemeData();
    }
    
    public QuestThemeGenerator(Random random) {
        this.random = random;
    }
    
    /**
     * Generate a complete quest profile
     */
    public QuestProfile generateQuest(QuestArchetype archetype, ThemeConfiguration themeConfig,
                                      int difficultyLevel) {
        ThemeCategory selectedTheme = selectThemeForQuest(themeConfig);
        
        QuestProfile profile = new QuestProfile();
        profile.setArchetype(archetype);
        profile.setTheme(selectedTheme);
        profile.setName(generateQuestName(archetype, selectedTheme));
        profile.setDescription(generateQuestDescription(archetype, selectedTheme));
        profile.setComplications(selectComplications(archetype, difficultyLevel));
        profile.setObjectives(generateObjectives(archetype, selectedTheme, difficultyLevel));
        profile.setRewards(generateRewards(archetype, selectedTheme, difficultyLevel));
        profile.setDifficultyLevel(difficultyLevel);
        
        return profile;
    }
    
    /**
     * Generate quest name based on archetype and theme
     */
    public String generateQuestName(QuestArchetype archetype, ThemeCategory theme) {
        StringBuilder name = new StringBuilder();
        
        // Add theme-specific verb
        if (THEME_QUEST_VERBS.containsKey(theme)) {
            name.append(selectRandom(THEME_QUEST_VERBS.get(theme))).append(" ");
        } else {
            name.append(getDefaultVerb(archetype)).append(" ");
        }
        
        // Add theme-specific object
        if (THEME_QUEST_OBJECTS.containsKey(theme)) {
            name.append(selectRandom(THEME_QUEST_OBJECTS.get(theme)));
        } else {
            name.append("the Unknown");
        }
        
        return name.toString();
    }
    
    /**
     * Generate quest description
     */
    private String generateQuestDescription(QuestArchetype archetype, ThemeCategory theme) {
        StringBuilder desc = new StringBuilder();
        
        desc.append(archetype.getDescription()).append(". ");
        desc.append("This quest involves ").append(getThemeContext(theme)).append(".");
        
        return desc.toString();
    }
    
    /**
     * Select appropriate complications based on archetype and difficulty
     */
    private List<QuestComplication> selectComplications(QuestArchetype archetype, int difficultyLevel) {
        List<QuestComplication> complications = new ArrayList<>();
        
        // Number of complications based on difficulty (0-3)
        int numComplications = Math.min(3, difficultyLevel / 3);
        
        if (numComplications == 0) {
            complications.add(QuestComplication.NONE);
            return complications;
        }
        
        // Get suitable complications for archetype
        List<QuestComplication> suitable = new ArrayList<>();
        
        switch (archetype.getStructure()) {
            case TIME_LIMITED:
                suitable.addAll(Arrays.asList(
                    QuestComplication.TIME_PRESSURE,
                    QuestComplication.TICKING_CLOCK,
                    QuestComplication.REINFORCEMENTS
                ));
                break;
            case BRANCHING:
                suitable.addAll(Arrays.asList(
                    QuestComplication.MORAL_DILEMMA,
                    QuestComplication.DECEPTION,
                    QuestComplication.MULTIPLE_SUSPECTS,
                    QuestComplication.FALSE_LEADS
                ));
                break;
            default:
                // Add general complications
                suitable.addAll(Arrays.asList(
                    QuestComplication.BETRAYAL,
                    QuestComplication.COMPETING_PARTY,
                    QuestComplication.ELITE_GUARDS,
                    QuestComplication.HAZARDOUS_TERRAIN
                ));
        }
        
        // Special archetype considerations
        if (archetype == QuestArchetype.RESCUE_MISSION) {
            suitable.add(QuestComplication.ESCORT_PROTECTION);
            suitable.add(QuestComplication.TIME_PRESSURE);
        }
        if (archetype == QuestArchetype.INVESTIGATION || archetype == QuestArchetype.MYSTERY) {
            suitable.add(QuestComplication.FALSE_LEADS);
            suitable.add(QuestComplication.HIDDEN_IDENTITY);
        }
        if (archetype == QuestArchetype.ASSASSINATION) {
            suitable.add(QuestComplication.STEALTH_REQUIRED);
            suitable.add(QuestComplication.ELITE_GUARDS);
        }
        
        // Select random complications
        Collections.shuffle(suitable, random);
        for (int i = 0; i < numComplications && i < suitable.size(); i++) {
            complications.add(suitable.get(i));
        }
        
        return complications;
    }
    
    /**
     * Generate quest objectives based on archetype and theme
     */
    private List<String> generateObjectives(QuestArchetype archetype, ThemeCategory theme, 
                                             int difficultyLevel) {
        List<String> objectives = new ArrayList<>();
        int numObjectives = archetype.getComplexity().getBaseObjectives();
        
        // Add theme-specific objectives
        switch (archetype) {
            case SIMPLE_FETCH:
                objectives.add("Locate " + getThemeItem(theme));
                objectives.add("Return the item safely");
                break;
                
            case ASSASSINATION:
                objectives.add("Find " + getThemeTarget(theme));
                objectives.add("Eliminate the target");
                if (difficultyLevel >= 5) {
                    objectives.add("Escape without being detected");
                }
                break;
                
            case RESCUE_MISSION:
                objectives.add("Locate the prisoner in " + getThemeLocation(theme));
                objectives.add("Free them from captivity");
                objectives.add("Escort them to safety");
                break;
                
            case INVESTIGATION:
                objectives.add("Gather clues about " + getThemeMystery(theme));
                objectives.add("Interview witnesses or examine evidence");
                objectives.add("Identify the culprit or solution");
                break;
                
            case ARTIFACT_RECOVERY:
                objectives.add("Decipher the location of " + getThemeArtifact(theme));
                objectives.add("Navigate to the artifact's resting place");
                objectives.add("Overcome guardians or traps");
                objectives.add("Retrieve the artifact");
                break;
                
            case DEFENSE:
                objectives.add("Fortify position at " + getThemeLocation(theme));
                objectives.add("Survive waves of " + getThemeEnemies(theme));
                objectives.add("Protect the objective until help arrives");
                break;
                
            default:
                objectives.add("Complete the primary objective");
                if (numObjectives > 1) {
                    objectives.add("Deal with any complications");
                }
        }
        
        return objectives;
    }
    
    /**
     * Generate quest rewards based on difficulty and theme
     */
    private Map<String, Object> generateRewards(QuestArchetype archetype, ThemeCategory theme, 
                                                 int difficultyLevel) {
        Map<String, Object> rewards = new HashMap<>();
        
        // Base gold reward
        int baseGold = 50 + (difficultyLevel * 100);
        rewards.put("gold", baseGold);
        
        // Experience points
        int baseXP = 100 + (difficultyLevel * 150);
        rewards.put("experience", baseXP);
        
        // Item rewards based on theme and difficulty
        List<String> items = new ArrayList<>();
        if (difficultyLevel >= 3) {
            items.add(getThemeRewardItem(theme, "uncommon"));
        }
        if (difficultyLevel >= 6) {
            items.add(getThemeRewardItem(theme, "rare"));
        }
        if (difficultyLevel >= 9) {
            items.add(getThemeRewardItem(theme, "legendary"));
        }
        
        if (!items.isEmpty()) {
            rewards.put("items", items);
        }
        
        // Reputation or faction standing
        if (archetype.getStructure() == QuestArchetype.QuestStructure.BRANCHING) {
            rewards.put("reputation_change", difficultyLevel * 10);
        }
        
        return rewards;
    }
    
    // Helper methods
    
    private ThemeCategory selectThemeForQuest(ThemeConfiguration themeConfig) {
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
    
    private String getDefaultVerb(QuestArchetype archetype) {
        switch (archetype) {
            case SIMPLE_FETCH: return "Retrieve";
            case ASSASSINATION: return "Eliminate";
            case RESCUE_MISSION: return "Rescue";
            case INVESTIGATION: return "Investigate";
            case ARTIFACT_RECOVERY: return "Recover";
            case DEFENSE: return "Defend";
            default: return "Complete";
        }
    }
    
    private String getThemeContext(ThemeCategory theme) {
        switch (theme) {
            case DEATH: return "endings, mortality, and final moments";
            case FIRE: return "burning heat, flames, and scorching power";
            case ICE: return "freezing cold, preservation, and stillness";
            case STONE: return "solid earth, carved foundations, and permanence";
            case METAL: return "forged strength, crafted power, and durability";
            case DARKNESS: return "shadows, hidden truths, and obscured paths";
            case LIGHT: return "illumination, revelation, and clarity";
            case ARCANE: return "magical energies and mystical mysteries";
            case DIVINE: return "sacred powers and blessed forces";
            case LIFE: return "growth, vitality, and renewal";
            case CHAOS: return "unpredictability, change, and wild forces";
            case ORDER: return "structure, balance, and perfection";
            case TIME: return "ancient history, eternal moments, and preservation";
            case FORBIDDEN: return "cursed powers and dangerous secrets";
            case WATER: return "flowing forces, depths, and tides";
            case EARTH: return "buried secrets, crushing weight, and foundation";
            case AIR: return "winds, breath, and elevation";
            case LIGHTNING: return "shocking power, storms, and energy";
            case POISON: return "toxins, corruption, and disease";
            case MARTIAL: return "military discipline, tactics, and combat";
            case SCHOLARLY: return "knowledge, research, and understanding";
            case CRIMINAL: return "theft, deception, and illicit activities";
            case RITUAL: return "ceremonies, traditions, and mystical practices";
            case PRIMAL: return "raw instincts, natural forces, and untamed power";
            case TECHNOLOGICAL: return "mechanisms, constructs, and engineered systems";
            default: return "unknown forces";
        }
    }
    
    private String getThemeItem(ThemeCategory theme) {
        switch (theme) {
            case DEATH: return "a funerary relic or mortal token";
            case FIRE: return "an eternal flame or burning stone";
            case ICE: return "a frozen heart or glacial shard";
            case STONE: return "a foundation stone or carved tablet";
            case METAL: return "a master-forged key or alloy ingot";
            case ARCANE: return "an enchanted tome or magical focus";
            case DIVINE: return "a holy relic or blessed artifact";
            case DARKNESS: return "a shadow gem or void crystal";
            case LIGHT: return "a radiant beacon or illuminating orb";
            case CHAOS: return "a warped artifact or unstable relic";
            case ORDER: return "a perfect mechanism or balanced seal";
            case LIFE: return "a vital seed or renewal crystal";
            case TIME: return "an ancient hourglass or temporal key";
            case FORBIDDEN: return "a cursed tome or profane artifact";
            default: return "an important artifact";
        }
    }
    
    private String getThemeTarget(ThemeCategory theme) {
        switch (theme) {
            case DEATH: return "the final keeper";
            case FIRE: return "the flame warden";
            case ICE: return "the frost guardian";
            case MARTIAL: return "the commander";
            case CRIMINAL: return "the ringleader";
            case RITUAL: return "the high ritualist";
            case FORBIDDEN: return "the cursed one";
            case CHAOS: return "the chaos lord";
            case ORDER: return "the perfect sentinel";
            case DARKNESS: return "the shadow master";
            default: return "the primary threat";
        }
    }
    
    private String getThemeLocation(ThemeCategory theme) {
        switch (theme) {
            case DEATH: return "the silent tomb";
            case STONE: return "the carved halls";
            case METAL: return "the forge chamber";
            case FIRE: return "the burning depths";
            case ICE: return "the frozen vault";
            case DIVINE: return "the sacred sanctum";
            case DARKNESS: return "the shadowed halls";
            case LIGHT: return "the illuminated chamber";
            case CHAOS: return "the twisted corridors";
            case ORDER: return "the perfect halls";
            case TIME: return "the ancient vault";
            case ARCANE: return "the mystical tower";
            case LIFE: return "the verdant chamber";
            default: return "the hidden chamber";
        }
    }
    
    private String getThemeMystery(ThemeCategory theme) {
        switch (theme) {
            case DEATH: return "the source of the silence";
            case ARCANE: return "the magical disturbance";
            case FORBIDDEN: return "the spreading curse";
            case CHAOS: return "the reality distortions";
            case TIME: return "the temporal anomaly";
            case DARKNESS: return "the hidden truth";
            case LIGHT: return "the revelation";
            case POISON: return "the source of contamination";
            default: return "the strange occurrences";
        }
    }
    
    private String getThemeArtifact(ThemeCategory theme) {
        switch (theme) {
            case DEATH: return "the Final Seal";
            case FIRE: return "the Eternal Flame";
            case ICE: return "the Frozen Heart";
            case STONE: return "the Foundation Stone";
            case METAL: return "the Master Key";
            case ARCANE: return "the Tome of Power";
            case DIVINE: return "the Sacred Relic";
            case DARKNESS: return "the Void Stone";
            case LIGHT: return "the Radiant Orb";
            case TIME: return "the Eternal Hourglass";
            case CHAOS: return "the Warped Crystal";
            case ORDER: return "the Perfect Mechanism";
            case LIFE: return "the Seed of Life";
            case CRYSTAL: return "the Prismatic Shard";
            default: return "the Lost Artifact";
        }
    }
    
    private String getThemeEnemies(ThemeCategory theme) {
        switch (theme) {
            case DEATH: return "silent reapers";
            case FIRE: return "burning attackers";
            case ICE: return "frozen guardians";
            case CHAOS: return "twisted creatures";
            case ORDER: return "perfect sentinels";
            case MARTIAL: return "disciplined soldiers";
            case CRIMINAL: return "ruthless thieves";
            case DARKNESS: return "shadow stalkers";
            case LIGHT: return "radiant guardians";
            case STONE: return "stone sentinels";
            case METAL: return "iron constructs";
            default: return "hostile forces";
        }
    }
    
    private String getThemeRewardItem(ThemeCategory theme, String rarity) {
        String prefix = rarity.substring(0, 1).toUpperCase() + rarity.substring(1);
        switch (theme) {
            case DEATH: return prefix + " Mortal Token";
            case FIRE: return prefix + " Burning Weapon";
            case ICE: return prefix + " Frozen Armor";
            case STONE: return prefix + " Carved Shield";
            case METAL: return prefix + " Forged Blade";
            case ARCANE: return prefix + " Enchanted Focus";
            case DIVINE: return prefix + " Blessed Relic";
            case DARKNESS: return prefix + " Shadow Cloak";
            case LIGHT: return prefix + " Radiant Item";
            case CHAOS: return prefix + " Warped Artifact";
            case ORDER: return prefix + " Perfect Tool";
            case LIFE: return prefix + " Living Item";
            case TIME: return prefix + " Ancient Relic";
            default: return prefix + " Crafted Item";
        }
    }
    
    private String selectRandom(List<String> list) {
        if (list.isEmpty()) return "";
        return list.get(random.nextInt(list.size()));
    }
    
    private static void initializeThemeData() {
        // DEATH theme
        THEME_QUEST_VERBS.put(ThemeCategory.DEATH, Arrays.asList(
            "End", "Silence", "Halt", "Stop", "Finish"
        ));
        THEME_QUEST_OBJECTS.put(ThemeCategory.DEATH, Arrays.asList(
            "the Final Chamber", "the Tomb of Endings", "the Silent Halls",
            "the Mortal Remains", "the Grave Keeper"
        ));
        
        // FIRE theme
        THEME_QUEST_VERBS.put(ThemeCategory.FIRE, Arrays.asList(
            "Extinguish", "Ignite", "Control", "Contain", "Kindle"
        ));
        THEME_QUEST_OBJECTS.put(ThemeCategory.FIRE, Arrays.asList(
            "the Eternal Flame", "the Burning Chamber", "the Scorched Path",
            "the Fire Source", "the Blazing Core"
        ));
        
        // ICE theme
        THEME_QUEST_VERBS.put(ThemeCategory.ICE, Arrays.asList(
            "Freeze", "Thaw", "Preserve", "Shatter", "Melt"
        ));
        THEME_QUEST_OBJECTS.put(ThemeCategory.ICE, Arrays.asList(
            "the Frozen Heart", "the Glacial Chamber", "the Ice Throne",
            "the Preserved Vault", "the Crystalline Core"
        ));
        
        // STONE theme
        THEME_QUEST_VERBS.put(ThemeCategory.STONE, Arrays.asList(
            "Carve", "Break", "Build", "Excavate", "Unearth"
        ));
        THEME_QUEST_OBJECTS.put(ThemeCategory.STONE, Arrays.asList(
            "the Stone Monument", "the Carved Halls", "the Rock Formation",
            "the Foundation Stone", "the Buried Chamber"
        ));
        
        // METAL theme
        THEME_QUEST_VERBS.put(ThemeCategory.METAL, Arrays.asList(
            "Forge", "Temper", "Craft", "Smelt", "Shape"
        ));
        THEME_QUEST_OBJECTS.put(ThemeCategory.METAL, Arrays.asList(
            "the Master Forge", "the Iron Vault", "the Steel Heart",
            "the Metal Core", "the Crafted Weapon"
        ));
        
        // ARCANE theme
        THEME_QUEST_VERBS.put(ThemeCategory.ARCANE, Arrays.asList(
            "Unravel", "Decipher", "Channel", "Contain", "Study"
        ));
        THEME_QUEST_OBJECTS.put(ThemeCategory.ARCANE, Arrays.asList(
            "the Arcane Mystery", "the Wild Magic", "the Sealed Grimoire",
            "the Magical Convergence", "the Rune Circle"
        ));
        
        // DIVINE theme
        THEME_QUEST_VERBS.put(ThemeCategory.DIVINE, Arrays.asList(
            "Restore", "Consecrate", "Sanctify", "Bless", "Purify"
        ));
        THEME_QUEST_OBJECTS.put(ThemeCategory.DIVINE, Arrays.asList(
            "the Sacred Shrine", "the Holy Relic", "the Blessed Sanctuary",
            "the Divine Seal", "the Hallowed Ground"
        ));
        
        // DARKNESS theme
        THEME_QUEST_VERBS.put(ThemeCategory.DARKNESS, Arrays.asList(
            "Unveil", "Illuminate", "Expose", "Reveal", "Dispel"
        ));
        THEME_QUEST_OBJECTS.put(ThemeCategory.DARKNESS, Arrays.asList(
            "the Hidden Truth", "the Shadow Veil", "the Dark Secrets",
            "the Obscured Path", "the Void"
        ));
        
        // LIGHT theme
        THEME_QUEST_VERBS.put(ThemeCategory.LIGHT, Arrays.asList(
            "Illuminate", "Shine", "Reveal", "Brighten", "Clarify"
        ));
        THEME_QUEST_OBJECTS.put(ThemeCategory.LIGHT, Arrays.asList(
            "the Beacon", "the Radiant Source", "the Illuminated Path",
            "the Light Core", "the Shining Truth"
        ));
        
        // CHAOS theme
        THEME_QUEST_VERBS.put(ThemeCategory.CHAOS, Arrays.asList(
            "Unleash", "Control", "Embrace", "Tame", "Harness"
        ));
        THEME_QUEST_OBJECTS.put(ThemeCategory.CHAOS, Arrays.asList(
            "the Wild Force", "the Twisted Reality", "the Chaotic Core",
            "the Unpredictable Path", "the Warped Zone"
        ));
        
        // ORDER theme
        THEME_QUEST_VERBS.put(ThemeCategory.ORDER, Arrays.asList(
            "Restore", "Organize", "Balance", "Align", "Perfect"
        ));
        THEME_QUEST_OBJECTS.put(ThemeCategory.ORDER, Arrays.asList(
            "the Perfect Structure", "the Balanced System", "the Ordered Halls",
            "the Precise Mechanism", "the Lawful Core"
        ));
        
        // LIFE theme
        THEME_QUEST_VERBS.put(ThemeCategory.LIFE, Arrays.asList(
            "Restore", "Nurture", "Grow", "Heal", "Revive"
        ));
        THEME_QUEST_OBJECTS.put(ThemeCategory.LIFE, Arrays.asList(
            "the Living Core", "the Vital Source", "the Growing Chamber",
            "the Renewal Spring", "the Life Seed"
        ));
        
        // TIME theme
        THEME_QUEST_VERBS.put(ThemeCategory.TIME, Arrays.asList(
            "Preserve", "Restore", "Uncover", "Remember", "Witness"
        ));
        THEME_QUEST_OBJECTS.put(ThemeCategory.TIME, Arrays.asList(
            "the Ancient Record", "the Timeless Vault", "the Eternal Monument",
            "the Historical Truth", "the Aged Relic"
        ));
        
        // FORBIDDEN theme
        THEME_QUEST_VERBS.put(ThemeCategory.FORBIDDEN, Arrays.asList(
            "Seal", "Banish", "Contain", "Break", "Purge"
        ));
        THEME_QUEST_OBJECTS.put(ThemeCategory.FORBIDDEN, Arrays.asList(
            "the Cursed Artifact", "the Forbidden Knowledge", "the Profane Ritual",
            "the Taboo Secret", "the Damned Relic"
        ));
    }
    
    /**
     * Quest Profile data class
     */
    @Getter
    @Setter
    public static class QuestProfile {
        private QuestArchetype archetype;
        private ThemeCategory theme;
        private String name;
        private String description;
        private List<QuestComplication> complications;
        private List<String> objectives;
        private Map<String, Object> rewards;
        private int difficultyLevel;
        
        public QuestProfile() {
            this.complications = new ArrayList<>();
            this.objectives = new ArrayList<>();
            this.rewards = new HashMap<>();
        }
        
        @Override
        public String toString() {
            return String.format("%s [%s] - Difficulty: %d, Objectives: %d", 
                name, archetype.getDisplayName(), difficultyLevel, objectives.size());
        }
    }
}

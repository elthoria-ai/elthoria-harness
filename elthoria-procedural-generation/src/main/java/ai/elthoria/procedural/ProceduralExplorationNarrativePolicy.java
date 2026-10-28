package ai.elthoria.procedural;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Host-neutral narrative policy for procedural exploration encounters.
 *
 * <p>It owns deterministic story hooks, secrets, rewards, read-aloud prose,
 * and GM notes. Repository-backed tables and request/response mapping remain
 * in the application host.</p>
 */
public final class ProceduralExplorationNarrativePolicy {

    private static final Map<String, Double> DIFFICULTY_MULTIPLIERS = Map.of(
            "easy", 0.5,
            "medium", 1.0,
            "hard", 1.5,
            "deadly", 2.0);

    public List<String> generateHooks(String terrain, List<String> storyResults, Random random) {
        List<String> hooks = new ArrayList<>(List.of(
                "Strange tracks suggest something large passed through recently.",
                "A faint sound can be heard from deeper within - something is moving.",
                "Old campfire remains indicate others have been here before.",
                "A partially visible inscription on the wall hints at hidden treasure.",
                "The local wildlife has gone suspiciously quiet."));
        if ("forest".equals(terrain)) {
            hooks.add("Deep claw marks on the trees suggest a territorial predator.");
        }
        if ("dungeon".equals(terrain)) {
            hooks.add("An iron door ahead bears arcane sigils that pulse with faint energy.");
        }
        if ("cave".equals(terrain)) {
            hooks.add("A warm breeze from a side passage carries the scent of sulfur.");
        }
        for (String result : storyResults) {
            hooks.add("Something unexpected: " + result);
        }
        Collections.shuffle(hooks, random);
        int count = 2 + random.nextInt(2);
        return List.copyOf(hooks.subList(0, Math.min(count, hooks.size())));
    }

    public List<String> generateSecrets(Random random) {
        List<String> secrets = new ArrayList<>(List.of(
                "A hidden passage behind a false wall leads to a treasure cache.",
                "One of the enemies carries a letter revealing a larger conspiracy.",
                "An ancient artifact is concealed beneath the floor stones.",
                "The true master of this place watches from the shadows.",
                "A trapped ally is imprisoned in a hidden chamber nearby."));
        Collections.shuffle(secrets, random);
        return List.copyOf(secrets.subList(0, 2));
    }

    public List<String> generateRewards(int partyLevel, String difficulty, Random random) {
        int goldBase = Math.max(1, partyLevel * 50);
        double multiplier = DIFFICULTY_MULTIPLIERS.getOrDefault(difficulty, 1.0);
        int gold = (int) (goldBase * multiplier) + random.nextInt(Math.max(1, goldBase / 2));
        List<String> rewards = new ArrayList<>();
        rewards.add(gold + " gold pieces");
        if ("hard".equals(difficulty) || "deadly".equals(difficulty)) {
            String[] items = {"Potion of Healing", "Scroll of Fireball", "Wand of Magic Missiles",
                    "Cloak of Protection", "Ring of Resistance", "+1 Weapon"};
            rewards.add(items[random.nextInt(items.length)]);
        }
        if ("deadly".equals(difficulty) && random.nextBoolean()) {
            String[] rareItems = {"+2 Weapon", "Amulet of Natural Armor +2", "Belt of Giant Strength",
                    "Headband of Vast Intelligence"};
            rewards.add(rareItems[random.nextInt(rareItems.length)]);
        }
        return List.copyOf(rewards);
    }

    public String generateReadAloudText(String poiName, String poiDescription, List<String> sensoryResults) {
        StringBuilder text = new StringBuilder("As you approach ").append(poiName).append(", ");
        if (poiDescription != null && !poiDescription.isEmpty()) {
            String description = poiDescription.length() > 150
                    ? poiDescription.substring(0, 150) + "..."
                    : poiDescription;
            text.append(description.toLowerCase()).append(" ");
        }
        if (!sensoryResults.isEmpty()) {
            text.append(sensoryResults.get(0).toLowerCase()).append(". ");
        } else if (poiDescription == null || poiDescription.isEmpty()) {
            text.append("the air grows heavy with anticipation. ");
        }
        return text.append("Something about this place demands caution.").toString();
    }

    public String generateGmNotes(
            String poiName,
            String poiType,
            String difficulty,
            String encounterType,
            String controllingFaction,
            Integer factionInfluence,
            List<String> existingNpcNames,
            boolean includeTraps,
            int averageLevel,
            boolean includePuzzles) {
        StringBuilder notes = new StringBuilder("Procedurally generated encounter.\n");
        if (poiName != null && !poiName.isEmpty()) {
            notes.append("Location: ").append(poiName);
            if (poiType != null) {
                notes.append(" (").append(poiType.replace("_", " ")).append(")");
            }
            notes.append("\n");
        }
        notes.append("Target difficulty: ").append(difficulty).append("\n");
        notes.append("Encounter type: ").append(encounterType).append("\n");
        if (controllingFaction != null && !controllingFaction.isEmpty()) {
            notes.append("Controlling faction: ").append(controllingFaction);
            if (factionInfluence != null) {
                notes.append(" (influence: ").append(factionInfluence).append("%)");
            }
            notes.append("\n");
        }
        if (existingNpcNames != null && !existingNpcNames.isEmpty()) {
            notes.append("Existing NPCs at location: ")
                    .append(String.join(", ", existingNpcNames)).append("\n");
        }
        if (includeTraps) {
            notes.append("Traps are present - DC ").append(12 + averageLevel / 2).append(" to detect.\n");
        }
        if (includePuzzles) {
            notes.append("Consider adding an environmental puzzle element.\n");
        }
        return notes.toString();
    }
}

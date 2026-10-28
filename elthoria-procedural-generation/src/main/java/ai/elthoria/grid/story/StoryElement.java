package ai.elthoria.grid.story;

import lombok.Data;

import java.util.*;

/**
 * Represents a story element that can be placed in the dungeon
 */
@Data
public class StoryElement {
    private String id;
    private String name;
    private String description;
    private ElementType type;
    private Set<String> tags;
    private Map<String, String> properties;
    private List<String> requirements;
    private List<String> effects;

    public enum ElementType {
        LOCATION("A significant place in the story"),
        ACTOR("A character or creature in the story"),
        OBJECT("An item or artifact in the story"),
        EVENT("Something that happens in the story"),
        ENVIRONMENTAL("Environmental storytelling element");

        private final String description;

        ElementType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public StoryElement(String id, String name, ElementType type) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.tags = new HashSet<>();
        this.properties = new HashMap<>();
        this.requirements = new ArrayList<>();
        this.effects = new ArrayList<>();
    }

    /**
     * Check if this element has a specific tag
     */
    public boolean hasTag(String tag) {
        return tags.contains(tag);
    }

    /**
     * Check if all requirements are met
     */
    public boolean requirementsMet(StoryContext context) {
        for (String requirement : requirements) {
            if (!checkRequirement(requirement, context)) {
                return false;
            }
        }
        return true;
    }

    private boolean checkRequirement(String requirement, StoryContext context) {
        // Simple requirement checking - can be expanded
        // Format: "has_element:element_id" or "has_tag:tag_name"
        if (requirement.startsWith("has_element:")) {
            String elementId = requirement.substring(12);
            return context.getStoryElements().containsKey(elementId);
        } else if (requirement.startsWith("has_tag:")) {
            String tag = requirement.substring(8);
            return !context.getElementsByTag(tag).isEmpty();
        }
        return true;
    }

    /**
     * Apply effects when this element is placed
     */
    public void applyEffects(StoryContext context) {
        for (String effect : effects) {
            applyEffect(effect, context);
        }
    }

    private void applyEffect(String effect, StoryContext context) {
        // Simple effect application - can be expanded
        // Format: "add_tag:tag_name" or "set_property:key:value"
        if (effect.startsWith("add_tag:")) {
            String tag = effect.substring(8);
            this.tags.add(tag);
        } else if (effect.startsWith("set_property:")) {
            String[] parts = effect.split(":", 3);
            if (parts.length == 3) {
                context.addProperty(parts[1], parts[2]);
            }
        } else if (effect.startsWith("narrative_beat:")) {
            String beat = effect.substring(15);
            context.addNarrativeBeat(beat);
        }
    }

    public void addTag(String tag) { this.tags.add(tag); }

    public void addProperty(String key, String value) { this.properties.put(key, value); }

    public void addRequirement(String requirement) { this.requirements.add(requirement); }

    public void addEffect(String effect) { this.effects.add(effect); }

    @Override
    public String toString() {
        return String.format("StoryElement{id='%s', name='%s', type=%s, tags=%s}", 
            id, name, type, tags);
    }
}

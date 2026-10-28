package ai.elthoria.models.dto;

import java.util.List;

/** Result of a Mythic GME NPC generation roll. */
public class NPCGenerationResult {
    public final List<String> appearances;
    public final List<String> identities;
    public final List<String> motivators;
    public final List<String> descriptors;
    public final List<String> backgrounds;
    public final List<String> traitsFlaws;
    public final List<String> skills;
    public final List<String> conversations;

    public NPCGenerationResult(List<String> appearances, List<String> identities,
                                List<String> motivators, List<String> descriptors,
                                List<String> backgrounds, List<String> traitsFlaws,
                                List<String> skills, List<String> conversations) {
        this.appearances = appearances;
        this.identities = identities;
        this.motivators = motivators;
        this.descriptors = descriptors;
        this.backgrounds = backgrounds;
        this.traitsFlaws = traitsFlaws;
        this.skills = skills;
        this.conversations = conversations;
    }
}

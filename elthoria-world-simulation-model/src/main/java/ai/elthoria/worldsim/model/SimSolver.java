package ai.elthoria.worldsim.model;

/** Policy solvers competing in weekly NPC plan arbitration. QuestNarrative replaces the otome StorytellerDirector. */
public enum SimSolver {
    UTILITY_POLICY,
    BOUNDED_GOAP,
    INFLUENCE_GRAPH_SEARCH,
    QUEST_NARRATIVE,
    GENETIC_PLAN_SEARCH,
    AMBIENT_REACTION
}

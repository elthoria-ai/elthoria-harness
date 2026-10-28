package ai.elthoria.worldsim.seeding;

/**
 * Host-neutral inputs for deterministic world completion.
 *
 * @param worldName display name used for the primary polity
 * @param maxAgents requested total agent population; non-positive values use the default
 */
public record WorldSeedOptions(String worldName, int maxAgents) {

    public static final int DEFAULT_MAX_AGENTS = 60;
    public static final int MAX_AGENTS_LIMIT = 120;

    public int effectiveMaxAgents() {
        return maxAgents > 0 ? Math.min(maxAgents, MAX_AGENTS_LIMIT) : DEFAULT_MAX_AGENTS;
    }
}

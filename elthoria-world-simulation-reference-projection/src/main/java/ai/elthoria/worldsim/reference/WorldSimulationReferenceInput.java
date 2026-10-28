package ai.elthoria.worldsim.reference;

public record WorldSimulationReferenceInput(
        String schemaVersion,
        Long simulationId,
        Long gameId,
        String name,
        int currentWeek,
        String season,
        String status,
        boolean primary
) {
}

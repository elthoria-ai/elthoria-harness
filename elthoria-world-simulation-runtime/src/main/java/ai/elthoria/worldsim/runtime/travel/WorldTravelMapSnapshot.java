package ai.elthoria.worldsim.runtime.travel;

import java.util.List;

/**
 * Immutable, persistence-neutral map projection containing only data consumed by travel policy.
 */
public record WorldTravelMapSnapshot(
        double scaleMiles,
        List<List<String>> hexGrid,
        List<Region> regions,
        List<Location> locations,
        List<PointOfInterest> pointsOfInterest,
        List<Connection> connections,
        List<Blocker> blockers,
        List<TravelModifier> travelModifiers) {

    public WorldTravelMapSnapshot {
        scaleMiles = Math.max(1.0, scaleMiles);
        hexGrid = hexGrid == null ? List.of() : hexGrid.stream()
                .map(row -> row == null ? List.<String>of() : List.copyOf(row))
                .toList();
        regions = copy(regions);
        locations = copy(locations);
        pointsOfInterest = copy(pointsOfInterest);
        connections = copy(connections);
        blockers = copy(blockers);
        travelModifiers = copy(travelModifiers);
    }

    private static <T> List<T> copy(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }

    public record Region(String terrainType, List<String> hexes) {
        public Region {
            hexes = copy(hexes);
        }
    }

    public record Location(String id, String name, String coordinate) { }

    public record PointOfInterest(String id, String name, String coordinate) { }

    public record Connection(
            String id,
            String from,
            String to,
            String type,
            String travelTime,
            String difficulty,
            String condition,
            String encounterRate) { }

    public record Blocker(String blockerType, String severity, List<String> hexes) {
        public Blocker {
            hexes = copy(hexes);
        }
    }

    public record TravelModifier(
            String terrainType,
            List<String> hexes,
            Double movementCost,
            String roadQuality,
            Double weatherModifier) {
        public TravelModifier {
            hexes = copy(hexes);
        }
    }
}

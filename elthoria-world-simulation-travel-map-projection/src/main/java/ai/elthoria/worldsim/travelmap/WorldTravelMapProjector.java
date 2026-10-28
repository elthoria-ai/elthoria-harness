package ai.elthoria.worldsim.travelmap;

import ai.elthoria.models.dto.ParsedHexMapData;
import ai.elthoria.worldsim.runtime.travel.WorldTravelMapSnapshot;

import java.util.List;
import java.util.Map;

public final class WorldTravelMapProjector {

    private WorldTravelMapProjector() {
    }

    public static WorldTravelMapSnapshot project(ParsedHexMapData map) {
        if (map == null) {
            return empty();
        }
        double scaleMiles = 6.0;
        if (map.getHeader() != null && map.getHeader().getScale() != null
                && map.getHeader().getScale().getValue() != null) {
            scaleMiles = map.getHeader().getScale().getValue();
        }
        return new WorldTravelMapSnapshot(
                scaleMiles,
                map.getHexGrid(),
                values(map.getRegions()).stream()
                        .map(region -> new WorldTravelMapSnapshot.Region(
                                region.getTerrainType(), region.getHexes()))
                        .toList(),
                values(map.getLocations()).stream()
                        .map(location -> new WorldTravelMapSnapshot.Location(
                                location.getId(), location.getName(), location.getCoordinate()))
                        .toList(),
                values(map.getPointsOfInterest()).stream()
                        .map(poi -> new WorldTravelMapSnapshot.PointOfInterest(
                                poi.getId(), poi.getName(), poi.getCoordinate()))
                        .toList(),
                values(map.getConnections()).stream()
                        .map(connection -> new WorldTravelMapSnapshot.Connection(
                                connection.getId(), connection.getFrom(), connection.getTo(),
                                connection.getType(), connection.getTravelTime(), connection.getDifficulty(),
                                connection.getCondition(), connection.getEncounterRate()))
                        .toList(),
                values(map.getBlockers()).stream()
                        .map(blocker -> new WorldTravelMapSnapshot.Blocker(
                                blocker.getBlockerType(), blocker.getSeverity(), blocker.getHexes()))
                        .toList(),
                values(map.getTravelModifiers()).stream()
                        .map(modifier -> new WorldTravelMapSnapshot.TravelModifier(
                                modifier.getTerrainType(), modifier.getHexes(), modifier.getMovementCost(),
                                modifier.getRoadQuality(), modifier.getWeatherModifier()))
                        .toList());
    }

    private static WorldTravelMapSnapshot empty() {
        return new WorldTravelMapSnapshot(6.0, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
    }

    private static <T> List<T> values(Map<String, T> entries) {
        return entries == null ? List.of() : List.copyOf(entries.values());
    }
}

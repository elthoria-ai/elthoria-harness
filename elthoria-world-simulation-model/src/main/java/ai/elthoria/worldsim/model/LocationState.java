package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Location-level physical state L^{l,(t)} (EvolvingWorld, arXiv:2607.17250 §3.1.2).
 *
 * <p>Distinct from {@link SimRegion} and {@link SimSettlement}, which model the macro-economic
 * layer (grain price, law and order). This is the layer a scene actually happens in: what the
 * room looks like right now and which objects are in it. Locations nest — a settlement holds a
 * tavern which holds a back room — so a scene can be staged at whatever granularity the cast
 * and scenario call for.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LocationState {

    private String id;

    private String name;

    /** Parent location id, or null for a top-level location. */
    private String parentLocationId;

    @Builder.Default
    private List<String> childLocationIds = new ArrayList<>();

    /** Region this location sits in; links the scene layer back to the macro layer. */
    private String regionId;

    private String settlementId;

    /** Hex coordinate "x,y" when bound to the campaign map. */
    private String hexCoordinate;

    /** Prose description of the location as it currently stands. */
    private String description;

    /** Tracked non-character entities, id -> state. */
    @Builder.Default
    private Map<String, EntityState> entities = new LinkedHashMap<>();

    /** Open-schema location attributes, e.g. lighting/crowding/access, key -> prose value. */
    @Builder.Default
    private Map<String, String> attributes = new LinkedHashMap<>();

    /** Bounded change log, newest last. */
    @Builder.Default
    private List<LocationChange> changeLog = new ArrayList<>();

    @Builder.Default
    private int lastUpdatedWeek = -1;

    /** Entities in stable id order. */
    public List<EntityState> sortedEntities() {
        return new ArrayList<>(new TreeMap<>(entities).values());
    }

    public void recordChange(LocationChange change) {
        changeLog.add(change);
        while (changeLog.size() > 24) {
            changeLog.remove(0);
        }
    }

    /** One persisted physical change to this location or one of its entities. */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class LocationChange {
        private int week;
        private String sceneId;
        private int turnIndex;
        /** Entity id when the change was scoped to one entity, else null for the location itself. */
        private String entityId;
        private String summary;
        private String causeActorId;
    }
}

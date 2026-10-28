package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Result of comparing local data with remote instance data.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RemoteDiffResult {
    private String remoteInstanceUrl;
    private String remoteInstanceName;

    @Builder.Default
    private List<EntityDiff> feats = new ArrayList<>();

    @Builder.Default
    private List<EntityDiff> spells = new ArrayList<>();

    @Builder.Default
    private List<EntityDiff> classes = new ArrayList<>();

    @Builder.Default
    private List<EntityDiff> races = new ArrayList<>();

    @Builder.Default
    private List<EntityDiff> items = new ArrayList<>();

    @Builder.Default
    private List<EntityDiff> characters = new ArrayList<>();

    @Builder.Default
    private List<EntityDiff> campaigns = new ArrayList<>();

    @Builder.Default
    private List<EntityDiff> classFeatures = new ArrayList<>();

    @Builder.Default
    private List<EntityDiff> buffs = new ArrayList<>();

    @Builder.Default
    private List<EntityDiff> resourcePools = new ArrayList<>();

    private DiffSummary summary;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class EntityDiff {
        private String entityName;
        private Long localId;
        private Long remoteId;
        private DiffType diffType;
        private String localValue; // JSON representation
        private String remoteValue; // JSON representation
        private List<FieldDiff> fieldDiffs;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class FieldDiff {
        private String fieldName;
        private String localValue;
        private String remoteValue;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class DiffSummary {
        private int featsOnlyLocal;
        private int featsOnlyRemote;
        private int featsDifferent;
        private int featsIdentical;

        private int spellsOnlyLocal;
        private int spellsOnlyRemote;
        private int spellsDifferent;
        private int spellsIdentical;

        private int classesOnlyLocal;
        private int classesOnlyRemote;
        private int classesDifferent;
        private int classesIdentical;

        private int racesOnlyLocal;
        private int racesOnlyRemote;
        private int racesDifferent;
        private int racesIdentical;

        private int itemsOnlyLocal;
        private int itemsOnlyRemote;
        private int itemsDifferent;
        private int itemsIdentical;

        private int charactersOnlyLocal;
        private int charactersOnlyRemote;
        private int charactersDifferent;
        private int charactersIdentical;

        private int campaignsOnlyLocal;
        private int campaignsOnlyRemote;
        private int campaignsDifferent;
        private int campaignsIdentical;

        private int classFeaturesOnlyLocal;
        private int classFeaturesOnlyRemote;
        private int classFeaturesDifferent;
        private int classFeaturesIdentical;

        private int buffsOnlyLocal;
        private int buffsOnlyRemote;
        private int buffsDifferent;
        private int buffsIdentical;

        private int resourcePoolsOnlyLocal;
        private int resourcePoolsOnlyRemote;
        private int resourcePoolsDifferent;
        private int resourcePoolsIdentical;

        public int getTotalOnlyRemote() {
            return featsOnlyRemote + spellsOnlyRemote + classesOnlyRemote +
                   racesOnlyRemote + itemsOnlyRemote + charactersOnlyRemote + campaignsOnlyRemote +
                   classFeaturesOnlyRemote + buffsOnlyRemote + resourcePoolsOnlyRemote;
        }

        public int getTotalDifferent() {
            return featsDifferent + spellsDifferent + classesDifferent +
                   racesDifferent + itemsDifferent + charactersDifferent + campaignsDifferent +
                   classFeaturesDifferent + buffsDifferent + resourcePoolsDifferent;
        }
    }

    public enum DiffType {
        ONLY_LOCAL,      // Exists only in local instance
        ONLY_REMOTE,     // Exists only in remote instance
        DIFFERENT,       // Exists in both but with differences
        IDENTICAL        // Exists in both and identical
    }
}

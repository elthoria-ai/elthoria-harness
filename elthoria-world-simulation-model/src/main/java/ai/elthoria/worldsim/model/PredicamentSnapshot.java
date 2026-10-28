package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** Hierarchy mapping local conflicts up to faction, regional, and global pressure. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PredicamentSnapshot {

    public enum Scope {
        Global, Regional, Faction, Local
    }

    @Builder.Default
    private int week = 0;

    @Builder.Default
    private List<Node> nodes = new ArrayList<>();

    @Builder.Default
    private List<String> rootNodeIds = new ArrayList<>();

    @Builder.Default
    private List<String> localConflictNodeIds = new ArrayList<>();

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Node {
        private String id;
        @Builder.Default
        private Scope scope = Scope.Local;
        private String label;
        private String effectSummary;
        private String playerVisibleConflict;
        private String situationId;
        @Builder.Default
        private double intensity = 0.3;
        @Builder.Default
        private double urgency = 0.3;
        @Builder.Default
        private double visibility = 0.5;
        @Builder.Default
        private int graphDistanceToGlobal = 0;
        private Integer graphDistanceToParty;
        /** Louvain community this predicament clusters into, when detection is enabled. */
        private Integer communityId;
        @Builder.Default
        private List<String> parentNodeIds = new ArrayList<>();
        @Builder.Default
        private List<String> childNodeIds = new ArrayList<>();
        @Builder.Default
        private List<String> pressureSourceIds = new ArrayList<>();
        @Builder.Default
        private List<String> affectedCharacterIds = new ArrayList<>();
        @Builder.Default
        private List<String> affectedFactionIds = new ArrayList<>();
        @Builder.Default
        private List<String> affectedRegionIds = new ArrayList<>();
        @Builder.Default
        private List<String> sourceTags = new ArrayList<>();
        @Builder.Default
        private List<Touchpoint> touchpoints = new ArrayList<>();
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Touchpoint {
        private String graphNodeId;
        private String label;
        /** Party | AffectedActor | AffectedFaction | AffectedRegion | InformationPath | GlobalParent */
        private String role;
        private String type;
        @Builder.Default
        private double strength = 0.3;
        @Builder.Default
        private double visibility = 0.5;
        @Builder.Default
        private int distance = 0;
    }
}

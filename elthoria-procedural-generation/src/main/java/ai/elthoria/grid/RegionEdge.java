package ai.elthoria.grid;

/** Helper class for connecting disconnected regions */
public class RegionEdge implements Comparable<RegionEdge> {
    int region1; // Index in the region list/centers list
    int region2; // Index in the region list/centers list
    int distance; // Manhattan distance usually

    RegionEdge(int reg1, int reg2, int d) {
        this.region1 = reg1;
        this.region2 = reg2;
        this.distance = d;
    }

    @Override
    public int compareTo(RegionEdge other) {
        return Integer.compare(this.distance, other.distance);
    }

    @Override
    public String toString() {
        return "RegionEdge{" + region1 + "<->" + region2 + ", d=" + distance + '}';
    }
}
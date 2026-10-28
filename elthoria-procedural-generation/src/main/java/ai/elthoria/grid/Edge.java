package ai.elthoria.grid;

public class Edge implements Comparable<Edge> {
    int room1; // Index in the roomCenters list
    int room2; // Index in the roomCenters list
    double distance;

    Edge(int r1, int r2, double d) {
        this.room1 = r1;
        this.room2 = r2;
        this.distance = d;
    }

    @Override
    public int compareTo(Edge other) {
        return Double.compare(this.distance, other.distance);
    }

    @Override
    public String toString() {
        return "Edge{" + room1 + "<->" + room2 + ", d=" + distance + '}';
    }
}

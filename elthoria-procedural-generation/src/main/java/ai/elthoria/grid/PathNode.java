package ai.elthoria.grid;

import ai.elthoria.grid.model.Position;

import java.util.Objects;

public class PathNode {
    Position position;
    PathNode cameFrom = null;
    int gScore = Integer.MAX_VALUE; // Cost from start
    int fScore = Integer.MAX_VALUE; // Estimated total cost (gScore + heuristic)

    PathNode(Position p) {
        this.position = p;
    }

    int getFScore() {
        return fScore;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PathNode pathNode = (PathNode) o;
        return Objects.equals(position, pathNode.position);
    }

    @Override
    public int hashCode() {
        return Objects.hash(position);
    }

    @Override
    public String toString() {
        return "PathNode{" + position + ", f=" + fScore + ", g=" + gScore +'}';
    }
}
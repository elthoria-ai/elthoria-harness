package ai.elthoria.grid.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents a multi-square obstacle like furniture in a grid
 */
@Getter
@Setter
public class Obstacle {
    private String id;
    private String type;
    private List<Position> positions;
    private Map<String, String> properties;

    @JsonCreator
    public Obstacle(@JsonProperty("id") String id,
                    @JsonProperty("type") String type,
                    @JsonProperty("positions") List<Position> positions) {
        this.id = id;
        this.type = type;
        this.positions = new ArrayList<>(positions);
        this.properties = new HashMap<>();
    }

    public Obstacle(String id, String type, List<Position> positions, Map<String, String> properties) {
        this.id = id;
        this.type = type;
        this.positions = new ArrayList<>(positions);
        this.properties = new HashMap<>(properties);
    }

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public Position getMainPosition() {
        return positions.isEmpty() ? null : positions.get(0);
    }

    public void addProperty(String key, String value) {
        properties.put(key, value);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(id).append(": ").append(type).append("\n");

        // Add positions
        sb.append("- positions:\n");
        for (Position pos : positions) {
            sb.append("  (").append(pos.getX()).append(",").append(pos.getY()).append(")\n");
        }

        // Add other properties
        for (Map.Entry<String, String> entry : properties.entrySet()) {
            sb.append("- ").append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
        }

        return sb.toString();
    }
}
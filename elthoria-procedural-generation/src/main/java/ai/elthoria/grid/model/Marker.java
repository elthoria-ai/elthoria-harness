package ai.elthoria.grid.model;

import lombok.Data;

import java.util.Date;

@Data
public class Marker {
    private String id;
    private Position position;
    private String type;
    private String symbol;
    private String color;
    private String label;
    private String notes;
    private boolean visible = true;
    private Integer zIndex;
    private Date createdAt;
    private Date updatedAt;

    public Marker() {
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }

    public Marker(String id, Position position, String type) {
        this();
        this.id = id;
        this.position = position;
        this.type = type;
    }
}

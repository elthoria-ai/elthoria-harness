package ai.elthoria.dto;

/**
 * DTO for entity stat block requests
 */
public class EntityStatBlockDTO {
    private String pathfinderText;
    private Integer x;
    private Integer y;

    public EntityStatBlockDTO() {
    }

    public EntityStatBlockDTO(String pathfinderText) {
        this.pathfinderText = pathfinderText;
    }

    public EntityStatBlockDTO(String pathfinderText, Integer x, Integer y) {
        this.pathfinderText = pathfinderText;
        this.x = x;
        this.y = y;
    }

    public String getPathfinderText() {
        return pathfinderText;
    }

    public void setPathfinderText(String pathfinderText) {
        this.pathfinderText = pathfinderText;
    }

    public Integer getX() {
        return x;
    }

    public void setX(Integer x) {
        this.x = x;
    }

    public Integer getY() {
        return y;
    }

    public void setY(Integer y) {
        this.y = y;
    }
}

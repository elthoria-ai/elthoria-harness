package ai.elthoria.worldsim.projection;

/** Host-neutral map overlay marker produced from a simulation snapshot. */
public final class WorldMapOverlay {

    private final String coordinate;
    private final String kind;
    private final String color;
    private final String label;
    private final double intensity;
    private final String refId;

    public WorldMapOverlay(
            String coordinate,
            String kind,
            String color,
            String label,
            double intensity,
            String refId) {
        this.coordinate = coordinate;
        this.kind = kind;
        this.color = color;
        this.label = label;
        this.intensity = intensity;
        this.refId = refId;
    }

    public String getCoordinate() {
        return coordinate;
    }

    public String getKind() {
        return kind;
    }

    public String getColor() {
        return color;
    }

    public String getLabel() {
        return label;
    }

    public double getIntensity() {
        return intensity;
    }

    public String getRefId() {
        return refId;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String coordinate;
        private String kind;
        private String color;
        private String label;
        private double intensity = 0.5;
        private String refId;

        public Builder coordinate(String coordinate) {
            this.coordinate = coordinate;
            return this;
        }

        public Builder kind(String kind) {
            this.kind = kind;
            return this;
        }

        public Builder color(String color) {
            this.color = color;
            return this;
        }

        public Builder label(String label) {
            this.label = label;
            return this;
        }

        public Builder intensity(double intensity) {
            this.intensity = intensity;
            return this;
        }

        public Builder refId(String refId) {
            this.refId = refId;
            return this;
        }

        public WorldMapOverlay build() {
            return new WorldMapOverlay(coordinate, kind, color, label, intensity, refId);
        }
    }
}

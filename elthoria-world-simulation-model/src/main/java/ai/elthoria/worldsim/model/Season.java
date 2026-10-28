package ai.elthoria.worldsim.model;

public enum Season {
    SPRING, SUMMER, AUTUMN, WINTER;

    public Season next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** Season for an absolute week index, 13 weeks per season starting at SPRING. */
    public static Season forWeek(int week) {
        return values()[(Math.max(0, week) / 13) % values().length];
    }
}

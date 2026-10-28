package ai.elthoria.grid.difficulty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Defines a difficulty progression profile for dungeon generation
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DifficultyProfile {
    private String name;
    private double baseDifficulty;
    private double scalingFactor;
    private double minDifficulty;
    private double maxDifficulty;
    private double variance;
    private double trapMultiplier;
    private double puzzleMultiplier;
    private ProgressionType progressionType;

    public enum ProgressionType {
        LINEAR("Steady increase in difficulty"),
        EXPONENTIAL("Rapid difficulty increase"),
        STEPPED("Difficulty increases in distinct steps"),
        WAVE("Alternating easy and hard sections"),
        CUSTOM("Custom progression curve");

        private final String description;

        ProgressionType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    // Predefined profiles
    public static DifficultyProfile EASY = new DifficultyProfile(
        "Easy", 1.0, 2.0, 0.5, 5.0, 0.2, 0.8, 0.8, ProgressionType.LINEAR
    );

    public static DifficultyProfile NORMAL = new DifficultyProfile(
        "Normal", 2.0, 5.0, 1.0, 10.0, 0.3, 1.0, 1.0, ProgressionType.LINEAR
    );

    public static DifficultyProfile HARD = new DifficultyProfile(
        "Hard", 3.0, 8.0, 2.0, 20.0, 0.4, 1.2, 1.2, ProgressionType.EXPONENTIAL
    );

    public static DifficultyProfile NIGHTMARE = new DifficultyProfile(
        "Nightmare", 5.0, 15.0, 3.0, 30.0, 0.5, 1.5, 1.5, ProgressionType.EXPONENTIAL
    );

    /**
     * Calculate difficulty at a given progression point
     */
    public double getDifficultyAtProgression(double progression) {
        double difficulty = baseDifficulty;
        
        switch (progressionType) {
            case LINEAR:
                difficulty += scalingFactor * progression;
                break;
            case EXPONENTIAL:
                difficulty *= Math.pow(1 + scalingFactor, progression);
                break;
            case STEPPED:
                int steps = 5; // Number of difficulty steps
                int currentStep = (int)(progression * steps);
                difficulty += (scalingFactor / steps) * currentStep;
                break;
            case WAVE:
                // Sin wave pattern
                difficulty += scalingFactor * (0.5 + 0.5 * Math.sin(progression * Math.PI * 4));
                break;
            case CUSTOM:
                // Can be overridden for custom curves
                difficulty += scalingFactor * progression;
                break;
        }
        
        return Math.max(minDifficulty, Math.min(maxDifficulty, difficulty));
    }

}

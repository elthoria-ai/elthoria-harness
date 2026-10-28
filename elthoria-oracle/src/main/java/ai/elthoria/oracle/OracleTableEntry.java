package ai.elthoria.oracle;

/**
 * One weighted value in an oracle table.
 */
public record OracleTableEntry(String value, double weight) {

    public OracleTableEntry {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Oracle table values must be non-blank.");
        }
        if (!Double.isFinite(weight) || weight <= 0.0) {
            throw new IllegalArgumentException("Oracle table weights must be finite and positive.");
        }
        value = value.trim();
    }

    public static OracleTableEntry uniform(String value) {
        return new OracleTableEntry(value, 1.0);
    }
}

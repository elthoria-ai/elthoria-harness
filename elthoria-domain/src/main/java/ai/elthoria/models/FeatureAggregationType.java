package ai.elthoria.models;

public enum FeatureAggregationType {
    REPLACE,  // Always use the newest value
    SUM,      // Sum up all values
    MAX,      // Use the maximum value
    MIN       // Use the minimum value
}
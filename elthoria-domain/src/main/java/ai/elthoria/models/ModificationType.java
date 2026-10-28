package ai.elthoria.models;

public enum ModificationType {
    ADDITIVE,        // Add the modifier amount to the default value
    MULTIPLICATIVE,  // Multiply the default value by the modifier amount
    OVERRIDE         // Replace the default value with the modifier amount
}

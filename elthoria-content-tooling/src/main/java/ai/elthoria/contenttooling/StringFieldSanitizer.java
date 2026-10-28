package ai.elthoria.contenttooling;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility class for sanitizing string fields to fit database column constraints.
 * Used during data import to truncate values that exceed column length limits
 * and to parse complex string values into simpler formats for database storage.
 *
 * This provides a backwards-compatible bridge that allows import of data
 * without requiring schema changes.
 */
public class StringFieldSanitizer {

    private static final Logger logger = LoggerFactory.getLogger(StringFieldSanitizer.class);

    /** Default VARCHAR length in H2/JPA when no @Column(length=...) is specified */
    public static final int DEFAULT_VARCHAR_LENGTH = 255;

    /** Pattern to extract leading number from strings like "+12 (+16 grappling)" */
    private static final Pattern LEADING_NUMBER_PATTERN = Pattern.compile("^([+-]?\\d+)");

    /**
     * Truncate a string to the default VARCHAR(255) length.
     *
     * @param value The string to truncate
     * @return The truncated string, or null if input is null
     */
    public String truncate(String value) {
        return truncate(value, DEFAULT_VARCHAR_LENGTH);
    }

    /**
     * Truncate a string to a specific maximum length.
     *
     * @param value The string to truncate
     * @param maxLength Maximum allowed length
     * @return The truncated string, or null if input is null
     */
    public String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        if (value.length() <= maxLength) {
            return value;
        }

        logger.trace("Truncating string from {} to {} characters", value.length(), maxLength);
        return value.substring(0, maxLength);
    }

    /**
     * Truncate with an ellipsis indicator when truncation occurs.
     * Useful for user-visible fields where truncation should be obvious.
     *
     * @param value The string to truncate
     * @param maxLength Maximum allowed length (including ellipsis)
     * @return The truncated string with "..." appended if truncated
     */
    public String truncateWithEllipsis(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        if (value.length() <= maxLength) {
            return value;
        }

        // Reserve space for ellipsis
        int truncateAt = Math.max(0, maxLength - 3);
        logger.trace("Truncating string with ellipsis from {} to {} characters", value.length(), maxLength);
        return value.substring(0, truncateAt) + "...";
    }

    /**
     * Truncate a string to default length, logging a warning with context.
     *
     * @param value The string to truncate
     * @param fieldName Name of the field being truncated (for logging)
     * @param entityName Name of the entity (for logging)
     * @return The truncated string
     */
    public String truncateWithWarning(String value, String fieldName, String entityName) {
        return truncateWithWarning(value, DEFAULT_VARCHAR_LENGTH, fieldName, entityName);
    }

    /**
     * Truncate a string to a specific length, logging a warning with context.
     *
     * @param value The string to truncate
     * @param maxLength Maximum allowed length
     * @param fieldName Name of the field being truncated (for logging)
     * @param entityName Name of the entity (for logging)
     * @return The truncated string
     */
    public String truncateWithWarning(String value, int maxLength, String fieldName, String entityName) {
        if (value == null) {
            return null;
        }
        if (value.length() <= maxLength) {
            return value;
        }

        logger.warn("Truncating {} for '{}': {} -> {} chars",
                    fieldName, entityName, value.length(), maxLength);
        return value.substring(0, maxLength);
    }

    /**
     * Extract the first number from a complex string.
     * For example, "+12 (+16 grappling)" returns "+12".
     * Used when database column is VARCHAR but may have been INT in older schema.
     *
     * @param value The string containing a number
     * @return The extracted number as a string, or the original value if no number found
     */
    public String extractLeadingNumber(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }

        Matcher matcher = LEADING_NUMBER_PATTERN.matcher(value.trim());
        if (matcher.find()) {
            return matcher.group(1);
        }

        // If no leading number, return original (may fail at DB level, but that's expected)
        return value;
    }

    /**
     * Parse an integer from a complex string, returning 0 if parsing fails.
     * For example, "+12 (+16 grappling)" returns 12.
     *
     * @param value The string containing a number
     * @return The parsed integer, or 0 if parsing fails
     */
    public int parseIntSafe(String value) {
        if (value == null || value.isEmpty()) {
            return 0;
        }

        String extracted = extractLeadingNumber(value.trim());
        try {
            return Integer.parseInt(extracted);
        } catch (NumberFormatException e) {
            logger.trace("Could not parse integer from '{}', returning 0", value);
            return 0;
        }
    }

    /**
     * Sanitize a numeric string field that might contain complex values.
     * Extracts just the leading number portion and truncates if necessary.
     *
     * @param value The string to sanitize
     * @return The sanitized numeric string
     */
    public String sanitizeNumericString(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }

        // First extract the leading number
        String extracted = extractLeadingNumber(value.trim());

        // Then truncate to VARCHAR limit
        return truncate(extracted);
    }
}

package ai.elthoria.contenttooling.table;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses repository-neutral weighted tables from simple markdown and CSV text.
 *
 * <p>The parser deliberately has no state and does not perform I/O. Blank input
 * produces an empty table. Invalid structured rows are ignored, while
 * non-numeric markdown pipe rows retain the source row as a plain value.</p>
 */
public final class WeightedTableParser {

    private static final Pattern MARKDOWN_SEPARATOR =
            Pattern.compile("^\\|?[\\s\\-:|]+\\|?$");
    private static final Pattern MARKDOWN_RANGE =
            Pattern.compile("^(\\d+)\\s*-\\s*(\\d+)$");
    private static final Pattern INTEGER = Pattern.compile("^[+-]?\\d+$");
    private static final Pattern DICE = Pattern.compile("^\\d*[dD]\\d+$");
    private static final Set<String> CSV_WEIGHT_HEADERS = Set.of(
            "#", "chance", "d20", "dice", "range", "roll", "roll range", "weight");
    private static final Set<String> CSV_VALUE_HEADERS = Set.of(
            "description", "entry", "name", "outcome", "result", "value");

    public WeightedTable<String> parseMarkdown(String content) {
        List<WeightedEntry<String>> entries = new ArrayList<>();
        if (content == null || content.isBlank()) {
            return new WeightedTable<>(entries);
        }

        boolean headerSkipped = false;
        boolean separatorSeen = false;

        for (String rawLine : content.split("\\R", -1)) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                continue;
            }

            if (MARKDOWN_SEPARATOR.matcher(line).matches()) {
                separatorSeen = true;
                continue;
            }

            if (!line.contains("|")) {
                if (!isMarkdownComment(line)) {
                    entries.add(new WeightedEntry<>(line, 1));
                }
                continue;
            }

            List<String> cells = markdownCells(line);
            if (cells.isEmpty()) {
                continue;
            }

            if (!separatorSeen && !headerSkipped && looksLikeHeader(cells.get(0))) {
                headerSkipped = true;
                continue;
            }

            MarkdownEntry parsed = parseMarkdownRow(cells);
            if (parsed != null && !parsed.value().isEmpty()) {
                entries.add(new WeightedEntry<>(parsed.value(), parsed.weight()));
            }
        }

        return new WeightedTable<>(entries);
    }

    public WeightedTable<String> parseCsv(String content) {
        List<WeightedEntry<String>> entries = new ArrayList<>();
        if (content == null || content.isBlank()) {
            return new WeightedTable<>(entries);
        }

        boolean headerSkipped = false;
        for (String rawLine : content.split("\\R", -1)) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                continue;
            }

            List<String> cells = splitCsvLine(line);
            if (cells == null || cells.isEmpty()) {
                continue;
            }

            if (!headerSkipped && looksLikeCsvHeader(cells)) {
                headerSkipped = true;
                continue;
            }

            CsvEntry parsed = parseCsvRow(cells);
            if (parsed != null && !parsed.value().isEmpty()) {
                entries.add(new WeightedEntry<>(parsed.value(), parsed.weight()));
            }
        }

        return new WeightedTable<>(entries);
    }

    private static MarkdownEntry parseMarkdownRow(List<String> cells) {
        if (cells.size() == 1) {
            return new MarkdownEntry(cells.get(0), 1);
        }

        String first = cells.get(0);
        Matcher rangeMatcher = MARKDOWN_RANGE.matcher(first);
        if (rangeMatcher.matches()) {
            try {
                long start = Long.parseLong(rangeMatcher.group(1));
                long end = rangeMatcher.group(2) == null
                        ? start
                        : Long.parseLong(rangeMatcher.group(2));
                long width = Math.abs(end - start) + 1L;
                if (width > Integer.MAX_VALUE) {
                    return null;
                }
                return new MarkdownEntry(cells.get(1), (int) width);
            } catch (NumberFormatException exception) {
                return null;
            }
        }

        if (DICE.matcher(first).matches()) {
            return new MarkdownEntry(cells.get(1), 1);
        }

        if (INTEGER.matcher(first).matches()) {
            try {
                return new MarkdownEntry(cells.get(1), Integer.parseInt(first));
            } catch (NumberFormatException exception) {
                return null;
            }
        }

        return new MarkdownEntry(String.join(" | ", cells), 1);
    }

    private static CsvEntry parseCsvRow(List<String> cells) {
        if (cells.size() == 1) {
            return new CsvEntry(cells.get(0), 1);
        }

        String first = cells.get(0).trim();
        String second = cells.get(1).trim();

        if (INTEGER.matcher(first).matches()) {
            try {
                return new CsvEntry(second, Integer.parseInt(first));
            } catch (NumberFormatException exception) {
                return null;
            }
        }

        if (INTEGER.matcher(second).matches()) {
            try {
                return new CsvEntry(first, Integer.parseInt(second));
            } catch (NumberFormatException exception) {
                return null;
            }
        }

        return new CsvEntry(String.join(", ", cells), 1);
    }

    private static List<String> markdownCells(String line) {
        String body = line;
        if (body.startsWith("|")) {
            body = body.substring(1);
        }
        if (body.endsWith("|")) {
            body = body.substring(0, body.length() - 1);
        }

        List<String> cells = new ArrayList<>();
        for (String cell : body.split("\\|", -1)) {
            String trimmed = cell.trim();
            if (!trimmed.isEmpty()) {
                cells.add(trimmed);
            }
        }
        return cells;
    }

    /**
     * Splits one CSV record and handles quoted commas and escaped quotes.
     * An unterminated quoted field is considered malformed and skipped.
     */
    private static List<String> splitCsvLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char character = line.charAt(i);
            if (character == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (character == ',' && !inQuotes) {
                cells.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(character);
            }
        }

        if (inQuotes) {
            return null;
        }

        cells.add(current.toString().trim());
        return cells;
    }

    private static boolean looksLikeHeader(String firstCell) {
        return looksLikeHeaderToken(firstCell);
    }

    private static boolean looksLikeCsvHeader(List<String> cells) {
        String first = normalizeHeader(cells.get(0));
        if (cells.size() == 1) {
            return CSV_WEIGHT_HEADERS.contains(first) || CSV_VALUE_HEADERS.contains(first);
        }

        String second = normalizeHeader(cells.get(1));
        return (CSV_WEIGHT_HEADERS.contains(first) && CSV_VALUE_HEADERS.contains(second))
                || (CSV_VALUE_HEADERS.contains(first) && CSV_WEIGHT_HEADERS.contains(second));
    }

    private static String normalizeHeader(String cell) {
        return cell.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean looksLikeHeaderToken(String cell) {
        String normalized = cell.toLowerCase(Locale.ROOT);
        return normalized.contains("roll")
                || normalized.contains("d20")
                || normalized.contains("result")
                || normalized.contains("weight")
                || normalized.contains("entry")
                || normalized.contains("#")
                || normalized.contains("dice")
                || normalized.contains("outcome")
                || normalized.equals("value")
                || normalized.contains("value");
    }

    private static boolean isMarkdownComment(String line) {
        return line.startsWith("#") || line.startsWith("<!--");
    }

    private record MarkdownEntry(String value, int weight) {
    }

    private record CsvEntry(String value, int weight) {
    }
}

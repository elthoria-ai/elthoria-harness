package ai.elthoria.contenttooling.table;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WeightedTableParserTest {

    private final WeightedTableParser parser = new WeightedTableParser();

    @Test
    void markdownParsesHeadersRangesDicePlainLinesAndComments() {
        String markdown = """
                # Encounter table
                | Roll | Outcome |
                |:-----|:--------|
                | 1-5 | Common |
                | d20 | Rare |
                | 3 | Weighted |
                plain line

                <!-- hidden comment -->
                """;

        WeightedTable<String> table = parser.parseMarkdown(markdown);

        assertEquals(
                List.of(
                        new WeightedEntry<>("Common", 5),
                        new WeightedEntry<>("Rare", 1),
                        new WeightedEntry<>("Weighted", 3),
                        new WeightedEntry<>("plain line", 1)),
                table.entries());
    }

    @Test
    void markdownKeepsNonNumericPipeRowsAsPlainValuesAndSupportsDescendingRanges() {
        WeightedTable<String> table = parser.parseMarkdown("""
                | 5-1 | Descending |
                | first | second |
                """);

        assertEquals(List.of(
                new WeightedEntry<>("Descending", 5),
                new WeightedEntry<>("first | second", 1)), table.entries());
    }

    @Test
    void markdownSkipsMalformedRowsAndBlankOrNullInputIsEmpty() {
        WeightedTable<String> malformed = parser.parseMarkdown("""
                | 999999999999999999999-1 | Too large |
                | 2 | Good |
                """);

        assertEquals(List.of(new WeightedEntry<>("Good", 2)), malformed.entries());
        assertEquals(List.of(), parser.parseMarkdown("").entries());
        assertEquals(List.of(), parser.parseMarkdown(" \n\t ").entries());
        assertEquals(List.of(), parser.parseMarkdown(null).entries());
    }

    @Test
    void csvSupportsBothColumnOrdersHeadersQuotedCommasAndPlainValues() {
        WeightedTable<String> table = parser.parseCsv("""
                weight,value
                2,Alpha
                "Beta, with comma",3
                Gamma,4
                Delta
                """);

        assertEquals(List.of(
                new WeightedEntry<>("Alpha", 2),
                new WeightedEntry<>("Beta, with comma", 3),
                new WeightedEntry<>("Gamma", 4),
                new WeightedEntry<>("Delta", 1)), table.entries());

        WeightedTable<String> reversed = parser.parseCsv("""
                value,weight
                "A, comma",5
                """);
        assertEquals(List.of(new WeightedEntry<>("A, comma", 5)), reversed.entries());

        WeightedTable<String> headerless = parser.parseCsv("first,value");
        assertEquals(List.of(new WeightedEntry<>("first, value", 1)), headerless.entries());
    }

    @Test
    void csvSkipsUnterminatedQuotesAndMalformedNumericRows() {
        WeightedTable<String> table = parser.parseCsv("""
                2,Good
                999999999999999999999,Bad
                "unterminated,4
                """);

        assertEquals(List.of(new WeightedEntry<>("Good", 2)), table.entries());
        assertEquals(List.of(), parser.parseCsv(null).entries());
        assertEquals(List.of(), parser.parseCsv(" \n\t ").entries());
    }
}

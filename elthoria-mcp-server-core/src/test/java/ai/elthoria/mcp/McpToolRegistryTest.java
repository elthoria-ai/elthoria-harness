package ai.elthoria.mcp;

import ai.elthoria.mcp.spi.McpToolProvider;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class McpToolRegistryTest {

    @SuppressWarnings("unchecked")
    private ObjectProvider<McpToolProvider> providerOf(McpToolProvider... providers) {
        ObjectProvider<McpToolProvider> op = Mockito.mock(ObjectProvider.class);
        when(op.orderedStream()).thenReturn(Stream.of(providers));
        return op;
    }

    private McpServerFeatures.SyncToolSpecification spec(String name) {
        return new McpServerFeatures.SyncToolSpecification(
                new Tool(name, "d", "{}"), (exchange, args) -> null);
    }

    @Test
    void aggregatesToolsFromAllProvidersInOrder() {
        McpToolRegistry registry = new McpToolRegistry(
                providerOf(() -> List.of(spec("a"), spec("b")), () -> List.of(spec("c"))),
                new com.fasterxml.jackson.databind.ObjectMapper());

        List<McpServerFeatures.SyncToolSpecification> all = registry.aggregateSpecifications();
        assertEquals(3, all.size());
        assertEquals("a", all.get(0).tool().name());
        assertEquals("c", all.get(2).tool().name());
    }

    @Test
    void skipsProvidersReturningNullOrEmpty() {
        McpToolRegistry registry = new McpToolRegistry(
                providerOf(() -> null, List::of, () -> List.of(spec("only"))),
                new com.fasterxml.jackson.databind.ObjectMapper());

        List<McpServerFeatures.SyncToolSpecification> all = registry.aggregateSpecifications();
        assertEquals(1, all.size());
        assertEquals("only", all.get(0).tool().name());
    }
}

package ai.elthoria.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class McpToolWrapperTest {

    private RecordingTransactionManager transactionManager;
    private McpToolWrapper wrapper;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        McpActionLogService actionLogService = new McpActionLogService(objectMapper);
        actionLogService.initialize();
        wrapper = new McpToolWrapper(actionLogService, objectMapper);
        transactionManager = new RecordingTransactionManager();
        ReflectionTestUtils.setField(
                wrapper, "transactionTemplate", new TransactionTemplate(transactionManager));
    }

    @Test
    void rollsBackAReadWrapperWhenTheHandlerReturnsAnErrorResult() {
        McpSchema.Tool tool = new McpSchema.Tool(
                "failing_read", "test", "{\"type\":\"object\"}");

        wrapper.wrap(tool, (exchange, args) -> McpToolRegistry.errorResult("nope"))
                .call().apply(null, Map.of());

        assertTrue(transactionManager.rolledBack);
        assertFalse(transactionManager.committed);
    }

    @Test
    void rollsBackAnUndoableWrapperWhenTheHandlerReturnsAnErrorResult() {
        McpSchema.Tool tool = new McpSchema.Tool(
                "failing_write", "test", "{\"type\":\"object\"}");

        wrapper.wrapUndoable(tool, (exchange, args) ->
                        McpToolWrapper.UndoableResult.notUndoable(
                                McpToolRegistry.errorResult("nope")))
                .call().apply(null, Map.of());

        assertTrue(transactionManager.rolledBack);
        assertFalse(transactionManager.committed);
    }

    @Test
    void commitsSuccessfulToolResults() {
        McpSchema.Tool tool = new McpSchema.Tool(
                "successful_read", "test", "{\"type\":\"object\"}");

        wrapper.wrap(tool, (exchange, args) ->
                        McpToolRegistry.successResult(Map.of("ok", true), new ObjectMapper()))
                .call().apply(null, Map.of());

        assertTrue(transactionManager.committed);
        assertFalse(transactionManager.rolledBack);
    }

    private static final class RecordingTransactionManager
            extends AbstractPlatformTransactionManager {
        private boolean committed;
        private boolean rolledBack;

        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) {
            // No backing resource is needed; this manager records completion semantics only.
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) {
            committed = true;
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) {
            rolledBack = true;
        }
    }
}

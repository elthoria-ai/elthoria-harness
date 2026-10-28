package ai.elthoria.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.mcp.McpActionLogService.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.BiFunction;

/**
 * Wrapper for MCP tools that adds automatic logging and undo support.
 *
 * Usage:
 * Instead of creating a SyncToolSpecification directly, use:
 * mcpToolWrapper.wrap(tool, handler)
 *
 * Or for undoable tools:
 * mcpToolWrapper.wrapUndoable(tool, handler, undoInfoProvider)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class McpToolWrapper {

    private final McpActionLogService actionLogService;
    private final ObjectMapper objectMapper;
    @Autowired(required = false)
    private TransactionTemplate transactionTemplate;

    /**
     * Wrap a tool handler with automatic logging (read-only tools).
     *
     * @param tool The tool definition
     * @param handler The original handler
     * @return Wrapped tool specification with logging
     */
    public McpServerFeatures.SyncToolSpecification wrap(
            Tool tool,
            BiFunction<Object, Map<String, Object>, CallToolResult> handler) {

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    ActionLogEntry logEntry = actionLogService.logActionStart(tool.name(), args);

                    try {
                        CallToolResult result = executeWithTransaction(() -> handler.apply(exchange, args));

                        if (result.isError() != null && result.isError()) {
                            String errorMsg = extractErrorMessage(result);
                            actionLogService.logActionFailure(logEntry.getId(), errorMsg);
                        } else {
                            actionLogService.logActionSuccess(logEntry.getId(), extractResultContent(result), null);
                        }

                        return result;
                    } catch (Exception e) {
                        actionLogService.logActionFailure(logEntry.getId(), e.getMessage());
                        throw e;
                    }
                }
        );
    }

    /**
     * Wrap a tool handler with automatic logging and undo support (write tools).
     *
     * @param tool The tool definition
     * @param handler The original handler that returns both result and undo info
     * @return Wrapped tool specification with logging and undo support
     */
    public McpServerFeatures.SyncToolSpecification wrapUndoable(
            Tool tool,
            BiFunction<Object, Map<String, Object>, UndoableResult> handler) {

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    ActionLogEntry logEntry = actionLogService.logActionStart(tool.name(), args);

                    try {
                        UndoableResult undoableResult = executeWithTransaction(() -> handler.apply(exchange, args));
                        CallToolResult result = undoableResult.result();

                        if (result.isError() != null && result.isError()) {
                            String errorMsg = extractErrorMessage(result);
                            actionLogService.logActionFailure(logEntry.getId(), errorMsg);
                        } else {
                            actionLogService.logActionSuccess(
                                    logEntry.getId(),
                                    extractResultContent(result),
                                    undoableResult.undoInfo()
                            );
                        }

                        return result;
                    } catch (Exception e) {
                        actionLogService.logActionFailure(logEntry.getId(), e.getMessage());
                        throw e;
                    }
                }
        );
    }

    /**
     * Create undo info for a CREATE operation (undone by DELETE)
     */
    public static UndoInfo createUndoInfo(String entityType, Long entityId) {
        return UndoInfo.builder()
                .undoType(UndoType.DELETE)
                .entityType(entityType)
                .entityId(entityId)
                .build();
    }

    /**
     * Create undo info for a DELETE operation (undone by RESTORE)
     */
    public static UndoInfo deleteUndoInfo(String entityType, Object previousState) {
        return UndoInfo.builder()
                .undoType(UndoType.RESTORE)
                .entityType(entityType)
                .previousState(previousState)
                .build();
    }

    /**
     * Create undo info for an UPDATE operation (undone by REVERT)
     */
    public static UndoInfo updateUndoInfo(String entityType, Long entityId, Object previousState) {
        return UndoInfo.builder()
                .undoType(UndoType.REVERT)
                .entityType(entityType)
                .entityId(entityId)
                .previousState(previousState)
                .build();
    }

    /**
     * Create undo info for adding a relation (undone by REMOVE_RELATION)
     */
    public static UndoInfo addRelationUndoInfo(String relationType, Map<String, Object> params) {
        return UndoInfo.builder()
                .undoType(UndoType.REMOVE_RELATION)
                .entityType(relationType)
                .undoParameters(params)
                .build();
    }

    /**
     * Create undo info for removing a relation (undone by ADD_RELATION)
     */
    public static UndoInfo removeRelationUndoInfo(String relationType, Map<String, Object> params) {
        return UndoInfo.builder()
                .undoType(UndoType.ADD_RELATION)
                .entityType(relationType)
                .undoParameters(params)
                .build();
    }

    /**
     * Result container for undoable operations
     */
    public record UndoableResult(CallToolResult result, UndoInfo undoInfo) {
        public static UndoableResult of(CallToolResult result, UndoInfo undoInfo) {
            return new UndoableResult(result, undoInfo);
        }

        public static UndoableResult notUndoable(CallToolResult result) {
            return new UndoableResult(result, null);
        }
    }

    private String extractErrorMessage(CallToolResult result) {
        if (result.content() != null && !result.content().isEmpty()) {
            Object first = result.content().get(0);
            if (first instanceof TextContent tc) {
                return tc.text();
            }
        }
        return "Unknown error";
    }

    private String extractResultContent(CallToolResult result) {
        if (result.content() != null && !result.content().isEmpty()) {
            Object first = result.content().get(0);
            if (first instanceof TextContent tc) {
                String text = tc.text();
                // Truncate long results
                if (text.length() > 500) {
                    return text.substring(0, 497) + "...";
                }
                return text;
            }
        }
        return null;
    }

    private <T> T executeWithTransaction(Callable<T> action) {
        try {
            if (transactionTemplate == null) {
                return action.call();
            }
            return transactionTemplate.execute(status -> {
                try {
                    T result = action.call();
                    if (isErrorOutcome(result)) {
                        // Tool handlers deliberately translate validation failures into
                        // CallToolResult errors. Those are still failed transactions and
                        // must not commit writes performed before the failure was found.
                        status.setRollbackOnly();
                    }
                    return result;
                } catch (RuntimeException e) {
                    throw e;
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static boolean isErrorOutcome(Object result) {
        if (result instanceof CallToolResult callToolResult) {
            return Boolean.TRUE.equals(callToolResult.isError());
        }
        if (result instanceof UndoableResult undoableResult) {
            return undoableResult.result() != null
                    && Boolean.TRUE.equals(undoableResult.result().isError());
        }
        return false;
    }
}

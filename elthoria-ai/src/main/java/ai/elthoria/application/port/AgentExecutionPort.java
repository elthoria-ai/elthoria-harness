package ai.elthoria.application.port;

import ai.elthoria.contracts.agents.AgentExecutionEvent;
import ai.elthoria.contracts.agents.AgentExecutionResult;
import ai.elthoria.contracts.agents.AgentProviderDefinition;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Application boundary for executing an agent and controlling its active process.
 */
public interface AgentExecutionPort {

    CompletableFuture<AgentExecutionResult> execute(
            AgentProviderDefinition agent,
            String prompt,
            Consumer<String> streamHandler);

    CompletableFuture<AgentExecutionResult> execute(
            AgentProviderDefinition agent,
            String prompt,
            Consumer<String> streamHandler,
            BiConsumer<String, AgentExecutionEvent> eventHandler);

    String activeProcessId();

    boolean terminateProcess(String processId);
}

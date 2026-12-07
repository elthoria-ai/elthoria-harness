package ai.elthoria.application.adapter;

import ai.elthoria.application.port.AgentExecutionPort;
import ai.elthoria.contracts.agents.AgentExecutionEvent;
import ai.elthoria.contracts.agents.AgentExecutionResult;
import ai.elthoria.contracts.agents.AgentProviderDefinition;
import ai.elthoria.services.agent.CliAgentService;
import ai.elthoria.services.agent.ClaudeStreamParser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Compatibility adapter that preserves the existing CLI runner behind the
 * provider-neutral agent execution port.
 */
@Service
@RequiredArgsConstructor
public class AgentExecutionAdapter implements AgentExecutionPort {

    private final CliAgentService cliAgentService;

    @Override
    public CompletableFuture<AgentExecutionResult> execute(
            AgentProviderDefinition agent,
            String prompt,
            Consumer<String> streamHandler) {
        return execute(agent, prompt, streamHandler, null);
    }

    @Override
    public CompletableFuture<AgentExecutionResult> execute(
            AgentProviderDefinition agent,
            String prompt,
            Consumer<String> streamHandler,
            BiConsumer<String, AgentExecutionEvent> eventHandler) {
        BiConsumer<String, ClaudeStreamParser.ParseResult> legacyHandler = eventHandler == null
                ? null
                : (eventType, parseResult) -> eventHandler.accept(eventType, toContract(parseResult));

        return cliAgentService.execute(
                        AgentRegistryAdapter.toEntity(agent),
                        prompt,
                        streamHandler,
                        legacyHandler)
                .thenApply(AgentExecutionAdapter::toContract);
    }

    @Override
    public String activeProcessId() {
        return cliAgentService.getActiveProcessId();
    }

    @Override
    public boolean terminateProcess(String processId) {
        return cliAgentService.terminateProcess(processId);
    }

    static AgentExecutionResult toContract(CliAgentService.CliResponse response) {
        return new AgentExecutionResult(
                response.getContent(),
                response.getTokenCount(),
                response.getLatencyMs(),
                response.isSuccess(),
                response.getError(),
                response.isRateLimitDetected(),
                response.getRateLimitMessage(),
                response.getModifiedFiles(),
                response.getDurationMs(),
                response.getCostUsd(),
                response.getNumTurns(),
                response.getProcessId());
    }

    static AgentExecutionEvent toContract(ClaudeStreamParser.ParseResult event) {
        if (event == null) {
            return null;
        }
        return new AgentExecutionEvent(
                event.type(),
                event.textContent(),
                event.isResult(),
                event.isError(),
                event.durationMs(),
                event.costUsd(),
                event.numTurns(),
                event.toolName(),
                event.toolInput(),
                event.toolUseId(),
                event.toolResultContent(),
                event.inputTokens(),
                event.outputTokens(),
                event.totalTokens());
    }
}

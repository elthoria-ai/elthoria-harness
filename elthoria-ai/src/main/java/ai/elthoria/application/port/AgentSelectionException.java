package ai.elthoria.application.port;

import java.util.List;

/**
 * Provider-neutral failure raised when no configured agent can handle a request.
 */
public class AgentSelectionException extends RuntimeException {

    private final List<String> triedAgents;

    public AgentSelectionException(String message, List<String> triedAgents) {
        super(message);
        this.triedAgents = triedAgents == null ? List.of() : List.copyOf(triedAgents);
    }

    public List<String> triedAgents() {
        return triedAgents;
    }
}

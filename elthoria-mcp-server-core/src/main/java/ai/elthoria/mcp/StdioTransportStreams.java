package ai.elthoria.mcp;

import java.io.InputStream;
import java.io.OutputStream;

/**
 * Preserves the real process streams used by MCP stdio while redirecting incidental
 * application output away from the JSON-RPC channel.
 *
 * <p>The standalone launcher calls {@link #isolateProtocolStreams()} before Spring
 * or Campaign Builder starts any background work. The MCP SDK receives the saved
 * stdout explicitly; later {@code System.out.println(...)} calls are routed to
 * stderr instead of corrupting protocol messages.</p>
 */
public final class StdioTransportStreams {

    private static InputStream protocolInput = System.in;
    private static OutputStream protocolOutput = System.out;
    private static boolean isolated;

    private StdioTransportStreams() {
    }

    public static synchronized void isolateProtocolStreams() {
        if (isolated) {
            return;
        }
        protocolInput = System.in;
        protocolOutput = System.out;
        System.setOut(System.err);
        isolated = true;
    }

    static synchronized InputStream protocolInput() {
        return protocolInput;
    }

    static synchronized OutputStream protocolOutput() {
        return protocolOutput;
    }
}

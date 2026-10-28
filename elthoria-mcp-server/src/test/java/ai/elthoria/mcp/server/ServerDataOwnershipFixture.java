package ai.elthoria.mcp.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** Plain-Java subprocess fixture: deliberately no Spring, model or database classes. */
public final class ServerDataOwnershipFixture {
    private static final String[] STDIO = {"--mcp.server.transport=stdio"};

    public static void main(String[] args) throws Exception {
        String mode = args[0];
        Path data = Path.of(args[1]);
        Path state = Path.of(args[2]);
        AutoCloseable ownership;
        try {
            ownership = acquire(mode, data, state);
        } catch (IOException refused) {
            if (!refused.getMessage().contains("Another Elthoria server already owns")) {
                throw refused;
            }
            System.out.println("REFUSED");
            return;
        }
        try (ownership) {
            // This stands in for application startup. A refused process must never reach it.
            Files.createDirectories(state);
            Files.writeString(state.resolve("started"), mode, StandardCharsets.UTF_8);
            System.out.println("OWNED");
            try (BufferedReader commands = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
                String command;
                while ((command = commands.readLine()) != null && !command.equals("CLOSE")) {
                    if (!command.equals("DUPLICATE")) {
                        throw new IllegalArgumentException("Unknown fixture command");
                    }
                    try (AutoCloseable duplicate = acquire(opposite(mode), data, state.resolve("duplicate"))) {
                        throw new AssertionError("Same-JVM opposite entry path acquired a second ownership");
                    } catch (IOException refused) {
                        if (!refused.getMessage().contains("Another Elthoria server already owns")) {
                            throw refused;
                        }
                        System.out.println("GUARDED");
                    }
                }
            }
        }
        System.out.println("CLOSED");
    }

    static AutoCloseable acquire(String mode, Path data, Path state) throws IOException {
        return switch (mode) {
            case "ordinary" -> ServerDataOwnership.prepareOrdinary(Map.of(
                    ServerDataOwnership.LOCK_ENV, data.resolve(ServerDataOwnership.LOCK_FILE).toString()));
            case "product" -> ProductMcpBootstrap.prepare(Map.of(
                    "ELTHORIA_PRODUCT_BOOTSTRAP", "true",
                    "ELTHORIA_KOMPILE_HARNESS_CHILD", "true",
                    "ELTHORIA_HOME", state.resolve("home").toString(),
                    "ELTHORIA_DATA_DIR", data.toString(),
                    "ELTHORIA_RUNTIME_DIR", state.resolve("runtime").toString(),
                    "ELTHORIA_WORKSPACE", state.resolve("workspace").toString()), STDIO);
            default -> throw new IllegalArgumentException("Unknown fixture mode: " + mode);
        };
    }

    static String opposite(String mode) {
        return mode.equals("ordinary") ? "product" : "ordinary";
    }
}

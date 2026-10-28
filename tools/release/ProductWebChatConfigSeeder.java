import ai.kompile.cli.main.chat.config.ChatConfig;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;

/** Test-only canonical config writer. Compile against the explicit candidate CLI JAR.
 * No credentials, model discovery, inference, runtime bootstrap, or global writes.
 * Invocation: java -cp <compiled-helper-dir>:<candidate-cli.jar>
 * ProductWebChatConfigSeeder <owned-workspace> <literal-loopback-v1-endpoint>
 */
public final class ProductWebChatConfigSeeder {
    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("Expected workspace and loopback endpoint");
        Path root = Path.of(args[0]).toRealPath();
        Path home = Path.of(System.getProperty("user.home")).toRealPath();
        if (!root.startsWith(home.getParent()) || root.equals(home))
            throw new IllegalArgumentException("Workspace must share the disposable qualification root");
        URI endpoint = URI.create(args[1]);
        if (!"http".equals(endpoint.getScheme()) || !"127.0.0.1".equals(endpoint.getHost())
                || endpoint.getPort() <= 0 || !"/v1".equals(endpoint.getPath())
                || endpoint.getUserInfo() != null || endpoint.getQuery() != null || endpoint.getFragment() != null)
            throw new IllegalArgumentException("Only the scripted loopback /v1 endpoint is allowed");
        ChatConfig config = new ChatConfig("custom", null, "elthoria-scripted-acceptance", endpoint.toString());
        config.setAuthenticationMethod("none");
        config.setChatMode("standard");
        config.setDefaultRag(false);
        config.setDefaultMemory(false);
        // The scripted provider declares its fixture limits. Unknown real servers must
        // not be assigned these values; model/provider qualification is a separate gate.
        // The long authority scenario is not a summarizer/model-quality fixture.
        // This scripted peer accepts bounded 16MiB requests; keep its complete tool
        // transcript within an explicitly declared context, not an unknown-model fallback.
        config.setContextWindowTokens(262144);
        config.setMaxOutputTokens(4096);
        config.saveProject(root);
        Path file = ChatConfig.projectConfigPath(root);
        Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"));
        ChatConfig loaded = ChatConfig.loadProject(root);
        if (loaded == null || !loaded.isValid() || !"custom".equals(loaded.getProvider())
                || !endpoint.toString().equals(loaded.getBaseUrl()) || loaded.getApiKey() != null
                || loaded.getContextWindowTokens() != 262144 || loaded.getMaxOutputTokens() != 4096)
            throw new IllegalStateException("Candidate canonical ChatConfig round trip failed");
        System.out.println("canonical-project-config-ready");
    }
}

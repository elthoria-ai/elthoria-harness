package ai.elthoria.services;

import ai.elthoria.config.KompileProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Owns an optional focused Kompile Chat child process.
 *
 * <p>The child is deliberately configured as an external artifact (normally
 * {@code kompile-app-chat-*-exec.jar} or a native executable). Elthoria does
 * not depend on Kompile classes and its uber jar remains self-contained.</p>
 */
@Slf4j
@Service
public class ManagedKompileChatProcessManager {

    private final KompileProperties properties;
    private volatile Process process;
    private volatile boolean ready;
    private volatile String lastError;

    public ManagedKompileChatProcessManager(KompileProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    public void initialize() {
        if (!properties.isManagedChatEnabled()) {
            log.debug("Managed Kompile Chat is disabled");
            return;
        }
        try {
            start();
        } catch (RuntimeException e) {
            lastError = e.getMessage();
            if (properties.isManagedChatFailOnStartupError()) {
                throw e;
            }
            log.error("Managed Kompile Chat failed to start; continuing without it: {}", e.getMessage(), e);
        }
    }

    @PreDestroy
    public void shutdown() {
        stop();
    }

    /**
     * Starts the configured child and waits for its focused-chat health endpoint.
     */
    public synchronized void start() {
        if (!properties.isManagedChatEnabled()) {
            return;
        }
        if (process != null && process.isAlive()) {
            return;
        }

        List<String> command = commandForLaunch();
        if (command.isEmpty()) {
            throw new IllegalStateException("Managed Kompile Chat command is empty");
        }

        ProcessBuilder builder = new ProcessBuilder(command);
        String workingDirectory = properties.getManagedChatWorkingDirectory();
        if (workingDirectory != null && !workingDirectory.isBlank()) {
            Path directory = resolvePath(workingDirectory);
            if (!Files.isDirectory(directory)) {
                throw new IllegalStateException("Managed Kompile Chat working directory does not exist: " + directory);
            }
            builder.directory(directory.toFile());
        }

        Map<String, String> environment = properties.getManagedChatEnvironment();
        if (environment != null) {
            builder.environment().putAll(environment);
        }
        if (properties.isManagedChatInheritOutput()) {
            builder.inheritIO();
        }

        try {
            process = builder.start();
            ready = false;
            lastError = null;
            if (!properties.isManagedChatInheritOutput()) {
                drainOutput(process);
            }
            waitUntilReady(process);
            ready = true;
            log.info("Managed Kompile Chat is ready at {} (pid={}, command={})",
                    getServerUrl(), process.pid(), command);
        } catch (IOException e) {
            process = null;
            throw new IllegalStateException("Could not start managed Kompile Chat: " + e.getMessage(), e);
        } catch (RuntimeException e) {
            stop();
            lastError = e.getMessage();
            throw e;
        }
    }

    /**
     * Stops the child gracefully, then forcefully if it does not exit in time.
     */
    public synchronized void stop() {
        ready = false;
        Process running = process;
        process = null;
        if (running == null) {
            return;
        }

        if (running.isAlive()) {
            running.destroy();
            try {
                if (!running.waitFor(Math.max(1, properties.getManagedChatShutdownTimeoutMs()),
                        TimeUnit.MILLISECONDS)) {
                    running.destroyForcibly();
                    running.waitFor(Math.max(1, properties.getManagedChatShutdownTimeoutMs()),
                            TimeUnit.MILLISECONDS);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                running.destroyForcibly();
            }
        }
    }

    public boolean isConfigured() {
        return properties.isManagedChatEnabled();
    }

    public boolean isReady() {
        Process running = process;
        return ready && running != null && running.isAlive();
    }

    public String getServerUrl() {
        return "http://" + properties.getManagedChatAddress() + ":" + properties.getManagedChatPort();
    }

    public long getPid() {
        Process running = process;
        return running != null && running.isAlive() ? running.pid() : -1L;
    }

    public String getLastError() {
        return lastError;
    }

    /**
     * Exposed for diagnostics and package-level tests; callers receive a copy.
     */
    public List<String> getLaunchCommand() {
        return commandForLaunch();
    }

    List<String> commandForLaunch() {
        String command = properties.getManagedChatCommand();
        if (command == null || command.isBlank()) {
            return Collections.emptyList();
        }

        List<String> launch = new ArrayList<>();
        launch.add(expand(command));
        if (properties.getManagedChatJvmArguments() != null) {
            launch.addAll(properties.getManagedChatJvmArguments());
        }

        String jarPath = properties.getManagedChatJarPath();
        if (jarPath != null && !jarPath.isBlank()) {
            launch.add("-jar");
            launch.add(expand(jarPath));
        }

        if (properties.getManagedChatArguments() != null) {
            launch.addAll(properties.getManagedChatArguments());
        }

        if (!containsServerOption(launch, "server.port")) {
            launch.add("--server.port=" + properties.getManagedChatPort());
        }
        if (!containsServerOption(launch, "server.address")) {
            launch.add("--server.address=" + properties.getManagedChatAddress());
        }
        return Collections.unmodifiableList(launch);
    }

    private void waitUntilReady(Process running) {
        long timeout = Math.max(1, properties.getManagedChatStartupTimeoutMs());
        long poll = Math.max(25, properties.getManagedChatHealthPollIntervalMs());
        long deadline = System.currentTimeMillis() + timeout;

        while (System.currentTimeMillis() < deadline) {
            if (!running.isAlive()) {
                throw new IllegalStateException("Managed Kompile Chat exited before becoming ready (exit="
                        + exitCode(running) + ")");
            }
            if (healthCheck()) {
                return;
            }
            try {
                Thread.sleep(poll);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while waiting for managed Kompile Chat", e);
            }
        }

        throw new IllegalStateException("Timed out waiting for managed Kompile Chat at "
                + getHealthUrl() + " after " + timeout + "ms");
    }

    private boolean healthCheck() {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) URI.create(getHealthUrl()).toURL().openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(Math.min(3000, Math.max(250, properties.getConnectTimeoutMs())));
            connection.setReadTimeout(Math.min(3000, Math.max(250, properties.getReadTimeoutMs())));
            int status = connection.getResponseCode();
            return status >= 200 && status < 300;
        } catch (IOException e) {
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String getHealthUrl() {
        String path = properties.getManagedChatHealthPath();
        if (path == null || path.isBlank()) {
            path = "/api/agents/chat/health";
        }
        return getServerUrl() + (path.startsWith("/") ? path : "/" + path);
    }

    private void drainOutput(Process child) {
        drainStream(child, child.getInputStream(), "stdout");
        drainStream(child, child.getErrorStream(), "stderr");
    }

    private void drainStream(Process child, java.io.InputStream stream, String channel) {
        Thread thread = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream))) {
                while (child.isAlive() || reader.ready()) {
                    String line = reader.readLine();
                    if (line == null) {
                        break;
                    }
                    log.info("[kompile-chat:{}] {}", channel, line);
                }
            } catch (IOException e) {
                log.debug("Managed Kompile Chat {} stream closed: {}", channel, e.getMessage());
            }
        }, "managed-kompile-chat-" + channel);
        thread.setDaemon(true);
        thread.start();
    }

    private static boolean containsServerOption(List<String> command, String option) {
        String prefix = "--" + option + "=";
        String spaced = "--" + option;
        for (String argument : command) {
            if (argument.equals(spaced) || argument.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static Path resolvePath(String path) {
        return Paths.get(expand(path)).toAbsolutePath().normalize();
    }

    private static String expand(String value) {
        String expanded = value.replace("${user.home}", System.getProperty("user.home"));
        if (expanded.startsWith("~/")) {
            expanded = System.getProperty("user.home") + expanded.substring(1);
        }
        return expanded;
    }

    private static int exitCode(Process process) {
        try {
            return process.exitValue();
        } catch (IllegalThreadStateException e) {
            return -1;
        }
    }
}

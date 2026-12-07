package ai.elthoria.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Data
@Component
@ConfigurationProperties(prefix = "kompile.remote")
public class KompileProperties {
    private String serverUrl = "http://localhost:8080";
    private boolean enabled = false;
    private int connectTimeoutMs = 5000;
    private int readTimeoutMs = 30000;
    private boolean ragEnabled = true;
    private int ragMaxResults = 5;
    private boolean ragAutoInject = false;

    /** Provider-neutral AI GM memory; effective only while the remote is enabled. */
    private boolean memoryEnabled = true;
    private boolean memoryAutoCreateFactSheet = true;
    private int memoryMaxTurns = 8;
    private int memoryScanLimit = 1000;
    private int memoryMaxContextChars = 8000;
    private int memoryRequestTimeoutMs = 3000;
    private int memoryAggregateTimeoutMs = 10000;

    /**
     * Optional managed focused-chat process. Disabled by default so existing
     * remote-server and uber-jar deployments remain unchanged.
     */
    private boolean managedChatEnabled = false;
    private String managedChatCommand = "java";
    private String managedChatJarPath = "";
    private List<String> managedChatJvmArguments = new ArrayList<>();
    private List<String> managedChatArguments = new ArrayList<>();
    private Map<String, String> managedChatEnvironment = new LinkedHashMap<>();
    private String managedChatWorkingDirectory = "";
    private String managedChatAddress = "127.0.0.1";
    private int managedChatPort = 8081;
    private String managedChatHealthPath = "/api/agents/chat/health";
    private int managedChatStartupTimeoutMs = 60000;
    private int managedChatHealthPollIntervalMs = 250;
    private int managedChatShutdownTimeoutMs = 10000;
    private boolean managedChatInheritOutput = false;
    private boolean managedChatFailOnStartupError = true;
}

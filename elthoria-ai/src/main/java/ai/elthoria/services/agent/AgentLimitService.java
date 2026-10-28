package ai.elthoria.services.agent;

import ai.elthoria.ai.spi.AgentProviderCatalog;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.AgentProvider;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tracks rate limit status for all CLI agents (Claude, Codex, Gemini).
 * When a rate limit is detected, blocks sessions until the reset time.
 * Follows the build-orchestrator pattern for quota management.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AgentLimitService {

    private final AgentProviderCatalog agentRegistry;

    // Per-agent limit state
    private final Map<String, AgentLimitState> limitStates = new ConcurrentHashMap<>();

    // Cache duration for probing agent status
    private static final Duration CACHE_DURATION = Duration.ofMinutes(2);

    // Common limit patterns
    private static final Pattern WEEKLY_LIMIT_PATTERN = Pattern.compile(
            "(weekly|daily|hourly)\\s+limit\\s+reached",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern RESET_TIME_PATTERN = Pattern.compile(
            "resets?\\s+(at\\s+)?(\\d{1,2})([:.]?(\\d{2})?)?\\s*(am|pm)?",
            Pattern.CASE_INSENSITIVE
    );

    // Codex-specific: "5h limit: [███████░░░] 70% left (resets 19:35)"
    private static final Pattern CODEX_LIMIT_PATTERN = Pattern.compile(
            "5h limit:\\s*\\[[^\\]]*]\\s*(\\d+)% left \\(resets ([^)]+)\\)",
            Pattern.CASE_INSENSITIVE
    );

    // Codex 429 error pattern: detects HTTP 429, usage_limit_reached, and "hit your usage limit"
    private static final Pattern CODEX_429_PATTERN = Pattern.compile(
            "429\\s+too many requests|usage_limit_reached|you(?:'ve)?\\s+hit\\s+(?:your\\s+)?usage\\s+limit|usage\\s+limit\\s+has\\s+been\\s+reached",
            Pattern.CASE_INSENSITIVE
    );

    // Codex reset time in seconds from JSON: "resets_in_seconds":4836
    private static final Pattern CODEX_RESET_SECONDS_PATTERN = Pattern.compile(
            "resets_in_seconds[\"']?\\s*[\"']?:\\s*(\\d+)"
    );

    // Codex reset time as epoch: "resets_at":1769589424
    private static final Pattern CODEX_RESET_AT_PATTERN = Pattern.compile(
            "resets_at[\"']?\\s*[\"']?:\\s*(\\d+)"
    );

    // Codex reset time in error message: "try again at 5:37 PM"
    private static final Pattern CODEX_TRY_AGAIN_PATTERN = Pattern.compile(
            "try\\s+again\\s+at\\s+(\\d{1,2}:\\d{2})\\s*(AM|PM)?",
            Pattern.CASE_INSENSITIVE
    );

    // Gemini-specific patterns (includes capacity exhausted, quota exceeded, rate limits)
    private static final Pattern QUOTA_PATTERN = Pattern.compile(
            "rate limit|quota|exhausted|you(?:'|\\s+have)?\\s+reached\\s+(?:your\\s+)?quota|resource[_\\s-]*exhausted|" +
            "MODEL_CAPACITY_EXHAUSTED|capacity[_\\s-]*exhausted|no capacity available|" +
            "RESOURCE_EXHAUSTED|max attempts reached",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern ANSI_ESCAPE_PATTERN = Pattern.compile("\\u001B\\[[;\\d]*m");

    /**
     * Check if an agent should be blocked due to rate limits.
     */
    public boolean shouldBlockAgent(String agentName) {
        if (agentName == null) return false;

        String key = agentName.toLowerCase(Locale.ROOT);
        AgentLimitState state = limitStates.get(key);

        if (state == null) {
            return false;
        }

        if (!state.isLimitReached()) {
            return false;
        }

        // Check if reset time has passed
        if (state.getResetTime() != null && LocalDateTime.now().isAfter(state.getResetTime())) {
            log.info("Agent '{}' limit reset time has passed - clearing limit state", agentName);
            clearLimit(agentName);
            return false;
        }

        return true;
    }

    /**
     * Detect rate limit from agent output line.
     * Returns true if limit was detected.
     */
    public boolean detectLimit(String agentName, String outputLine) {
        if (agentName == null || outputLine == null) return false;

        String key = agentName.toLowerCase(Locale.ROOT);
        String cleanedLine = stripAnsi(outputLine);
        String lowerLine = cleanedLine.toLowerCase();

        // Check for Codex 429 errors (HTTP 429, usage_limit_reached, "hit your usage limit")
        if (CODEX_429_PATTERN.matcher(cleanedLine).find()) {
            log.warn("Codex 429 rate limit detected for agent '{}': {}", agentName, outputLine);

            AgentLimitState state = getOrCreateState(key);
            state.setLimitReached(true);
            state.setLimitMessage(cleanedLine.trim());

            // Try to extract reset time from Codex JSON response
            LocalDateTime resetTime = parseCodex429ResetTime(cleanedLine);
            if (resetTime != null) {
                state.setResetTime(resetTime);
                log.warn("Agent '{}' limit will reset at: {}", agentName, resetTime);
            } else {
                // Default: reset in 1 hour for Codex
                state.setResetTime(LocalDateTime.now().plusHours(1));
                log.warn("No reset time found in Codex error, using default for '{}': {}", agentName, state.getResetTime());
            }

            return true;
        }

        // Check for common limit patterns (weekly/daily/hourly limit, quota exhausted, etc.)
        if (WEEKLY_LIMIT_PATTERN.matcher(lowerLine).find() || QUOTA_PATTERN.matcher(lowerLine).find()) {
            log.warn("Rate limit detected for agent '{}': {}", agentName, outputLine);

            AgentLimitState state = getOrCreateState(key);
            state.setLimitReached(true);
            state.setLimitMessage(cleanedLine.trim());

            // Try to extract reset time
            LocalDateTime resetTime = parseResetTime(lowerLine);
            if (resetTime != null) {
                state.setResetTime(resetTime);
                log.warn("Agent '{}' limit will reset at: {}", agentName, resetTime);
            } else {
                // Default: reset in 1 hour
                state.setResetTime(LocalDateTime.now().plusHours(1));
                log.warn("No reset time found, using default for '{}': {}", agentName, state.getResetTime());
            }

            return true;
        }

        return false;
    }

    /**
     * Parse reset time from Codex 429 error message.
     * Handles multiple formats:
     * - resets_in_seconds: 4836 (seconds until reset)
     * - resets_at: 1769589424 (Unix epoch)
     * - "try again at 5:37 PM"
     */
    private LocalDateTime parseCodex429ResetTime(String line) {
        if (line == null) return null;

        // Try resets_in_seconds first (most precise)
        Matcher secondsMatcher = CODEX_RESET_SECONDS_PATTERN.matcher(line);
        if (secondsMatcher.find()) {
            try {
                long seconds = Long.parseLong(secondsMatcher.group(1));
                return LocalDateTime.now().plusSeconds(seconds);
            } catch (NumberFormatException ignored) {}
        }

        // Try resets_at epoch timestamp
        Matcher epochMatcher = CODEX_RESET_AT_PATTERN.matcher(line);
        if (epochMatcher.find()) {
            try {
                long epochSeconds = Long.parseLong(epochMatcher.group(1));
                return java.time.Instant.ofEpochSecond(epochSeconds)
                        .atZone(java.time.ZoneId.systemDefault())
                        .toLocalDateTime();
            } catch (NumberFormatException ignored) {}
        }

        // Try "try again at X:XX PM" format
        Matcher tryAgainMatcher = CODEX_TRY_AGAIN_PATTERN.matcher(line);
        if (tryAgainMatcher.find()) {
            try {
                String timeStr = tryAgainMatcher.group(1);
                String ampm = tryAgainMatcher.group(2);

                String[] parts = timeStr.split(":");
                int hour = Integer.parseInt(parts[0]);
                int minute = Integer.parseInt(parts[1]);

                if (ampm != null) {
                    if (ampm.equalsIgnoreCase("PM") && hour != 12) {
                        hour += 12;
                    } else if (ampm.equalsIgnoreCase("AM") && hour == 12) {
                        hour = 0;
                    }
                }

                LocalDateTime now = LocalDateTime.now();
                LocalDateTime reset = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0);

                if (reset.isBefore(now)) {
                    reset = reset.plusDays(1);
                }

                return reset;
            } catch (Exception ignored) {}
        }

        return null;
    }

    /**
     * Probe Codex CLI for current limit status.
     * Codex supports `/status` command to check quota.
     */
    public void probeCodexStatus() {
        AgentLimitState state = getOrCreateState("codex");

        // Check cache
        if (state.getLastCheck() != null &&
                Duration.between(state.getLastCheck(), LocalDateTime.now()).compareTo(CACHE_DURATION) < 0) {
            return;
        }

        state.setLastCheck(LocalDateTime.now());

        AgentProvider codex = agentRegistry.getProvider("codex").orElse(null);
        if (codex == null || !codex.isAvailable()) {
            return;
        }

        try {
            List<String> command = new ArrayList<>();
            command.add(codex.getCommand());
            command.add("/status");

            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(true);

            Process process = pb.start();
            boolean completed = process.waitFor(15, TimeUnit.SECONDS);

            String output;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                output = reader.lines().reduce("", (a, b) -> a + b + "\n");
            }

            if (!completed) {
                log.warn("Codex /status command timed out");
                process.destroyForcibly();
                return;
            }

            // Parse Codex status output
            Matcher matcher = CODEX_LIMIT_PATTERN.matcher(output);
            if (matcher.find()) {
                int percentLeft = Integer.parseInt(matcher.group(1));
                String resetTimeStr = matcher.group(2).trim();

                state.setFormattedResetTime(resetTimeStr);
                LocalDateTime resetTime = parseCodexResetTime(resetTimeStr);
                if (resetTime != null) {
                    state.setResetTime(resetTime);
                    state.setMinutesUntilReset(Math.max(0, Duration.between(LocalDateTime.now(), resetTime).toMinutes()));
                }

                state.setLimitReached(percentLeft <= 0);

                if (state.isLimitReached()) {
                    log.warn("Codex 5h limit exhausted. Resets at: {}", resetTimeStr);
                } else {
                    log.debug("Codex limit check: {}% remaining (resets {})", percentLeft, resetTimeStr);
                }
            }

        } catch (Exception e) {
            log.error("Failed to probe Codex status", e);
        }
    }

    /**
     * Clear limit state for an agent.
     */
    public void clearLimit(String agentName) {
        if (agentName == null) return;
        String key = agentName.toLowerCase(Locale.ROOT);
        limitStates.remove(key);
        log.info("Cleared rate limit state for agent '{}'", agentName);
    }

    /**
     * Get limit status for an agent.
     */
    public AgentLimitStatus getStatus(String agentName) {
        if (agentName == null) return null;

        String key = agentName.toLowerCase(Locale.ROOT);
        AgentLimitState state = limitStates.get(key);

        if (state == null) {
            return new AgentLimitStatus(agentName, false, null, null, null);
        }

        return new AgentLimitStatus(
                agentName,
                state.isLimitReached(),
                state.getLimitMessage(),
                state.getFormattedResetTime(),
                state.getMinutesUntilReset()
        );
    }

    /**
     * Get all agents' limit statuses.
     */
    public List<AgentLimitStatus> getAllStatuses() {
        List<AgentLimitStatus> statuses = new ArrayList<>();
        for (AgentProvider provider : agentRegistry.getAllProviders()) {
            statuses.add(getStatus(provider.getName()));
        }
        return statuses;
    }

    private AgentLimitState getOrCreateState(String key) {
        return limitStates.computeIfAbsent(key, k -> new AgentLimitState());
    }

    private LocalDateTime parseResetTime(String line) {
        Matcher matcher = RESET_TIME_PATTERN.matcher(line);
        if (!matcher.find()) return null;

        try {
            int hour = Integer.parseInt(matcher.group(2));
            String minuteStr = matcher.group(4);
            int minute = (minuteStr != null && !minuteStr.isEmpty()) ? Integer.parseInt(minuteStr) : 0;
            String ampm = matcher.group(5);

            if (ampm != null && ampm.equalsIgnoreCase("pm") && hour != 12) {
                hour += 12;
            } else if (ampm != null && ampm.equalsIgnoreCase("am") && hour == 12) {
                hour = 0;
            }

            LocalDateTime now = LocalDateTime.now();
            LocalDateTime reset = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0);

            if (reset.isBefore(now)) {
                reset = reset.plusDays(1);
            }

            return reset;
        } catch (Exception e) {
            log.warn("Failed to parse reset time from: {}", line);
            return null;
        }
    }

    private LocalDateTime parseCodexResetTime(String resetText) {
        if (resetText == null || resetText.isBlank()) return null;

        resetText = resetText.trim();
        LocalDate today = LocalDate.now();

        // Format: "19:35"
        if (resetText.matches("\\d{1,2}:\\d{2}")) {
            try {
                LocalTime time = LocalTime.parse(resetText, DateTimeFormatter.ofPattern("H:mm"));
                LocalDateTime candidate = LocalDateTime.of(today, time);
                if (candidate.isBefore(LocalDateTime.now())) {
                    candidate = candidate.plusDays(1);
                }
                return candidate;
            } catch (DateTimeParseException ignored) {}
        }

        // Format: "14:35 on 23 Nov"
        try {
            DateTimeFormatter formatter = new DateTimeFormatterBuilder()
                    .appendPattern("H:mm 'on' dd MMM")
                    .parseDefaulting(ChronoField.YEAR, today.getYear())
                    .toFormatter(Locale.ENGLISH);
            LocalDateTime candidate = LocalDateTime.parse(resetText, formatter);
            if (candidate.isBefore(LocalDateTime.now())) {
                candidate = candidate.plusYears(1);
            }
            return candidate;
        } catch (DateTimeParseException ignored) {}

        return null;
    }

    private String stripAnsi(String input) {
        if (input == null) return null;
        return ANSI_ESCAPE_PATTERN.matcher(input).replaceAll("");
    }

    /**
     * Internal state holder for agent limits.
     */
    @Getter
    private static class AgentLimitState {
        private boolean limitReached = false;
        private String limitMessage;
        private LocalDateTime resetTime;
        private String formattedResetTime;
        private Long minutesUntilReset;
        private LocalDateTime lastCheck;

        void setLimitReached(boolean limitReached) {
            this.limitReached = limitReached;
        }

        void setLimitMessage(String limitMessage) {
            this.limitMessage = limitMessage;
        }

        void setResetTime(LocalDateTime resetTime) {
            this.resetTime = resetTime;
            if (resetTime != null) {
                this.formattedResetTime = resetTime.format(DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a"));
                this.minutesUntilReset = Math.max(0, Duration.between(LocalDateTime.now(), resetTime).toMinutes());
            }
        }

        void setFormattedResetTime(String formattedResetTime) {
            this.formattedResetTime = formattedResetTime;
        }

        void setMinutesUntilReset(Long minutesUntilReset) {
            this.minutesUntilReset = minutesUntilReset;
        }

        void setLastCheck(LocalDateTime lastCheck) {
            this.lastCheck = lastCheck;
        }
    }

    /**
     * Public status DTO.
     */
    @Getter
    public static class AgentLimitStatus {
        private final String agentName;
        private final boolean blocked;
        private final String message;
        private final String resetTime;
        private final Long minutesUntilReset;

        public AgentLimitStatus(String agentName, boolean blocked, String message, String resetTime, Long minutesUntilReset) {
            this.agentName = agentName;
            this.blocked = blocked;
            this.message = message;
            this.resetTime = resetTime;
            this.minutesUntilReset = minutesUntilReset;
        }
    }
}

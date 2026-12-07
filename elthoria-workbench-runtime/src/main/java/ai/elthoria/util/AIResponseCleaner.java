package ai.elthoria.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility to clean AI agent responses before parsing.
 * Removes thinking blocks, exec commands, tool calls, and other non-content output.
 *
 * AI agents (Claude, Codex, Gemini) often include metadata in their responses:
 * - "thinking" blocks with internal reasoning
 * - "exec" blocks with shell commands
 * - "codex" blocks with task descriptions
 * - Tool call results
 * - Token usage stats
 * - Warnings and debug output
 *
 * This cleaner extracts just the actual content intended for the user/parser.
 */
@Component
public class AIResponseCleaner {

    private static final Logger log = LoggerFactory.getLogger(AIResponseCleaner.class);

    // Patterns for lines that should be removed (AI metadata, not content)
    // Note: Be careful not to skip valid stat block content!
    private static final String[] SKIP_LINE_PREFIXES = {
        "thinking",
        "exec ",          // Space after to avoid matching "execute" in stat blocks
        "mcp ",
        "mcp_",
        "warning:",
        "tokens used",
        "token usage",    // More specific than just "token"
        "succeeded in",
        "failed in",
        "in /",           // Path output from exec
        "codex ",         // Space after to avoid matching words starting with codex
    };

    // Patterns for lines that indicate end of useful content
    private static final String[] END_MARKERS = {
        "tokens used",
    };

    // Regex patterns
    private static final Pattern EXEC_BLOCK_PATTERN = Pattern.compile(
        "exec\\s*\\n.*?(?:succeeded|failed) in \\d+ms:.*?(?=\\n[A-Z]|\\n\\n|$)",
        Pattern.DOTALL
    );

    private static final Pattern THINKING_BLOCK_PATTERN = Pattern.compile(
        "thinking\\s*\\n\\*\\*[^*]+\\*\\*\\s*\\n",
        Pattern.DOTALL
    );

    private static final Pattern TABLE_ROW_PATTERN = Pattern.compile(
        "^\\|.*\\|$"
    );

    private static final Pattern MARKDOWN_BOLD_LINE_PATTERN = Pattern.compile(
        "^\\*\\*[^*]+\\*\\*$"
    );

    /**
     * Clean an AI response to extract just the content.
     * Removes thinking blocks, exec commands, tool outputs, etc.
     *
     * @param rawResponse The raw AI agent response
     * @return Cleaned content suitable for parsing
     */
    public String clean(String rawResponse) {
        if (rawResponse == null || rawResponse.isEmpty()) {
            return rawResponse;
        }

        String cleaned = rawResponse;

        // Remove exec blocks (command execution output)
        cleaned = EXEC_BLOCK_PATTERN.matcher(cleaned).replaceAll("");

        // Remove thinking blocks
        cleaned = THINKING_BLOCK_PATTERN.matcher(cleaned).replaceAll("");

        // Process line by line for finer control
        cleaned = cleanLineByLine(cleaned);

        // Normalize whitespace
        cleaned = cleaned.replaceAll("\\n{3,}", "\n\n").trim();

        log.debug("Cleaned AI response from {} to {} chars",
            rawResponse.length(), cleaned.length());

        return cleaned;
    }

    /**
     * Extract stat blocks from AI response.
     * Returns only the Pathfinder stat block content.
     *
     * @param rawResponse The raw AI agent response
     * @return Just the stat block content
     */
    public String extractStatBlocks(String rawResponse) {
        if (rawResponse == null || rawResponse.isEmpty()) {
            return rawResponse;
        }

        log.info("Extracting stat blocks from {} char AI response", rawResponse.length());
        log.debug("First 500 chars of raw response: {}", rawResponse.substring(0, Math.min(500, rawResponse.length())));

        StringBuilder statBlocks = new StringBuilder();
        String[] lines = rawResponse.split("\\n");

        boolean inStatBlock = false;
        boolean waitingForXP = false;
        StringBuilder currentBlock = new StringBuilder();

        // Multiple patterns for stat block header to handle various formats:
        // - "Name CR X" (standard)
        // - "**Name CR X**" (markdown bold)
        // - "**Name** (CR X)" (markdown bold with CR in parens - common AI format)
        // - "Name CR 1/2" (fractional CR)
        // - "### Name CR X" (markdown heading)
        // - "# Name (CR X)" (H1 heading)
        // - Names can be short like "Orc" or long like "Ancient Red Dragon"
        Pattern[] headerPatterns = {
            // Markdown heading with CR: ### Name CR X or ## Name (CR X)
            Pattern.compile("^#{1,3}\\s*([A-Z][A-Za-z\\s'\\-]+?)\\s*(?:\\(CR\\s*(\\d+(?:/\\d+)?)\\)|CR\\s*(\\d+(?:/\\d+)?))"),
            // Markdown bold with CR in parentheses: **Name** (CR X) - COMMON AI FORMAT
            Pattern.compile("^\\*\\*([A-Z][A-Za-z\\s'\\-]+)\\*\\*\\s*\\(CR\\s+(\\d+(?:/\\d+)?)\\)\\s*$"),
            // Markdown bold with CR in parentheses, trailing content: **Name** (CR X) extra
            Pattern.compile("^\\*\\*([A-Z][A-Za-z\\s'\\-]+)\\*\\*\\s*\\(CR\\s+(\\d+(?:/\\d+)?)\\)"),
            // Standard: Name CR X (name must start with capital, at least 2 chars)
            Pattern.compile("^([A-Z][A-Za-z][A-Za-z\\s'\\-]*)\\s+CR\\s+(\\d+(?:/\\d+)?)\\s*$"),
            // Short names (2-3 chars like "Orc")
            Pattern.compile("^([A-Z][a-z]{1,2})\\s+CR\\s+(\\d+(?:/\\d+)?)\\s*$"),
            // Markdown bold wrapped: **Name CR X**
            Pattern.compile("^\\*\\*([A-Z][A-Za-z\\s'\\-]+)\\s+CR\\s+(\\d+(?:/\\d+)?)\\*\\*\\s*$"),
            // With parenthetical after CR
            Pattern.compile("^([A-Z][A-Za-z\\s'\\-]+)\\s+CR\\s+(\\d+(?:/\\d+)?)\\s*\\(.*\\)\\s*$"),
            // Looser pattern - just needs Name + CR + number somewhere
            Pattern.compile("^([A-Z][A-Za-z\\s'\\-]+?)\\s+CR\\s+(\\d+(?:/\\d+)?)"),
            // Names with commas/titles: "Grog, the Destroyer CR 5"
            Pattern.compile("^([A-Z][A-Za-z,\\s'\\-]+?)\\s+CR\\s+(\\d+(?:/\\d+)?)")
        };

        // Pattern for XP line (can have commas in number)
        Pattern xpPattern = Pattern.compile("^XP\\s+[\\d,]+", Pattern.CASE_INSENSITIVE);

        // Pattern for key stat block lines (to detect we're in a stat block even without XP)
        // Handles both plain text and markdown formats (e.g., **HP** 225 | **AC** 30)
        // Also handles table-like formats: | HP | 150 | or HP: 150
        Pattern statLinePattern = Pattern.compile(
            "^(\\*\\*)?((AC|HP|HD|Fort|Init|Str|STR|DEX|CON|INT|WIS|CHA|Speed|Saves|Attacks|Skills|Senses|Aura)\\s*(\\*\\*)?\\s*[:\\|]?\\s*[+\\-]?\\d|DEFENSE|OFFENSE|STATISTICS|hit\\s+points)",
            Pattern.CASE_INSENSITIVE
        );

        // Additional pattern for tabular stat blocks (common in AI output)
        // e.g., "| AC | 18 |" or "**AC:** 18"
        Pattern tableStatPattern = Pattern.compile(
            "^\\|?\\s*\\*{0,2}(AC|HP|STR|DEX|CON|INT|WIS|CHA|Fort|Ref|Will|Init|Speed)\\*{0,2}\\s*[:\\|]\\s*[+\\-]?\\d+",
            Pattern.CASE_INSENSITIVE
        );

        for (String line : lines) {
            String trimmed = line.trim();

            // Skip obvious non-content lines
            if (shouldSkipLine(trimmed)) {
                // But if we're waiting for XP and hit a skip line, abandon the potential block
                if (waitingForXP) {
                    log.debug("Abandoning potential stat block due to skip line: {}", trimmed);
                    currentBlock = new StringBuilder();
                    waitingForXP = false;
                }
                continue;
            }

            // Check for stat block header using multiple patterns
            boolean isHeader = false;
            String headerLine = trimmed;

            // Strip markdown heading markers
            if (trimmed.matches("^#{1,3}\\s+.*")) {
                headerLine = trimmed.replaceFirst("^#{1,3}\\s+", "");
            }
            // Strip markdown bold if present
            if (headerLine.startsWith("**") && headerLine.endsWith("**")) {
                headerLine = headerLine.substring(2, headerLine.length() - 2);
            }

            for (Pattern headerPattern : headerPatterns) {
                Matcher headerMatcher = headerPattern.matcher(trimmed);
                if (headerMatcher.find()) {
                    isHeader = true;
                    log.debug("Header matched pattern: {} for line: {}", headerPattern.pattern().substring(0, Math.min(50, headerPattern.pattern().length())), trimmed);
                    break;
                }
                // Also try without markdown
                if (!trimmed.equals(headerLine)) {
                    headerMatcher = headerPattern.matcher(headerLine);
                    if (headerMatcher.find()) {
                        isHeader = true;
                        trimmed = headerLine; // Use cleaned version
                        log.debug("Header matched (cleaned) for line: {}", trimmed);
                        break;
                    }
                }
            }

            if (isHeader) {
                // Save previous block if valid
                if (inStatBlock && currentBlock.length() > 0) {
                    log.info("Saving stat block ({} chars) before new header", currentBlock.length());
                    statBlocks.append(currentBlock).append("\n\n");
                }

                // Start new potential block
                currentBlock = new StringBuilder();
                currentBlock.append(trimmed).append("\n");
                inStatBlock = false;
                waitingForXP = true;
                log.info("Found potential stat block header: {}", trimmed);
                continue;
            }

            // If we have a potential block started
            if (currentBlock.length() > 0) {
                // XP line confirms we're in a stat block
                if (waitingForXP) {
                    if (xpPattern.matcher(trimmed).find()) {
                        inStatBlock = true;
                        waitingForXP = false;
                        currentBlock.append(trimmed).append("\n");
                        log.debug("Confirmed stat block with XP line");
                        continue;
                    }
                    // Also accept if we see stat lines without XP (some formats skip XP)
                    if (statLinePattern.matcher(trimmed).find() || tableStatPattern.matcher(trimmed).find()) {
                        inStatBlock = true;
                        waitingForXP = false;
                        currentBlock.append(trimmed).append("\n");
                        log.debug("Confirmed stat block with stat line (no XP): {}", trimmed);
                        continue;
                    }
                    // Allow up to 5 lines for alignment/type/subtype before stats
                    if (currentBlock.toString().split("\\n").length > 5) {
                        log.debug("Abandoning potential stat block after 5 lines - no XP or stats found. Block: {}", currentBlock.toString().substring(0, Math.min(200, currentBlock.length())));
                        currentBlock = new StringBuilder();
                        waitingForXP = false;
                        continue;
                    }
                    // Keep building - might be alignment/type line before XP
                    currentBlock.append(trimmed).append("\n");
                    continue;
                }

                // If confirmed in stat block, add content lines
                if (inStatBlock) {
                    // Check for end of stat block content
                    if (isEndOfStatBlock(trimmed)) {
                        // Save block and reset
                        log.info("End of stat block detected. Saving {} chars", currentBlock.length());
                        statBlocks.append(currentBlock).append("\n\n");
                        currentBlock = new StringBuilder();
                        inStatBlock = false;
                        log.debug("End of stat block detected at line: {}", trimmed);
                        continue;
                    }

                    currentBlock.append(trimmed).append("\n");
                }
            }
        }

        // Don't forget last block
        if (inStatBlock && currentBlock.length() > 0) {
            log.info("Saving final stat block ({} chars)", currentBlock.length());
            statBlocks.append(currentBlock);
        } else if (waitingForXP && currentBlock.length() > 0) {
            // Even if we were waiting for XP confirmation, save the block if it has CR and some content
            String blockContent = currentBlock.toString();
            if (blockContent.toLowerCase().contains("hp") || blockContent.toLowerCase().contains("ac")) {
                log.info("Saving potential stat block ({} chars) - has HP/AC even without XP confirmation", currentBlock.length());
                statBlocks.append(currentBlock);
            }
        }

        String result = statBlocks.toString().trim();
        log.info("Extracted {} chars of stat blocks from {} char response",
            result.length(), rawResponse.length());

        if (result.isEmpty()) {
            log.warn("No stat blocks extracted. Raw response first 1000 chars: {}",
                rawResponse.substring(0, Math.min(1000, rawResponse.length())));
        }

        return result;
    }

    /**
     * Extract ANTLR grid content from AI response.
     *
     * @param rawResponse The raw AI agent response
     * @return Just the ANTLR grid content
     */
    public String extractGridContent(String rawResponse) {
        if (rawResponse == null || rawResponse.isEmpty()) {
            return rawResponse;
        }

        StringBuilder gridContent = new StringBuilder();
        String[] lines = rawResponse.split("\\n");

        boolean inGridSection = false;

        // ANTLR grid sections
        Pattern sectionPattern = Pattern.compile(
            "^(MAP|TERRAIN|ENTITIES|ENTITY_STATS|MARKERS|LEGEND|FEATURES|GRID)\\s*[:{]?"
        );

        for (String line : lines) {
            String trimmed = line.trim();

            // Skip obvious non-content lines
            if (shouldSkipLine(trimmed)) {
                continue;
            }

            // Check for grid section start
            if (sectionPattern.matcher(trimmed).find()) {
                inGridSection = true;
            }

            if (inGridSection) {
                // Check for end markers
                if (trimmed.startsWith("thinking") ||
                    trimmed.startsWith("exec") ||
                    trimmed.startsWith("tokens used")) {
                    break;
                }

                gridContent.append(line).append("\n");
            }
        }

        return gridContent.toString().trim();
    }

    /**
     * Check if a line should be skipped (AI metadata, not content).
     */
    private boolean shouldSkipLine(String line) {
        if (line == null || line.isEmpty()) {
            return false; // Keep empty lines for formatting
        }

        String lower = line.toLowerCase();

        // Check prefixes
        for (String prefix : SKIP_LINE_PREFIXES) {
            if (lower.startsWith(prefix)) {
                return true;
            }
        }

        // Skip table formatting lines (markdown tables)
        if (TABLE_ROW_PATTERN.matcher(line).matches()) {
            return true;
        }

        // Skip exec output paths
        if (line.matches("^/[a-z/]+.*succeeded in \\d+ms:?.*")) {
            return true;
        }

        // Skip lines that are just command output markers
        if (line.matches("^\\d+:\\d+:.*")) { // grep-style line numbers
            return true;
        }

        return false;
    }

    /**
     * Check if line indicates end of a stat block.
     * Be conservative - only end on clear AI metadata, not ambiguous content.
     */
    private boolean isEndOfStatBlock(String line) {
        if (line == null) return true;
        if (line.isEmpty()) return false; // Empty lines are OK within stat blocks

        String lower = line.toLowerCase();

        // Clear AI metadata markers that definitely end a stat block
        if (lower.startsWith("thinking") ||
            lower.startsWith("exec ") ||
            lower.startsWith("codex ") ||
            lower.startsWith("mcp ") ||
            lower.startsWith("mcp_") ||
            lower.equals("warning:") ||
            lower.startsWith("tokens used") ||
            lower.startsWith("token usage")) {
            return true;
        }

        // Don't end on table rows - they might be part of stat block formatting
        // Only end on clear section breaks

        return false;
    }

    /**
     * Process text line by line to remove non-content lines.
     */
    private String cleanLineByLine(String text) {
        String[] lines = text.split("\\n");
        StringBuilder result = new StringBuilder();

        boolean foundEndMarker = false;

        for (String line : lines) {
            // Check for end markers
            for (String endMarker : END_MARKERS) {
                if (line.toLowerCase().contains(endMarker)) {
                    foundEndMarker = true;
                    break;
                }
            }

            if (foundEndMarker) {
                break;
            }

            // Skip lines that are AI metadata
            if (!shouldSkipLine(line.trim())) {
                result.append(line).append("\n");
            }
        }

        return result.toString();
    }
}

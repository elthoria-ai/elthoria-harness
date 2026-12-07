package ai.elthoria.controllers;

import ai.elthoria.dto.EntityStatBlockDTO;
import ai.elthoria.dto.NpcStatBlockBatchRequest;
import ai.elthoria.grid.model.Grid;
import ai.elthoria.models.ChatMessage;
import ai.elthoria.models.dto.NPCDTO;
import ai.elthoria.models.npc.Defense;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.services.EntityStatBlockService;
import ai.elthoria.services.agent.ChatSessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * REST controller for entity stat block operations
 * Handles parsing and conversion of LLM-generated stat blocks
 */
@RestController
@RequestMapping("/api/entities")
@CrossOrigin(origins = "*")
public class EntityStatBlockController {
    
    @Autowired
    private EntityStatBlockService entityStatBlockService;

    @Autowired
    private ChatSessionService chatSessionService;
    
    /**
     * Parse pasted Pathfinder text and return all formats
     */
    @PostMapping("/parse-and-convert")
    public ResponseEntity<Map<String, Object>> parseAndConvert(@RequestBody EntityStatBlockDTO request) {
        try {
            if (request.getPathfinderText() == null || request.getPathfinderText().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "error", "Pathfinder text is required"));
            }
            
            Map<String, Object> result = entityStatBlockService.parseAndConvertStatBlock(
                request.getPathfinderText()
            );
            
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * Convert Pathfinder text format to ANTLR format
     */
    @PostMapping("/convert-text-to-antlr")
    public ResponseEntity<Map<String, Object>> convertTextToANTLR(@RequestBody EntityStatBlockDTO request) {
        try {
            if (request.getPathfinderText() == null || request.getPathfinderText().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "error", "Pathfinder text is required"));
            }
            
            String antlrFormat = entityStatBlockService.convertPathfinderTextToANTLR(
                request.getPathfinderText()
            );
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("antlrFormat", antlrFormat);
            response.put("pathfinderText", request.getPathfinderText());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * Parse Pathfinder text format to NPC object
     */
    @PostMapping("/parse-pathfinder-text")
    public ResponseEntity<Map<String, Object>> parsePathfinderText(@RequestBody EntityStatBlockDTO request) {
        try {
            if (request.getPathfinderText() == null || request.getPathfinderText().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "error", "Pathfinder text is required"));
            }
            
            NPC npc = entityStatBlockService.parsePathfinderTextToNPC(request.getPathfinderText());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("npc", npc.mapToDTO());

            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Parse multiple Pathfinder stat blocks to NPC DTOs.
     */
    @PostMapping("/parse-pathfinder-texts")
    public ResponseEntity<Map<String, Object>> parsePathfinderTexts(@RequestBody NpcStatBlockBatchRequest request) {
        try {
            if (request.getStatBlocks() == null || request.getStatBlocks().isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "error", "Stat block list is required"));
            }

            List<NPCDTO> parsed = new ArrayList<>();
            List<Integer> failedIndexes = new ArrayList<>();

            for (int i = 0; i < request.getStatBlocks().size(); i++) {
                NpcStatBlockBatchRequest.NpcStatBlockInput input = request.getStatBlocks().get(i);
                String text = input != null ? input.getStatBlockText() : null;
                String fallbackName = (input != null && input.getName() != null) ? input.getName() : "Unknown";

                if (text == null || text.trim().isEmpty()) {
                    failedIndexes.add(i);
                    parsed.add(NPCDTO.builder()
                        .name(fallbackName)
                        .fullStatBlockText(text)
                        .build());
                    continue;
                }

                try {
                    // Use parseWithoutSave for batch table display - no need to persist NPCs
                    NPC npc = entityStatBlockService.parsePathfinderTextToNPCWithoutSave(text);
                    NPCDTO dto = npc.mapToDTO();
                    if ((dto.getName() == null || dto.getName().isEmpty()) && input.getName() != null) {
                        dto.setName(input.getName());
                    }
                    dto.setFullStatBlockText(text);
                    parsed.add(dto);
                } catch (Exception e) {
                    // Log detailed error for debugging
                    System.err.println("[PARSE ERROR] Failed to parse stat block index " + i + " for entity: " + fallbackName);
                    System.err.println("[PARSE ERROR] Text preview (first 200 chars): " +
                        (text.length() > 200 ? text.substring(0, 200) + "..." : text));
                    System.err.println("[PARSE ERROR] Exception: " + e.getClass().getName() + ": " + e.getMessage());
                    if (e.getCause() != null) {
                        System.err.println("[PARSE ERROR] Cause: " + e.getCause().getClass().getName() + ": " + e.getCause().getMessage());
                    }

                    failedIndexes.add(i);
                    // Create a more useful fallback with data extracted from text
                    NPCDTO fallbackDto = buildFallbackDto(text, fallbackName);
                    parsed.add(fallbackDto);
                }
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("npcs", parsed);
            response.put("failedIndexes", failedIndexes);
            response.put("failedCount", failedIndexes.size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * Convert NPC to Pathfinder text format
     */
    @PostMapping("/npc-to-pathfinder-text")
    public ResponseEntity<Map<String, Object>> npcToPathfinderText(@RequestBody NPC npc) {
        try {
            String pathfinderText = entityStatBlockService.npcToPathfinderText(npc);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("pathfinderText", pathfinderText);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * Convert NPC to ANTLR format
     */
    @PostMapping("/npc-to-antlr")
    public ResponseEntity<Map<String, Object>> npcToANTLR(@RequestBody NPC npc) {
        try {
            String antlrFormat = entityStatBlockService.npcToANTLRFormat(npc);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("antlrFormat", antlrFormat);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * Add entity from pasted stat block to existing grid
     */
    @PostMapping("/{gridId}/add-entity")
    public ResponseEntity<Map<String, Object>> addEntityToGrid(
            @PathVariable String gridId,
            @RequestBody EntityStatBlockDTO request) {
        try {
            if (request.getPathfinderText() == null || request.getPathfinderText().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "error", "Pathfinder text is required"));
            }
            
            if (request.getX() == null || request.getY() == null) {
                return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "error", "Position (x, y) is required"));
            }
            
            Grid grid = entityStatBlockService.addEntityToGrid(
                gridId,
                request.getPathfinderText(),
                request.getX(),
                request.getY()
            );
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("grid", grid);
            response.put("message", "Entity added to grid successfully");
            
            return ResponseEntity.ok(response);
            
        } catch (IllegalArgumentException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
            
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * Save entity from grid as NPC to database
     */
    @PostMapping("/{gridId}/save-as-npc/{entityId}")
    public ResponseEntity<Map<String, Object>> saveEntityAsNPC(
            @PathVariable String gridId,
            @PathVariable String entityId) {
        try {
            NPC npc = entityStatBlockService.saveEntityAsNPC(gridId, entityId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("npc", npc.mapToDTO());
            response.put("message", "Entity saved as NPC successfully");

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);

        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    // ===== AI Response Parsing Endpoints =====
    // These endpoints handle raw AI agent output, cleaning it before parsing.

    /**
     * Parse NPCs from raw AI agent response.
     * Automatically cleans the response (removes thinking blocks, exec commands, etc.)
     * and extracts stat blocks before parsing.
     */
    @PostMapping("/parse-ai-response/npcs")
    public ResponseEntity<Map<String, Object>> parseNPCsFromAIResponse(@RequestBody EntityStatBlockDTO request) {
        try {
            if (request.getPathfinderText() == null || request.getPathfinderText().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "error", "AI response text is required"));
            }

            List<NPC> npcs = entityStatBlockService.parseNPCsFromAIResponse(request.getPathfinderText());
            List<NPCDTO> npcDTOs = npcs.stream().map(NPC::mapToDTO).toList();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("npcs", npcDTOs);
            response.put("count", npcDTOs.size());
            response.put("message", npcDTOs.isEmpty() ?
                "No stat blocks found in AI response" :
                "Parsed " + npcDTOs.size() + " NPC(s) from AI response");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Parse a single NPC from raw AI agent response.
     * Returns the first NPC found after cleaning.
     */
    @PostMapping("/parse-ai-response/npc")
    public ResponseEntity<Map<String, Object>> parseNPCFromAIResponse(@RequestBody EntityStatBlockDTO request) {
        try {
            if (request.getPathfinderText() == null || request.getPathfinderText().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "error", "AI response text is required"));
            }

            NPC npc = entityStatBlockService.parseNPCFromAIResponse(request.getPathfinderText());

            Map<String, Object> response = new HashMap<>();
            if (npc != null) {
                response.put("success", true);
                response.put("npc", npc.mapToDTO());
            } else {
                response.put("success", false);
                response.put("error", "No stat block found in AI response");
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Extract ANTLR grid content from raw AI agent response.
     * Automatically cleans the response before extracting grid sections.
     */
    @PostMapping("/parse-ai-response/grid")
    public ResponseEntity<Map<String, Object>> extractGridFromAIResponse(@RequestBody EntityStatBlockDTO request) {
        try {
            if (request.getPathfinderText() == null || request.getPathfinderText().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "error", "AI response text is required"));
            }

            String gridContent = entityStatBlockService.extractGridFromAIResponse(request.getPathfinderText());

            Map<String, Object> response = new HashMap<>();
            if (gridContent != null && !gridContent.isEmpty()) {
                response.put("success", true);
                response.put("gridContent", gridContent);
            } else {
                response.put("success", false);
                response.put("error", "No grid content found in AI response");
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Clean raw AI agent response (general-purpose).
     * Removes thinking blocks, exec commands, tool outputs, etc.
     * Returns the cleaned content suitable for further processing.
     */
    @PostMapping("/clean-ai-response")
    public ResponseEntity<Map<String, Object>> cleanAIResponse(@RequestBody EntityStatBlockDTO request) {
        try {
            if (request.getPathfinderText() == null || request.getPathfinderText().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "error", "AI response text is required"));
            }

            String cleanedContent = entityStatBlockService.cleanAIResponse(request.getPathfinderText());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("cleanedContent", cleanedContent);
            response.put("originalLength", request.getPathfinderText().length());
            response.put("cleanedLength", cleanedContent != null ? cleanedContent.length() : 0);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Debug endpoint: Analyze AI response and show what the parser sees at each stage.
     * Useful for understanding why stat blocks aren't being parsed correctly.
     */
    @PostMapping("/debug-parse")
    public ResponseEntity<Map<String, Object>> debugParse(@RequestBody EntityStatBlockDTO request) {
        try {
            if (request.getPathfinderText() == null || request.getPathfinderText().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "error", "AI response text is required"));
            }

            String rawInput = request.getPathfinderText();
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);

            // Stage 1: Raw input info
            response.put("rawInputLength", rawInput.length());
            response.put("rawInputPreview", rawInput.length() > 500 ? rawInput.substring(0, 500) + "..." : rawInput);
            response.put("rawInputLines", rawInput.split("\\n").length);

            // Stage 2: Extract stat blocks
            String extractedStatBlocks = entityStatBlockService.extractStatBlocksFromAIResponse(rawInput);
            response.put("extractedStatBlocksLength", extractedStatBlocks != null ? extractedStatBlocks.length() : 0);
            response.put("extractedStatBlocks", extractedStatBlocks);

            // Stage 3: Try to parse NPCs
            List<NPC> parsedNpcs = null;
            String parseError = null;
            try {
                parsedNpcs = entityStatBlockService.parseNPCsFromAIResponse(rawInput);
            } catch (Exception e) {
                parseError = e.getMessage();
            }

            if (parsedNpcs != null) {
                response.put("parsedNpcCount", parsedNpcs.size());
                response.put("parsedNpcNames", parsedNpcs.stream().map(NPC::getName).toList());
            } else {
                response.put("parsedNpcCount", 0);
                response.put("parseError", parseError);
            }

            // Stage 4: Look for common patterns that might indicate stat blocks
            Map<String, Boolean> patternMatches = new HashMap<>();
            patternMatches.put("hasCRPattern", rawInput.matches("(?s).*\\bCR\\s+\\d+.*"));
            patternMatches.put("hasXPPattern", rawInput.matches("(?s).*\\bXP\\s+[\\d,]+.*"));
            patternMatches.put("hasACPattern", rawInput.matches("(?s).*\\bAC\\s+\\d+.*"));
            patternMatches.put("hasHPPattern", rawInput.matches("(?s).*\\bhp\\s+\\d+.*"));
            patternMatches.put("hasStrPattern", rawInput.matches("(?s).*\\bStr\\s+\\d+.*"));
            patternMatches.put("hasDEFENSE", rawInput.contains("DEFENSE"));
            patternMatches.put("hasOFFENSE", rawInput.contains("OFFENSE"));
            patternMatches.put("hasSTATISTICS", rawInput.contains("STATISTICS"));
            response.put("patternMatches", patternMatches);

            // Stage 5: Find potential stat block headers
            List<String> potentialHeaders = new ArrayList<>();
            Pattern headerPattern = Pattern.compile(
                "^([A-Z][A-Za-z\\s'\\-]+?)\\s+CR\\s+(\\d+(?:/\\d+)?)",
                Pattern.MULTILINE
            );
            Matcher matcher = headerPattern.matcher(rawInput);
            while (matcher.find()) {
                potentialHeaders.add(matcher.group(0));
            }
            response.put("potentialHeaders", potentialHeaders);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            error.put("stackTrace", Arrays.toString(e.getStackTrace()).substring(0, Math.min(1000, Arrays.toString(e.getStackTrace()).length())));
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Debug endpoint: Parse a chat message by ID and show parsing debug info.
     * Combines fetching the message and debugging the parse in one call.
     */
    @GetMapping("/debug-parse-message/{messageId}")
    public ResponseEntity<Map<String, Object>> debugParseMessage(@PathVariable Long messageId) {
        try {
            Optional<ChatMessage> messageOpt = chatSessionService.getMessageById(messageId);
            if (messageOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("success", false, "error", "Message not found: " + messageId));
            }

            ChatMessage message = messageOpt.get();
            String rawInput = message.getContent();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("messageId", messageId);
            response.put("messageRole", message.getRole().name());
            response.put("messageTimestamp", message.getTimestamp() != null ? message.getTimestamp().toString() : null);

            // Stage 1: Raw input info
            response.put("rawInputLength", rawInput.length());
            response.put("rawInputPreview", rawInput.length() > 500 ? rawInput.substring(0, 500) + "..." : rawInput);
            response.put("rawInputLines", rawInput.split("\\n").length);

            // Stage 2: Extract stat blocks
            String extractedStatBlocks = entityStatBlockService.extractStatBlocksFromAIResponse(rawInput);
            response.put("extractedStatBlocksLength", extractedStatBlocks != null ? extractedStatBlocks.length() : 0);
            response.put("extractedStatBlocks", extractedStatBlocks);

            // Stage 3: Try to parse NPCs
            List<NPC> parsedNpcs = null;
            String parseError = null;
            try {
                parsedNpcs = entityStatBlockService.parseNPCsFromAIResponse(rawInput);
            } catch (Exception e) {
                parseError = e.getMessage();
            }

            if (parsedNpcs != null) {
                response.put("parsedNpcCount", parsedNpcs.size());
                response.put("parsedNpcNames", parsedNpcs.stream().map(NPC::getName).toList());
            } else {
                response.put("parsedNpcCount", 0);
                response.put("parseError", parseError);
            }

            // Stage 4: Look for common patterns that might indicate stat blocks
            Map<String, Boolean> patternMatches = new HashMap<>();
            patternMatches.put("hasCRPattern", rawInput.matches("(?s).*\\bCR\\s+\\d+.*"));
            patternMatches.put("hasXPPattern", rawInput.matches("(?s).*\\bXP\\s+[\\d,]+.*"));
            patternMatches.put("hasACPattern", rawInput.matches("(?s).*\\bAC\\s+\\d+.*"));
            patternMatches.put("hasHPPattern", rawInput.matches("(?s).*\\bhp\\s+\\d+.*"));
            patternMatches.put("hasStrPattern", rawInput.matches("(?s).*\\bStr\\s+\\d+.*"));
            patternMatches.put("hasDEFENSE", rawInput.contains("DEFENSE"));
            patternMatches.put("hasOFFENSE", rawInput.contains("OFFENSE"));
            patternMatches.put("hasSTATISTICS", rawInput.contains("STATISTICS"));
            response.put("patternMatches", patternMatches);

            // Stage 5: Find potential stat block headers
            List<String> potentialHeaders = new ArrayList<>();
            Pattern headerPattern = Pattern.compile(
                "^([A-Z][A-Za-z\\s'\\-]+?)\\s+CR\\s+(\\d+(?:/\\d+)?)",
                Pattern.MULTILINE
            );
            Matcher matcher = headerPattern.matcher(rawInput);
            while (matcher.find()) {
                potentialHeaders.add(matcher.group(0));
            }
            response.put("potentialHeaders", potentialHeaders);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            error.put("stackTrace", Arrays.toString(e.getStackTrace()).substring(0, Math.min(1000, Arrays.toString(e.getStackTrace()).length())));
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Debug endpoint: Parse the latest assistant message from a chat session and show parsing debug info.
     * One-step endpoint that fetches the most recent AI response from a session and shows why parsing may fail.
     */
    @GetMapping("/debug-parse-session/{sessionId}/latest")
    public ResponseEntity<Map<String, Object>> debugParseLatestMessage(@PathVariable Long sessionId) {
        try {
            Optional<ChatMessage> messageOpt = chatSessionService.getLatestAssistantMessage(sessionId);
            if (messageOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("success", false, "error", "No assistant message found in session: " + sessionId));
            }

            ChatMessage message = messageOpt.get();
            String rawInput = message.getContent();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("sessionId", sessionId);
            response.put("messageId", message.getId());
            response.put("messageRole", message.getRole().name());
            response.put("messageTimestamp", message.getTimestamp() != null ? message.getTimestamp().toString() : null);

            // Stage 1: Raw input info
            response.put("rawInputLength", rawInput.length());
            response.put("rawInputPreview", rawInput.length() > 500 ? rawInput.substring(0, 500) + "..." : rawInput);
            response.put("rawInputLines", rawInput.split("\\n").length);

            // Stage 2: Extract stat blocks
            String extractedStatBlocks = entityStatBlockService.extractStatBlocksFromAIResponse(rawInput);
            response.put("extractedStatBlocksLength", extractedStatBlocks != null ? extractedStatBlocks.length() : 0);
            response.put("extractedStatBlocks", extractedStatBlocks);

            // Stage 3: Try to parse NPCs
            List<NPC> parsedNpcs = null;
            String parseError = null;
            try {
                parsedNpcs = entityStatBlockService.parseNPCsFromAIResponse(rawInput);
            } catch (Exception e) {
                parseError = e.getMessage();
            }

            if (parsedNpcs != null) {
                response.put("parsedNpcCount", parsedNpcs.size());
                response.put("parsedNpcNames", parsedNpcs.stream().map(NPC::getName).toList());
            } else {
                response.put("parsedNpcCount", 0);
                response.put("parseError", parseError);
            }

            // Stage 4: Look for common patterns that might indicate stat blocks
            Map<String, Boolean> patternMatches = new HashMap<>();
            patternMatches.put("hasCRPattern", rawInput.matches("(?s).*\\bCR\\s+\\d+.*"));
            patternMatches.put("hasXPPattern", rawInput.matches("(?s).*\\bXP\\s+[\\d,]+.*"));
            patternMatches.put("hasACPattern", rawInput.matches("(?s).*\\bAC\\s+\\d+.*"));
            patternMatches.put("hasHPPattern", rawInput.matches("(?s).*\\bhp\\s+\\d+.*"));
            patternMatches.put("hasStrPattern", rawInput.matches("(?s).*\\bStr\\s+\\d+.*"));
            patternMatches.put("hasDEFENSE", rawInput.contains("DEFENSE"));
            patternMatches.put("hasOFFENSE", rawInput.contains("OFFENSE"));
            patternMatches.put("hasSTATISTICS", rawInput.contains("STATISTICS"));
            response.put("patternMatches", patternMatches);

            // Stage 5: Find potential stat block headers
            List<String> potentialHeaders = new ArrayList<>();
            Pattern headerPattern = Pattern.compile(
                "^([A-Z][A-Za-z\\s'\\-]+?)\\s+CR\\s+(\\d+(?:/\\d+)?)",
                Pattern.MULTILINE
            );
            Matcher matcher = headerPattern.matcher(rawInput);
            while (matcher.find()) {
                potentialHeaders.add(matcher.group(0));
            }
            response.put("potentialHeaders", potentialHeaders);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            error.put("stackTrace", Arrays.toString(e.getStackTrace()).substring(0, Math.min(1000, Arrays.toString(e.getStackTrace()).length())));
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Build a fallback NPCDTO when parsing fails, extracting what data we can from the text
     */
    private NPCDTO buildFallbackDto(String text, String fallbackName) {
        NPCDTO.NPCDTOBuilder builder = NPCDTO.builder()
            .name(fallbackName)
            .fullStatBlockText(text);

        if (text == null || text.isEmpty()) {
            return builder.build();
        }

        // Try to extract CR
        Matcher crMatcher = Pattern.compile("CR\\s*(\\d+(?:/\\d+)?)")
            .matcher(text);
        if (crMatcher.find()) {
            builder.challengeRating(crMatcher.group(1));
        }

        // Try to extract AC
        Matcher acMatcher = Pattern.compile("AC\\s+(\\d+)")
            .matcher(text);
        if (acMatcher.find()) {
            try {
                int ac = Integer.parseInt(acMatcher.group(1));
                Defense defense = new Defense();
                defense.setAc(ac);
                builder.defense(defense);
            } catch (NumberFormatException ignored) {}
        }

        // Try to extract HP
        Matcher hpMatcher = Pattern.compile("(?:HP|hp)\\s+(\\d+)")
            .matcher(text);
        if (hpMatcher.find()) {
            try {
                Defense defense = builder.build().getDefense();
                if (defense == null) {
                    defense = new Defense();
                }
                defense.setHp(hpMatcher.group(1));
                builder.defense(defense);
            } catch (Exception ignored) {}
        }

        // Try to extract Initiative
        Matcher initMatcher = Pattern.compile("Init\\s+([+\\-]?\\d+)")
            .matcher(text);
        if (initMatcher.find()) {
            builder.initiativeModifier(initMatcher.group(1));
        }

        return builder.build();
    }
}

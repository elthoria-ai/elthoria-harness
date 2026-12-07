package ai.elthoria.controllers;

import ai.elthoria.gameplay.stealth.StealthRuntime;
import ai.elthoria.models.ChatMessage;
import ai.elthoria.models.dto.StealthMoveDTO;
import ai.elthoria.models.dto.StealthNpcStateDTO;
import ai.elthoria.repositories.ChatMessageRepository;
import ai.elthoria.repositories.ChatSessionRepository;
import ai.elthoria.services.StealthNpcAiService;
import ai.elthoria.services.board.TacticalBoardService.SightEvidence;
import ai.elthoria.services.board.TacticalBoardException;
import ai.elthoria.util.ExactPositiveIdDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * REST controller for AI stealth NPC management. Every endpoint is campaign
 * scoped via a required {@code gameId} parameter (same contract as the
 * initiative endpoints) — legacy in-memory session-only state is unreachable.
 * All rules and persistence live in the shared stealth runtime.
 */
@RestController
@RequestMapping("/api/stealth-npc")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class StealthNpcController {

    private final StealthNpcAiService stealthNpcAiService;
    private final ChatSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;

    /**
     * Initialize a stealth AI session for an NPC.
     * Creates a background chat session and generates initial tactical moves.
     */
    @PostMapping("/initialize")
    public ResponseEntity<StealthNpcStateDTO> initializeStealthSession(
            @RequestParam Long gameId,
            @RequestBody InitializeStealthRequest request) {
        log.info("Initializing stealth session for NPC: {} in campaign {}", request.getNpcName(), gameId);
        try {
            StealthNpcStateDTO state = stealthNpcAiService.initializeStealthSession(
                    gameId,
                    request.getNpcId(),
                    request.getNpcName(),
                    request.getStatBlockText(),
                    request.getVisibility(),
                    request.getStealthBonus(),
                    request.getPartyContext(),
                    request.getGridContext()
            );
            return ResponseEntity.ok(state);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Request more tactical moves for a stealth NPC.
     * Used when the move queue is running low.
     */
    @PostMapping("/{npcId}/moves")
    public ResponseEntity<List<StealthMoveDTO>> requestMoreMoves(
            @PathVariable String npcId,
            @RequestParam Long gameId,
            @RequestBody RequestMovesRequest request) {
        log.info("Requesting more moves for NPC: {} in campaign {}", npcId, gameId);
        try {
            List<StealthMoveDTO> moves = stealthNpcAiService.requestMoreMoves(
                    gameId,
                    npcId,
                    request.getPartyContext(),
                    request.getGridContext(),
                    request.getCurrentRound()
            );
            return ResponseEntity.ok(moves);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Execute the next queued move for a stealth NPC.
     */
    @PostMapping("/{npcId}/execute")
    public ResponseEntity<StealthNpcStateDTO> executeNextMove(
            @PathVariable String npcId,
            @RequestParam Long gameId) {
        log.info("Executing next move for NPC: {} in campaign {}", npcId, gameId);
        try {
            return ResponseEntity.ok(stealthNpcAiService.executeNextMove(gameId, npcId));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Get the current stealth state of an NPC.
     */
    @GetMapping("/{npcId}")
    public ResponseEntity<StealthNpcStateDTO> getStealthState(
            @PathVariable String npcId,
            @RequestParam Long gameId) {
        StealthNpcStateDTO state = stealthNpcAiService.getStealthState(gameId, npcId);
        if (state == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(state);
    }

    /**
     * Update NPC visibility state (reveal, hide, etc).
     */
    @PatchMapping("/{npcId}/visibility")
    public ResponseEntity<StealthNpcStateDTO> updateVisibility(
            @PathVariable String npcId,
            @RequestParam Long gameId,
            @RequestBody Map<String, String> request) {
        String visibility = request.get("visibility");
        if (visibility == null) {
            return ResponseEntity.badRequest().build();
        }
        try {
            return ResponseEntity.ok(
                    stealthNpcAiService.updateVisibility(gameId, npcId, visibility));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/{npcId}/rehide")
    public ResponseEntity<StealthNpcStateDTO> rehide(@PathVariable String npcId,
                                                   @RequestParam Long gameId) {
        try {
            return ResponseEntity.ok(stealthNpcAiService.rehide(gameId, npcId));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Make a perception check against a stealthed NPC.
     */
    @PostMapping("/{npcId}/perception-check")
    public ResponseEntity<PerceptionCheckResult> makePerceptionCheck(
            @PathVariable String npcId,
            @RequestParam Long gameId,
            @RequestBody PerceptionCheckRequest request) {
        log.info("Perception check against NPC {} in campaign {} with +{} bonus",
                npcId, gameId, request.getPerceptionBonus());
        try {
            Long characterId = request.getCharacterId();
            if (characterId == null) {
                return ResponseEntity.badRequest().build();
            }
            StealthRuntime.PerceptionResult result = stealthNpcAiService.makePerceptionCheck(
                    gameId,
                    npcId,
                    characterId,
                    request.getPerceptionBonus(),
                    request.getDistanceInFeet()
            );
            return ResponseEntity.ok(PerceptionCheckResult.builder()
                    .detected(result.detected())
                    .newVisibility(result.state().getVisibility())
                    .roll(result.roll()).total(result.total()).adjusted(result.adjusted())
                    .dc(result.dc()).distancePenalty(result.distancePenalty()).state(result.state())
                    .build());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/{npcId}/board-perception-check")
    public ResponseEntity<PerceptionCheckResult> boardPerception(@PathVariable String npcId,
            @RequestParam Long gameId, @RequestBody BoardPerceptionRequest request) {
        if (request.getCharacterId() == null || request.getSavedGridId() == null) return ResponseEntity.badRequest().build();
        try {
            var result = stealthNpcAiService.makeBoardPerceptionCheck(gameId, npcId, request.getCharacterId(),
                    request.getPerceptionBonus(), request.getSavedGridId(), request.getExpectedRevision());
            var roll = result.perception();
            return ResponseEntity.ok(PerceptionCheckResult.builder()
                    .checkPerformed(result.checkPerformed()).reason(result.reason()).board(result.board())
                    .detected(roll != null && roll.detected()).newVisibility(result.state().getVisibility())
                    .roll(roll == null ? null : roll.roll()).total(roll == null ? null : roll.total())
                    .adjusted(roll == null ? null : roll.adjusted()).dc(roll == null ? null : roll.dc())
                    .distancePenalty(roll == null ? null : roll.distancePenalty()).state(result.state()).build());
        } catch (TacticalBoardException error) {
            return ResponseEntity.status(error.status()).build();
        } catch (IllegalArgumentException error) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Remove a stealth NPC (when revealed permanently or combat ends).
     */
    @DeleteMapping("/{npcId}")
    public ResponseEntity<Void> removeStealthNpc(
            @PathVariable String npcId,
            @RequestParam Long gameId) {
        log.info("Removing stealth NPC: {} in campaign {}", npcId, gameId);
        try {
            stealthNpcAiService.removeStealthNpc(gameId, npcId);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // ==================== Debug/Monitoring Endpoints ====================

    /**
     * Get full debug info for a stealth NPC including prompts and chat history.
     */
    @GetMapping("/{npcId}/debug")
    public ResponseEntity<StealthDebugDTO> getDebugInfo(
            @PathVariable String npcId,
            @RequestParam Long gameId) {
        StealthNpcStateDTO state = stealthNpcAiService.getStealthState(gameId, npcId);
        if (state == null) {
            return ResponseEntity.notFound().build();
        }

        List<ChatMessage> chatHistory = loadChatHistory(state);

        return ResponseEntity.ok(StealthDebugDTO.builder()
                .npcId(npcId)
                .npcName(state.getNpcName())
                .systemPrompt(state.getSystemPrompt())
                .statBlockText(state.getStatBlockText())
                .chatHistory(chatHistory.stream()
                        .map(msg -> ChatMessageDTO.builder()
                                .role(msg.getRole().name())
                                .content(msg.getContent())
                                .timestamp(msg.getTimestamp())
                                .agentName(msg.getAgent() != null ? msg.getAgent().getName() : null)
                                .tokenCount(msg.getTokenCount())
                                .latencyMs(msg.getLatencyMs())
                                .build())
                        .collect(Collectors.toList()))
                .currentState(state)
                .build());
    }

    /**
     * Get chat history for a stealth NPC's AI session.
     */
    @GetMapping("/{npcId}/chat-history")
    public ResponseEntity<List<ChatMessageDTO>> getChatHistory(
            @PathVariable String npcId,
            @RequestParam Long gameId) {
        StealthNpcStateDTO state = stealthNpcAiService.getStealthState(gameId, npcId);
        if (state == null) {
            return ResponseEntity.ok(List.of());
        }
        return ResponseEntity.ok(loadChatHistory(state).stream()
                .map(msg -> ChatMessageDTO.builder()
                        .role(msg.getRole().name())
                        .content(msg.getContent())
                        .timestamp(msg.getTimestamp())
                        .agentName(msg.getAgent() != null ? msg.getAgent().getName() : null)
                        .tokenCount(msg.getTokenCount())
                        .latencyMs(msg.getLatencyMs())
                        .build())
                .collect(Collectors.toList()));
    }

    private List<ChatMessage> loadChatHistory(StealthNpcStateDTO state) {
        if (state.getSessionId() == null) return List.of();
        return messageRepository.findBySessionIdOrderByTimestampAsc(state.getSessionId());
    }

    /**
     * Manually regenerate moves with custom context.
     */
    @PostMapping("/{npcId}/regenerate-moves")
    public ResponseEntity<StealthNpcStateDTO> regenerateMoves(
            @PathVariable String npcId,
            @RequestParam Long gameId,
            @RequestBody RegenerateMovesRequest request) {
        log.info("Regenerating moves for NPC {} with custom context", npcId);
        try {
            stealthNpcAiService.requestMoreMoves(
                    gameId,
                    npcId,
                    request.getPartyContext() != null ? request.getPartyContext() : "",
                    request.getGridContext() != null ? request.getGridContext() : "",
                    request.getCurrentRound()
            );
            StealthNpcStateDTO state = stealthNpcAiService.getStealthState(gameId, npcId);
            if (state == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(state);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // ==================== Request/Response DTOs ====================

    @lombok.Data
    public static class InitializeStealthRequest {
        private String npcId;
        private String npcName;
        private String statBlockText;
        private String visibility;
        private int stealthBonus;
        private String partyContext;
        private String gridContext;
    }

    @lombok.Data
    public static class RequestMovesRequest {
        private String partyContext;
        private String gridContext;
        private int currentRound;
    }

    @lombok.Data
    public static class PerceptionCheckRequest {
        @JsonDeserialize(using = ExactPositiveIdDeserializer.class)
        private Long characterId;
        private int perceptionBonus;
        private int distanceInFeet;
    }

    @lombok.Data
    public static class BoardPerceptionRequest {
        @JsonDeserialize(using = ExactPositiveIdDeserializer.class)
        private Long characterId;
        private int perceptionBonus;
        @JsonDeserialize(using = ExactPositiveIdDeserializer.class)
        private Long savedGridId;
        private String expectedRevision;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class PerceptionCheckResult {
        private boolean detected;
        private String newVisibility;
        private Integer roll;
        private Integer total;
        private Integer adjusted;
        private Integer dc;
        private Integer distancePenalty;
        private StealthNpcStateDTO state;
        private Boolean checkPerformed;
        private String reason;
        private SightEvidence board;
    }

    @lombok.Data
    public static class RegenerateMovesRequest {
        private String partyContext;
        private String gridContext;
        private int currentRound;
        private String customContext;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class StealthDebugDTO {
        private String npcId;
        private String npcName;
        private String systemPrompt;
        private String statBlockText;
        private List<ChatMessageDTO> chatHistory;
        private StealthNpcStateDTO currentState;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ChatMessageDTO {
        private String role;
        private String content;
        private LocalDateTime timestamp;
        private String agentName;
        private Integer tokenCount;
        private Long latencyMs;
    }
}

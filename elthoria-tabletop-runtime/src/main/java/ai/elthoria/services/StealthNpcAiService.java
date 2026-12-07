package ai.elthoria.services;

import ai.elthoria.gameplay.stealth.StealthRuntime;
import ai.elthoria.models.AgentProvider;
import ai.elthoria.models.ChatMessage;
import ai.elthoria.models.dto.StealthMoveDTO;
import ai.elthoria.models.dto.StealthNpcStateDTO;
import ai.elthoria.repositories.AgentProviderRepository;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.services.board.TacticalBoardService;
import ai.elthoria.services.board.TacticalBoardService.SightEvidence;
import ai.elthoria.repositories.ChatMessageRepository;
import ai.elthoria.repositories.ChatSessionRepository;
import ai.elthoria.services.agent.CliAgentService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * AI prompting layer for stealth NPCs. All state transitions, rolls, and
 * persistence belong to the shared {@link StealthRuntime} through the campaign
 * scoped {@link StealthNpcStateStoreAdapter}; this service generates and queues
 * moves only. Every operation requires a campaign id — legacy session-only
 * state is unreachable by design.
 *
 * <p>Pathfinder 1e rules (moving +20 / stationary +40 invisibility modifiers,
 * DC 20 floor, 50% miss chance, attack breaking normal invisibility) live in
 * the shared runtime, not here.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StealthNpcAiService {

    private final StealthRuntime stealthRuntime;
    private final ChatSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;
    private final ObjectMapper objectMapper;
    private final CliAgentService cliAgentService;
    private final AgentProviderRepository agentProviderRepository;
    private final CharacterRepository characterRepository;
    private final TacticalBoardService tacticalBoards;

    /** Timeout for AI calls in seconds. */
    private static final int AI_TIMEOUT_SECONDS = 60;

    /**
     * Initialize a stealth AI session for an NPC and persist its state.
     * Creates a new chat session and generates initial moves using real AI or fallback.
     */
    @Transactional
    public StealthNpcStateDTO initializeStealthSession(Long gameId, String npcId, String npcName,
                                                       String statBlockText, String visibility,
                                                       int stealthBonus, String partyContext,
                                                       String gridContext) {
        log.info("Initializing stealth AI session for NPC: {} ({}) in campaign {}",
                npcName, npcId, gameId);

        StealthNpcStateDTO state = StealthNpcStateDTO.builder()
                .npcId(npcId)
                .npcName(npcName)
                .statBlockText(statBlockText)
                .visibility(visibility)
                .stealthBonus(stealthBonus)
                .systemPrompt(buildStealthSystemPrompt(npcName, statBlockText, visibility, stealthBonus))
                .build();
        state = stealthRuntime.initialize(state, gameId);

        // Initial tactical plan (AI first, hardcoded fallback).
        List<StealthMoveDTO> initialMoves = generateInitialMoves(state, partyContext, gridContext);
        stealthRuntime.queueMoves(gameId, npcId, initialMoves, 1);
        return stealthRuntime.find(gameId, npcId).orElse(state);
    }

    /**
     * Request more tactical moves for a stealth NPC; queues without changing posture.
     */
    @Transactional
    public List<StealthMoveDTO> requestMoreMoves(Long gameId, String npcId,
                                                 String partyContext, String gridContext,
                                                 int currentRound) {
        StealthNpcStateDTO state = stealthRuntime.find(gameId, npcId).orElse(null);
        if (state == null) {
            log.warn("No stealth state found for NPC: {} in campaign {}", npcId, gameId);
            return Collections.emptyList();
        }

        log.info("Requesting more moves for stealth NPC: {}", state.getNpcName());

        List<StealthMoveDTO> newMoves;
        if (state.getSessionId() != null) {
            String contextMessage = buildContinuationContextMessage(state, partyContext, gridContext, currentRound);

            // Save the context message to the session
            ChatMessage userMsg = ChatMessage.builder()
                    .session(sessionRepository.findById(state.getSessionId()).orElse(null))
                    .role(ChatMessage.MessageRole.USER)
                    .content(contextMessage)
                    .timestamp(LocalDateTime.now())
                    .build();
            messageRepository.save(userMsg);

            newMoves = generateMovesWithAi(state, state.getSystemPrompt(), contextMessage, state.getSessionId());
            if (newMoves.isEmpty()) {
                log.warn("AI returned no additional moves, falling back to hardcoded");
                newMoves = generateAdditionalMoves(state, partyContext, gridContext, currentRound);
            }
        } else {
            newMoves = generateAdditionalMoves(state, partyContext, gridContext, currentRound);
        }

        // Queue through the runtime (persistence + validation live there).
        stealthRuntime.queueMoves(gameId, npcId, newMoves, currentRound);
        return newMoves;
    }

    /**
     * Execute the next queued move for a stealth NPC through the shared runtime.
     */
    public StealthNpcStateDTO executeNextMove(Long gameId, String npcId) {
        return stealthRuntime.executeNextMove(gameId, npcId);
    }

    /**
     * Update NPC visibility state (reveal/hide) through the shared runtime.
     */
    @Transactional
    public StealthNpcStateDTO updateVisibility(Long gameId, String npcId, String newVisibility) {
        return stealthRuntime.updateVisibility(gameId, npcId, newVisibility);
    }

    @Transactional
    public StealthNpcStateDTO rehide(Long gameId, String npcId) {
        return stealthRuntime.rehide(gameId, npcId);
    }

    /**
     * Perception check against a stealthed NPC; the runtime records who detected.
     */
    @Transactional
    public StealthRuntime.PerceptionResult makePerceptionCheck(Long gameId, String npcId,
                                                               Long characterId,
                                                               int perceptionBonus, int distanceInFeet) {
        if (gameId == null || gameId < 1 || characterId == null || characterId < 1
                || characterRepository.findByIdAndGameId(characterId, gameId).isEmpty()) {
            throw new IllegalArgumentException("Character not found for campaign");
        }
        return stealthRuntime.makePerceptionCheck(gameId, npcId, characterId, perceptionBonus, distanceInFeet);
    }

    public record BoardPerceptionResult(boolean checkPerformed, String reason,
            StealthRuntime.PerceptionResult perception, StealthNpcStateDTO state, SightEvidence board) {}

    /** Visual-only board check. Unknown geometry is an error, never a manual-distance fallback. */
    @Transactional
    public BoardPerceptionResult makeBoardPerceptionCheck(Long gameId, String npcId, Long characterId,
            int perceptionBonus, long savedGridId, String expectedRevision) {
        if (gameId == null || gameId < 1 || characterId == null || characterId < 1
                || characterRepository.findByIdAndGameId(characterId, gameId).isEmpty()) {
            throw new IllegalArgumentException("Character not found for campaign");
        }
        // The canonical board row stays locked through the perception roll/commit.
        SightEvidence board = tacticalBoards.perception(savedGridId, gameId, expectedRevision, characterId, npcId);
        StealthNpcStateDTO state = stealthRuntime.find(gameId, npcId)
                .orElseThrow(() -> new IllegalArgumentException("Stealth state not found for campaign"));
        if (board.blocked()) {
            return new BoardPerceptionResult(false, "visual_path_blocked", null, state, board);
        }
        StealthRuntime.PerceptionResult perception = stealthRuntime.makePerceptionCheck(gameId, npcId,
                characterId, perceptionBonus, board.distanceInFeet());
        return new BoardPerceptionResult(true, "checked", perception, perception.state(), board);
    }

    /**
     * Get the current state of a stealth NPC.
     */
    public StealthNpcStateDTO getStealthState(Long gameId, String npcId) {
        return stealthRuntime.find(gameId, npcId).orElse(null);
    }

    /**
     * Remove a stealth NPC (when revealed or combat ends).
     */
    @Transactional
    public void removeStealthNpc(Long gameId, String npcId) {
        stealthRuntime.remove(gameId, npcId);
    }

    // ==================== AI integration ====================

    /** Builds the system prompt from the stat block and posture. */
    private String buildStealthSystemPrompt(String npcName, String statBlockText,
                                            String visibility, int stealthBonus) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are the tactical AI controlling a stealthed NPC: ").append(npcName).append("\n\n");
        sb.append("Visibility: ").append(visibility).append("\n");
        sb.append("Stealth bonus: ").append(stealthBonus).append("\n\n");
        if (statBlockText != null && !statBlockText.isBlank()) {
            sb.append("Stat block:\n").append(statBlockText).append("\n\n");
        }
        sb.append("""
                Pathfinder 1e stealth rules to respect:
                - Invisible creatures have total concealment (50% miss chance)
                - DC 20 Perception to notice an invisible creature within 30ft
                - Moving while invisible: stealth +20; stationary: +40
                - Normal invisibility breaks on attack; greater invisibility does not
                Plan moves that preserve concealment until a decisive moment.
                """);
        return sb.toString();
    }

    /** Generates the initial tactical plan (AI first, fallback moves if AI fails). */
    private List<StealthMoveDTO> generateInitialMoves(StealthNpcStateDTO state,
                                                      String partyContext, String gridContext) {
        if (state.getSessionId() == null) {
            return generateAdditionalMoves(state, partyContext, gridContext, 1);
        }
        List<StealthMoveDTO> moves = generateMovesWithAi(state, state.getSystemPrompt(),
                "Plan your opening 3-5 moves.", state.getSessionId());
        if (moves.isEmpty()) {
            return generateAdditionalMoves(state, partyContext, gridContext, 1);
        }
        return moves;
    }

    /**
     * Generate moves using real AI via CliAgentService. Falls back to empty list if AI fails.
     */
    private List<StealthMoveDTO> generateMovesWithAi(StealthNpcStateDTO state, String systemPrompt,
                                                     String userMessage, Long sessionId) {
        try {
            // Get the default AI agent
            AgentProvider agent = agentProviderRepository.findByIsDefaultTrue()
                    .orElseGet(() -> agentProviderRepository.findByName("claude").orElse(null));

            if (agent == null) {
                log.warn("No AI agent available, cannot generate moves with AI");
                return Collections.emptyList();
            }

            // Build the full prompt with system context and user message
            String fullPrompt = buildAiPrompt(systemPrompt, userMessage);

            log.info("Calling AI ({}) to generate stealth moves for {}",
                    agent.getName(), state.getNpcName());

            // Execute AI call with timeout
            StringBuilder responseBuilder = new StringBuilder();
            CompletableFuture<CliAgentService.CliResponse> future = cliAgentService.execute(
                    agent,
                    fullPrompt,
                    chunk -> responseBuilder.append(chunk)
            );

            // Wait for response with timeout
            CliAgentService.CliResponse response = future.get(AI_TIMEOUT_SECONDS, TimeUnit.SECONDS);

            if (!response.isSuccess()) {
                log.error("AI call failed: {}", response.getError());
                return Collections.emptyList();
            }

            String aiResponse = response.getContent();
            log.debug("AI response: {}", aiResponse);

            // Save AI response to chat session
            if (sessionId != null) {
                sessionRepository.findById(sessionId).ifPresent(session -> {
                    ChatMessage assistantMsg = ChatMessage.builder()
                            .session(session)
                            .role(ChatMessage.MessageRole.ASSISTANT)
                            .content(aiResponse)
                            .agent(agent)
                            .tokenCount(response.getTokenCount())
                            .latencyMs(response.getLatencyMs())
                            .timestamp(LocalDateTime.now())
                            .build();
                    messageRepository.save(assistantMsg);
                });
            }

            // Parse moves from AI response
            return parseMovesFromAiResponse(aiResponse);

        } catch (Exception e) {
            log.error("Failed to generate moves with AI: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    /**
     * Build the full prompt to send to the AI.
     */
    private String buildAiPrompt(String systemPrompt, String userMessage) {
        return String.format("""
            SYSTEM CONTEXT:
            %s

            USER REQUEST:
            %s

            IMPORTANT: Respond with a JSON array of moves. Each move should have:
            - actionType: One of MOVE, HIDE, ATTACK, OBSERVE, DISTRACT, RETREAT, PREPARE_AMBUSH
            - reasoning: Why you're taking this action
            - stealthDC: Estimated stealth check DC for this action
            - roundNumber: Which round this action is for
            - targetPosition: {x, y} coordinates if moving (optional)
            - targetId: ID of target if attacking/observing (optional)

            Example response format:
            ```json
            [
              {"actionType": "OBSERVE", "reasoning": "Study party to identify weakest target", "stealthDC": 25, "roundNumber": 1},
              {"actionType": "MOVE", "reasoning": "Move behind party caster", "stealthDC": 15, "roundNumber": 2, "targetPosition": {"x": 5, "y": 8}},
              {"actionType": "ATTACK", "reasoning": "Strike from invisibility", "stealthDC": 20, "roundNumber": 3, "targetId": "caster-1"}
            ]
            ```
            """, systemPrompt, userMessage);
    }

    /**
     * Parse moves from AI response text. Looks for JSON array in the response.
     */
    private List<StealthMoveDTO> parseMovesFromAiResponse(String response) {
        if (response == null || response.isBlank()) {
            return Collections.emptyList();
        }

        try {
            // Try to find JSON array in the response
            String jsonArray = extractJsonArray(response);
            if (jsonArray == null) {
                log.warn("No JSON array found in AI response");
                return Collections.emptyList();
            }

            // Parse the JSON array
            List<java.util.Map<String, Object>> movesList = objectMapper.readValue(
                    jsonArray,
                    new TypeReference<java.util.List<java.util.Map<String, Object>>>() {}
            );

            List<StealthMoveDTO> moves = new ArrayList<>();
            for (java.util.Map<String, Object> moveMap : movesList) {
                StealthMoveDTO.StealthMoveDTOBuilder builder = StealthMoveDTO.builder()
                        .actionType((String) moveMap.get("actionType"))
                        .reasoning((String) moveMap.get("reasoning"))
                        .stealthDC(moveMap.get("stealthDC") != null
                                ? ((Number) moveMap.get("stealthDC")).intValue() : 0)
                        .roundNumber(moveMap.get("roundNumber") != null
                                ? ((Number) moveMap.get("roundNumber")).intValue() : 1);

                // Parse target position if present
                if (moveMap.containsKey("targetPosition") && moveMap.get("targetPosition") != null) {
                    @SuppressWarnings("unchecked")
                    java.util.Map<String, Object> posMap =
                            (java.util.Map<String, Object>) moveMap.get("targetPosition");
                    if (posMap != null && posMap.containsKey("x") && posMap.containsKey("y")) {
                        builder.targetPosition(StealthMoveDTO.PositionDTO.builder()
                                .x(((Number) posMap.get("x")).intValue())
                                .y(((Number) posMap.get("y")).intValue())
                                .build());
                    }
                }

                // Parse target ID if present
                if (moveMap.containsKey("targetId")) {
                    builder.targetId((String) moveMap.get("targetId"));
                }

                moves.add(builder.build());
            }

            log.info("Parsed {} moves from AI response", moves.size());
            return moves;

        } catch (Exception e) {
            log.error("Failed to parse moves from AI response: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * Extract JSON array from response text. Handles markdown code fences and
     * prose-wrapped payloads.
     */
    private String extractJsonArray(String response) {
        int start = response.indexOf('[');
        if (start < 0) return null;
        int depth = 0;
        for (int i = start; i < response.length(); i++) {
            char c = response.charAt(i);
            if (c == '[') depth++;
            else if (c == ']') {
                depth--;
                if (depth == 0) return response.substring(start, i + 1);
            }
        }
        return null;
    }

    /**
     * Build context message for continuation (requesting more moves).
     */
    private String buildContinuationContextMessage(StealthNpcStateDTO state, String partyContext,
                                                   String gridContext, int currentRound) {
        StringBuilder sb = new StringBuilder();
        sb.append("UPDATED SITUATION (Round ").append(currentRound).append("):\n\n");

        sb.append("Current NPC State:\n");
        sb.append("- Visibility: ").append(state.getVisibility()).append("\n");
        sb.append("- Current Stealth Check: ").append(state.getCurrentStealthCheck()).append("\n");
        sb.append("- Is Moving: ").append(state.isMoving()).append("\n");

        if (!state.getExecutedMoves().isEmpty()) {
            sb.append("\nPreviously Executed Moves:\n");
            for (StealthMoveDTO move : state.getExecutedMoves()) {
                sb.append("- Round ").append(move.getRoundNumber()).append(": ")
                  .append(move.getActionType()).append("\n");
            }
        }

        sb.append("\nParty Context:\n").append(partyContext).append("\n");
        sb.append("\nGrid/Map Context:\n").append(gridContext).append("\n");

        sb.append("\nPlease plan your next 3-5 tactical moves. Respond with JSON array of moves.\n");

        return sb.toString();
    }

    /**
     * Hardcoded fallback tactical moves when AI is unavailable.
     */
    private List<StealthMoveDTO> generateAdditionalMoves(StealthNpcStateDTO state,
                                                         String partyContext, String gridContext,
                                                         int currentRound) {
        // Simple posture-driven fallback: observe first, then reposition, then hide.
        List<StealthMoveDTO> moves = new ArrayList<>();
        moves.add(StealthMoveDTO.builder()
                .actionType("OBSERVE")
                .reasoning("Watch for the strongest threat before committing")
                .stealthDC(state.getCurrentStealthCheck())
                .roundNumber(currentRound)
                .build());
        moves.add(StealthMoveDTO.builder()
                .actionType(state.isMoving() ? "HIDE" : "MOVE")
                .reasoning(state.isMoving()
                        ? "Go still to regain the stationary bonus"
                        : "Reposition for a better ambush angle")
                .stealthDC(state.getCurrentStealthCheck()
                        + StealthRuntime.invisibilityModifier(state.getVisibility(), !state.isMoving())
                        - state.getInvisibilityStealthModifier())
                .roundNumber(currentRound + 1)
                .build());
        return moves;
    }
}

package ai.elthoria.models.stealth;

import ai.elthoria.models.Game;
import ai.elthoria.models.dto.StealthMoveDTO;
import ai.elthoria.models.dto.StealthNpcStateDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import javax.persistence.*;
import lombok.*;

/**
 * Campaign-scoped persistence for AI-controlled stealth NPC state. JSON columns
 * hold the shared {@link StealthNpcStateDTO} aggregate so the runtime contract
 * stays one object; identity and campaign ownership are relational. Visibility
 * and detection truth lives here, not in any in-memory map.
 */
@Entity
@Table(name = "stealth_npc_state",
        indexes = @Index(name = "idx_stealth_npc_state_game_npc",
                columnList = "game_id, npc_id", unique = true))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StealthNpcStateEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Owning campaign; deleting a campaign removes its stealth state. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "game_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_stealth_npc_state_game"))
    private Game game;

    /** Host NPC identifier (opaque to persistence; scoped by game_id). */
    @Column(name = "npc_id", nullable = false, length = 255)
    private String npcId;

    @Column(nullable = false, length = 255)
    private String npcName;

    @Column(nullable = false, length = 32)
    private String visibility;

    @Column(nullable = false)
    private int stealthBonus;

    @Column(nullable = false)
    private int perceptionBonus;

    @Column(name = "current_stealth_check", nullable = false)
    private int currentStealthCheck;

    @Column(name = "is_moving", nullable = false)
    private boolean moving;

    /** JSON array of StealthMoveDTO queued but not yet executed. */
    @Column(name = "queued_moves", nullable = false, columnDefinition = "TEXT")
    private String queuedMovesJson;

    /** JSON array of executed StealthMoveDTO history. */
    @Column(name = "executed_moves", nullable = false, columnDefinition = "TEXT")
    private String executedMovesJson;

    /** JSON array of character IDs that have detected this NPC. */
    @Column(name = "detected_by", nullable = false, columnDefinition = "TEXT")
    private String detectedByJson;

    /** JSON map of party member id -> detection status for UI projections. */
    @Column(name = "party_detection_status", nullable = false, columnDefinition = "TEXT")
    private String partyDetectionStatusJson;

    /** Optional linked AI chat session for continuation. */
    @Column(name = "session_id")
    private Long sessionId;

    @Column(name = "total_moves_generated", nullable = false)
    private int totalMovesGenerated;

    @Column(name = "total_perception_checks", nullable = false)
    private int totalPerceptionChecks;

    @Column(name = "stealth_ai_enabled", nullable = false)
    private boolean stealthAiEnabled;

    @Column(name = "last_update_time", nullable = false)
    private long lastUpdateTime;

    // ==================== mapping ====================

    private static final TypeReference<java.util.List<StealthMoveDTO>> MOVES =
            new TypeReference<>() {};
    private static final TypeReference<java.util.Set<Long>> IDS =
            new TypeReference<>() {};
    private static final TypeReference<java.util.Map<String, String>> STATUS =
            new TypeReference<>() {};

    public StealthNpcStateDTO toDto() {
        ObjectMapper mapper = SharedMapper.INSTANCE;
        return StealthNpcStateDTO.builder()
                .npcId(npcId)
                .npcName(npcName)
                .visibility(visibility)
                .stealthBonus(stealthBonus)
                .perceptionBonus(perceptionBonus)
                .currentStealthCheck(currentStealthCheck)
                .isMoving(moving)
                .queuedMoves(readMoves(mapper, queuedMovesJson))
                .executedMoves(readMoves(mapper, executedMovesJson))
                .detectedByCharacterIds(readIds(mapper, detectedByJson))
                .partyDetectionStatus(readStatus(mapper, partyDetectionStatusJson))
                .sessionId(sessionId)
                .totalMovesGenerated(totalMovesGenerated)
                .totalPerceptionChecks(totalPerceptionChecks)
                .stealthAiEnabled(stealthAiEnabled)
                .lastUpdateTime(lastUpdateTime)
                .build();
    }

    public static StealthNpcStateEntity fromDto(Game game, StealthNpcStateDTO dto, ObjectMapper mapper) {
        StealthNpcStateEntity entity = new StealthNpcStateEntity();
        entity.game = game;
        entity.npcId = dto.getNpcId();
        entity.applyDto(dto, mapper);
        return entity;
    }

    /** Applies DTO state onto a managed row, preserving identity and campaign link. */
    public void applyDto(StealthNpcStateDTO dto, ObjectMapper mapper) {
        this.npcName = dto.getNpcName();
        this.visibility = dto.getVisibility();
        this.stealthBonus = dto.getStealthBonus();
        this.perceptionBonus = dto.getPerceptionBonus();
        this.currentStealthCheck = dto.getCurrentStealthCheck();
        this.moving = dto.isMoving();
        this.queuedMovesJson = writeMoves(mapper, dto.getQueuedMoves());
        this.executedMovesJson = writeMoves(mapper, dto.getExecutedMoves());
        this.detectedByJson = writeIds(mapper, dto.getDetectedByCharacterIds());
        this.partyDetectionStatusJson = writeStatus(mapper, dto.getPartyDetectionStatus());
        this.sessionId = dto.getSessionId();
        this.totalMovesGenerated = dto.getTotalMovesGenerated();
        this.totalPerceptionChecks = dto.getTotalPerceptionChecks();
        this.stealthAiEnabled = dto.isStealthAiEnabled();
        this.lastUpdateTime = dto.getLastUpdateTime();
    }

    private static java.util.List<StealthMoveDTO> readMoves(ObjectMapper mapper, String json) {
        if (json == null || json.isBlank()) return new java.util.ArrayList<>();
        try {
            return mapper.readValue(json, MOVES);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Corrupt stealth move payload", e);
        }
    }

    private static java.util.Set<Long> readIds(ObjectMapper mapper, String json) {
        if (json == null || json.isBlank()) return new java.util.HashSet<>();
        try {
            return mapper.readValue(json, IDS);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Corrupt stealth detection payload", e);
        }
    }

    private static java.util.Map<String, String> readStatus(ObjectMapper mapper, String json) {
        if (json == null || json.isBlank()) return new java.util.HashMap<>();
        try {
            return mapper.readValue(json, STATUS);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Corrupt stealth detection-status payload", e);
        }
    }

    private static String writeMoves(ObjectMapper mapper, java.util.List<StealthMoveDTO> moves) {
        try {
            return mapper.writeValueAsString(moves == null ? java.util.List.of() : moves);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize stealth moves", e);
        }
    }

    private static String writeIds(ObjectMapper mapper, java.util.Set<Long> ids) {
        try {
            return mapper.writeValueAsString(ids == null ? java.util.Set.of() : ids);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize stealth detections", e);
        }
    }

    private static String writeStatus(ObjectMapper mapper, java.util.Map<String, String> status) {
        try {
            return mapper.writeValueAsString(status == null ? java.util.Map.of() : status);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize stealth detection status", e);
        }
    }

    /** Lazily-shared mapper holder (Jackson is thread-safe once configured). */
    private static final class SharedMapper {
        private static final ObjectMapper INSTANCE = new ObjectMapper();
    }
}

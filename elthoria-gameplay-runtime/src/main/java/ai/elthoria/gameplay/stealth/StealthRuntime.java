package ai.elthoria.gameplay.stealth;

import ai.elthoria.models.dto.StealthMoveDTO;
import ai.elthoria.models.dto.StealthNpcStateDTO;

import java.util.Objects;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import ai.elthoria.util.StealthRules;

/**
 * Framework-free stealth/perception state machine shared by REST, MCP, and
 * any other host adapter. One rule layer, explicit ports: persistence lives
 * behind {@link StealthStateStore}, randomness behind {@link D20Roller}.
 *
 * <p>Every mutating command requires a scoped key ({@code gameId + npcId}).
 * A bare npcId is never a global lookup: a legacy (null-campaign) row belongs
 * to its creator session only and cannot be found, mutated, or aged by a
 * campaign command. Detection outcomes are decided here so every host records
 * the same per-character detection set and visibility transitions.</p>
 */
public final class StealthRuntime {

    /** Supplies one replayable d20 result in [1,20]; every result is validated. */
    @FunctionalInterface
    public interface D20Roller {
        int roll();
    }

    /** Pathfinder 1e stealth constants shared by every host. */
    public static final int MOVING_INVIS_BONUS = StealthRules.MOVING_INVIS_BONUS;
    /** @deprecated Historical name retained for source compatibility; the modifier is a bonus. */
    @Deprecated
    public static final int MOVING_INVIS_PENALTY = MOVING_INVIS_BONUS;
    public static final int STATIONARY_INVIS_BONUS = StealthRules.STATIONARY_INVIS_BONUS;
    public static final int INVISIBLE_MIN_DC = StealthRules.INVISIBLE_MIN_DC;
    public static final int INVISIBLE_MISS_CHANCE = StealthRules.INVISIBLE_MISS_CHANCE;

    private static final int MAX_ROUNDS = 100;

    private final StealthStateStore store;
    private final D20Roller rolls;

    public StealthRuntime(StealthStateStore store, D20Roller rolls) {
        this.store = Objects.requireNonNull(store, "store");
        this.rolls = Objects.requireNonNull(rolls, "rolls");
    }

    /** Validates defaults and persists a freshly initialized state. */
    public StealthNpcStateDTO initialize(StealthNpcStateDTO state, Long gameId) {
        Objects.requireNonNull(state, "state");
        requireGame(gameId);
        requireNpcId(state);
        state.setVisibility(physicalVisibility(state.getVisibility()));
        if (state.getQueuedMoves() == null) state.setQueuedMoves(new ArrayList<>());
        if (state.getExecutedMoves() == null) state.setExecutedMoves(new ArrayList<>());
        if (state.getDetectedByCharacterIds() == null) state.setDetectedByCharacterIds(new HashSet<>());
        if (state.getPartyDetectionStatus() == null) state.setPartyDetectionStatus(new HashMap<>());
        if ("visible".equals(state.getVisibility())) {
            state.setCurrentStealthCheck(0);
        } else if (state.getCurrentStealthCheck() == 0) {
            state.setCurrentStealthCheck(rollStealthCheck(state, state.isMoving()));
        }
        state.setLastUpdateTime(timestamp());
        return store.save(gameId, state);
    }

    /** Validates and persists an explicit host-constructed state update. */
    public StealthNpcStateDTO update(StealthNpcStateDTO state, Long gameId) {
        Objects.requireNonNull(state, "state");
        requireGame(gameId);
        requireNpcId(state);
        state.setVisibility(physicalVisibility(state.getVisibility()));
        state.setLastUpdateTime(timestamp());
        return store.save(gameId, state);
    }

    /** Queues host-proposed moves for the given round without touching stealth posture. */
    public List<StealthMoveDTO> queueMoves(Long gameId, String npcId,
                                                     List<StealthMoveDTO> moves, int roundNumber) {
        StealthNpcStateDTO state = requireScoped(gameId, npcId);
        requireRound(roundNumber);
        if (moves == null) return state.getQueuedMoves();
        for (StealthMoveDTO move : moves) {
            Objects.requireNonNull(move, "move");
            if (move.getActionType() == null || move.getActionType().isBlank()) {
                throw new IllegalArgumentException("Each queued move needs an actionType");
            }
            move.setRoundNumber(roundNumber);
            state.getQueuedMoves().add(move);
        }
        state.setLastUpdateTime(timestamp());
        return store.save(gameId, state).getQueuedMoves();
    }

    /** Executes the next queued move and applies its stealth-posture effects. */
    public StealthNpcStateDTO executeNextMove(Long gameId, String npcId) {
        StealthNpcStateDTO state = requireScoped(gameId, npcId);
        if (state.getQueuedMoves() == null || state.getQueuedMoves().isEmpty()) return state;
        StealthMoveDTO move = state.getQueuedMoves().remove(0);
        applyMoveEffects(state, move);
        state.getExecutedMoves().add(move);
        state.setTotalMovesGenerated(state.getTotalMovesGenerated() + 1);
        state.setLastUpdateTime(timestamp());
        return store.save(gameId, state);
    }

    /** Reveal/hide/reclassify transition; 'detected' is reserved for perception outcomes. */
    public StealthNpcStateDTO updateVisibility(Long gameId, String npcId, String newVisibility) {
        StealthNpcStateDTO state = requireScoped(gameId, npcId);
        if (newVisibility == null || newVisibility.isBlank()) {
            throw new IllegalArgumentException("visibility required");
        }
        if ("detected".equals(newVisibility)) {
            throw new IllegalArgumentException(
                    "visibility 'detected' is reserved for perception outcomes");
        }
        state.setVisibility(physicalVisibility(newVisibility));
        clearDetection(state);
        if ("hidden".equals(state.getVisibility())) state.setMoving(false);
        state.setCurrentStealthCheck("visible".equals(state.getVisibility())
                ? 0 : rollStealthCheck(state, state.isMoving()));
        state.setLastUpdateTime(timestamp());
        return store.save(gameId, state);
    }

    /** New concealment attempt without cancelling invisibility or consuming the AI queue. */
    public StealthNpcStateDTO rehide(Long gameId, String npcId) {
        StealthNpcStateDTO state = requireScoped(gameId, npcId);
        hide(state);
        state.setLastUpdateTime(timestamp());
        return store.save(gameId, state);
    }

    /** Perception attempt by a character; records per-character detection on success. */
    public PerceptionResult makePerceptionCheck(Long gameId, String npcId, Long characterId,
                                                int perceptionBonus, int distanceInFeet) {
        StealthNpcStateDTO state = requireScoped(gameId, npcId);
        if (characterId == null || characterId < 1) {
            throw new IllegalArgumentException("characterId required");
        }
        if (distanceInFeet < 0) throw new IllegalArgumentException("distanceInFeet must not be negative");
        int roll = rollD20();
        int total = roll + perceptionBonus;
        int distancePenalty = distanceInFeet / 10;
        int adjusted = total - distancePenalty;
        int dc = detectionDC(state);
        boolean detected = "visible".equals(state.getVisibility()) || adjusted >= dc;
        if (detected) {
            state.getDetectedByCharacterIds().add(characterId);
            state.getPartyDetectionStatus().put(String.valueOf(characterId), "detected");
            // Learning a concealed creature's location does not end its invisibility
            // or grant any other observer knowledge of it.
        }
        state.setTotalPerceptionChecks(state.getTotalPerceptionChecks() + 1);
        state.setLastUpdateTime(timestamp());
        StealthNpcStateDTO saved = store.save(gameId, state);
        return new PerceptionResult(detected, roll, total, adjusted, dc, distancePenalty, saved);
    }

    /** Removes the state entirely (combat end or GM dismissal). */
    public void remove(Long gameId, String npcId) {
        requireScoped(gameId, npcId);
        store.delete(gameId, npcId);
    }

    /** Read-only scoped lookup; legacy null-campaign rows are never returned here. */
    public Optional<StealthNpcStateDTO> find(Long gameId, String npcId) {
        if (gameId == null || gameId < 1 || npcId == null || npcId.isBlank()) {
            return Optional.empty();
        }
        return store.find(gameId, npcId).map(StealthRuntime::normalizeState);
    }

    // ==================== shared rules ====================

    /** Stealth check result = d20 + skill bonus + invisibility movement modifier. */
    public int rollStealthCheck(StealthNpcStateDTO state, boolean moving) {
        return rollD20() + state.getStealthBonus() + invisibilityModifier(state.getVisibility(), moving);
    }

    /** Pathfinder 1e: invisible moving +20, invisible stationary +40, otherwise 0. */
    public static int invisibilityModifier(String visibility, boolean moving) {
        return StealthRules.invisibilityModifier(visibility, moving);
    }

    /** Detection DC: stealth result, floored at 20 for any invisibility class. */
    public static int detectionDC(StealthNpcStateDTO state) {
        return state.getDetectionDC();
    }

    /** 50% miss chance only for invisibility classes. */
    public static int missChance(String visibility) {
        return StealthRules.missChance(visibility);
    }

    /** Invisibility classes that grant total concealment. */
    public static boolean isInvisible(String visibility) {
        return StealthRules.isInvisible(visibility);
    }

    private void applyMoveEffects(StealthNpcStateDTO state, StealthMoveDTO move) {
        switch (move.getActionType()) {
            case "MOVE", "RETREAT", "DISTRACT" -> {
                state.setMoving(true);
                state.setCurrentStealthCheck(rollStealthCheck(state, true));
            }
            case "HIDE" -> hide(state);
            case "ATTACK" -> {
                // Normal invisibility breaks on attack; greater invisibility does not.
                if ("invisible".equals(state.getVisibility()) || "hidden".equals(state.getVisibility())) {
                    state.setVisibility("visible");
                    clearDetection(state);
                    state.setCurrentStealthCheck(0);
                }
                stopMoving(state);
            }
            case "OBSERVE", "PREPARE_AMBUSH" -> stopMoving(state);
            default -> throw new IllegalArgumentException("Unknown actionType: " + move.getActionType());
        }
    }

    private void hide(StealthNpcStateDTO state) {
        if (!isInvisible(state.getVisibility())) state.setVisibility("hidden");
        clearDetection(state);
        state.setMoving(false);
        state.setCurrentStealthCheck(rollStealthCheck(state, false));
    }

    private static void stopMoving(StealthNpcStateDTO state) {
        if (state.isMoving() && isInvisible(state.getVisibility())) {
            state.setCurrentStealthCheck(state.getCurrentStealthCheck()
                    + invisibilityModifier(state.getVisibility(), false)
                    - invisibilityModifier(state.getVisibility(), true));
        }
        state.setMoving(false);
    }

    private static String physicalVisibility(String visibility) {
        if (visibility == null || visibility.isBlank()) return "hidden";
        // Old snapshots discarded concealment when any observer succeeded. We
        // cannot recover the original invisibility effect, so never invent one.
        if ("detected".equals(visibility)) return "visible";
        if (!List.of("visible", "hidden", "invisible", "greater_invis").contains(visibility)) {
            throw new IllegalArgumentException("Unsupported physical visibility: " + visibility);
        }
        return visibility;
    }

    private static StealthNpcStateDTO normalizeState(StealthNpcStateDTO state) {
        state.setVisibility(physicalVisibility(state.getVisibility()));
        if (state.getDetectedByCharacterIds() == null) state.setDetectedByCharacterIds(new HashSet<>());
        if (state.getPartyDetectionStatus() == null) state.setPartyDetectionStatus(new HashMap<>());
        return state;
    }

    private static void clearDetection(StealthNpcStateDTO state) {
        state.setDetectedByCharacterIds(new HashSet<>());
        state.setPartyDetectionStatus(new HashMap<>());
    }

    private StealthNpcStateDTO requireScoped(Long gameId, String npcId) {
        requireGame(gameId);
        if (npcId == null || npcId.isBlank()) throw new IllegalArgumentException("npcId required");
        return store.find(gameId, npcId).map(StealthRuntime::normalizeState)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Stealth state not found for campaign " + gameId));
    }

    private static void requireGame(Long gameId) {
        if (gameId == null || gameId < 1) throw new IllegalArgumentException("gameId required");
    }

    private static void requireNpcId(StealthNpcStateDTO state) {
        if (state.getNpcId() == null || state.getNpcId().isBlank()) {
            throw new IllegalArgumentException("npcId required");
        }
    }

    private static void requireRound(int roundNumber) {
        if (roundNumber < 1 || roundNumber > MAX_ROUNDS) {
            throw new IllegalArgumentException("roundNumber must be within 1.." + MAX_ROUNDS);
        }
    }

    private int rollD20() {
        int value = rolls.roll();
        if (value < 1 || value > 20) throw new IllegalStateException("D20Roller returned " + value);
        return value;
    }

    private static long timestamp() {
        return System.currentTimeMillis();
    }

    /** Perception outcome plus the rolls that produced it, for host audit trails. */
    public record PerceptionResult(boolean detected, int roll, int total, int adjusted,
                                   int dc, int distancePenalty, StealthNpcStateDTO state) {}
}

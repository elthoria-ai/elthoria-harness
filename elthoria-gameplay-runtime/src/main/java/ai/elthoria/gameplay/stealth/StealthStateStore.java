package ai.elthoria.gameplay.stealth;

import ai.elthoria.models.dto.StealthNpcStateDTO;

import java.util.Optional;

/**
 * Host persistence boundary for stealth NPC state. Commands must run in one
 * host transaction. Keys are always campaign-scoped: {@code gameId + npcId}.
 * A null gameId never selects rows — legacy session-only state is invisible
 * to the shared runtime by design.
 */
public interface StealthStateStore {
    Optional<StealthNpcStateDTO> find(Long gameId, String npcId);

    /** Persists the full aggregate; the host owns locking and cascade semantics. */
    StealthNpcStateDTO save(Long gameId, StealthNpcStateDTO state);

    void delete(Long gameId, String npcId);
}

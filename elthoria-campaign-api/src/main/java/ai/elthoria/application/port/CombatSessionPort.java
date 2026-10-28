package ai.elthoria.application.port;

import ai.elthoria.contracts.combat.CombatSessionDraft;
import ai.elthoria.contracts.combat.CombatSessionEntityData;
import ai.elthoria.contracts.combat.CombatSessionSummary;

import java.util.List;
import java.util.Optional;

/**
 * Application boundary for single-player combat session state.
 */
public interface CombatSessionPort {

    List<CombatSessionSummary> list(Boolean activeOnly, Long gameId);

    Optional<CombatSessionSummary> find(Long id, boolean includeEntities);

    Optional<CombatSessionSummary> mostRecent(Long gameId);

    CombatSessionSummary create(CombatSessionDraft draft);

    CombatSessionSummary cloneSession(Long id, String newName);

    Optional<CombatSessionSummary> update(Long id, CombatSessionDraft draft);

    CombatSessionSummary replaceEntities(Long id, List<CombatSessionEntityData> entities);

    CombatSessionEntityData addEntity(Long id, CombatSessionEntityData entity);

    boolean removeEntity(Long sessionId, Long entityId);

    Optional<CombatSessionEntityData> updateEntity(Long entityId, CombatSessionEntityData entity);

    Optional<CombatSessionSummary> archive(Long id);

    boolean delete(Long id);

    long count();
}

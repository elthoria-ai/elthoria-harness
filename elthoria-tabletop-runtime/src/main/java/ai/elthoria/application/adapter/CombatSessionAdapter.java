package ai.elthoria.application.adapter;

import ai.elthoria.application.port.CombatSessionPort;
import ai.elthoria.contracts.combat.CombatSessionDraft;
import ai.elthoria.contracts.combat.CombatSessionEntityData;
import ai.elthoria.contracts.combat.CombatSessionSummary;
import ai.elthoria.models.dto.CombatSessionDTO;
import ai.elthoria.models.dto.CombatSessionEntityDTO;
import ai.elthoria.services.CombatSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Compatibility adapter that keeps persistence-backed combat sessions behind
 * a reusable, provider-neutral application port.
 */
@Service
@RequiredArgsConstructor
public class CombatSessionAdapter implements CombatSessionPort {

    private final CombatSessionService sessionService;

    @Override
    public List<CombatSessionSummary> list(Boolean activeOnly, Long gameId) {
        List<CombatSessionDTO> sessions;
        if (gameId != null) {
            sessions = sessionService.getSessionsByGame(gameId);
        } else if (Boolean.TRUE.equals(activeOnly)) {
            sessions = sessionService.getActiveSessions();
        } else {
            sessions = sessionService.getAllSessions();
        }
        return sessions.stream().map(CombatSessionAdapter::map).toList();
    }

    @Override
    public Optional<CombatSessionSummary> find(Long id, boolean includeEntities) {
        return (includeEntities
                ? sessionService.getSessionByIdWithEntities(id)
                : sessionService.getSessionById(id))
                .map(CombatSessionAdapter::map);
    }

    @Override
    public Optional<CombatSessionSummary> mostRecent(Long gameId) {
        return (gameId == null
                ? sessionService.getMostRecentSession()
                : sessionService.getMostRecentSessionForGame(gameId))
                .map(CombatSessionAdapter::map);
    }

    @Override
    public CombatSessionSummary create(CombatSessionDraft draft) {
        return map(sessionService.createSession(toDto(draft)));
    }

    @Override
    public CombatSessionSummary cloneSession(Long id, String newName) {
        return map(sessionService.createSessionFromExisting(id, newName));
    }

    @Override
    public Optional<CombatSessionSummary> update(Long id, CombatSessionDraft draft) {
        return sessionService.updateSession(id, toDto(draft)).map(CombatSessionAdapter::map);
    }

    @Override
    public CombatSessionSummary replaceEntities(Long id, List<CombatSessionEntityData> entities) {
        List<CombatSessionEntityDTO> entityDtos = entities == null
                ? null
                : entities.stream().map(CombatSessionAdapter::toDto).toList();
        return map(sessionService.updateSessionEntities(id, entityDtos));
    }

    @Override
    public CombatSessionEntityData addEntity(Long id, CombatSessionEntityData entity) {
        return map(sessionService.addEntityToSession(id, toDto(entity)));
    }

    @Override
    public boolean removeEntity(Long sessionId, Long entityId) {
        return sessionService.removeEntityFromSession(sessionId, entityId);
    }

    @Override
    public Optional<CombatSessionEntityData> updateEntity(Long entityId, CombatSessionEntityData entity) {
        return sessionService.updateEntity(entityId, toDto(entity)).map(CombatSessionAdapter::map);
    }

    @Override
    public Optional<CombatSessionSummary> archive(Long id) {
        return sessionService.archiveSession(id).map(CombatSessionAdapter::map);
    }

    @Override
    public boolean delete(Long id) {
        return sessionService.deleteSession(id);
    }

    @Override
    public long count() {
        return sessionService.getSessionCount();
    }

    private static CombatSessionDTO toDto(CombatSessionDraft draft) {
        if (draft == null) {
            return new CombatSessionDTO();
        }
        return CombatSessionDTO.builder()
                .id(draft.id())
                .name(draft.name())
                .description(draft.description())
                .createdAt(draft.createdAt())
                .updatedAt(draft.updatedAt())
                .isActive(draft.isActive())
                .currentRound(draft.currentRound())
                .currentTurn(draft.currentTurn())
                .gameId(draft.gameId())
                .entities(draft.entities() == null
                        ? null
                        : draft.entities().stream().map(CombatSessionAdapter::toDto).toList())
                .entityCount(draft.entityCount())
                .build();
    }

    private static CombatSessionEntityDTO toDto(CombatSessionEntityData entity) {
        if (entity == null) {
            return new CombatSessionEntityDTO();
        }
        return CombatSessionEntityDTO.builder()
                .id(entity.id())
                .combatSessionId(entity.combatSessionId())
                .name(entity.name())
                .isPlayer(entity.isPlayer())
                .statBlockText(entity.statBlockText())
                .sourceType(entity.sourceType())
                .characterId(entity.characterId())
                .gridEntityId(entity.gridEntityId())
                .orderIndex(entity.orderIndex())
                .initiativeBonus(entity.initiativeBonus())
                .initiativeRoll(entity.initiativeRoll())
                .initiativeTotal(entity.initiativeTotal())
                .ac(entity.ac())
                .touchAC(entity.touchAC())
                .flatFootedAC(entity.flatFootedAC())
                .cmd(entity.cmd())
                .cmb(entity.cmb())
                .fortSave(entity.fortSave())
                .refSave(entity.refSave())
                .willSave(entity.willSave())
                .currentHp(entity.currentHp())
                .maxHp(entity.maxHp())
                .spellResistance(entity.spellResistance())
                .srPenetration(entity.srPenetration())
                .concentration(entity.concentration())
                .attacksJson(entity.attacksJson())
                .spellDCsJson(entity.spellDCsJson())
                .appliedDebuffsJson(entity.appliedDebuffsJson())
                .opponentDataJson(entity.opponentDataJson())
                .build();
    }

    private static CombatSessionSummary map(CombatSessionDTO session) {
        if (session == null) {
            return null;
        }
        List<CombatSessionEntityData> entities = session.getEntities() == null
                ? List.of()
                : session.getEntities().stream().map(CombatSessionAdapter::map).toList();
        return new CombatSessionSummary(
                session.getId(),
                session.getName(),
                session.getDescription(),
                session.getCreatedAt(),
                session.getUpdatedAt(),
                session.getIsActive(),
                session.getCurrentRound(),
                session.getCurrentTurn(),
                session.getGameId(),
                entities,
                session.getEntityCount());
    }

    private static CombatSessionEntityData map(CombatSessionEntityDTO entity) {
        if (entity == null) {
            return null;
        }
        return new CombatSessionEntityData(
                entity.getId(),
                entity.getCombatSessionId(),
                entity.getName(),
                entity.getIsPlayer(),
                entity.getStatBlockText(),
                entity.getSourceType(),
                entity.getCharacterId(),
                entity.getGridEntityId(),
                entity.getOrderIndex(),
                entity.getInitiativeBonus(),
                entity.getInitiativeRoll(),
                entity.getInitiativeTotal(),
                entity.getAc(),
                entity.getTouchAC(),
                entity.getFlatFootedAC(),
                entity.getCmd(),
                entity.getCmb(),
                entity.getFortSave(),
                entity.getRefSave(),
                entity.getWillSave(),
                entity.getCurrentHp(),
                entity.getMaxHp(),
                entity.getSpellResistance(),
                entity.getSrPenetration(),
                entity.getConcentration(),
                entity.getAttacksJson(),
                entity.getSpellDCsJson(),
                entity.getAppliedDebuffsJson(),
                entity.getOpponentDataJson());
    }
}

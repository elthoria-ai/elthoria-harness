package ai.elthoria.services;

import ai.elthoria.repositories.CombatSessionEntityRepository;
import ai.elthoria.repositories.CombatSessionRepository;
import ai.elthoria.repositories.GameRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.CombatSession;
import ai.elthoria.models.CombatSessionEntity;
import ai.elthoria.models.dto.CombatSessionDTO;
import ai.elthoria.models.dto.CombatSessionEntityDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Service for managing CombatSession entities.
 * Handles creation, updates, and entity management for combat sessions.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CombatSessionService {

    private final CombatSessionRepository sessionRepository;
    private final CombatSessionEntityRepository entityRepository;
    private final GameRepository gameRepository;
    private final CombatOutcomeService combatOutcomeService;

    /**
     * Get all sessions ordered by last updated
     */
    @Transactional(readOnly = true)
    public List<CombatSessionDTO> getAllSessions() {
        return sessionRepository.findAllByOrderByUpdatedAtDesc().stream()
                .map(CombatSessionDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get all active sessions
     */
    @Transactional(readOnly = true)
    public List<CombatSessionDTO> getActiveSessions() {
        return sessionRepository.findByIsActiveTrueOrderByUpdatedAtDesc().stream()
                .map(CombatSessionDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get sessions for a specific game
     */
    @Transactional(readOnly = true)
    public List<CombatSessionDTO> getSessionsByGame(Long gameId) {
        return sessionRepository.findByGameIdOrderByUpdatedAtDesc(gameId).stream()
                .map(CombatSessionDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get a session by ID (summary only)
     */
    @Transactional(readOnly = true)
    public Optional<CombatSessionDTO> getSessionById(Long id) {
        return sessionRepository.findById(id).map(CombatSessionDTO::fromEntity);
    }

    /**
     * Get a session by ID with all entities loaded
     */
    @Transactional(readOnly = true)
    public Optional<CombatSessionDTO> getSessionByIdWithEntities(Long id) {
        return sessionRepository.findByIdWithEntities(id)
                .map(CombatSessionDTO::fromEntityWithEntities);
    }

    /**
     * Get the most recent active session
     */
    @Transactional(readOnly = true)
    public Optional<CombatSessionDTO> getMostRecentSession() {
        return sessionRepository.findFirstByIsActiveTrueOrderByUpdatedAtDesc()
                .map(session -> {
                    // Load entities for this session
                    return sessionRepository.findByIdWithEntities(session.getId())
                            .map(CombatSessionDTO::fromEntityWithEntities)
                            .orElse(CombatSessionDTO.fromEntity(session));
                });
    }

    /**
     * Get the most recent active session for a game
     */
    @Transactional(readOnly = true)
    public Optional<CombatSessionDTO> getMostRecentSessionForGame(Long gameId) {
        return sessionRepository.findFirstByGameIdAndIsActiveTrueOrderByUpdatedAtDesc(gameId)
                .map(session -> sessionRepository.findByIdWithEntities(session.getId())
                        .map(CombatSessionDTO::fromEntityWithEntities)
                        .orElse(CombatSessionDTO.fromEntity(session)));
    }

    /**
     * Create a new combat session
     */
    @Transactional
    public CombatSessionDTO createSession(CombatSessionDTO dto) {
        CombatSession session = CombatSession.builder()
                .name(dto.getName() != null ? dto.getName() : generateSessionName())
                .description(dto.getDescription())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .isActive(true)
                .currentRound(dto.getCurrentRound() != null ? dto.getCurrentRound() : 1)
                .currentTurn(dto.getCurrentTurn() != null ? dto.getCurrentTurn() : 0)
                .build();

        // Link to game if specified
        if (dto.getGameId() != null) {
            gameRepository.findById(dto.getGameId()).ifPresent(session::setGame);
        }

        CombatSession savedSession = sessionRepository.save(session);
        log.info("Created new combat session: {} (ID: {})", savedSession.getName(), savedSession.getId());

        // Add entities if provided
        if (dto.getEntities() != null && !dto.getEntities().isEmpty()) {
            addEntitiesToSession(savedSession.getId(), dto.getEntities());
        }

        return sessionRepository.findByIdWithEntities(savedSession.getId())
                .map(CombatSessionDTO::fromEntityWithEntities)
                .orElse(CombatSessionDTO.fromEntity(savedSession));
    }

    /**
     * Create a new session with entities from another session (clone)
     */
    @Transactional
    public CombatSessionDTO createSessionFromExisting(Long sourceSessionId, String newName) {
        return sessionRepository.findByIdWithEntities(sourceSessionId)
                .map(sourceSession -> {
                    CombatSession newSession = CombatSession.builder()
                            .name(newName != null ? newName : generateSessionName())
                            .description("Cloned from: " + sourceSession.getName())
                            .createdAt(LocalDateTime.now())
                            .updatedAt(LocalDateTime.now())
                            .isActive(true)
                            .currentRound(1)
                            .currentTurn(0)
                            .game(sourceSession.getGame())
                            .build();

                    CombatSession savedSession = sessionRepository.save(newSession);

                    // Clone entities
                    List<CombatSessionEntityDTO> entityDTOs = sourceSession.getEntities().stream()
                            .map(entity -> {
                                CombatSessionEntityDTO dto = CombatSessionEntityDTO.fromEntity(entity);
                                dto.setId(null); // Clear ID for new records
                                dto.setInitiativeRoll(null); // Clear rolls
                                dto.setInitiativeTotal(null);
                                return dto;
                            })
                            .collect(Collectors.toList());

                    addEntitiesToSession(savedSession.getId(), entityDTOs);

                    log.info("Created session {} cloned from {} (ID: {})",
                            savedSession.getName(), sourceSession.getName(), savedSession.getId());

                    return sessionRepository.findByIdWithEntities(savedSession.getId())
                            .map(CombatSessionDTO::fromEntityWithEntities)
                            .orElse(CombatSessionDTO.fromEntity(savedSession));
                })
                .orElseThrow(() -> new IllegalArgumentException("Source session not found: " + sourceSessionId));
    }

    /**
     * Update session metadata (not entities)
     */
    @Transactional
    public Optional<CombatSessionDTO> updateSession(Long id, CombatSessionDTO dto) {
        return sessionRepository.findById(id).map(session -> {
            if (dto.getName() != null) {
                session.setName(dto.getName());
            }
            if (dto.getDescription() != null) {
                session.setDescription(dto.getDescription());
            }
            if (dto.getIsActive() != null) {
                session.setIsActive(dto.getIsActive());
            }
            if (dto.getCurrentRound() != null) {
                session.setCurrentRound(dto.getCurrentRound());
            }
            if (dto.getCurrentTurn() != null) {
                session.setCurrentTurn(dto.getCurrentTurn());
            }

            session.markUpdated();
            CombatSession savedSession = sessionRepository.save(session);
            log.info("Updated combat session: {} (ID: {})", savedSession.getName(), savedSession.getId());
            return CombatSessionDTO.fromEntity(savedSession);
        });
    }

    /**
     * Update session with new entity list (replaces all entities)
     * This is called when entities are added or removed.
     */
    @Transactional
    public CombatSessionDTO updateSessionEntities(Long sessionId, List<CombatSessionEntityDTO> entityDTOs) {
        CombatSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

        // Clear existing entities
        entityRepository.deleteBySessionId(sessionId);
        session.getEntities().clear();

        // Add new entities
        if (entityDTOs != null) {
            for (int i = 0; i < entityDTOs.size(); i++) {
                CombatSessionEntityDTO dto = entityDTOs.get(i);
                CombatSessionEntity entity = dto.mapToEntity();
                entity.setOrderIndex(i);
                entity.setCombatSession(session);
                session.getEntities().add(entity);
            }
        }

        session.markUpdated();
        CombatSession savedSession = sessionRepository.save(session);
        log.info("Updated entities for session {} (ID: {}), {} entities",
                savedSession.getName(), savedSession.getId(),
                savedSession.getEntities().size());

        return sessionRepository.findByIdWithEntities(savedSession.getId())
                .map(CombatSessionDTO::fromEntityWithEntities)
                .orElse(CombatSessionDTO.fromEntity(savedSession));
    }

    /**
     * Add entities to a session
     */
    @Transactional
    public void addEntitiesToSession(Long sessionId, List<CombatSessionEntityDTO> entityDTOs) {
        CombatSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

        Integer maxOrder = entityRepository.findMaxOrderIndexBySessionId(sessionId);
        int orderIndex = maxOrder != null ? maxOrder + 1 : 0;

        for (CombatSessionEntityDTO dto : entityDTOs) {
            CombatSessionEntity entity = dto.mapToEntity();
            entity.setOrderIndex(orderIndex++);
            entity.setCombatSession(session);
            entityRepository.save(entity);
        }

        session.markUpdated();
        sessionRepository.save(session);
        log.info("Added {} entities to session {} (ID: {})",
                entityDTOs.size(), session.getName(), session.getId());
    }

    /**
     * Add a single entity to a session
     */
    @Transactional
    public CombatSessionEntityDTO addEntityToSession(Long sessionId, CombatSessionEntityDTO dto) {
        CombatSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

        Integer maxOrder = entityRepository.findMaxOrderIndexBySessionId(sessionId);
        int orderIndex = maxOrder != null ? maxOrder + 1 : 0;

        CombatSessionEntity entity = dto.mapToEntity();
        entity.setOrderIndex(orderIndex);
        entity.setCombatSession(session);
        CombatSessionEntity savedEntity = entityRepository.save(entity);

        session.markUpdated();
        sessionRepository.save(session);
        log.info("Added entity {} to session {} (ID: {})",
                entity.getName(), session.getName(), session.getId());

        return CombatSessionEntityDTO.fromEntity(savedEntity);
    }

    /**
     * Remove an entity from a session
     */
    @Transactional
    public boolean removeEntityFromSession(Long sessionId, Long entityId) {
        CombatSession session = sessionRepository.findById(sessionId).orElse(null);
        if (session == null) {
            return false;
        }

        Optional<CombatSessionEntity> entityOpt = entityRepository.findById(entityId);
        if (entityOpt.isEmpty() || !entityOpt.get().getCombatSession().getId().equals(sessionId)) {
            return false;
        }

        CombatSessionEntity entity = entityOpt.get();
        Integer removedIndex = entity.getOrderIndex();

        entityRepository.delete(entity);
        entityRepository.decrementOrderIndicesAfter(sessionId, removedIndex);

        session.markUpdated();
        sessionRepository.save(session);
        log.info("Removed entity {} from session {} (ID: {})",
                entity.getName(), session.getName(), session.getId());

        return true;
    }

    /**
     * Update a single entity in a session
     */
    @Transactional
    public Optional<CombatSessionEntityDTO> updateEntity(Long entityId, CombatSessionEntityDTO dto) {
        return entityRepository.findById(entityId).map(entity -> {
            Integer priorHp = entity.getCurrentHp();
            if (dto.getName() != null) entity.setName(dto.getName());
            if (dto.getStatBlockText() != null) entity.setStatBlockText(dto.getStatBlockText());
            if (dto.getInitiativeBonus() != null) entity.setInitiativeBonus(dto.getInitiativeBonus());
            if (dto.getInitiativeRoll() != null) entity.setInitiativeRoll(dto.getInitiativeRoll());
            if (dto.getInitiativeTotal() != null) entity.setInitiativeTotal(dto.getInitiativeTotal());
            if (dto.getAc() != null) entity.setAc(dto.getAc());
            if (dto.getTouchAC() != null) entity.setTouchAC(dto.getTouchAC());
            if (dto.getFlatFootedAC() != null) entity.setFlatFootedAC(dto.getFlatFootedAC());
            if (dto.getCmd() != null) entity.setCmd(dto.getCmd());
            if (dto.getCmb() != null) entity.setCmb(dto.getCmb());
            if (dto.getFortSave() != null) entity.setFortSave(dto.getFortSave());
            if (dto.getRefSave() != null) entity.setRefSave(dto.getRefSave());
            if (dto.getWillSave() != null) entity.setWillSave(dto.getWillSave());
            if (dto.getCurrentHp() != null) entity.setCurrentHp(dto.getCurrentHp());
            if (dto.getMaxHp() != null) entity.setMaxHp(dto.getMaxHp());
            if (dto.getAttacksJson() != null) entity.setAttacksJson(dto.getAttacksJson());
            if (dto.getSpellDCsJson() != null) entity.setSpellDCsJson(dto.getSpellDCsJson());
            if (dto.getAppliedDebuffsJson() != null) entity.setAppliedDebuffsJson(dto.getAppliedDebuffsJson());
            if (dto.getOpponentDataJson() != null) entity.setOpponentDataJson(dto.getOpponentDataJson());

            CombatSessionEntity savedEntity = entityRepository.save(entity);

            // Update session timestamp
            CombatSession session = entity.getCombatSession();
            session.markUpdated();
            sessionRepository.save(session);

            // A combatant dropping to 0 is news the world should hear about now, not
            // whenever someone remembers to file it. Never let that break combat.
            try {
                combatOutcomeService.onCombatEntityHpChanged(savedEntity, priorHp);
            } catch (RuntimeException e) {
                log.warn("Combat outcome dispatch failed for entity {}: {}",
                        savedEntity.getId(), e.getMessage());
            }

            log.info("Updated entity {} (ID: {})", savedEntity.getName(), savedEntity.getId());
            return CombatSessionEntityDTO.fromEntity(savedEntity);
        });
    }

    /**
     * Delete a session and all its entities
     */
    @Transactional
    public boolean deleteSession(Long id) {
        if (sessionRepository.existsById(id)) {
            entityRepository.deleteBySessionId(id);
            sessionRepository.deleteById(id);
            log.info("Deleted combat session with ID: {}", id);
            return true;
        }
        return false;
    }

    /**
     * Archive a session (mark as inactive)
     */
    @Transactional
    public Optional<CombatSessionDTO> archiveSession(Long id) {
        return sessionRepository.findById(id).map(session -> {
            session.setIsActive(false);
            session.markUpdated();
            CombatSession savedSession = sessionRepository.save(session);
            log.info("Archived combat session: {} (ID: {})", savedSession.getName(), savedSession.getId());
            return CombatSessionDTO.fromEntity(savedSession);
        });
    }

    /**
     * Generate a default session name with timestamp
     */
    private String generateSessionName() {
        LocalDateTime now = LocalDateTime.now();
        return String.format("Combat Session %d-%02d-%02d %02d:%02d",
                now.getYear(), now.getMonthValue(), now.getDayOfMonth(),
                now.getHour(), now.getMinute());
    }

    /**
     * Check if a session exists
     */
    @Transactional(readOnly = true)
    public boolean sessionExists(Long id) {
        return sessionRepository.existsById(id);
    }

    /**
     * Get session count
     */
    @Transactional(readOnly = true)
    public long getSessionCount() {
        return sessionRepository.count();
    }
}

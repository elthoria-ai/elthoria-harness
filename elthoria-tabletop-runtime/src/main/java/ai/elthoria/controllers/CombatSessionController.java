package ai.elthoria.controllers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.application.port.CombatSessionPort;
import ai.elthoria.contracts.combat.CombatSessionDraft;
import ai.elthoria.contracts.combat.CombatSessionEntityData;
import ai.elthoria.contracts.combat.CombatSessionSummary;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for Combat Session management.
 * Provides endpoints for CRUD operations on combat sessions and their entities.
 */
@RestController
@RequestMapping("/api/combat-sessions")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class CombatSessionController {

    private final CombatSessionPort sessionService;

    /**
     * Get all sessions ordered by last updated
     */
    @GetMapping
    public ResponseEntity<List<CombatSessionSummary>> getAllSessions(
            @RequestParam(required = false) Boolean activeOnly,
            @RequestParam(required = false) Long gameId) {
        return ResponseEntity.ok(sessionService.list(activeOnly, gameId));
    }

    /**
     * Get a specific session by ID (without entities by default)
     */
    @GetMapping("/{id}")
    public ResponseEntity<CombatSessionSummary> getSession(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "false") Boolean includeEntities) {
        return sessionService.find(id, Boolean.TRUE.equals(includeEntities))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get the most recent active session
     */
    @GetMapping("/recent")
    public ResponseEntity<CombatSessionSummary> getMostRecentSession(
            @RequestParam(required = false) Long gameId) {
        return sessionService.mostRecent(gameId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    /**
     * Create a new combat session
     */
    @PostMapping
    public ResponseEntity<CombatSessionSummary> createSession(@RequestBody CombatSessionDraft sessionDTO) {
        CombatSessionSummary createdSession = sessionService.create(sessionDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdSession);
    }

    /**
     * Clone an existing session
     */
    @PostMapping("/{id}/clone")
    public ResponseEntity<CombatSessionSummary> cloneSession(
            @PathVariable Long id,
            @RequestParam(required = false) String newName) {
        try {
            CombatSessionSummary clonedSession = sessionService.cloneSession(id, newName);
            return ResponseEntity.status(HttpStatus.CREATED).body(clonedSession);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Update session metadata (not entities)
     */
    @PutMapping("/{id}")
    public ResponseEntity<CombatSessionSummary> updateSession(
            @PathVariable Long id,
            @RequestBody CombatSessionDraft sessionDTO) {
        return sessionService.update(id, sessionDTO)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Update all entities in a session (replaces existing)
     */
    @PutMapping("/{id}/entities")
    public ResponseEntity<CombatSessionSummary> updateSessionEntities(
            @PathVariable Long id,
            @RequestBody List<CombatSessionEntityData> entities) {
        try {
            CombatSessionSummary updatedSession = sessionService.replaceEntities(id, entities);
            return ResponseEntity.ok(updatedSession);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Add a single entity to a session
     */
    @PostMapping("/{id}/entities")
    public ResponseEntity<CombatSessionEntityData> addEntity(
            @PathVariable Long id,
            @RequestBody CombatSessionEntityData entityDTO) {
        try {
            CombatSessionEntityData addedEntity = sessionService.addEntity(id, entityDTO);
            return ResponseEntity.status(HttpStatus.CREATED).body(addedEntity);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Remove an entity from a session
     */
    @DeleteMapping("/{sessionId}/entities/{entityId}")
    public ResponseEntity<Void> removeEntity(
            @PathVariable Long sessionId,
            @PathVariable Long entityId) {
        if (sessionService.removeEntity(sessionId, entityId)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    /**
     * Update a single entity
     */
    @PutMapping("/entities/{entityId}")
    public ResponseEntity<CombatSessionEntityData> updateEntity(
            @PathVariable Long entityId,
            @RequestBody CombatSessionEntityData entityDTO) {
        return sessionService.updateEntity(entityId, entityDTO)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Archive a session (mark as inactive)
     */
    @PostMapping("/{id}/archive")
    public ResponseEntity<CombatSessionSummary> archiveSession(@PathVariable Long id) {
        return sessionService.archive(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Delete a session
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSession(@PathVariable Long id) {
        if (sessionService.delete(id)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    /**
     * Get session count
     */
    @GetMapping("/count")
    public ResponseEntity<Long> getSessionCount() {
        return ResponseEntity.ok(sessionService.count());
    }
}

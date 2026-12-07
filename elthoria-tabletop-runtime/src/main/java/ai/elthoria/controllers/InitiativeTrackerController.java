package ai.elthoria.controllers;

import ai.elthoria.models.dto.InitiativeTrackerDTO;
import ai.elthoria.gameplay.initiative.ActorKey;
import ai.elthoria.controllers.StartInitiativeRequest.ActorTurnCount;
import java.util.LinkedHashMap;
import ai.elthoria.models.initiative.InitiativeTracker;
import ai.elthoria.services.InitiativeTrackerService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/initiative")
public class InitiativeTrackerController {

    @Autowired
    private InitiativeTrackerService service;

    /**
     * TODO: figure out oddities with initiative tracker
     * not being loaded. Odd 500 happening.
     * @return
    */
    @GetMapping("/current")
    public ResponseEntity<InitiativeTrackerDTO> getCurrentTracker(
            @RequestParam(required = false) Long gameId) {
        InitiativeTracker tracker = gameId == null
                ? service.getCurrentTracker()
                : service.findActiveForGame(gameId).orElse(null);
       if(tracker == null) {
            return ResponseEntity.notFound().build();
       }
        return ResponseEntity.ok(tracker.mapToDTO());
    }

    @PostMapping("/start/{encounterId}")
    public ResponseEntity<InitiativeTrackerDTO> startInitiativeTracker(
            @PathVariable Long encounterId,
            @RequestBody StartInitiativeRequest request) {
        if (request.getActorTurnCounts() != null) {
            if (request.getTurnCounts() != null && !request.getTurnCounts().isEmpty()) {
                throw new IllegalArgumentException("Use either actorTurnCounts or legacy turnCounts");
            }
            return ResponseEntity.ok(service.startActorTurns(request.getGameId(), encounterId,
                    request.getPlayerIds(), actorTurns(request.getActorTurnCounts())).mapToDTO());
        }
        InitiativeTracker tracker = request.getGameId() == null
                ? service.startInitiativeTracker(
                        encounterId, request.getPlayerIds(), request.getTurnCounts())
                : service.startInitiativeTracker(
                        request.getGameId(), encounterId,
                        request.getPlayerIds(), request.getTurnCounts());
        return ResponseEntity.ok(tracker.mapToDTO());
    }

    @PostMapping("/{trackerId}/next")
    public ResponseEntity<InitiativeTrackerDTO> nextTurn(
            @PathVariable Long trackerId,
            @RequestParam(required = false) Long gameId) {
        InitiativeTracker tracker = gameId == null
                ? service.nextTurnForCurrentSession(trackerId)
                : service.nextTurn(trackerId, gameId);
        return ResponseEntity.ok(tracker.mapToDTO());
    }

    @PostMapping("/{trackerId}/previous")
    public ResponseEntity<InitiativeTrackerDTO> previousTurn(
            @PathVariable Long trackerId,
            @RequestParam(required = false) Long gameId) {
        InitiativeTracker tracker = gameId == null
                ? service.previousTurnForCurrentSession(trackerId)
                : service.previousTurn(trackerId, gameId);
        return ResponseEntity.ok(tracker.mapToDTO());
    }

    @PostMapping("/{trackerId}/turns")
    public ResponseEntity<InitiativeTrackerDTO> updateTurns(
            @PathVariable Long trackerId,
            @RequestParam(required = false) Long gameId,
            @RequestBody Map<Long, Integer> newTurnCounts) {
        InitiativeTracker tracker = gameId == null
                ? service.updateTurnsForCurrentSession(trackerId, newTurnCounts)
                : service.updateTurns(trackerId, gameId, newTurnCounts);
        return ResponseEntity.ok(tracker.mapToDTO());
    }

    @PostMapping("/{trackerId}/actor-turns")
    public ResponseEntity<InitiativeTrackerDTO> updateActorTurns(
            @PathVariable Long trackerId,
            @RequestParam(required = false) Long gameId,
            @RequestBody List<ActorTurnCount> counts) {
        Map<ActorKey, Integer> values = actorTurns(counts);
        InitiativeTracker tracker = gameId == null
                ? service.updateActorTurnsForCurrentSession(trackerId, values)
                : service.updateActorTurns(trackerId, gameId, values);
        return ResponseEntity.ok(tracker.mapToDTO());
    }

    private static Map<ActorKey, Integer> actorTurns(List<ActorTurnCount> counts) {
        Map<ActorKey, Integer> values = new LinkedHashMap<>();
        for (ActorTurnCount count : counts) {
            ActorKey actor = new ActorKey(count.player(), count.entityId(), count.encounterEntryId());
            if (values.putIfAbsent(actor, count.turns()) != null) {
                throw new IllegalArgumentException("Duplicate actor turn count");
            }
        }
        return values;
    }

    @DeleteMapping("/{trackerId}")
    public ResponseEntity<Void> clearInitiative(
            @PathVariable Long trackerId,
            @RequestParam(required = false) Long gameId) {
        if (gameId == null) {
            service.clearInitiativeForCurrentSession(trackerId);
        } else {
            service.clearInitiative(trackerId, gameId);
        }
        return ResponseEntity.ok().build();
    }

    @PostMapping("/new")
    public ResponseEntity<InitiativeTrackerDTO> createNewTracker(
            @RequestParam(required = false) Long gameId) {
        InitiativeTracker tracker = gameId == null
                ? service.createNewTracker() : service.createNewTracker(gameId);
        return ResponseEntity.ok(tracker.mapToDTO());
    }
}
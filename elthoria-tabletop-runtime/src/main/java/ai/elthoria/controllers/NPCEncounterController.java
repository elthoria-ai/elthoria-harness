package ai.elthoria.controllers;

import ai.elthoria.models.dto.NPCDTO;
import ai.elthoria.models.dto.NPCEncounterDTO;
import ai.elthoria.services.NPCEncounterService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Campaign-scoped NPC encounters. Every endpoint takes a {@code gameId} request
 * parameter: a value selects only that campaign's encounters; omitting it
 * selects only legacy null-owned rows. A scoped request never falls back to a
 * foreign or legacy encounter, and legacy rows never appear in campaign lists.
 */
@RestController
@RequestMapping("/api/npc-encounters")
public class NPCEncounterController {

    private static final Logger logger = LoggerFactory.getLogger(NPCEncounterController.class);

    @Autowired
    private NPCEncounterService encounterService;

    @GetMapping
    public ResponseEntity<List<NPCEncounterDTO>> getAllEncounters(
            @RequestParam(required = false) Long gameId) {
        logger.info("Getting encounters (game={})", gameId);
        return ResponseEntity.ok(encounterService.getAllEncounters(gameId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<NPCEncounterDTO> getEncounterById(
            @RequestParam(required = false) Long gameId,
            @PathVariable Long id) {
        logger.info("Getting encounter {} (game={})", id, gameId);
        return encounterService.getEncounterById(gameId, id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/default")
    public ResponseEntity<NPCEncounterDTO> createEncounterDefault(
            @RequestParam(required = false) Long gameId) {
        NPCEncounterDTO encounter = encounterService.createEncounterDefault(gameId);
        logger.info("Created default encounter {} (game={})", encounter.getId(), gameId);
        return ResponseEntity.ok(encounter);
    }

    @PostMapping
    public ResponseEntity<NPCEncounterDTO> createEncounter(
            @RequestParam(required = false) Long gameId,
            @RequestBody NPCEncounterDTO encounterDTO) {
        logger.info("Creating encounter (game={})", gameId);
        return ResponseEntity.ok(encounterService.createEncounter(gameId, encounterDTO));
    }

    @PostMapping("/current/{id}")
    public ResponseEntity<NPCEncounterDTO> setCurrentEncounter(
            @RequestParam(required = false) Long gameId,
            @PathVariable("id") Long id) {
        return ResponseEntity.ok(encounterService.setCurrentEncounter(gameId, id));
    }

    @GetMapping("/current")
    public ResponseEntity<NPCEncounterDTO> getCurrentSession(
            @RequestParam(required = false) Long gameId) {
        return ResponseEntity.ok(encounterService.getCurrentEncounter(gameId));
    }

    @PostMapping("/{id}/npcs")
    public ResponseEntity<NPCEncounterDTO> addNPCToEncounter(
            @RequestParam(required = false) Long gameId,
            @PathVariable Long id,
            @RequestBody NPCDTO npcDTO) {
        logger.info("Adding NPC to encounter {} (game={})", id, gameId);
        return ResponseEntity.ok(encounterService.addNPCToEncounter(gameId, id, npcDTO));
    }

    @DeleteMapping("/{id}/npcs")
    public ResponseEntity<NPCEncounterDTO> removeNPCFromEncounter(
            @RequestParam(required = false) Long gameId,
            @PathVariable Long id,
            @RequestBody NPCDTO npcDTO) {
        logger.info("Removing NPC from encounter {} (game={})", id, gameId);
        return ResponseEntity.ok(encounterService.removeNPCFromEncounter(gameId, id, npcDTO));
    }

    @DeleteMapping("/{id}/clear")
    public ResponseEntity<NPCEncounterDTO> clearEncounter(
            @RequestParam(required = false) Long gameId,
            @PathVariable Long id) {
        logger.info("Clearing encounter {} (game={})", id, gameId);
        return ResponseEntity.ok(encounterService.clearEncounter(gameId, id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteEncounter(
            @RequestParam(required = false) Long gameId,
            @PathVariable Long id) {
        logger.info("Deleting encounter {} (game={})", id, gameId);
        encounterService.deleteEncounter(gameId, id);
        return ResponseEntity.ok().build();
    }
}

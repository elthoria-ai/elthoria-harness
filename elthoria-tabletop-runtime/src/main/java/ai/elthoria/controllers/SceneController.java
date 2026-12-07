package ai.elthoria.controllers;

import ai.elthoria.models.dto.SceneDTO;
import ai.elthoria.services.NarrativeSceneService;
import ai.elthoria.services.SceneService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/scenes")
public class SceneController {

    @Autowired
    private SceneService sceneService;

    @Autowired
    private NarrativeSceneService narrativeSceneService;

    @GetMapping("/current")
    public ResponseEntity<SceneDTO> getCurrentScene() {
        return ResponseEntity.ok(sceneService.getCurrentScene().mapToDTO(true));
    }

    @PostMapping("/{id}/current")  
    public ResponseEntity<SceneDTO> setCurrentScene(@PathVariable Long id) {
        return ResponseEntity.ok(sceneService.setCurrentScene(id).mapToDTO(true));
    }

    @GetMapping
    public ResponseEntity<List<SceneDTO>> getAllScenes() {
        return ResponseEntity.ok(sceneService.getAllScenes()
                .stream()
                .map(scene -> scene.mapToDTO(true))
                .collect(Collectors.toList()));
    }

    @GetMapping("/act/{actId}")
    public ResponseEntity<List<SceneDTO>> getScenesByAct(@PathVariable Long actId) {
        return ResponseEntity.ok(sceneService.getScenesByAct(actId)
                .stream()
                .map(scene -> scene.mapToDTO(true))
                .collect(Collectors.toList()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SceneDTO> getSceneById(@PathVariable Long id) {
        return sceneService.getSceneById(id)
                .map(scene -> ResponseEntity.ok(scene.mapToDTO(true)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<SceneDTO> createScene(@RequestBody SceneDTO sceneDTO) {
        return ResponseEntity.ok(sceneService.createScene(sceneDTO.mapToEntity()).mapToDTO(true));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SceneDTO> updateScene(@PathVariable Long id, @RequestBody SceneDTO sceneDTO) {
        return ResponseEntity.ok(sceneService.updateScene(id, sceneDTO.mapToEntity()).mapToDTO(true));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteScene(@PathVariable Long id) {
        sceneService.deleteScene(id);
        return ResponseEntity.ok().build();
    }

    // -------------------------------------------------------------------------
    // Narrative play mode (Mythic GME Begin/End Scene)
    // -------------------------------------------------------------------------

    /**
     * POST /api/scenes/narrative/start?gameId={id}
     * Returns NarrativeSceneContext: chaos level, scene test result, active threads,
     * recent notes, and world state.
     */
    @PostMapping("/narrative/start")
    public ResponseEntity<Map<String, Object>> startNarrativeScene(
            @RequestParam("gameId") Long gameId) {
        return ResponseEntity.ok(narrativeSceneService.startScene(gameId));
    }

    /**
     * POST /api/scenes/narrative/end?gameId={id}&chaosAdjust={-1|0|1}
     * Body: { summary?: string }
     * Returns SceneEndResult: new chaos level, adjust applied, optional journal entry id.
     */
    @PostMapping("/narrative/end")
    public ResponseEntity<Map<String, Object>> endNarrativeScene(
            @RequestParam("gameId") Long gameId,
            @RequestParam("chaosAdjust") int chaosAdjust,
            @RequestBody(required = false) Map<String, String> body) {
        String summary = body != null ? body.get("summary") : null;
        return ResponseEntity.ok(narrativeSceneService.endScene(gameId, chaosAdjust, summary));
    }
}
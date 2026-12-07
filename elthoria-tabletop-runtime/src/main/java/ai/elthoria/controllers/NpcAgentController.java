package ai.elthoria.controllers;

import ai.elthoria.models.NpcAgent;
import ai.elthoria.services.NpcAgentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST surface for NpcAgent registration (campaign NPC → simulated world agent).
 * Until now NpcAgents had no creation path at all — the seeder consumed them but
 * nothing could write them.
 */
@RestController
@RequestMapping("/api/npc-agents")
public class NpcAgentController {

    @Autowired
    private NpcAgentService npcAgentService;

    @GetMapping("/games/{gameId}")
    public List<NpcAgent> listForGame(@PathVariable Long gameId) {
        return npcAgentService.getAllByGameId(gameId);
    }

    @GetMapping("/{id}")
    public ResponseEntity<NpcAgent> get(@PathVariable Long id) {
        NpcAgent agent = npcAgentService.getById(id);
        return agent == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(agent);
    }

    @PostMapping("/games/{gameId}")
    public NpcAgent create(@PathVariable Long gameId, @RequestBody NpcAgent agent) {
        return npcAgentService.createForGame(gameId, agent);
    }

    @PutMapping("/{id}")
    public ResponseEntity<NpcAgent> update(@PathVariable Long id, @RequestBody NpcAgent agent) {
        NpcAgent updated = npcAgentService.update(id, agent);
        return updated == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        npcAgentService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> badRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }
}

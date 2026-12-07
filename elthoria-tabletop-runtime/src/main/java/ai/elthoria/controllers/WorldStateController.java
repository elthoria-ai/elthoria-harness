package ai.elthoria.controllers;

import ai.elthoria.models.npc.NPC;
import ai.elthoria.services.WorldStateService;
import ai.elthoria.models.Location;
import ai.elthoria.models.Thread;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/world-state")
@CrossOrigin(origins = "*")
public class WorldStateController {
    @Autowired
    private WorldStateService worldStateService;

    @GetMapping
    public Map<String, Object> getWorldState() {
        return worldStateService.getWorldState();
    }

    @GetMapping("/context")
    public String getWorldStateForContext() {
        return worldStateService.formatWorldStateForContext();
    }

    @PutMapping("/npc/{npcId}/status")
    public ResponseEntity<NPC> updateNPCStatus(
            @PathVariable Long npcId, @RequestBody Map<String, String> body) {
        NPC npc = worldStateService.updateNPCWorldStatus(npcId, body.get("status"));
        if (npc != null) {
            return ResponseEntity.ok(npc);
        }
        return ResponseEntity.notFound().build();
    }

    @PutMapping("/location/{locationId}/status")
    public ResponseEntity<Location> updateLocationStatus(
            @PathVariable Long locationId, @RequestBody Map<String, String> body) {
        Location location = worldStateService.updateLocationWorldStatus(locationId, body.get("status"));
        if (location != null) {
            return ResponseEntity.ok(location);
        }
        return ResponseEntity.notFound().build();
    }

    @PutMapping("/thread/{threadId}/status")
    public ResponseEntity<Thread> updateThreadStatus(
            @PathVariable Long threadId, @RequestBody Map<String, String> body) {
        Thread thread = worldStateService.updateThreadStatus(threadId, body.get("status"));
        if (thread != null) {
            return ResponseEntity.ok(thread);
        }
        return ResponseEntity.notFound().build();
    }
}

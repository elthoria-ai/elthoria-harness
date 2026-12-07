package ai.elthoria.controllers;

import ai.elthoria.models.God;
import ai.elthoria.services.GodService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/gods")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class GodController {
    private final GodService godService;

    @Autowired
    public GodController(GodService godService) {
        this.godService = godService;
    }

    @GetMapping
    public List<God> getAllGods() {
        return godService.getAllGods();
    }

    @GetMapping("/{id}")
    public ResponseEntity<God> getGodById(@PathVariable Long id) {
        Optional<God> god = godService.getGodById(id);
        return god.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public God createGod(@RequestBody God god) {
        return godService.saveGod(god);
    }

    @PutMapping("/{id}")
    public ResponseEntity<God> updateGod(@PathVariable Long id, @RequestBody God godDetails) {
        Optional<God> optionalGod = godService.getGodById(id);
        if (optionalGod.isPresent()) {
            God god = optionalGod.get();
            god.setName(godDetails.getName());
            god.setSymbol(godDetails.getSymbol());
            god.setAlignment(godDetails.getAlignment());
            god.setDescription(godDetails.getDescription());
            return ResponseEntity.ok(godService.saveGod(god));
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGod(@PathVariable Long id) {
        godService.deleteGod(id);
        return ResponseEntity.noContent().build();
    }
}

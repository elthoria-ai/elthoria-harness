package ai.elthoria.controllers;

import ai.elthoria.models.MagicSystem;
import ai.elthoria.services.MagicSystemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/magic-systems")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class MagicSystemController {
    private final MagicSystemService magicSystemService;

    @Autowired
    public MagicSystemController(MagicSystemService magicSystemService) {
        this.magicSystemService = magicSystemService;
    }

    @GetMapping
    public List<MagicSystem> getAllMagicSystems() {
        return magicSystemService.getAllMagicSystems();
    }

    @GetMapping("/{id}")
    public ResponseEntity<MagicSystem> getMagicSystemById(@PathVariable Long id) {
        Optional<MagicSystem> magicSystem = magicSystemService.getMagicSystemById(id);
        return magicSystem.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public MagicSystem createMagicSystem(@RequestBody MagicSystem magicSystem) {
        return magicSystemService.saveMagicSystem(magicSystem);
    }

    @PutMapping("/{id}")
    public ResponseEntity<MagicSystem> updateMagicSystem(@PathVariable Long id, @RequestBody MagicSystem magicSystemDetails) {
        Optional<MagicSystem> optionalMagicSystem = magicSystemService.getMagicSystemById(id);
        if (optionalMagicSystem.isPresent()) {
            MagicSystem magicSystem = optionalMagicSystem.get();
            magicSystem.setName(magicSystemDetails.getName());
            magicSystem.setDescription(magicSystemDetails.getDescription());
            magicSystem.setRules(magicSystemDetails.getRules());
            magicSystem.setSpells(magicSystemDetails.getSpells());
            magicSystem.setPractitioners(magicSystemDetails.getPractitioners());
            return ResponseEntity.ok(magicSystemService.saveMagicSystem(magicSystem));
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMagicSystem(@PathVariable Long id) {
        magicSystemService.deleteMagicSystem(id);
        return ResponseEntity.noContent().build();
    }
}

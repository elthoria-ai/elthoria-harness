package ai.elthoria.controllers;

import ai.elthoria.models.Pantheon;
import ai.elthoria.services.PantheonService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/pantheons")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class PantheonController {
    private final PantheonService pantheonService;

    @Autowired
    public PantheonController(PantheonService pantheonService) {
        this.pantheonService = pantheonService;
    }

    @GetMapping
    public List<Pantheon> getAllPantheons() {
        return pantheonService.getAllPantheons();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Pantheon> getPantheonById(@PathVariable Long id) {
        Optional<Pantheon> pantheon = pantheonService.getPantheonById(id);
        return pantheon.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public Pantheon createPantheon(@RequestBody Pantheon pantheon) {
        return pantheonService.savePantheon(pantheon);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Pantheon> updatePantheon(@PathVariable Long id, @RequestBody Pantheon pantheonDetails) {
        Optional<Pantheon> optionalPantheon = pantheonService.getPantheonById(id);
        if (optionalPantheon.isPresent()) {
            Pantheon pantheon = optionalPantheon.get();
            pantheon.setName(pantheonDetails.getName());
            pantheon.setCulture(pantheonDetails.getCulture());
            pantheon.setDescription(pantheonDetails.getDescription());
            pantheon.setGods(pantheonDetails.getGods());
            return ResponseEntity.ok(pantheonService.savePantheon(pantheon));
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePantheon(@PathVariable Long id) {
        pantheonService.deletePantheon(id);
        return ResponseEntity.noContent().build();
    }
}

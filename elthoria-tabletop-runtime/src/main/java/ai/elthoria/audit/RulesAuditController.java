package ai.elthoria.audit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/characters")
@CrossOrigin(origins = "*")
public class RulesAuditController {

    @Autowired
    private RulesAuditService auditService;

    @GetMapping("/{characterId}/audit")
    public ResponseEntity<RulesAuditResultDTO> auditCharacter(@PathVariable Long characterId) {
        return ResponseEntity.ok(auditService.auditCharacter(characterId));
    }

    @PostMapping("/{characterId}/audit/repair")
    public ResponseEntity<RulesAuditResultDTO> repairCharacter(@PathVariable Long characterId) {
        return ResponseEntity.ok(auditService.repairCharacter(characterId));
    }

    @GetMapping("/game/{gameId}/audit")
    public ResponseEntity<List<RulesAuditResultDTO>> auditGame(@PathVariable Long gameId) {
        return ResponseEntity.ok(auditService.auditGame(gameId));
    }
}

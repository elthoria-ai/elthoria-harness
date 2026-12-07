package ai.elthoria.controllers;

import ai.elthoria.models.StatBlock;
import ai.elthoria.models.dto.StatBlockDTO;
import ai.elthoria.services.StatBlockService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/stat-blocks")
public class StatBlockController {
    @Autowired
    private StatBlockService statBlockService;

    @PostMapping
    public ResponseEntity<StatBlockDTO> createStatBlock(@RequestBody StatBlockDTO statBlockDTO) {
        StatBlock statBlock = statBlockDTO.mapToEntity();
        StatBlock created = statBlockService.createStatBlock(statBlock);
        return ResponseEntity.ok(created.mapToDTO());
    }

    @GetMapping("/{id}")
    public ResponseEntity<StatBlockDTO> getStatBlockById(@PathVariable Long id) {
        StatBlock block = statBlockService.getStatBlockById(id);
        if (block == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(block.mapToDTO());
    }

    @GetMapping("/character/{characterId}")
    public ResponseEntity<StatBlockDTO> getStatBlockByCharacter(@PathVariable Long characterId) {
        StatBlock block = statBlockService.getStatBlockByCharacter(characterId);
        if (block == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(block.mapToDTO());
    }

    @GetMapping
    public ResponseEntity<List<StatBlockDTO>> getAllStatBlocks() {
        List<StatBlockDTO> blocks = statBlockService.getAllStatBlocks().stream()
                .map(StatBlock::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(blocks);
    }

    @PutMapping("/{id}")
    public ResponseEntity<StatBlockDTO> updateStatBlock(
            @PathVariable Long id,
            @RequestBody StatBlockDTO statBlockDTO) {
        StatBlock statBlock = statBlockDTO.mapToEntity();
        StatBlock updated = statBlockService.updateStatBlock(id, statBlock);
        if (updated == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(updated.mapToDTO());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStatBlock(@PathVariable Long id) {
        statBlockService.deleteStatBlock(id);
        return ResponseEntity.ok().build();
    }
}
package ai.elthoria.controllers;

import lombok.RequiredArgsConstructor;
import ai.elthoria.models.dto.ResourcePoolDTO;
import ai.elthoria.services.ResourcePoolService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/resource-pools")
@RequiredArgsConstructor
public class ResourcePoolController {
    private final ResourcePoolService resourcePoolService;

    @GetMapping
    public ResponseEntity<List<ResourcePoolDTO>> getAllResourcePools() {
        return ResponseEntity.ok(resourcePoolService.getAllResourcePools());
    }

    @GetMapping("/class/{rpgClassId}")
    public ResponseEntity<List<ResourcePoolDTO>> getResourcePoolsByRpgClassId(@PathVariable Long rpgClassId) {
        return ResponseEntity.ok(resourcePoolService.getResourcePoolsByRpgClassId(rpgClassId));
    }

    @GetMapping("/by-classes")
    public ResponseEntity<List<ResourcePoolDTO>> getResourcePoolsByRpgClassIds(@RequestParam List<Long> ids) {
        return ResponseEntity.ok(resourcePoolService.getResourcePoolsByRpgClassIds(ids));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResourcePoolDTO> getResourcePoolById(@PathVariable Long id) {
        return ResponseEntity.ok(resourcePoolService.getResourcePoolById(id));
    }

    @PostMapping
    public ResponseEntity<ResourcePoolDTO> createResourcePool(@RequestBody ResourcePoolDTO resourcePoolDTO) {
        ResourcePoolDTO createdResourcePool = resourcePoolService.createResourcePool(resourcePoolDTO);
        return new ResponseEntity<>(createdResourcePool, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ResourcePoolDTO> updateResourcePool(
            @PathVariable Long id,
            @RequestBody ResourcePoolDTO resourcePoolDTO) {
        return ResponseEntity.ok(resourcePoolService.updateResourcePool(id, resourcePoolDTO));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteResourcePool(@PathVariable Long id) {
        resourcePoolService.deleteResourcePool(id);
        return ResponseEntity.noContent().build();
    }
}

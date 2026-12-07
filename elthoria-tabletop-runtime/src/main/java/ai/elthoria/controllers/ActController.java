package ai.elthoria.controllers;

import ai.elthoria.models.Act;
import ai.elthoria.models.dto.ActDTO;
import ai.elthoria.services.ActService;
import ai.elthoria.util.EntityRefreshUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/acts")
public class ActController {

    @Autowired
    private ActService actService;
    @Autowired
    private EntityRefreshUtil entityRefreshUtil;

    @GetMapping("/current")
    public ResponseEntity<ActDTO> getCurrentAct() {
        return ResponseEntity.ok(actService.getCurrentAct().mapToDTO(true));
    }

    @PostMapping("/{id}/current")
    public ResponseEntity<ActDTO> setCurrentAct(@PathVariable Long id) {
        return ResponseEntity.ok(actService.setCurrentAct(id).mapToDTO(true));
    }

    @GetMapping("/campaign/{campaignId}")
    public ResponseEntity<List<ActDTO>> getActsByCampaign(@PathVariable Long campaignId) {
        return ResponseEntity.ok(actService.getActsByCampaign(campaignId)
                .stream()
                .map(act -> act.mapToDTO(true))
                .collect(Collectors.toList()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ActDTO> getActById(@PathVariable Long id) {
        return actService.getActById(id)
                .map(act -> ResponseEntity.ok(act.mapToDTO(true)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<ActDTO> createAct(@RequestBody ActDTO actDTO) {
        Act refreshed = entityRefreshUtil.reattachEntityWithRelations(actDTO.mapToEntity
                (true), Act.class);
        return ResponseEntity.ok(refreshed.mapToDTO(false));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ActDTO> updateAct(@PathVariable Long id, @RequestBody ActDTO actDTO) {
        return ResponseEntity.ok(actService.updateAct(id, actDTO.mapToEntity(true)).mapToDTO(false));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAct(@PathVariable Long id) {
        actService.deleteAct(id);
        return ResponseEntity.ok().build();
    }
}
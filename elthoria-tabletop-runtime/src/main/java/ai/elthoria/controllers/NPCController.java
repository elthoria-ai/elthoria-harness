package ai.elthoria.controllers;

import ai.elthoria.models.npc.NPC;
import ai.elthoria.models.dto.NPCSearchRequest;
import ai.elthoria.models.dto.ScaleNPCRequest;
import ai.elthoria.models.dto.NPCDTO;
import ai.elthoria.services.NPCService;
import ai.elthoria.util.NPCScaler;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/npcs")
public class NPCController {

    @Autowired
    private NPCService npcService;

    @GetMapping
    public List<NPCDTO> getAllNPCs() {
        return npcService.getAllNPCs().stream()
                .map(NPC::mapToDTO)
                .collect(Collectors.toList());
    }

    @GetMapping("/sorted-by-cr")
    public List<NPCDTO> getAllNPCsSortedByCR() {
        return npcService.getAllNPCsSortedByCR().stream()
                .map(NPC::mapToDTO)
                .collect(Collectors.toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<NPCDTO> getNPCById(@PathVariable Long id) {
        return npcService.getNPCById(id)
                .map(npc -> ResponseEntity.ok(npc.mapToDTO()))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/parse")
    public NPCDTO parseNPCText(@RequestBody String npcText) {
        return npcService.parseText(npcText).mapToDTO();
    }

    @PostMapping
    public NPCDTO createNPC(@RequestBody NPCDTO npcDTO) {
        NPC npc = npcDTO.mapToEntity();
        return npcService.createNPC(npc).mapToDTO();
    }

    @PutMapping("/{id}")
    public ResponseEntity<NPCDTO> updateNPC(@PathVariable Long id, @RequestBody NPCDTO npcDTO) {
        try {
            NPC npcDetails = npcDTO.mapToEntity();
            NPC updatedNPC = npcService.updateNPC(id, npcDetails);
            return ResponseEntity.ok(updatedNPC.mapToDTO());
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/{id}/scale")
    public ResponseEntity<NPCDTO> scaleNPC(@PathVariable Long id, @RequestBody ScaleNPCRequest request) {
        try {
            // First get the source NPC
            NPC sourceNPC = npcService.getNPCById(id)
                    .orElseThrow(() -> new RuntimeException("NPC not found"));

            // Create scaling configuration
            NPCScaler.ScalingConfig config = NPCScaler.ScalingConfig.builder()
                    .hpPerHitDie(request.getHpPerHitDie() != null ? request.getHpPerHitDie() : 8.5)
                    .hitDieSize(request.getHitDieSize())
                    .isPrimaryCaster(request.isPrimaryCaster())
                    .primaryAttribute(request.getPrimaryAttribute() != null ?
                            request.getPrimaryAttribute().toLowerCase() : "strength")
                    .build();

            // Scale the NPC
            NPC scaledNPC = NPCScaler.scaleNPC(sourceNPC, request.getTargetCR(), config);
            scaledNPC.setId(0);
            // Ensure it's a new NPC by clearing the ID

            // Add a suffix to indicate it's scaled
            String newName = scaledNPC.getName();
            if (!newName.contains("(Scaled")) {
                newName += " (Scaled CR " + request.getTargetCR() + ")";
                scaledNPC.setName(newName);
            }

            // Save as a new NPC
            NPC savedNPC = npcService.createNPC(scaledNPC);

            return ResponseEntity.ok(savedNPC.mapToDTO());
        } catch (Exception e) {
            // Log the error
            e.printStackTrace();
            return ResponseEntity.status(500).build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteNPC(@PathVariable Long id) {
        npcService.deleteNPC(id);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}/portrait")
    public ResponseEntity<NPCDTO> setNpcPortrait(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return npcService.getNPCById(id).map(npc -> {
            npc.setPortraitUrl(body.get("portraitUrl"));
            NPC saved = npcService.updateNPC(id, npc);
            return ResponseEntity.ok(saved.mapToDTO());
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}/portrait")
    public ResponseEntity<?> deleteNpcPortrait(@PathVariable Long id) {
        return npcService.getNPCById(id).map(npc -> {
            npc.setPortraitUrl(null);
            npcService.updateNPC(id, npc);
            return ResponseEntity.ok().build();
        }).orElse(ResponseEntity.notFound().build());
    }

    // ===== Search Endpoints for AI-Assisted Encounter Design =====

    /**
     * Search NPCs with comprehensive filters.
     * Used by AI exploration assistant and NPC browser.
     */
    @PostMapping("/search")
    public ResponseEntity<List<NPCDTO>> searchNPCs(@RequestBody NPCSearchRequest request) {
        List<NPC> results = npcService.searchNPCs(request);
        List<NPCDTO> dtos = results.stream()
            .map(NPC::mapToDTO)
            .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    /**
     * Get NPCs matching environment context from hex exploration.
     * Returns NPCs appropriate for the given terrain, climate, and CR.
     */
    @GetMapping("/for-environment")
    public ResponseEntity<List<NPCDTO>> getNPCsForEnvironment(
            @RequestParam String terrain,
            @RequestParam(required = false) String climate,
            @RequestParam double targetCR) {
        List<NPC> results = npcService.getNPCsForEnvironment(terrain, climate, targetCR);
        List<NPCDTO> dtos = results.stream()
            .map(NPC::mapToDTO)
            .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    /**
     * Find NPCs by creature type.
     */
    @GetMapping("/by-creature-type/{creatureType}")
    public ResponseEntity<List<NPCDTO>> getByCreatureType(@PathVariable String creatureType) {
        List<NPC> results = npcService.findByCreatureType(creatureType);
        List<NPCDTO> dtos = results.stream()
            .map(NPC::mapToDTO)
            .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    /**
     * Find unique/boss monsters.
     */
    @GetMapping("/unique-monsters")
    public ResponseEntity<List<NPCDTO>> getUniqueMonsters() {
        List<NPC> results = npcService.findUniqueMonsters();
        List<NPCDTO> dtos = results.stream()
            .map(NPC::mapToDTO)
            .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    /**
     * Find NPCs by challenge rating.
     */
    @GetMapping("/by-cr/{cr}")
    public ResponseEntity<List<NPCDTO>> getByChallengeRating(@PathVariable String cr) {
        List<NPC> results = npcService.findByChallengeRating(cr);
        List<NPCDTO> dtos = results.stream()
            .map(NPC::mapToDTO)
            .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }
}

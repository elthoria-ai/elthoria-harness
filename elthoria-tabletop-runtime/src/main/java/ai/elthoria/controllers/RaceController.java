package ai.elthoria.controllers;

import ai.elthoria.models.Race;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.dto.RaceDTO;
import ai.elthoria.models.dto.UnifiedBonusDTO;
import ai.elthoria.services.RaceService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/races")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class RaceController {
    @Autowired
    private RaceService raceService;

    @PostMapping
    public ResponseEntity<RaceDTO> createRace(@RequestBody RaceDTO raceDTO) {
        System.out.println("=== RaceController.createRace ===");
        System.out.println("Received race: " + raceDTO.getName());
        System.out.println("Number of bonuses: " + (raceDTO.getBonuses() != null ? raceDTO.getBonuses().size() : 0));
        
        Race race = raceDTO.mapToEntity();
        Race createdRace = raceService.createRace(race);
        return ResponseEntity.ok(createdRace.mapToDTO());
    }

    @GetMapping("/{id}")
    public ResponseEntity<RaceDTO> getRaceById(@PathVariable Long id) {
        Race race = raceService.getRaceById(id);
        if (race != null) {
            return ResponseEntity.ok(race.mapToDTO());
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping
    public ResponseEntity<List<RaceDTO>> getAllRaces() {
        List<RaceDTO> races = raceService.getAllRaces().stream()
                .map(Race::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(races);
    }

    /**
     * Get all races available for a game: global (no game) + game-specific.
     * This is the main endpoint for fetching races that should be available to characters in a game.
     */
    @GetMapping("/available/{gameId}")
    public ResponseEntity<List<RaceDTO>> getRacesAvailableForGame(@PathVariable Long gameId) {
        List<RaceDTO> races = raceService.getAllRacesAvailableForGame(gameId).stream()
                .map(Race::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(races);
    }

    @PutMapping("/{id}")
    public ResponseEntity<RaceDTO> updateRace(@PathVariable Long id, @RequestBody RaceDTO raceDTO) {
        System.out.println("=== RaceController.updateRace ===");
        System.out.println("Updating race ID: " + id);
        System.out.println("Received race name: " + raceDTO.getName());
        System.out.println("Number of bonuses received: " + (raceDTO.getBonuses() != null ? raceDTO.getBonuses().size() : 0));
        
        if (raceDTO.getBonuses() != null) {
            for (UnifiedBonusDTO bonus : raceDTO.getBonuses()) {
                System.out.println("  Received Bonus DTO:");
                System.out.println("    ID: " + bonus.getId());
                System.out.println("    BonusType: " + bonus.getBonusType());
                System.out.println("    Amount: " + bonus.getAmount());
                System.out.println("    Source: " + bonus.getSource());
                System.out.println("    DirectAbilityType: " + bonus.getDirectAbilityType());
                System.out.println("    AbilityReferenceType: " + bonus.getAbilityReferenceType());
                System.out.println("    PenaltyAbilityType: " + bonus.getPenaltyAbilityType());
            }
        }
        
        Race race = raceDTO.mapToEntity();
        System.out.println("After mapping to entity, race has " + 
                         (race.getBonuses() != null ? race.getBonuses().size() : 0) + " bonuses");
        
        // Log the entity bonuses after mapping
        if (race.getBonuses() != null) {
            for (UnifiedBonus bonus : race.getBonuses()) {
                System.out.println("  Mapped Entity Bonus:");
                System.out.println("    BonusType: " + bonus.getBonusType());
                System.out.println("    DirectAbilityType: " + bonus.getDirectAbilityType());
                System.out.println("    AbilityReferenceType: " + bonus.getAbilityReferenceType());
            }
        }
        
        Race updatedRace = raceService.updateRace(id, race);
        if (updatedRace != null) {
            RaceDTO responseDTO = updatedRace.mapToDTO();
            System.out.println("Response will have " + 
                             (responseDTO.getBonuses() != null ? responseDTO.getBonuses().size() : 0) + " bonuses");
            
            // Log response bonuses
            if (responseDTO.getBonuses() != null) {
                for (UnifiedBonusDTO bonus : responseDTO.getBonuses()) {
                    System.out.println("  Response Bonus:");
                    System.out.println("    DirectAbilityType: " + bonus.getDirectAbilityType());
                    System.out.println("    AbilityReferenceType: " + bonus.getAbilityReferenceType());
                }
            }
            
            return ResponseEntity.ok(responseDTO);
        }
        return ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRace(@PathVariable Long id) {
        raceService.deleteRace(id);
        return ResponseEntity.ok().build();
    }
}

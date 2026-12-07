package ai.elthoria.controllers;

import ai.elthoria.services.FactionOrganizationService;
import ai.elthoria.models.FactionOrganization;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/faction-organizations")
@CrossOrigin(origins = "*")
public class FactionOrganizationController {
    @Autowired
    private FactionOrganizationService factionOrganizationService;

    @PostMapping
    public FactionOrganization createFactionOrganization(@RequestBody FactionOrganization factionOrganization) {
        return factionOrganizationService.createFactionOrganization(factionOrganization);
    }

    @PostMapping("/game/{gameId}")
    public FactionOrganization createForGame(@PathVariable Long gameId, @RequestBody FactionOrganization factionOrganization) {
        return factionOrganizationService.createForGame(gameId, factionOrganization);
    }

    @GetMapping("/{id}")
    public FactionOrganization getFactionOrganizationById(@PathVariable Long id) {
        return factionOrganizationService.getFactionOrganizationById(id);
    }

    @GetMapping
    public List<FactionOrganization> getAllFactionOrganizations() {
        return factionOrganizationService.getAllFactionOrganizations();
    }

    @GetMapping("/game/{gameId}")
    public List<FactionOrganization> getAllByGameId(@PathVariable Long gameId) {
        return factionOrganizationService.getAllByGameId(gameId);
    }

    @PutMapping("/{id}")
    public FactionOrganization updateFactionOrganization(@PathVariable Long id, @RequestBody FactionOrganization factionOrganization) {
        return factionOrganizationService.updateFactionOrganization(id, factionOrganization);
    }

    @DeleteMapping("/{id}")
    public void deleteFactionOrganization(@PathVariable Long id) {
        factionOrganizationService.deleteFactionOrganization(id);
    }
}

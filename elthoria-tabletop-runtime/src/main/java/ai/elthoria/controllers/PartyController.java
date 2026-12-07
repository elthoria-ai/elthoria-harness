package ai.elthoria.controllers;

import ai.elthoria.models.Party;
import ai.elthoria.services.PartyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/parties")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class PartyController {
    @Autowired
    private PartyService partyService;
    @PostMapping
    public Party createParty(@RequestBody Party party) {
        return partyService.createParty(party);
    }

    @GetMapping("/{id}")
    public Party getPartyById(@PathVariable Long id) {
        return partyService.getPartyById(id);
    }

    @GetMapping
    public List<Party> getAllParties() {
        return partyService.getAllParties();
    }

    @PutMapping("/{id}")
    public Party updateParty(@PathVariable Long id, @RequestBody Party party) {
        return partyService.updateParty(id, party);
    }

    @DeleteMapping("/{id}")
    public void deleteParty(@PathVariable Long id) {
        partyService.deleteParty(id);
    }
}
package ai.elthoria.controllers;

import ai.elthoria.models.Religion;
import ai.elthoria.services.ReligionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/religions")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class ReligionController {
    @Autowired
    private ReligionService religionService;

    @PostMapping
    public Religion createReligion(@RequestBody Religion religion) {
        return religionService.createReligion(religion);
    }

    @GetMapping("/{id}")
    public Religion getReligionById(@PathVariable Long id) {
        return religionService.getReligionById(id);
    }

    @GetMapping
    public List<Religion> getAllReligions() {
        return religionService.getAllReligions();
    }

    @PutMapping("/{id}")
    public Religion updateReligion(@PathVariable Long id, @RequestBody Religion religion) {
        return religionService.updateReligion(id, religion);
    }

    @DeleteMapping("/{id}")
    public void deleteReligion(@PathVariable Long id) {
        religionService.deleteReligion(id);
    }
}
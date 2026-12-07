package ai.elthoria.controllers;

import ai.elthoria.models.Region;
import ai.elthoria.services.RegionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/regions")
@CrossOrigin(origins = "*")
public class RegionController {
    @Autowired
    private RegionService regionService;

    @PostMapping
    public Region create(@RequestBody Region region) {
        return regionService.create(region);
    }

    @PostMapping("/game/{gameId}")
    public Region createForGame(@PathVariable Long gameId, @RequestBody Region region) {
        return regionService.createForGame(gameId, region);
    }

    @GetMapping("/{id}")
    public Region getById(@PathVariable Long id) {
        return regionService.getById(id);
    }

    @GetMapping
    public List<Region> getAll() {
        return regionService.getAll();
    }

    @GetMapping("/game/{gameId}")
    public List<Region> getAllByGameId(@PathVariable Long gameId) {
        return regionService.getAllByGameId(gameId);
    }

    @PutMapping("/{id}")
    public Region update(@PathVariable Long id, @RequestBody Region region) {
        return regionService.update(id, region);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        regionService.delete(id);
    }
}

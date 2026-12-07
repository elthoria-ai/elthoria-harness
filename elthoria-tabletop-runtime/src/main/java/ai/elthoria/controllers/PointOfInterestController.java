package ai.elthoria.controllers;

import ai.elthoria.models.PointOfInterest;
import ai.elthoria.services.PointOfInterestService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/points-of-interest")
@CrossOrigin(origins = "*")
public class PointOfInterestController {
    @Autowired
    private PointOfInterestService pointOfInterestService;

    @PostMapping
    public PointOfInterest create(@RequestBody PointOfInterest poi) {
        return pointOfInterestService.create(poi);
    }

    @PostMapping("/game/{gameId}")
    public PointOfInterest createForGame(@PathVariable Long gameId, @RequestBody PointOfInterest poi) {
        return pointOfInterestService.createForGame(gameId, poi);
    }

    @GetMapping("/{id}")
    public PointOfInterest getById(@PathVariable Long id) {
        return pointOfInterestService.getById(id);
    }

    @GetMapping
    public List<PointOfInterest> getAll() {
        return pointOfInterestService.getAll();
    }

    @GetMapping("/game/{gameId}")
    public List<PointOfInterest> getAllByGameId(@PathVariable Long gameId) {
        return pointOfInterestService.getAllByGameId(gameId);
    }

    @GetMapping("/region/{regionId}")
    public List<PointOfInterest> getAllByRegionId(@PathVariable Long regionId) {
        return pointOfInterestService.getAllByRegionId(regionId);
    }

    @PutMapping("/{id}")
    public PointOfInterest update(@PathVariable Long id, @RequestBody PointOfInterest poi) {
        return pointOfInterestService.update(id, poi);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        pointOfInterestService.delete(id);
    }
}

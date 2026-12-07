package ai.elthoria.controllers;

import ai.elthoria.models.PlotElement;
import ai.elthoria.services.PlotElementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/plot-elements")
@CrossOrigin(origins = "*")
public class PlotElementController {
    @Autowired
    private PlotElementService plotElementService;

    @PostMapping
    public PlotElement createElement(@RequestBody PlotElement element) {
        return plotElementService.createElement(element);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PlotElement> getElementById(@PathVariable Long id) {
        PlotElement element = plotElementService.getElementById(id);
        if (element != null) {
            return ResponseEntity.ok(element);
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/game/{gameId}")
    public List<PlotElement> getElementsByGameId(@PathVariable Long gameId) {
        return plotElementService.getElementsByGameId(gameId);
    }

    @GetMapping("/game/{gameId}/status/{status}")
    public List<PlotElement> getElementsByGameIdAndStatus(
            @PathVariable Long gameId, @PathVariable String status) {
        return plotElementService.getElementsByGameIdAndStatus(gameId, status);
    }

    @GetMapping("/session/{sessionId}")
    public List<PlotElement> getElementsBySession(@PathVariable String sessionId) {
        return plotElementService.getElementsBySession(sessionId);
    }

    @GetMapping("/children/{parentId}")
    public List<PlotElement> getChildElements(@PathVariable Long parentId) {
        return plotElementService.getChildElements(parentId);
    }

    @PutMapping("/{id}")
    public ResponseEntity<PlotElement> updateElement(
            @PathVariable Long id, @RequestBody PlotElement element) {
        PlotElement updated = plotElementService.updateElement(id, element);
        if (updated != null) {
            return ResponseEntity.ok(updated);
        }
        return ResponseEntity.notFound().build();
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<PlotElement> updateStatus(
            @PathVariable Long id, @RequestBody Map<String, String> body) {
        String status = body.get("status");
        PlotElement updated = plotElementService.updateStatus(id, status);
        if (updated != null) {
            return ResponseEntity.ok(updated);
        }
        return ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{id}")
    public void deleteElement(@PathVariable Long id) {
        plotElementService.deleteElement(id);
    }

    @GetMapping
    public List<PlotElement> getAllElements() {
        return plotElementService.getAllElements();
    }
}

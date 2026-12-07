package ai.elthoria.controllers;

import ai.elthoria.models.HistoricalEvent;
import ai.elthoria.services.HistoricalEventService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/historical-events")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class HistoricalEventController {
    @Autowired
    private HistoricalEventService historicalEventService;

    @PostMapping
    public HistoricalEvent createHistoricalEvent(@RequestBody HistoricalEvent historicalEvent) {
        return historicalEventService.createHistoricalEvent(historicalEvent);
    }

    @GetMapping("/{id}")
    public HistoricalEvent getHistoricalEventById(@PathVariable Long id) {
        return historicalEventService.getHistoricalEventById(id);
    }

    @GetMapping
    public List<HistoricalEvent> getAllHistoricalEvents() {
        return historicalEventService.getAllHistoricalEvents();
    }

    @PutMapping("/{id}")
    public HistoricalEvent updateHistoricalEvent(@PathVariable Long id, @RequestBody HistoricalEvent historicalEvent) {
        return historicalEventService.updateHistoricalEvent(id, historicalEvent);
    }

    @DeleteMapping("/{id}")
    public void deleteHistoricalEvent(@PathVariable Long id) {
        historicalEventService.deleteHistoricalEvent(id);
    }
}

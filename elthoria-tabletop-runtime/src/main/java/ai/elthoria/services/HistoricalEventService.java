package ai.elthoria.services;

import ai.elthoria.repositories.HistoricalEventRepository;
import ai.elthoria.models.HistoricalEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class HistoricalEventService {
    @Autowired
    private HistoricalEventRepository historicalEventRepository;

    public HistoricalEvent createHistoricalEvent(HistoricalEvent historicalEvent) {
        return historicalEventRepository.save(historicalEvent);
    }

    public HistoricalEvent getHistoricalEventById(Long id) {
        return historicalEventRepository.findById(id).orElse(null);
    }

    public List<HistoricalEvent> getAllHistoricalEvents() {
        return historicalEventRepository.findAll();
    }

    public HistoricalEvent updateHistoricalEvent(Long id, HistoricalEvent historicalEvent) {
        HistoricalEvent existingHistoricalEvent = historicalEventRepository.findById(id).orElse(null);
        if (existingHistoricalEvent != null) {
            historicalEvent.setId(id);
            return historicalEventRepository.save(historicalEvent);
        }
        return null;
    }

    public void deleteHistoricalEvent(Long id) {
        historicalEventRepository.deleteById(id);
    }
}

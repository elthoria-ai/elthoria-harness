package ai.elthoria.services;

import ai.elthoria.repositories.PlotElementRepository;
import ai.elthoria.models.PlotElement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PlotElementService {
    @Autowired
    private PlotElementRepository plotElementRepository;

    public PlotElement createElement(PlotElement element) {
        return plotElementRepository.save(element);
    }

    public PlotElement getElementById(Long id) {
        return plotElementRepository.findById(id).orElse(null);
    }

    public List<PlotElement> getElementsByGameId(Long gameId) {
        return plotElementRepository.findByGameIdOrderByCreatedAtDesc(gameId);
    }

    public List<PlotElement> getElementsByGameIdAndStatus(Long gameId, String status) {
        return plotElementRepository.findByGameIdAndStatus(gameId, status);
    }

    public List<PlotElement> getChildElements(Long parentId) {
        return plotElementRepository.findByParentElementId(parentId);
    }

    public List<PlotElement> getElementsBySession(String sessionId) {
        return plotElementRepository.findBySessionId(sessionId);
    }

    public PlotElement updateElement(Long id, PlotElement element) {
        PlotElement existing = plotElementRepository.findById(id).orElse(null);
        if (existing != null) {
            element.setId(id);
            element.setCreatedAt(existing.getCreatedAt());
            return plotElementRepository.save(element);
        }
        return null;
    }

    public PlotElement updateStatus(Long id, String status) {
        PlotElement existing = plotElementRepository.findById(id).orElse(null);
        if (existing != null) {
            existing.setStatus(status);
            if ("completed".equals(status) || "rejected".equals(status)) {
                existing.setResolvedAt(LocalDateTime.now());
            }
            return plotElementRepository.save(existing);
        }
        return null;
    }

    public void deleteElement(Long id) {
        plotElementRepository.deleteById(id);
    }

    public List<PlotElement> getAllElements() {
        return plotElementRepository.findAll();
    }
}

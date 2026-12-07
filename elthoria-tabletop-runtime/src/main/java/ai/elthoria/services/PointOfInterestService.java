package ai.elthoria.services;

import ai.elthoria.repositories.GameRepository;
import ai.elthoria.models.Game;
import ai.elthoria.models.PointOfInterest;
import ai.elthoria.repositories.PointOfInterestRepository;
import ai.elthoria.worldsim.event.CampaignLoreEntityChangedEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PointOfInterestService {
    @Autowired
    private PointOfInterestRepository pointOfInterestRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    public PointOfInterest create(PointOfInterest poi) {
        PointOfInterest saved = pointOfInterestRepository.save(poi);
        publishChanged(resolveGameId(saved), saved.getId(), false);
        return saved;
    }

    public PointOfInterest createForGame(Long gameId, PointOfInterest poi) {
        Game game = gameRepository.findById(gameId).orElse(null);
        if (game != null) {
            poi.setGame(game);
        }
        PointOfInterest saved = pointOfInterestRepository.save(poi);
        if (game != null) {
            publishChanged(gameId, saved.getId(), false);
        }
        return saved;
    }

    public PointOfInterest getById(Long id) {
        return pointOfInterestRepository.findById(id).orElse(null);
    }

    public List<PointOfInterest> getAll() {
        return pointOfInterestRepository.findAll();
    }

    public List<PointOfInterest> getAllByGameId(Long gameId) {
        return pointOfInterestRepository.findAllByGameId(gameId);
    }

    public List<PointOfInterest> getAllByRegionId(Long regionId) {
        return pointOfInterestRepository.findAllByRegionId(regionId);
    }

    public PointOfInterest update(Long id, PointOfInterest poi) {
        PointOfInterest existing = pointOfInterestRepository.findById(id).orElse(null);
        if (existing != null) {
            poi.setId(id);
            poi.setGame(existing.getGame());
            PointOfInterest saved = pointOfInterestRepository.save(poi);
            publishChanged(resolveGameId(existing), id, false);
            return saved;
        }
        return null;
    }

    public void delete(Long id) {
        PointOfInterest existing = pointOfInterestRepository.findById(id).orElse(null);
        pointOfInterestRepository.deleteById(id);
        if (existing != null) {
            publishChanged(resolveGameId(existing), id, true);
        }
    }

    /** Mirror the change into RUNNING world simulations (WorldSimIngestionListener). */
    private void publishChanged(Long gameId, Long poiId, boolean deleted) {
        if (gameId == null || poiId == null) {
            return;
        }
        eventPublisher.publishEvent(new CampaignLoreEntityChangedEvent("poi", gameId, poiId, deleted));
    }

    private Long resolveGameId(PointOfInterest poi) {
        if (poi.getGameId() != null) {
            return poi.getGameId();
        }
        return poi.getGame() != null ? poi.getGame().getId() : null;
    }
}

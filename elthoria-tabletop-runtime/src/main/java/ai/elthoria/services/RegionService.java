package ai.elthoria.services;

import ai.elthoria.repositories.GameRepository;
import ai.elthoria.models.Game;
import ai.elthoria.models.Region;
import ai.elthoria.repositories.RegionRepository;
import ai.elthoria.worldsim.event.CampaignLoreEntityChangedEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RegionService {
    @Autowired
    private RegionRepository regionRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    public Region create(Region region) {
        Region saved = regionRepository.save(region);
        publishChanged(resolveGameId(saved), saved.getId(), false);
        return saved;
    }

    public Region createForGame(Long gameId, Region region) {
        Game game = gameRepository.findById(gameId).orElse(null);
        if (game != null) {
            region.setGame(game);
        }
        Region saved = regionRepository.save(region);
        if (game != null) {
            publishChanged(gameId, saved.getId(), false);
        }
        return saved;
    }

    public Region getById(Long id) {
        return regionRepository.findById(id).orElse(null);
    }

    public List<Region> getAll() {
        return regionRepository.findAll();
    }

    public List<Region> getAllByGameId(Long gameId) {
        return regionRepository.findAllByGameId(gameId);
    }

    public Region update(Long id, Region region) {
        Region existing = regionRepository.findById(id).orElse(null);
        if (existing != null) {
            region.setId(id);
            region.setGame(existing.getGame());
            Region saved = regionRepository.save(region);
            publishChanged(resolveGameId(existing), id, false);
            return saved;
        }
        return null;
    }

    public void delete(Long id) {
        Region existing = regionRepository.findById(id).orElse(null);
        regionRepository.deleteById(id);
        if (existing != null) {
            publishChanged(resolveGameId(existing), id, true);
        }
    }

    /** Mirror the change into RUNNING world simulations (WorldSimIngestionListener). */
    private void publishChanged(Long gameId, Long regionId, boolean deleted) {
        if (gameId == null || regionId == null) {
            return;
        }
        eventPublisher.publishEvent(new CampaignLoreEntityChangedEvent("region", gameId, regionId, deleted));
    }

    private Long resolveGameId(Region region) {
        if (region.getGameId() != null) {
            return region.getGameId();
        }
        return region.getGame() != null ? region.getGame().getId() : null;
    }
}

package ai.elthoria.services;

import ai.elthoria.models.FactionOrganization;
import ai.elthoria.models.Game;
import ai.elthoria.repositories.FactionOrganizationRepository;
import ai.elthoria.repositories.GameRepository;
import ai.elthoria.worldsim.event.CampaignLoreEntityChangedEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FactionOrganizationService {
    @Autowired
    private FactionOrganizationRepository factionOrganizationRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    public FactionOrganization createFactionOrganization(FactionOrganization factionOrganization) {
        FactionOrganization saved = factionOrganizationRepository.save(factionOrganization);
        publishChanged(resolveGameId(saved), saved.getId(), false);
        return saved;
    }

    public FactionOrganization createForGame(Long gameId, FactionOrganization factionOrganization) {
        Game game = gameRepository.findById(gameId).orElse(null);
        if (game != null) {
            factionOrganization.setGame(game);
        }
        FactionOrganization saved = factionOrganizationRepository.save(factionOrganization);
        if (game != null) {
            publishChanged(gameId, saved.getId(), false);
        }
        return saved;
    }

    public FactionOrganization getFactionOrganizationById(Long id) {
        return factionOrganizationRepository.findById(id).orElse(null);
    }

    public List<FactionOrganization> getAllFactionOrganizations() {
        return factionOrganizationRepository.findAll();
    }

    public List<FactionOrganization> getAllByGameId(Long gameId) {
        return factionOrganizationRepository.findAllByGameId(gameId);
    }

    public FactionOrganization updateFactionOrganization(Long id, FactionOrganization factionOrganization) {
        FactionOrganization existingFactionOrganization = factionOrganizationRepository.findById(id).orElse(null);
        if (existingFactionOrganization != null) {
            factionOrganization.setId(id);
            factionOrganization.setGame(existingFactionOrganization.getGame());
            FactionOrganization saved = factionOrganizationRepository.save(factionOrganization);
            publishChanged(resolveGameId(existingFactionOrganization), id, false);
            return saved;
        }
        return null;
    }

    public void deleteFactionOrganization(Long id) {
        FactionOrganization existing = factionOrganizationRepository.findById(id).orElse(null);
        factionOrganizationRepository.deleteById(id);
        if (existing != null) {
            publishChanged(resolveGameId(existing), id, true);
        }
    }

    /** Mirror the change into RUNNING world simulations (WorldSimIngestionListener). */
    private void publishChanged(Long gameId, Long factionId, boolean deleted) {
        if (gameId == null || factionId == null) {
            return;
        }
        eventPublisher.publishEvent(new CampaignLoreEntityChangedEvent("faction", gameId, factionId, deleted));
    }

    private Long resolveGameId(FactionOrganization faction) {
        if (faction.getGameId() != null) {
            return faction.getGameId();
        }
        return faction.getGame() != null ? faction.getGame().getId() : null;
    }
}

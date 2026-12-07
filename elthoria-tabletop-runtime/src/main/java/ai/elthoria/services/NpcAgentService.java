package ai.elthoria.services;

import ai.elthoria.models.NpcAgent;
import ai.elthoria.repositories.NpcAgentRepository;
import ai.elthoria.worldsim.event.CampaignLoreEntityChangedEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * NpcAgent registration: the explicit path for promoting a campaign NPC into a
 * simulated world agent, with disposition, agent type, and goals. Every change is
 * mirrored into RUNNING world simulations via CampaignLoreEntityChangedEvent
 * (WorldSimIngestionListener → WorldSimSeeder.upsertCampaignNpcAgent).
 */
@Service
public class NpcAgentService {

    @Autowired
    private NpcAgentRepository npcAgentRepository;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    public List<NpcAgent> getAllByGameId(Long gameId) {
        return npcAgentRepository.findByGameId(gameId);
    }

    public NpcAgent getById(Long id) {
        return npcAgentRepository.findById(id).orElse(null);
    }

    public NpcAgent createForGame(Long gameId, NpcAgent agent) {
        if (agent.getNpcId() == null) {
            throw new IllegalArgumentException("npcId is required to register an NPC agent");
        }
        agent.setGameId(gameId);
        agent.setCampaignId(gameId);
        NpcAgent saved = npcAgentRepository.save(agent);
        publishChanged(gameId, saved.getId(), false);
        return saved;
    }

    public NpcAgent update(Long id, NpcAgent agent) {
        NpcAgent existing = npcAgentRepository.findById(id).orElse(null);
        if (existing == null) {
            return null;
        }
        agent.setId(id);
        agent.setGameId(existing.getGameId());
        agent.setCampaignId(existing.getCampaignId());
        if (agent.getNpcId() == null) {
            agent.setNpcId(existing.getNpcId());
        }
        NpcAgent saved = npcAgentRepository.save(agent);
        publishChanged(resolveGameId(existing), id, false);
        return saved;
    }

    public void delete(Long id) {
        NpcAgent existing = npcAgentRepository.findById(id).orElse(null);
        npcAgentRepository.deleteById(id);
        if (existing != null) {
            publishChanged(resolveGameId(existing), id, true);
        }
    }

    /** Mirror the change into RUNNING world simulations (WorldSimIngestionListener). */
    private void publishChanged(Long gameId, Long agentId, boolean deleted) {
        if (gameId == null || agentId == null) {
            return;
        }
        eventPublisher.publishEvent(new CampaignLoreEntityChangedEvent("npc_agent", gameId, agentId, deleted));
    }

    private Long resolveGameId(NpcAgent agent) {
        return agent.getCampaignId() != null ? agent.getCampaignId() : agent.getGameId();
    }
}

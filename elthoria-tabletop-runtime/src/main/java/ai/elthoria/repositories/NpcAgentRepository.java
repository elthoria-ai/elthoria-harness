package ai.elthoria.repositories;

import ai.elthoria.models.NpcAgent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface NpcAgentRepository extends JpaRepository<NpcAgent, Long> {
    List<NpcAgent> findByGameId(Long gameId);
    List<NpcAgent> findByCampaignIdAndEnabledTrue(Long campaignId);
}

package ai.elthoria.repositories;

import ai.elthoria.models.Lorebook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LorebookRepository extends JpaRepository<Lorebook, Long> {

    List<Lorebook> findByScopeAndCampaignId(Lorebook.LorebookScope scope, Long campaignId);

    List<Lorebook> findByScopeAndEnabled(Lorebook.LorebookScope scope, boolean enabled);

    List<Lorebook> findByScopeAndCampaignIdAndEnabled(Lorebook.LorebookScope scope, Long campaignId, boolean enabled);

    List<Lorebook> findByScope(Lorebook.LorebookScope scope);

    List<Lorebook> findByScopeAndCharacterId(Lorebook.LorebookScope scope, Long characterId);

    List<Lorebook> findByScopeAndChatSessionId(Lorebook.LorebookScope scope, Long chatSessionId);
}

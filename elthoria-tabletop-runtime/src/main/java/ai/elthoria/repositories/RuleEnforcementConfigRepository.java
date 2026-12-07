package ai.elthoria.repositories;

import ai.elthoria.models.RuleEnforcementConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RuleEnforcementConfigRepository extends JpaRepository<RuleEnforcementConfig, Long> {
    Optional<RuleEnforcementConfig> findByGameId(Long gameId);
}

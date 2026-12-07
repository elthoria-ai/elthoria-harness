package ai.elthoria.repositories;

import ai.elthoria.models.combat.CombatCommandReceipt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Command history is retained for the full tracker lifetime; there is no receipt eviction. */
@Repository
public interface CombatCommandReceiptRepository extends JpaRepository<CombatCommandReceipt, Long> {

    Optional<CombatCommandReceipt> findByTrackerIdAndCommandKey(Long trackerId, String commandKey);

    long countByTrackerId(Long trackerId);

    List<CombatCommandReceipt> findByTrackerIdAndTurnKeyOrderByIdAsc(Long trackerId, String turnKey);
}

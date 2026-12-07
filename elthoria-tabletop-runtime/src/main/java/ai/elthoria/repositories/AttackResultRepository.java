package ai.elthoria.repositories;

import ai.elthoria.models.items.AttackResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AttackResultRepository extends JpaRepository<AttackResult, Long> {
    // You can define custom query methods here if needed
}
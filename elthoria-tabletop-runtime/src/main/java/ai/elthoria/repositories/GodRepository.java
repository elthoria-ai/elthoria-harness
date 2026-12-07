package ai.elthoria.repositories;

import ai.elthoria.models.God;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface GodRepository extends JpaRepository<God, Long> {}
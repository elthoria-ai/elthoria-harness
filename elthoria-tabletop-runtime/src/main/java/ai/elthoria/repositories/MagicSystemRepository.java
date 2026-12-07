package ai.elthoria.repositories;

import ai.elthoria.models.MagicSystem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MagicSystemRepository extends JpaRepository<MagicSystem, Long> {}


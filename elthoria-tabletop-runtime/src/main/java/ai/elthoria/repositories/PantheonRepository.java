package ai.elthoria.repositories;

import ai.elthoria.models.Pantheon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PantheonRepository extends JpaRepository<Pantheon, Long> {}

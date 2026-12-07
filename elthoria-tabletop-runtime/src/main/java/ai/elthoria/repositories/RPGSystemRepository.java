package ai.elthoria.repositories;

import ai.elthoria.models.RPGSystem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RPGSystemRepository extends JpaRepository<RPGSystem, Long> {}
package ai.elthoria.repositories;

import ai.elthoria.models.AgentProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AgentProviderRepository extends JpaRepository<AgentProvider, Long> {

    Optional<AgentProvider> findByName(String name);

    List<AgentProvider> findByAvailableTrue();

    Optional<AgentProvider> findByIsDefaultTrue();
}

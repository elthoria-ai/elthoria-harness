package ai.elthoria.repositories;

import ai.elthoria.models.FactionOrganization;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FactionOrganizationRepository extends JpaRepository<FactionOrganization, Long> {
    List<FactionOrganization> findAllByGameId(Long gameId);
}

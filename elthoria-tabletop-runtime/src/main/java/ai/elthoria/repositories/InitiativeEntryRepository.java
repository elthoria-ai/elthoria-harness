package ai.elthoria.repositories;

import ai.elthoria.models.initiative.InitiativeEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Persistence boundary for initiative children added after a tracker already exists. */
@Repository
public interface InitiativeEntryRepository extends JpaRepository<InitiativeEntry, Long> {
}

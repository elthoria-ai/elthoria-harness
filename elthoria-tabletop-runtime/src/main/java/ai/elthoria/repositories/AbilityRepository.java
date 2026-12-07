package ai.elthoria.repositories;

import ai.elthoria.models.Ability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AbilityRepository extends JpaRepository<Ability, Long> {
    void deleteAllByStatBlockId(long id);

}
package ai.elthoria.repositories;

import ai.elthoria.models.HitDice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface HitDiceRepository extends JpaRepository<HitDice, Long> {
    void deleteAllByStatBlockId(long id);

}

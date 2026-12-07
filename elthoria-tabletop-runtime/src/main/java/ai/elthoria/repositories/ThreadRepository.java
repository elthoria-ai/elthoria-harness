package ai.elthoria.repositories;


import ai.elthoria.models.Thread;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ThreadRepository extends JpaRepository<Thread, Long> {
    List<Thread> findByStatus(String status);
    List<Thread> findByGameId(Long gameId);
}

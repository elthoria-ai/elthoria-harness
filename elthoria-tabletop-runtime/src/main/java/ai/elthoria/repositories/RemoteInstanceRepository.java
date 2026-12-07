package ai.elthoria.repositories;

import ai.elthoria.models.RemoteInstance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RemoteInstanceRepository extends JpaRepository<RemoteInstance, Long> {
    List<RemoteInstance> findByActiveTrue();
    RemoteInstance findByBaseUrl(String baseUrl);
}

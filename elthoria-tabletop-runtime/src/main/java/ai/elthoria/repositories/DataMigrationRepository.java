package ai.elthoria.repositories;

import ai.elthoria.models.DataMigration;
import ai.elthoria.models.RemoteInstance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DataMigrationRepository extends JpaRepository<DataMigration, Long> {
    List<DataMigration> findByRemoteInstanceOrderByStartedAtDesc(RemoteInstance remoteInstance);
    List<DataMigration> findByStatusOrderByStartedAtDesc(DataMigration.MigrationStatus status);
    List<DataMigration> findTop10ByOrderByStartedAtDesc();
}

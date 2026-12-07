package ai.elthoria.repositories.content;

import ai.elthoria.models.content.PlayableImportReceipt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface PlayableImportReceiptRepository extends JpaRepository<PlayableImportReceipt, String> {
    Optional<PlayableImportReceipt> findByIdempotencyKey(String idempotencyKey);
}

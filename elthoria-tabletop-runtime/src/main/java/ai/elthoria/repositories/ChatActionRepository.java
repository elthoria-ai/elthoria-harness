package ai.elthoria.repositories;

import ai.elthoria.models.ChatAction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatActionRepository extends JpaRepository<ChatAction, Long> {

    List<ChatAction> findByMessageId(Long messageId);

    List<ChatAction> findByMessageIdAndStatus(Long messageId, ChatAction.ActionStatus status);

    List<ChatAction> findByStatus(ChatAction.ActionStatus status);

    @Query("SELECT a FROM ChatAction a WHERE a.message.session.id = :sessionId ORDER BY a.message.timestamp ASC, a.orderIndex ASC")
    List<ChatAction> findBySessionId(@Param("sessionId") Long sessionId);

    @Query("SELECT a FROM ChatAction a WHERE a.message.session.id = :sessionId AND a.status = :status")
    List<ChatAction> findBySessionIdAndStatus(@Param("sessionId") Long sessionId, @Param("status") ChatAction.ActionStatus status);

    @Query("SELECT a FROM ChatAction a WHERE a.status = 'PENDING' AND a.requiresApproval = true")
    List<ChatAction> findPendingApprovals();

    long countByMessageIdAndStatus(Long messageId, ChatAction.ActionStatus status);
}

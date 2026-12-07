package ai.elthoria.repositories;

import ai.elthoria.models.ChatMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findBySessionIdOrderByTimestampAsc(Long sessionId);

    List<ChatMessage> findBySessionIdAndRole(Long sessionId, ChatMessage.MessageRole role);

    @Query("SELECT m FROM ChatMessage m WHERE m.session.id = :sessionId ORDER BY m.timestamp DESC")
    List<ChatMessage> findRecentBySession(@Param("sessionId") Long sessionId);

    @Query("SELECT m FROM ChatMessage m WHERE m.session.id = :sessionId ORDER BY m.timestamp DESC")
    List<ChatMessage> findLastNMessages(@Param("sessionId") Long sessionId, Pageable pageable);

    /**
     * Paginated query for messages in a session.
     * Use with PageRequest.of(page, size, Sort.by("timestamp").descending())
     * to get newest messages first for efficient pagination.
     */
    Page<ChatMessage> findBySessionId(Long sessionId, Pageable pageable);

    long countBySessionId(Long sessionId);

    @Query("SELECT SUM(m.tokenCount) FROM ChatMessage m WHERE m.session.id = :sessionId")
    Integer sumTokensBySession(@Param("sessionId") Long sessionId);

    void deleteBySessionId(Long sessionId);
}

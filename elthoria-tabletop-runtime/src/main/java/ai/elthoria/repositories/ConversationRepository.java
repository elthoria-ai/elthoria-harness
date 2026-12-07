package ai.elthoria.repositories;

import ai.elthoria.models.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, Long> {
    @Query("SELECT DISTINCT c FROM Conversation c " +
           "LEFT JOIN FETCH c.participants " +
           "LEFT JOIN FETCH c.npcParticipants " +
           "LEFT JOIN FETCH c.messages m " + 
           "WHERE c.scene.id = :sceneId")
    List<Conversation> findBySceneId(@Param("sceneId") Long sceneId);

    @Query("SELECT DISTINCT c FROM Conversation c " +
           "LEFT JOIN FETCH c.participants " +
           "LEFT JOIN FETCH c.npcParticipants " +
           "LEFT JOIN FETCH c.messages m " +
           "WHERE c.scene.act.id = :actId")
    List<Conversation> findByActId(@Param("actId") Long actId);
}
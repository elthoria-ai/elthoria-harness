package ai.elthoria.repositories;

import ai.elthoria.models.GameStatus;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.StealthMiniGame;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StealthMiniGameRepository extends JpaRepository<StealthMiniGame, Long> {
    List<StealthMiniGame> findByCharacter(RPGCharacter character);
    List<StealthMiniGame> findByCharacterAndStatus(RPGCharacter character, GameStatus status);
    Optional<StealthMiniGame> findTopByCharacterOrderByCreatedAtDesc(RPGCharacter character);
    List<StealthMiniGame> findByStatus(GameStatus status);
}

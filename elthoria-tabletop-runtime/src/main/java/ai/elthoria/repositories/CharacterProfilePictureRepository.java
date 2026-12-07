package ai.elthoria.repositories;

import ai.elthoria.models.CharacterProfilePicture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CharacterProfilePictureRepository extends JpaRepository<CharacterProfilePicture, Long> {

    Optional<CharacterProfilePicture> findByCharacterId(Long characterId);

    void deleteByCharacterId(Long characterId);
}

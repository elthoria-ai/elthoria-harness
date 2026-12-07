package ai.elthoria.repositories;

import ai.elthoria.models.DefaultSetting;
import ai.elthoria.models.OverrideType;
import ai.elthoria.models.RPGCharacter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DefaultSettingsRepository extends JpaRepository<DefaultSetting, Long> {
    Optional<DefaultSetting> findByOverrideType(OverrideType overrideType);

    void deleteAllByCharacterId(Long characterId);

    List<DefaultSetting> findByCharacterId(Long characterId);

    List<DefaultSetting> findByCharacter(RPGCharacter rpgCharacter);
}


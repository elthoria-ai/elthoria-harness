package ai.elthoria.repositories;

import ai.elthoria.worldsim.entity.GeneratedMediaAsset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GeneratedMediaAssetRepository extends JpaRepository<GeneratedMediaAsset, Long> {

    Optional<GeneratedMediaAsset> findByAssetId(String assetId);

    List<GeneratedMediaAsset> findAllByOrderByUpdatedAtDesc();

    List<GeneratedMediaAsset> findBySceneIdOrderByUpdatedAtDesc(String sceneId);

    List<GeneratedMediaAsset> findBySceneIdAndCueIdOrderByUpdatedAtDesc(String sceneId, String cueId);
}

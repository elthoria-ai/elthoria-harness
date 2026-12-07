package ai.elthoria.repositories;

import ai.elthoria.models.ContentAsset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ContentAssetRepository extends JpaRepository<ContentAsset, Long> {

    List<ContentAsset> findByType(ContentAsset.AssetType type);

    List<ContentAsset> findByTypeOrderByModifiedDateDesc(ContentAsset.AssetType type);

    List<ContentAsset> findByNameContainingIgnoreCase(String name);

    @Query("SELECT c FROM ContentAsset c WHERE c.type = :type AND (LOWER(c.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR LOWER(c.tags) LIKE LOWER(CONCAT('%', :searchTerm, '%')))")
    List<ContentAsset> searchByTypeAndTerm(@Param("type") ContentAsset.AssetType type, @Param("searchTerm") String searchTerm);

    @Query("SELECT c FROM ContentAsset c ORDER BY c.modifiedDate DESC")
    List<ContentAsset> findAllOrderByModifiedDateDesc();
}

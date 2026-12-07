package ai.elthoria.repositories;

import ai.elthoria.models.HexLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.List;

public interface HexLocationRepository extends JpaRepository<HexLocation, Long> {
    Optional<HexLocation> findByXAndY(int x, int y);
    Optional<HexLocation> findByHexId(String hexId);
    void deleteByHexId(String hexId);

    @Query(
        "SELECT h FROM HexLocation h WHERE " +
        "LOWER(h.name) LIKE LOWER(CONCAT('%', :term, '%')) OR " +
        "LOWER(h.description) LIKE LOWER(CONCAT('%', :term, '%'))"
    )
    List<HexLocation> searchByNameOrDescription(@Param("term") String term);

    List<HexLocation> findByTerrainType(String terrainType);

    List<HexLocation> findByExploredTrue();

    List<HexLocation> findByExploredFalse();

    List<HexLocation> findByAct_Id(Long actId);
}

package ai.elthoria.repositories;

import ai.elthoria.models.ClassFeature;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClassFeatureRepository extends JpaRepository<ClassFeature, Long> {

    @Query(value = "SELECT cf FROM ClassFeature cf LEFT JOIN FETCH cf.rpgClass WHERE LOWER(cf.name) LIKE LOWER(CONCAT('%', :search, '%'))",
           countQuery = "SELECT COUNT(cf) FROM ClassFeature cf WHERE LOWER(cf.name) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<ClassFeature> findByNameContainingIgnoreCase(@Param("search") String search, Pageable pageable);

    @Query(value = "SELECT cf FROM ClassFeature cf LEFT JOIN FETCH cf.rpgClass",
           countQuery = "SELECT COUNT(cf) FROM ClassFeature cf")
    Page<ClassFeature> findAllWithClassesPaged(Pageable pageable);
    @Query("SELECT cf FROM ClassFeature cf LEFT JOIN FETCH cf.rpgClass")
    List<ClassFeature> findAllWithClasses();
    List<ClassFeature> findByRpgClassId(Long classId);
    List<ClassFeature> findByRpgClassIdAndLevel(Long classId, int level);

    /**
     * Find first class feature by name (handles duplicates)
     */
    Optional<ClassFeature> findFirstByName(String name);

    /**
     * Check if class feature with name exists
     */
    boolean existsByName(String name);

    /**
     * @deprecated Use findFirstByName to handle duplicates safely
     */
    @Deprecated
    Optional<ClassFeature> findByName(String name);
}
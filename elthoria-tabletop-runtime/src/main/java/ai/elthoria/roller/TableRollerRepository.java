package ai.elthoria.roller;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TableRollerRepository extends JpaRepository<TableRoller, Long> {
    Optional<TableRoller> findByName(String name);
    boolean existsByName(String name);

    /**
     * Fail closed after missing/partial H2 schema upgrades, including a generated key with the wrong expression.
     * H2 renders canonical SQL (uppercase keywords and quoted identifiers) in GENERATION_EXPRESSION; compare
     * that exact expression without normalizing the case or whitespace of its namespace-defining string literal.
     * There is no application-lock substitute for this DB invariant.
     */
    String MANAGED_CATALOG_RESERVATION_QUERY = """
            SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS tc
            JOIN INFORMATION_SCHEMA.KEY_COLUMN_USAGE k
              ON k.CONSTRAINT_CATALOG = tc.CONSTRAINT_CATALOG
             AND k.CONSTRAINT_SCHEMA = tc.CONSTRAINT_SCHEMA AND k.CONSTRAINT_NAME = tc.CONSTRAINT_NAME
            JOIN INFORMATION_SCHEMA.COLUMNS c
              ON c.TABLE_CATALOG = k.TABLE_CATALOG AND c.TABLE_SCHEMA = k.TABLE_SCHEMA
             AND c.TABLE_NAME = k.TABLE_NAME AND c.COLUMN_NAME = k.COLUMN_NAME
            WHERE tc.TABLE_SCHEMA = SCHEMA() AND tc.TABLE_NAME = 'TABLE_ROLLERS'
              AND tc.CONSTRAINT_TYPE = 'UNIQUE' AND tc.CONSTRAINT_NAME = 'UK_TABLE_ROLLERS_MANAGED_CATALOG_NAME'
              AND k.COLUMN_NAME = 'MANAGED_CATALOG_NAME' AND c.IS_GENERATED = 'ALWAYS'
              AND c.GENERATION_EXPRESSION = 'CASE WHEN REGEXP_LIKE("NAME", '' \\[Pathfinder 1e; [0-9a-f]{64}\\]$'') THEN "NAME" ELSE NULL END'
              AND (SELECT COUNT(*) FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE all_keys
                   WHERE all_keys.CONSTRAINT_CATALOG = tc.CONSTRAINT_CATALOG
                     AND all_keys.CONSTRAINT_SCHEMA = tc.CONSTRAINT_SCHEMA
                     AND all_keys.CONSTRAINT_NAME = tc.CONSTRAINT_NAME) = 1
            """;
    @Query(value = MANAGED_CATALOG_RESERVATION_QUERY, nativeQuery = true)
    long countManagedCatalogReservations();

    @Query("SELECT DISTINCT t FROM TableRoller t JOIN t.tags tag WHERE tag = :tag")
    List<TableRoller> findByTag(@Param("tag") String tag);

    @Query("SELECT DISTINCT t FROM TableRoller t JOIN t.tags tag WHERE tag IN :tags")
    List<TableRoller> findByTagIn(@Param("tags") List<String> tags);

    @Query("SELECT DISTINCT tag FROM TableRoller t JOIN t.tags tag ORDER BY tag")
    List<String> findAllTags();
}

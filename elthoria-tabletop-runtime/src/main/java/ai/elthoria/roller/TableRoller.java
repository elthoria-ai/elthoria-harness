package ai.elthoria.roller;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "table_rollers")
public class TableRoller {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    private String name;

    /**
     * H2 computes this reservation for EVERY writer, including REST, builders, renames and SQL.
     * Only the exact playable pilot namespace is unique; historical arbitrary names stay nullable
     * here and may still repeat. Do not replace this with an application callback or caller flag.
     * The inline UNIQUE binds schema creation/backfill to this namespace only. Duplicate historical
     * reserved names require human review, never automatic deletion/renaming. Hibernate's schema
     * update is best-effort: the importer also verifies the installed generated-column/unique
     * constraint before any create, so a failed/partial upgrade cannot weaken concurrency safety.
     */
    @Column(name = "managed_catalog_name", insertable = false, updatable = false,
            columnDefinition = "varchar(255) generated always as (case when regexp_like(name, ' \\[Pathfinder 1e; [0-9a-f]{64}\\]$') then name else null end) constraint uk_table_rollers_managed_catalog_name unique")
    @JsonIgnore
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private String managedCatalogName;

    private String description;

    @ElementCollection
    @CollectionTable(name = "table_roller_tags", joinColumns = @JoinColumn(name = "table_roller_id"))
    @Column(name = "tag")
    @Builder.Default
    private Set<String> tags = new HashSet<>();

    @OneToMany(mappedBy = "tableRoller", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<TableRollerEntry> entries = new ArrayList<>();
}

package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Tracks data migration operations from remote instances.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "data_migrations")
public class DataMigration {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "remote_instance_id")
    private RemoteInstance remoteInstance;

    @Column(nullable = false)
    private String remoteInstanceUrl;

    @Builder.Default
    @Column(nullable = false)
    private LocalDateTime startedAt = LocalDateTime.now();

    private LocalDateTime completedAt;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false)
    private MigrationStatus status = MigrationStatus.IN_PROGRESS;

    // What was migrated
    private boolean migratedFeats;
    private boolean migratedSpells;
    private boolean migratedClasses;
    private boolean migratedRaces;
    private boolean migratedItems;
    private boolean migratedCharacters;
    private boolean migratedCampaigns;
    private boolean migratedClassFeatures;
    private boolean migratedBuffs;
    private boolean migratedResourcePools;

    // Statistics
    private int featsAdded;
    private int featsUpdated;
    private int featsSkipped;

    private int spellsAdded;
    private int spellsUpdated;
    private int spellsSkipped;

    private int classesAdded;
    private int classesUpdated;
    private int classesSkipped;

    private int racesAdded;
    private int racesUpdated;
    private int racesSkipped;

    private int itemsAdded;
    private int itemsUpdated;
    private int itemsSkipped;

    private int charactersAdded;
    private int charactersUpdated;
    private int charactersSkipped;

    private int campaignsAdded;
    private int campaignsUpdated;
    private int campaignsSkipped;

    private int classFeaturesAdded;
    private int classFeaturesUpdated;
    private int classFeaturesSkipped;

    private int buffsAdded;
    private int buffsUpdated;
    private int buffsSkipped;

    @Builder.Default
    private int resourcePoolsAdded = 0;
    @Builder.Default
    private int resourcePoolsUpdated = 0;
    @Builder.Default
    private int resourcePoolsSkipped = 0;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    @Column(columnDefinition = "TEXT")
    private String notes;

    public enum MigrationStatus {
        IN_PROGRESS,
        COMPLETED,
        FAILED,
        PARTIAL
    }

    public int getTotalAdded() {
        return featsAdded + spellsAdded + classesAdded + racesAdded +
               itemsAdded + charactersAdded + campaignsAdded +
               classFeaturesAdded + buffsAdded + resourcePoolsAdded;
    }

    public int getTotalUpdated() {
        return featsUpdated + spellsUpdated + classesUpdated + racesUpdated +
               itemsUpdated + charactersUpdated + campaignsUpdated +
               classFeaturesUpdated + buffsUpdated + resourcePoolsUpdated;
    }

    public int getTotalSkipped() {
        return featsSkipped + spellsSkipped + classesSkipped + racesSkipped +
               itemsSkipped + charactersSkipped + campaignsSkipped +
               classFeaturesSkipped + buffsSkipped + resourcePoolsSkipped;
    }
}

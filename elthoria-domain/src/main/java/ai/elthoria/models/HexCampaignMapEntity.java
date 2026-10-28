package ai.elthoria.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * JPA entity for persisting hex campaign maps.
 * Stores the full HexCampaignMap JSON as a CLOB, with extracted metadata for list/search.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "hex_campaign_map")
public class HexCampaignMapEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Optimistic protection applies to legacy repository saves as well as board commands. */
    @Version
    @Column(name = "board_version", nullable = false, columnDefinition = "BIGINT DEFAULT 0")
    private long boardVersion;

    /** Bounded command-id/request-hash receipts; never part of mapData or public snapshots. */
    @Lob
    @JsonIgnore
    @Column(name = "board_command_receipts", columnDefinition = "TEXT")
    private String boardCommandReceipts;

    @Column(nullable = false)
    private String title;

    @Column
    private String campaign;

    @Lob
    @Column(name = "map_data", columnDefinition = "TEXT")
    private String mapData;

    @Column
    private Integer width;

    @Column
    private Integer height;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    @JsonIgnore
    private Game game;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (updatedAt == null) updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

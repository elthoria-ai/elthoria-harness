package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "saved_grids")
public class SavedGrid {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    @Column(nullable = false, unique = true)
    private String gridId;

    @Column(nullable = false)
    private String name;
    
    @Column(nullable = true)
    private String description;
    
    @Column(nullable = true)
    private String campaign;
    
    @Column(nullable = false, name = "grid_type")
    private String gridType;
    
    @Column(nullable = false)
    private int width;
    
    @Column(nullable = false)
    private int height;
    
    @Column(nullable = false)
    private Long seed;
    
    @Column(nullable = false)
    private String algorithm;
    
    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    private String gridData;
    
    @Lob
    @Column(columnDefinition = "TEXT")
    private String ttrpgMapContent;
    
    @Lob
    @Column(columnDefinition = "TEXT")
    private String discoveryState;
    
    @Lob
    @Column(columnDefinition = "TEXT")
    private String parameters;
    
    @Column(columnDefinition = "TEXT")
    private String tags;
    
    @Column(nullable = false, name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
    
    @Column(name = "updated_at")
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();
    
    @Version
    @Column(name = "board_version", nullable = false, columnDefinition = "BIGINT DEFAULT 0")
    private long boardVersion;

    @Column(name = "tactical_managed", nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE")
    private boolean tacticalManaged;

    /** Bounded durable idempotency receipts, deliberately outside canonical gridData. */
    @com.fasterxml.jackson.annotation.JsonIgnore
    @Lob
    @Column(name = "board_command_receipts", columnDefinition = "TEXT")
    private String boardCommandReceipts;

    /** Includes raw legacy state as well as the ORM version, so legacy writes invalidate tokens. */
    public String getBoardRevision() {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            String[] fields = {String.valueOf(id), gridId, String.valueOf(game == null ? null : game.getId()),
                    String.valueOf(boardVersion), String.valueOf(tacticalManaged), gridData, discoveryState,
                    ttrpgMapContent, parameters, name, description, campaign, tags, gridType,
                    String.valueOf(width), String.valueOf(height), String.valueOf(seed), algorithm};
            for (String field : fields) {
                digest.update((byte) (field == null ? 0 : 1));
                byte[] bytes = (field == null ? "" : field).getBytes(java.nio.charset.StandardCharsets.UTF_8);
                digest.update(java.nio.ByteBuffer.allocate(4).putInt(bytes.length).array());
                digest.update(bytes);
            }
            return "tb1-" + java.util.HexFormat.of().formatHex(digest.digest());
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}

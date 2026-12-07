package ai.elthoria.worldsim.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Lob;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;
import java.time.LocalDateTime;

/**
 * Durable reference to media returned by an installed provider.
 *
 * <p>The binary remains owned by the provider URI. Elthoria stores the stable
 * scene/cue association and catalog metadata so every client can reuse the result.</p>
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "generated_media_asset", uniqueConstraints = {
        @UniqueConstraint(name = "uk_generated_media_asset_id", columnNames = "asset_id")
})
public class GeneratedMediaAsset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "asset_id", nullable = false, length = 255)
    private String assetId;

    @Column(name = "scene_id", length = 255)
    private String sceneId;

    @Column(name = "cue_id", length = 255)
    private String cueId;

    @Column(name = "provider_id", length = 128)
    private String providerId;

    @Column(nullable = false, length = 64)
    private String kind;

    @Column(nullable = false, length = 512)
    private String name;

    @Column(length = 2000)
    private String uri;

    @Column(name = "thumbnail_uri", length = 2000)
    private String thumbnailUri;

    @Column(name = "content_type", length = 128)
    private String contentType;

    private Integer width;

    private Integer height;

    @Column(length = 128)
    private String source;

    @Column(length = 64)
    private String status;

    @Column(length = 1000)
    private String tags;

    @Lob
    @Column(name = "metadata_json", columnDefinition = "CLOB")
    private String metadataJson;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}

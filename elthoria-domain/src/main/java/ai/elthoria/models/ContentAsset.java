package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Represents a content asset in the library (profile pictures, maps, etc.)
 */
@Entity
@Table(name = "content_assets")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContentAsset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AssetType type;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "content_type")
    private String contentType;

    @Lob
    @Column(nullable = false, columnDefinition = "CLOB")
    private String data; // Base64 encoded image data

    @Lob
    @Column(columnDefinition = "CLOB")
    private String thumbnail; // Base64 encoded thumbnail (smaller version)

    @Column(name = "width")
    private Integer width;

    @Column(name = "height")
    private Integer height;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "created_date")
    private LocalDateTime createdDate;

    @Column(name = "modified_date")
    private LocalDateTime modifiedDate;

    @Column(length = 1000)
    private String description;

    @Column(length = 500)
    private String tags; // Comma-separated tags for searching

    public enum AssetType {
        PROFILE_PICTURE,
        MAP,
        ICON,
        TOKEN,
        OTHER
    }

    @PrePersist
    protected void onCreate() {
        createdDate = LocalDateTime.now();
        modifiedDate = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        modifiedDate = LocalDateTime.now();
    }
}

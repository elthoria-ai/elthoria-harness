package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "kompile_config")
public class KompileConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "server_url", nullable = false)
    @Builder.Default
    private String serverUrl = "http://localhost:8080";

    @Column(nullable = false)
    @Builder.Default
    private boolean enabled = false;

    @Column(name = "rag_enabled", nullable = false)
    @Builder.Default
    private boolean ragEnabled = true;

    @Column(name = "rag_max_results", nullable = false)
    @Builder.Default
    private int ragMaxResults = 5;

    @Column(name = "rag_auto_inject", nullable = false)
    @Builder.Default
    private boolean ragAutoInject = false;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

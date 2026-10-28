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

/** Durable game artifact emitted by the world simulation. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "world_sim_artifact", uniqueConstraints = {
        @UniqueConstraint(name = "uk_world_sim_artifact_key", columnNames = {"simulation_id", "artifact_key"})
})
public class WorldSimArtifact {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "game_id", nullable = false)
    private Long gameId;

    @Column(name = "simulation_id", nullable = false)
    private Long simulationId;

    @Column
    private Integer week;

    @Column(nullable = false, length = 64)
    private String kind;

    @Column(name = "artifact_key", nullable = false, length = 160)
    private String artifactKey;

    @Column(nullable = false)
    private String name;

    @Column(name = "content_type", nullable = false)
    private String contentType;

    @Lob
    @Column(name = "payload_json", columnDefinition = "CLOB")
    private String payloadJson;

    @Lob
    @Column(name = "payload_bytes")
    private byte[] payloadBytes;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}

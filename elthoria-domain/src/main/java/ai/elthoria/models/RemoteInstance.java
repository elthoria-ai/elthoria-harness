package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Represents a remote Campaign Builder instance that can be connected to for data migration.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "remote_instances")
public class RemoteInstance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String baseUrl; // e.g., "http://localhost:8080"

    private String description;

    @Builder.Default
    @Column(nullable = false)
    private boolean active = true;

    @Builder.Default
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime lastConnectedAt;

    private String lastConnectionStatus; // SUCCESS, FAILED, TIMEOUT

    // Optional authentication
    private String apiKey;
    private String username;
    private String password;

    // Connection settings
    @Builder.Default
    private int connectionTimeoutMs = 30000; // 30 seconds default

    @Builder.Default
    private int readTimeoutMs = 60000; // 60 seconds default

    public String getFullUrl(String endpoint) {
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String path = endpoint.startsWith("/") ? endpoint : "/" + endpoint;
        return base + path;
    }
}

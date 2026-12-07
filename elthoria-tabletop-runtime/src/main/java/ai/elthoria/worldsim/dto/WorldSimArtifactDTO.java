package ai.elthoria.worldsim.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** API projection for persisted world-sim artifacts. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorldSimArtifactDTO {

    private Long id;

    private Long gameId;

    private Long simulationId;

    private Integer week;

    private String kind;

    private String artifactKey;

    private String name;

    private String contentType;

    private boolean hasJsonPayload;

    private boolean hasBinaryPayload;

    private int binarySize;

    /**
     * Optional base64-encoded payload bytes.
     */
    private String binaryPayloadBase64;

    private Object payload;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}

package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.time.LocalDateTime;

/**
 * One pending narration-grounding alert per chat session, consumed into the next
 * turn's context. Persisted so an unaddressed contradiction survives a restart.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "grounding_alerts")
public class GroundingAlert {

    /** Chat session id — one pending alert per session. */
    @Id
    private Long sessionId;

    @Column(length = 4000)
    private String alertText;

    private LocalDateTime createdAt;
}

package ai.elthoria.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "plot_elements")
public class PlotElement {

    public enum PlotElementType {
        STORY_ARC, PLOT_HOOK, ENCOUNTER, NPC_ARC, LOCATION, REVELATION,
        FACTION_EVENT, CHARACTER_MOMENT, QUEST, COMPLICATION, RESOLUTION, CUSTOM
    }

    @Id
    @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "game_id")
    private Long gameId;

    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "element_type")
    private PlotElementType type;

    @Builder.Default
    private String status = "proposed";

    @Column(name = "act_number")
    private Integer actNumber;

    @Column(name = "scene_number")
    private Integer sceneNumber;

    @Column(name = "raw_proposal_json", columnDefinition = "TEXT")
    private String rawProposalJson;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "parent_element_id")
    private Long parentElementId;

    private Integer priority;

    @Column(columnDefinition = "TEXT")
    private String hooks;

    @Column(columnDefinition = "TEXT")
    private String consequences;

    @Column(name = "estimated_sessions")
    private Integer estimatedSessions;

    @Column(columnDefinition = "TEXT")
    private String tags;

    @Column(name = "session_id")
    private String sessionId;

    @Column(name = "message_id")
    private String messageId;
}

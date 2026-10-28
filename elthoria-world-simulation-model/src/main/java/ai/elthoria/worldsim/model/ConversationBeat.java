package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** A short overheard/reported NPC conversation beat rendered for the GM. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ConversationBeat {

    private String id;

    private String speakerId;

    private String speakerName;

    private String listenerId;

    private String listenerName;

    /** worried | gossipy | defiant | scheming | mournful | hopeful | fearful | proud */
    @Builder.Default
    private String tone = "gossipy";

    /** rumor | debt | war | succession | scandal | trade | temple | quest | safety */
    @Builder.Default
    private String topic = "rumor";

    private String line;

    private String subtext;

    private String sourceIncidentId;

    private String sourcePressureId;

    @Builder.Default
    private double emotionalHeat = 0.3;

    @Builder.Default
    private double urgency = 0.3;

    @Builder.Default
    private double visibility = 0.5;

    @Builder.Default
    private List<String> tags = new ArrayList<>();

    @Builder.Default
    private int week = 0;
}

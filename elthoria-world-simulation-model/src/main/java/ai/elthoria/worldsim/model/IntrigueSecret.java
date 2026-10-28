package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A guarded secret with per-agent knowledge tracking. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class IntrigueSecret {

    private String id;

    private String title;

    private String truth;

    /** Agent/faction ids who hold the secret. */
    @Builder.Default
    private List<String> holderIds = new ArrayList<>();

    /** Agent/faction ids the secret is about. */
    @Builder.Default
    private List<String> subjectIds = new ArrayList<>();

    @Builder.Default
    private double secrecy = 0.7;

    @Builder.Default
    private double leakiness = 0.15;

    @Builder.Default
    private double stakes = 0.5;

    @Builder.Default
    private List<String> tags = new ArrayList<>();

    /** agentId -> that agent's knowledge of this secret. */
    @Builder.Default
    private Map<String, SecretKnowledge> knownBy = new LinkedHashMap<>();
}

package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** Abstract lore object such as an artifact or deity that the sim can reference deterministically. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SimLoreObject {

    private String id;

    private String name;

    /** Artifact | Deity | Culture | Object. */
    private String ontologyType;

    /** Optional sim entity id that owns, guards, worships, or otherwise anchors this object. */
    private String holderId;

    @Builder.Default
    private List<String> claimantIds = new ArrayList<>();

    private String sourceKey;
}

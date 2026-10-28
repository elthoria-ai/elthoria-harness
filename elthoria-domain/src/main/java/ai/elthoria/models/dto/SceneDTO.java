package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.Scene;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SceneDTO {
    private Long id;
    private String name;
    private String description;
    private int orderInAct;
    private Long actId;
    
    @Builder.Default
    private List<ConversationDTO> conversations = new ArrayList<>();
    
    @Builder.Default
    private List<NPCEncounterDTO> npcEncounters = new ArrayList<>();
    
    @Builder.Default
    private List<HexLocationDTO> locations = new ArrayList<>();

    public Scene mapToEntity(boolean includeIds) {
        return Scene.builder()
                .id(includeIds ? id : 0)
                .name(name)
                .description(description)
                .orderInAct(orderInAct)
                .conversations(conversations.stream()
                        .map(input -> input.mapToEntity())
                        .collect(Collectors.toList()))
                .npcEncounters(npcEncounters.stream()
                        .map(input -> input.mapToEntity())
                        .collect(Collectors.toList()))
                .locations(locations.stream()
                        .map(HexLocationDTO::toEntity)
                        .collect(Collectors.toList()))
                .build();
    }
    public Scene mapToEntity() {
      return mapToEntity(false);
    }
}

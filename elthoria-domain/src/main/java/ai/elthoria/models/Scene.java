package ai.elthoria.models;

import ai.elthoria.models.dto.SceneDTO;
import ai.elthoria.models.npc.NPCEncounter;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Scene {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String name;
    private String description;
    private int orderInAct;
    
    @ManyToOne
    @JoinColumn(name = "act_id", nullable = true)
    private Act act;
    
    @OneToMany(cascade = CascadeType.ALL)
    @Builder.Default
    private List<Conversation> conversations = new ArrayList<>();
    
    @OneToMany(cascade = CascadeType.ALL)
    @Builder.Default
    private List<NPCEncounter> npcEncounters = new ArrayList<>();
    
    @OneToMany(cascade = CascadeType.ALL)
    @Builder.Default
    private List<HexLocation> locations = new ArrayList<>();

    public SceneDTO mapToDTO(boolean includeIds) {
        return SceneDTO.builder()
                .id(includeIds ? this.id : 0)
                .name(this.name)
                .description(this.description)
                .orderInAct(this.orderInAct)
                .build();
    }

    public SceneDTO mapToDTO() {
        return mapToDTO(true);
    }

}

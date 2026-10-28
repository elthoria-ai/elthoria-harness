package ai.elthoria.models;

import ai.elthoria.models.dto.ActDTO;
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
public class Act {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    private String name;
    private String description;
    private int orderInCampaign;

    @OneToMany(mappedBy = "act", cascade = CascadeType.ALL)
    @Builder.Default
    private List<Scene> scenes = new ArrayList<>();

    @JoinColumn(name = "map_id")
    @OneToOne(cascade = CascadeType.ALL)
    private HexMap map;

    public ActDTO mapToDTO(boolean includeIds) {
        return ActDTO.builder()
                .id(includeIds ? this.id : 0)
                .name(this.name)
                .map(this.map != null ? this.map.mapToDTO(includeIds) : null)
                .description(this.description)
                .orderInCampaign(this.orderInCampaign)
                .build();
    }

    public ActDTO mapToDTO() {
        return mapToDTO(true);
    }


}

package ai.elthoria.models;

import ai.elthoria.models.dto.HexMapDTO;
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
public class HexMap {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String description;

    @OneToMany(cascade = CascadeType.ALL)
    @Builder.Default
    private List<HexLocation> hexLocations = new ArrayList<>();

    @OneToOne(mappedBy = "map", cascade = CascadeType.ALL)
    @JoinColumn(name = "act_id", nullable = true, insertable = false, updatable = false)
    private Act act;


    public HexMapDTO mapToDTO() {
        return mapToDTO(true);
    }
    public HexMapDTO mapToDTO(boolean includeIds) {
        return HexMapDTO.builder()
                .id(this.id)
                .name(this.name)
                .description(this.description)
                .hexLocations(this.hexLocations.stream()
                        .map(input -> input.mapToDTO(includeIds))
                        .collect(ArrayList::new, ArrayList::add, ArrayList::addAll))
                .build();
    }
}

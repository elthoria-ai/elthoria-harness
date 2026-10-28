package ai.elthoria.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "region")
public class Region {
    @Id
    @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    @JsonIgnore
    private Game game;

    @Column(name = "game_id", insertable = false, updatable = false)
    private Long gameId;

    private String name;

    @Column(length = 4000)
    private String description;

    private String terrainType;
    private String climate;
    private Integer dangerLevel;
    private String ruler;
    private Long parentRegionId;
    private String status;
    private Long controllingFactionId;
    private String population;

    @Column(columnDefinition = "CLOB")
    private String notableFeatures;

    @ElementCollection
    @CollectionTable(name = "region_hexes", joinColumns = @JoinColumn(name = "region_id"))
    @Column(name = "hex_coordinate")
    @Builder.Default
    private List<String> hexes = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "region_special_rules", joinColumns = @JoinColumn(name = "region_id"))
    @Column(name = "special_rule")
    @Builder.Default
    private List<String> specialRules = new ArrayList<>();
}

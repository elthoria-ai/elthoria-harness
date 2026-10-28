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
@Table(name = "point_of_interest")
public class PointOfInterest {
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

    private String poiType;
    private String coordinate;
    private Long regionId;
    private Integer dangerRating;
    private Integer discoveryDc;
    private String status;
    private Long linkedGridId;

    @Column(columnDefinition = "CLOB")
    private String lootTable;

    @ElementCollection
    @CollectionTable(name = "poi_inhabitants", joinColumns = @JoinColumn(name = "poi_id"))
    @Column(name = "inhabitant")
    @Builder.Default
    private List<String> inhabitants = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "poi_notable_features", joinColumns = @JoinColumn(name = "poi_id"))
    @Column(name = "feature")
    @Builder.Default
    private List<String> notableFeatures = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "poi_quest_hooks", joinColumns = @JoinColumn(name = "poi_id"))
    @Column(name = "quest_hook")
    @Builder.Default
    private List<String> questHooks = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "poi_secrets", joinColumns = @JoinColumn(name = "poi_id"))
    @Column(name = "secret")
    @Builder.Default
    private List<String> secrets = new ArrayList<>();
}

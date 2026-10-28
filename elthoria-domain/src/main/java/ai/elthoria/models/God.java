package ai.elthoria.models;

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
public class God {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    private String name;
    private String description;
    private String alignment;
    @ElementCollection
    @Builder.Default
    private List<String> domains = new ArrayList<>();
    private String symbol;
    @ElementCollection
    @Builder.Default
    private List<String> favoredWeapons = new ArrayList<>();
    @ElementCollection
    @Builder.Default
    private List<String> favoredRaces = new ArrayList<>();
    @ElementCollection
    @Builder.Default
    private List<String> holyDays = new ArrayList<>();
    @ElementCollection
    @Builder.Default
    private List<String> commandments = new ArrayList<>();
    @OneToMany()
    @Builder.Default
    private List<RPGCharacter> followers = new ArrayList<>();
}

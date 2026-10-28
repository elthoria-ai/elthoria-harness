package ai.elthoria.models;

import ai.elthoria.models.dto.MagicSystemDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class MagicSystem {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    private String name;
    private String description;
    private String rules;
    
    @OneToMany()
    @Builder.Default
    private List<Spell> spells = new ArrayList<>();
    
    @OneToMany()
    @Builder.Default
    private List<RPGCharacter> practitioners = new ArrayList<>();

    public MagicSystemDTO mapToDTO() {
        return mapToDTO(false);
    }

    public MagicSystemDTO mapToDTO(boolean includeIds) {
        MagicSystemDTO.MagicSystemDTOBuilder builder = MagicSystemDTO.builder()
                .name(this.name)
                .description(this.description)
                .rules(this.rules)
                .spells(this.spells != null ?
                        this.spells.stream()
                                .map(spell -> spell.mapToDTO(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>())
                .practitioners(this.practitioners != null ?
                        this.practitioners.stream()
                                .map(practitioner -> practitioner.mapToDTO(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>());

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}

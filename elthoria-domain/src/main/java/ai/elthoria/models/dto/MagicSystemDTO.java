package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.MagicSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MagicSystemDTO {
    private long id;
    private String name;
    private String description;
    private String rules;
    
    @Builder.Default
    private List<SpellDTO> spells = new ArrayList<>();
    
    @Builder.Default
    private List<RPGCharacterDTO> practitioners = new ArrayList<>();

    public  MagicSystem mapToEntity(boolean includeIds) {
        return MagicSystem.builder()
                .id(includeIds ? getId() : 0)
                .name(getName())
                .description(getDescription())
                .rules(getRules())
                .spells(getSpells().stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toList()))
                .practitioners(getPractitioners().stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toList()))
                .build();
    }


    public MagicSystem mapToEntity() {
        return mapToEntity(true);
    }

}

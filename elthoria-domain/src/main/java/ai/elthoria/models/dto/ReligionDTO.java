package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.Religion;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ReligionDTO {
    private long id;
    private String name;
    private String description;
    
    @Builder.Default
    private List<String> beliefs = new ArrayList<>();
    
    @Builder.Default
    private List<RPGCharacterDTO> followers = new ArrayList<>();

    public  Religion mapToEntity(boolean includeIds) {
        return Religion.builder()
                .id(includeIds ? getId() : 0)
                .name(getName())
                .description(getDescription())
                .beliefs(getBeliefs())
                .followers(getFollowers().stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toList()))
                .build();
    }

    public Religion mapToEntity() {
        return mapToEntity(true);
    }
}

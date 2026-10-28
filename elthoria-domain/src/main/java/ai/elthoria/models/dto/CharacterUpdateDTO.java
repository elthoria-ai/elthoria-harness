package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.Alignment;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CharacterUpdateDTO {
    private String name;
    private String description;
    private Alignment alignment;
}
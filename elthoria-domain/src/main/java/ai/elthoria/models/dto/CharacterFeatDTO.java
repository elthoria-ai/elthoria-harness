package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import ai.elthoria.models.CharacterFeat;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@EqualsAndHashCode(exclude = {"character", "bonuses"})
public class CharacterFeatDTO {
    private long id;
    private FeatDTO feat;
    @JsonBackReference("character-feat")  // Add this annotation
    private RPGCharacterDTO character;
    private boolean enabled;

    public CharacterFeat mapToEntity(boolean includeIds ) {
        CharacterFeat.CharacterFeatBuilder builder = CharacterFeat.builder()
                .feat(this.feat != null ? this.feat.mapToEntity(includeIds) : null)
                .enabled(this.enabled);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }

    public CharacterFeat mapToEntity() {
        return mapToEntity(true);
    }
}

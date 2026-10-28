package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.CharacterSkill;
import ai.elthoria.models.SkillType;
import ai.elthoria.models.UnifiedBonus;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CharacterSkillDTO {
    private Long id;
    @JsonBackReference("character-skill")
    private RPGCharacterDTO character;
    private SkillType skillType;
    private int ranks;
    private String notes;




    public CharacterSkill mapToEntity(boolean includeIds) {
        CharacterSkill.CharacterSkillBuilder builder = CharacterSkill.builder()
                .character(this.character != null ? this.character.mapToEntity(includeIds) : null)
                .skillType(this.skillType)
                .notes(this.notes)
                .ranks(ranks);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }

    public CharacterSkill mapToEntity() {
        return mapToEntity(true);
    }
}
package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;
import ai.elthoria.models.CharacterGroup;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@EqualsAndHashCode(exclude = {"characters"})
public class CharacterGroupDTO {
    private long id;
    private String name;
    private String description;

    @Builder.Default
    @JsonManagedReference("character-group")
    private Set<RPGCharacterDTO> characters = new HashSet<>();

    @JsonBackReference("campaign-group")
    public CharacterGroup mapToEntity() {
        return mapToEntity(true);
    }
    
    public CharacterGroup mapToEntity(boolean includeIds) {
        CharacterGroup group = new CharacterGroup();
        group.setName(getName());
        group.setDescription(getDescription());
        
        if(includeIds) {
            group.setId(getId());
        }

        if (getCharacters() != null) {
            group.setCharacters(getCharacters().stream()
                    .map(input -> input.mapToEntity())
                    .collect(Collectors.toSet()));
        }

        return group;
    }

    @Override
    public String toString() {
        return "CharacterGroupDTO{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", description='" + description + '\'' +
                ", charactersCount=" + (characters != null ? characters.size() : 0) +
                '}';
    }

    // Helper methods
    public void addCharacter(RPGCharacterDTO character) {
        characters.add(character);
    }

    public void removeCharacter(RPGCharacterDTO character) {
        characters.remove(character);
    }
}

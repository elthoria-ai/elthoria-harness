package ai.elthoria.models;

import ai.elthoria.models.dto.CharacterGroupDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Data
@NoArgsConstructor
@Table(name = "character_groups")
public class CharacterGroup {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column()
    private String name;

    @Column
    private String description;

    @ManyToMany()
    @JoinTable(
            name = "character_group_members",
            joinColumns = @JoinColumn(name = "group_id"),
            inverseJoinColumns = @JoinColumn(name = "character_id")
    )
    private Set<RPGCharacter> characters = new HashSet<>();






    public CharacterGroupDTO mapToDTO(boolean includeIds) {
        CharacterGroupDTO.CharacterGroupDTOBuilder builder = CharacterGroupDTO.builder()
                .name(this.name)
                .description(this.description)
                .characters(this.characters != null ?
                        this.characters.stream()
                                .map(character -> character.mapToDTO(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>());

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }

    // Methods to manage collections
    public void addCharacter(RPGCharacter character) {
        characters.add(character);
    }

    public void removeCharacter(RPGCharacter character) {
        characters.remove(character);
    }

    public CharacterGroupDTO mapToDTO() {
        return mapToDTO(true);
    }
}

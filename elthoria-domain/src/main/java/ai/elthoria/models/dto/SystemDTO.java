package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SystemDTO {
    private List<RPGCharacterDTO> characters;
    private List<FeatDTO> feats;
    private List<BuffDTO> buffs;
    private List<RPGClassDTO> classes;
    private List<RaceDTO> races;
    private List<SpellDTO> spells;
    private List<ItemDTO> items;
    private List<ArmorDTO> armor;
    private List<WeaponDTO> weapons;
}

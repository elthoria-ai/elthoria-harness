package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CharacterSimpleUpdateDTO {
    // Basic character information
    private String name;
    private String description;
    private String alignment;
    private int xp;
    private boolean useDoubleWeaponsAsDual;
    
    // Character class information
    private Long rpgClassId;
    private int level;

    // Race information
    private Long raceId;

    // Game assignment (for moving characters between games)
    private Long gameId;

    // StatBlock information
    private int hitPoints;
    private int baseSpeed;
    private int armorClass;
    private int fortitudeSave;
    private int reflexSave;
    private int willSave;
    
    // Ability scores
    private List<AbilityUpdateDTO> abilities;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AbilityUpdateDTO {
        private String type;
        private int baseScore;
    }
}

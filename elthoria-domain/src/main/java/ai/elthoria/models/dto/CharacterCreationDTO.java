package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.*;
import ai.elthoria.models.items.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CharacterCreationDTO {
    private String name;
    private String description;
    private Alignment alignment;
    
    // Basic Stats
    private Map<AbilityType, Integer> baseAbilityScores;
    private int baseHitPoints;
    private int fortitudeSave;
    private int reflexSave;
    private int willSave;
    private int baseSpeed;
    
    // Class Information
    @Builder.Default
    private List<ClassAdditionDTO> classes = new ArrayList<>();
    
    // Equipment
    @Builder.Default
    private List<WeaponRequest> weapons = new ArrayList<>();
    @Builder.Default
    private List<ArmorRequest> armor = new ArrayList<>();
    @Builder.Default
    private List<AccessoryRequest> accessories = new ArrayList<>();
    
    // Feats
    @Builder.Default
    private List<FeatAdditionDTO> feats = new ArrayList<>();
}
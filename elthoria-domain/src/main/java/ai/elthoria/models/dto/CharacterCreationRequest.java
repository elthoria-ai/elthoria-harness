package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.*;
import ai.elthoria.models.items.*;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CharacterCreationRequest {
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
    private List<CharacterClassRequest> classes;
    
    // Equipment
    private List<WeaponRequest> weapons;
    private List<ArmorRequest> armor;
    private List<AccessoryRequest> accessories;
    private List<HitDice> hitDice;
    // Feats
    private List<FeatRequest> feats;
}
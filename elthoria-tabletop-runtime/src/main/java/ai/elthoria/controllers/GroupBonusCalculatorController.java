package ai.elthoria.controllers;

import ai.elthoria.models.*;
import ai.elthoria.models.dto.BonusDetailsDTO;
import ai.elthoria.models.dto.CharacterStatsDTO;
import ai.elthoria.models.dto.GroupOverviewDTO;
import ai.elthoria.models.dto.SavingThrowsDTO;
import ai.elthoria.repositories.CharacterGroupRepository;
import ai.elthoria.models.*;
import ai.elthoria.models.dto.*;
import ai.elthoria.services.BonusCalculatorService;
import ai.elthoria.services.CharacterService;
import ai.elthoria.util.BonusCalculator;
import ai.elthoria.util.BonusQuery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/groups/{groupId}/bonuses")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class GroupBonusCalculatorController {

    @Autowired
    private CharacterService characterService;

    @Autowired
    private BonusCalculatorService bonusCalculatorService;

    @Autowired
    private CharacterGroupRepository characterGroupRepository;

    @GetMapping("/overview")
    public ResponseEntity<GroupOverviewDTO> getGroupOverview(@PathVariable Long groupId) {
        Optional<CharacterGroup> groupOpt = characterGroupRepository.findByIdWithDetails(groupId);
        if (groupOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        CharacterGroup group = groupOpt.get();
        List<CharacterStatsDTO> characterStats = new ArrayList<>();

        for (RPGCharacter character : group.getCharacters()) {
            BonusCalculator calculator = new BonusCalculator(character);
            
            // Calculate all the necessary bonuses for this character
            BonusDetailsDTO hpDetails = bonusCalculatorService.calculateHitPoints(calculator);
            
            CalculatedBonus acBonus = calculator.calculateBonus(BonusQuery.builder()
                    .unifiedBonusType(UnifiedBonusType.ARMOR_CLASS)
                    .build());
            
            CalculatedBonus initiativeBonus = calculator.calculateBonus(BonusQuery.builder()
                    .unifiedBonusType(UnifiedBonusType.INITIATIVE)
                    .build());
            
            CalculatedBonus fortBonus = calculator.calculateBonus(BonusQuery.builder()
                    .unifiedBonusType(UnifiedBonusType.FORTITUDE_SAVE)
                    .build());
            
            CalculatedBonus reflexBonus = calculator.calculateBonus(BonusQuery.builder()
                    .unifiedBonusType(UnifiedBonusType.REFLEX_SAVE)
                    .build());
            
            CalculatedBonus willBonus = calculator.calculateBonus(BonusQuery.builder()
                    .unifiedBonusType(UnifiedBonusType.WILL_SAVE)
                    .build());

            // Get ability scores
            Map<AbilityType, BonusDetailsDTO> abilityScores = new HashMap<>();
            for (AbilityType type : AbilityType.values()) {
                abilityScores.put(type, bonusCalculatorService.calculateAbilityScore(calculator, type));
            }

            // Create a DTO for this character's stats
            CharacterStatsDTO statsDTO = CharacterStatsDTO.builder()
                    .character(character.mapToDTO(true))
                    .hitPoints(hpDetails)
                    .armorClass(BonusDetailsDTO.createFrom(acBonus))
                    .initiative(BonusDetailsDTO.createFrom(initiativeBonus))
                    .saves(SavingThrowsDTO.builder()
                            .fortitude(BonusDetailsDTO.createFrom(fortBonus))
                            .reflex(BonusDetailsDTO.createFrom(reflexBonus))
                            .will(BonusDetailsDTO.createFrom(willBonus))
                            .build())
                    .abilityScores(abilityScores)
                    .build();
            
            characterStats.add(statsDTO);
        }

        GroupOverviewDTO overview = GroupOverviewDTO.builder()
                .group(group.mapToDTO(true))
                .characterStats(characterStats)
                .build();

        return ResponseEntity.ok(overview);
    }
}

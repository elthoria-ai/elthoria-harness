package ai.elthoria.controllers;

import ai.elthoria.models.*;
import ai.elthoria.models.dto.*;
import ai.elthoria.models.spells.DamageType;
import ai.elthoria.models.spells.SpellDC;
import ai.elthoria.models.spells.SpellSchool;
import ai.elthoria.models.spells.SpellStatistics;
import ai.elthoria.services.BonusCalculatorService;
import ai.elthoria.services.CharacterService;
import ai.elthoria.util.BonusCalculator;
import ai.elthoria.util.BonusQuery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/characters/{characterId}/bonuses")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class BonusCalculatorController {

    @Autowired
    private CharacterService characterService;

    @Autowired
    private BonusCalculatorService bonusCalculatorService;

    @GetMapping("/ability/{abilityType}")
    public ResponseEntity<BonusDetailsDTO> getAbilityScore(
            @PathVariable Long characterId,
            @PathVariable String abilityType) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        try {
            AbilityType type = AbilityType.valueOf(abilityType.toUpperCase());
            BonusCalculator calculator = new BonusCalculator(characterOpt.get());
            BonusDetailsDTO abilityDetails = bonusCalculatorService.calculateAbilityScore(calculator, type);
            return ResponseEntity.ok(abilityDetails);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping("/armor-class")
    public ResponseEntity<BonusDetailsDTO> getArmorClass(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        RPGCharacter character = characterOpt.get();

        // Debug: Log buff state
        System.out.println("[AC CALC] Character buffs for " + character.getName() + ":");
        character.getCharacterBuffs().forEach(cb -> {
            System.out.println("  - " + cb.getBuff().getName() + " (enabled: " + cb.isEnabled() + ")");
        });

        BonusCalculator calculator = new BonusCalculator(character);
        CalculatedBonus acBonus = calculator.calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.ARMOR_CLASS)
                .build());

        return ResponseEntity.ok(BonusDetailsDTO.createFrom(acBonus));
    }

    @GetMapping("/hit-points")
    public ResponseEntity<BonusDetailsDTO> getHitPoints(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        BonusDetailsDTO hitPoints = bonusCalculatorService.calculateHitPoints(calculator);
        return ResponseEntity.ok(hitPoints);
    }
    
    @GetMapping("/speed")
    public ResponseEntity<BonusDetailsDTO> getSpeed(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        BonusDetailsDTO speed = bonusCalculatorService.calculateSpeed(calculator);
        return ResponseEntity.ok(speed);
    }

    @GetMapping("/fortitude-save")
    public ResponseEntity<BonusDetailsDTO> getFortitudeSave(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        CalculatedBonus fortBonus = calculator.calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.FORTITUDE_SAVE)
                .build());

        return ResponseEntity.ok(BonusDetailsDTO.createFrom(fortBonus));
    }

    @GetMapping("/reflex-save")
    public ResponseEntity<BonusDetailsDTO> getReflexSave(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        CalculatedBonus reflexBonus = calculator.calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.REFLEX_SAVE)
                .build());

        return ResponseEntity.ok(BonusDetailsDTO.createFrom(reflexBonus));
    }

    @GetMapping("/will-save")
    public ResponseEntity<BonusDetailsDTO> getWillSave(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        CalculatedBonus willBonus = calculator.calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.WILL_SAVE)
                .build());

        return ResponseEntity.ok(BonusDetailsDTO.createFrom(willBonus));
    }

    @GetMapping("/attack")
    public ResponseEntity<AttackBonusesDTO> getAttackBonuses(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        AttackBonusesDTO bonuses = bonusCalculatorService.calculateAttackBonuses(calculator);
        return ResponseEntity.ok(bonuses);
    }

    @GetMapping("/cmb")
    public ResponseEntity<BonusDetailsDTO> getCMB(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        CalculatedBonus cmbBonus = calculator.calculateCMB(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.CMB)
                .build());

        return ResponseEntity.ok(BonusDetailsDTO.createFrom(cmbBonus));
    }

    @GetMapping("/cmd")
    public ResponseEntity<BonusDetailsDTO> getCMD(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        CalculatedBonus calculatedBonus = calculator.calculateCMD(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.CMD)
                .build());
        return ResponseEntity.ok(BonusDetailsDTO.createFrom(calculatedBonus));
    }

    @GetMapping("/concentration-check")
    public ResponseEntity<BonusDetailsDTO> getConcentrationCheck(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        CalculatedBonus bonus = calculator.calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.CONCENTRATION_CHECK)
                .build());

        return ResponseEntity.ok(BonusDetailsDTO.createFrom(bonus));
    }

    @GetMapping("/damage")
    public ResponseEntity<DamageBonusesDTO> getDamageBonuses(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
            if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        DamageBonusesDTO bonuses = bonusCalculatorService.calculateDamageBonuses(calculator);
        return ResponseEntity.ok(bonuses);
    }

    @GetMapping("/flat-footed-ac")
    public ResponseEntity<BonusDetailsDTO> getFlatFootedAC(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        CalculatedBonus bonus = calculator.calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.FLAT_FOOTED_ARMOR_CLASS)
                .build());

        return ResponseEntity.ok(BonusDetailsDTO.createFrom(bonus));
    }

    @GetMapping("/touch-ac")
    public ResponseEntity<BonusDetailsDTO> getTouchAC(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        CalculatedBonus bonus = calculator.calculateTouchAC();
        return ResponseEntity.ok(BonusDetailsDTO.createFrom(bonus));
    }

    @GetMapping("/initiative")
    public ResponseEntity<BonusDetailsDTO> getInitiativeBonus(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        CalculatedBonus bonus = calculator.calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.INITIATIVE)
                .build());

        return ResponseEntity.ok(BonusDetailsDTO.createFrom(bonus));
    }

    @GetMapping("/summary")
    public ResponseEntity<String> getSummary(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        return ResponseEntity.ok(calculator.dumpSummary());
    }

    @GetMapping("/spell-resistance")
    public ResponseEntity<BonusDetailsDTO> getSpellResistance(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        // Use the standard calculateBonus method as it already handles all bonus sources correctly
        CalculatedBonus bonus = calculator.calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.SPELL_RESISTANCE)
                .build());

        return ResponseEntity.ok(BonusDetailsDTO.createFrom(bonus));
    }
    
    @GetMapping("/damage-resistance/{damageType}")
    public ResponseEntity<BonusDetailsDTO> getDamageResistance(
            @PathVariable Long characterId,
            @PathVariable String damageType) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        try {
            DamageType type = DamageType.valueOf(damageType.toUpperCase());
            UnifiedBonusType resistanceType = type.toResistanceType();
            
            BonusCalculator calculator = new BonusCalculator(characterOpt.get());
            CalculatedBonus resistance = calculator.calculateBonus(BonusQuery.builder()
                    .unifiedBonusType(resistanceType)
                    .build());
            
            return ResponseEntity.ok(BonusDetailsDTO.createFrom(resistance));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @GetMapping("/damage-resistances")
    public ResponseEntity<Map<String, BonusDetailsDTO>> getAllDamageResistances(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        Map<String, BonusDetailsDTO> resistances = new HashMap<>();
        
        for (DamageType damageType : DamageType.values()) {
            UnifiedBonusType resistanceType = damageType.toResistanceType();
            CalculatedBonus resistance = calculator.calculateBonus(BonusQuery.builder()
                    .unifiedBonusType(resistanceType)
                    .build());
            
            resistances.put(damageType.name(), BonusDetailsDTO.createFrom(resistance));
        }
        
        return ResponseEntity.ok(resistances);
    }

    @GetMapping("/spell-dc")
    public ResponseEntity<BonusDetailsDTO> getSpellDC(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        SpellStatistics stats = calculator.generateSpellStatistics();

        // Get highest level DC as default
        SpellDC highestDC = stats.getSpellDCs().values().stream()
                .max(Comparator.comparingInt(SpellDC::getTotalDC))
                .orElse(null);

        if (highestDC == null) {
            return ResponseEntity.ok(BonusDetailsDTO.createFrom(CalculatedBonus.builder().build()));
        }

        return ResponseEntity.ok(BonusDetailsDTO.createFrom(highestDC.getBaseSpellDC()));
    }

    @GetMapping("/spell-dc-school")
    public ResponseEntity<BonusDetailsDTO> getSpellDCSchool(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        SpellStatistics stats = calculator.generateSpellStatistics();

        // Find highest school bonus
        CalculatedBonus highestSchoolBonus = stats.getSchoolDCs().values().stream()
                .max(Comparator.comparingDouble(CalculatedBonus::getTotalBonus))
                .orElse(CalculatedBonus.builder().build());

        return ResponseEntity.ok(BonusDetailsDTO.createFrom(highestSchoolBonus));
    }

    @GetMapping("/caster-level")
    public ResponseEntity<BonusDetailsDTO> getCasterLevel(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        SpellStatistics stats = calculator.generateSpellStatistics();
        return ResponseEntity.ok(BonusDetailsDTO.createFrom(stats.getCasterLevel()));
    }

    @GetMapping("/spell-penetration")
    public ResponseEntity<BonusDetailsDTO> getSpellPenetration(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        CalculatedBonus bonus = calculator.calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.CASTER_LEVEL_SPELL_RESISTANCE_OVERCOME)
                .build());

        return ResponseEntity.ok(BonusDetailsDTO.createFrom(bonus));
    }

    @GetMapping("/spell-statistics")
    public ResponseEntity<SpellStatisticsDTO> getSpellStatistics(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        SpellStatistics stats = calculator.generateSpellStatistics();
        return ResponseEntity.ok(SpellStatisticsDTO.createFrom(stats));
    }

    @GetMapping("/spell-dc/with-school")
    public ResponseEntity<BonusDetailsDTO> getLevelDCWithSchool(
            @PathVariable Long characterId,
            @RequestParam int level,
            @RequestParam(required = false) SpellSchool school) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        CalculatedBonus bonus = calculator.calculateBonus(BonusQuery.builder()
                .unifiedBonusType(school != null ? UnifiedBonusType.SPELL_DC_SCHOOL : UnifiedBonusType.SPELL_DC)
                .spellLevel(level)
                .school(school)
                .build());

        return ResponseEntity.ok(BonusDetailsDTO.createFrom(bonus));
    }

    @GetMapping("/spell-dc/defensive/{level}")
    public ResponseEntity<BonusDetailsDTO> getDefensiveCastingDC(
            @PathVariable Long characterId,
            @PathVariable int level) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        BonusCalculator calculator = new BonusCalculator(characterOpt.get());
        CalculatedBonus bonus = calculator.calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.DEFENSIVE_CASTING_DC)
                .spellLevel(level)
                .build());

        return ResponseEntity.ok(BonusDetailsDTO.createFrom(bonus));
    }

    @GetMapping("/skill-points")
    public ResponseEntity<Map<String, Object>> getSkillPoints(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        RPGCharacter character = characterOpt.get();
        BonusCalculator calculator = new BonusCalculator(character);

        // Get effective INT modifier (includes buffs, items, etc.)
        CalculatedBonus intBonus = calculator.calculateBonus(BonusQuery.builder()
                .abilityType(AbilityType.INTELLIGENCE)
                .build());
        int intScore = (int) intBonus.calculateTotalBonus();
        int intModifier = (int) Math.floor((intScore - 10) / 2.0);

        // Racial bonus skill points per level (e.g., Human = 1)
        int raceBonusPerLevel = 0;
        String raceName = "";
        Race race = character.getRace();
        if (race != null) {
            raceBonusPerLevel = race.getBonusSkillPointsPerLevel();
            raceName = race.getName() != null ? race.getName() : "";
        }

        List<Map<String, Object>> classBreakdowns = new ArrayList<>();
        int grandTotal = 0;
        int totalFavoredClassSkillPoints = 0;

        if (character.getCharacterClasses() != null) {
            for (CharacterClass charClass : character.getCharacterClasses()) {
                RPGClass rpgClass = charClass.getRpgClass();
                int level = charClass.getLevel();

                // Get base skill points: try skillPointsPerLevel, fall back to skillPoints
                // 0 means "not set" — minimum valid Pathfinder value is 2
                int basePoints = rpgClass.getSkillPointsPerLevel();
                if (basePoints <= 0) {
                    basePoints = rpgClass.getSkillPoints();
                }
                if (basePoints <= 0) {
                    basePoints = 2;
                }

                // Pathfinder 1e: (base + INT mod + racial bonus) per level, minimum 1 per level
                int perLevel = Math.max(basePoints + intModifier + raceBonusPerLevel, 1);
                int classTotal = perLevel * level;

                // Favored class bonus: add skill points chosen as favored class bonus
                int fcSkillPoints = charClass.getFavoredClassSkillPoints();
                totalFavoredClassSkillPoints += fcSkillPoints;
                classTotal += fcSkillPoints;

                grandTotal += classTotal;

                Map<String, Object> classInfo = new LinkedHashMap<>();
                classInfo.put("className", rpgClass.getName());
                classInfo.put("level", level);
                classInfo.put("basePoints", basePoints);
                classInfo.put("intModifier", intModifier);
                classInfo.put("raceBonusPerLevel", raceBonusPerLevel);
                classInfo.put("pointsPerLevel", perLevel);
                classInfo.put("favoredClass", charClass.isFavoredClass());
                classInfo.put("favoredClassSkillPoints", fcSkillPoints);
                classInfo.put("totalPoints", classTotal);
                classBreakdowns.add(classInfo);
            }
        }

        // Count total spent ranks
        int totalSpent = 0;
        if (character.getCharacterSkills() != null) {
            totalSpent = character.getCharacterSkills().stream()
                    .mapToInt(CharacterSkill::getRanks)
                    .sum();
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("classBreakdowns", classBreakdowns);
        result.put("raceName", raceName);
        result.put("raceBonusPerLevel", raceBonusPerLevel);
        result.put("totalFavoredClassSkillPoints", totalFavoredClassSkillPoints);
        result.put("totalAvailable", grandTotal);
        result.put("totalSpent", totalSpent);
        result.put("remaining", grandTotal - totalSpent);

        return ResponseEntity.ok(result);
    }
}
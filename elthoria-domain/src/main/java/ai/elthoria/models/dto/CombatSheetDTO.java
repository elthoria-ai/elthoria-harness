package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Consolidated DTO containing all combat-related data for a character.
 * This replaces 35-40 individual API calls with a single endpoint.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CombatSheetDTO {
    // Basic character info
    private Long characterId;
    private String characterName;
    private RaceDTO race;

    // Core bonuses (from AllBonusesDTO)
    private BonusDetailsDTO armorClass;
    private BonusDetailsDTO touchAC;
    private BonusDetailsDTO flatFootedAC;
    private BonusDetailsDTO hitPoints;
    private BonusDetailsDTO speed;
    private AttackBonusesDTO attacks;
    private DamageBonusesDTO damage;
    private SavingThrowsDTO saves;
    private BonusDetailsDTO initiative;
    private BonusDetailsDTO cmb;
    private BonusDetailsDTO cmd;
    private BonusDetailsDTO concentrationCheck;
    private BonusDetailsDTO damageReduction;

    // Ability scores (6 separate calls consolidated)
    private Map<String, BonusDetailsDTO> abilityScores;

    // Skills
    private List<CharacterSkillDTO> skills;

    // Equipment
    private InventoryDTO inventory;
    private List<InventoryItemDTO> equippedItems;

    // Buffs, feats, class features
    private Set<CharacterBuffDTO> buffs;
    private Set<CharacterFeatDTO> feats;
    private List<ClassFeatureDTO> classFeatures;

    // Classes
    private Set<CharacterClassDTO> characterClasses;

    // Spell statistics (if caster)
    private SpellStatisticsDTO spellStatistics;

    // Stat block
    private StatBlockDTO statBlock;

    // Spell books and slot usage
    private List<SpellBookDTO> spellBooks;
    private Map<Long, SpellSlotUsageDTO> spellSlotUsages;
    private Map<Long, List<PreparedSpellDTO>> preparedSpells;

    // Resource pools
    private List<ResourcePoolDTO> resourcePools;
    private List<ResourcePoolUsageDTO> resourcePoolUsages;

    // Skill bonuses and points
    private Map<String, Integer> skillBonuses;
    private SkillPointsDTO skillPoints;
}

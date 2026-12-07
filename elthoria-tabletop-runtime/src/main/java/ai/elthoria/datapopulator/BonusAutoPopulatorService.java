package ai.elthoria.datapopulator;

import ai.elthoria.models.*;
import ai.elthoria.repositories.FeatRepository;
import ai.elthoria.repositories.SpellRepository;
import ai.elthoria.repositories.UnifiedBonusRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.util.*;
import java.util.regex.*;

/**
 * Auto-populates UnifiedBonus entities for feats and spells by parsing their
 * benefit/description text. Uses a combination of well-known entity mappings
 * and regex-based text parsing to extract bonus amounts, types, and targets.
 *
 * For feats: parses the 'benefit' text field.
 * For spells: parses the 'description' text field + well-known spell mappings.
 */
@Service
public class BonusAutoPopulatorService {

    private static final Logger logger = LoggerFactory.getLogger(BonusAutoPopulatorService.class);
    private static final int BATCH_SIZE = 100;

    private final FeatRepository featRepository;
    private final SpellRepository spellRepository;
    private final UnifiedBonusRepository unifiedBonusRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public BonusAutoPopulatorService(FeatRepository featRepository,
                                      SpellRepository spellRepository,
                                      UnifiedBonusRepository unifiedBonusRepository) {
        this.featRepository = featRepository;
        this.spellRepository = spellRepository;
        this.unifiedBonusRepository = unifiedBonusRepository;
    }

    // ==================== Skill Name -> UnifiedBonusType ====================

    private static final Map<String, UnifiedBonusType> SKILL_MAP = new LinkedHashMap<>();
    static {
        SKILL_MAP.put("acrobatics", UnifiedBonusType.ACROBATICS_SKILL);
        SKILL_MAP.put("appraise", UnifiedBonusType.APPRAISE_SKILL);
        SKILL_MAP.put("bluff", UnifiedBonusType.BLUFF_SKILL);
        SKILL_MAP.put("climb", UnifiedBonusType.CLIMB_SKILL);
        SKILL_MAP.put("craft", UnifiedBonusType.CRAFT_SKILL);
        SKILL_MAP.put("diplomacy", UnifiedBonusType.DIPLOMACY_SKILL);
        SKILL_MAP.put("disable device", UnifiedBonusType.DISABLE_DEVICE_SKILL);
        SKILL_MAP.put("disguise", UnifiedBonusType.DISGUISE_SKILL);
        SKILL_MAP.put("escape artist", UnifiedBonusType.ESCAPE_ARTIST_SKILL);
        SKILL_MAP.put("fly", UnifiedBonusType.FLY_SKILL);
        SKILL_MAP.put("handle animal", UnifiedBonusType.HANDLE_ANIMAL_SKILL);
        SKILL_MAP.put("heal", UnifiedBonusType.HEAL_SKILL);
        SKILL_MAP.put("intimidate", UnifiedBonusType.INTIMIDATE_SKILL);
        SKILL_MAP.put("knowledge (arcana)", UnifiedBonusType.KNOWLEDGE_ARCANA_SKILL);
        SKILL_MAP.put("knowledge (dungeoneering)", UnifiedBonusType.KNOWLEDGE_DUNGEONEERING_SKILL);
        SKILL_MAP.put("knowledge (engineering)", UnifiedBonusType.KNOWLEDGE_ENGINEERING_SKILL);
        SKILL_MAP.put("knowledge (geography)", UnifiedBonusType.KNOWLEDGE_GEOGRAPHY_SKILL);
        SKILL_MAP.put("knowledge (history)", UnifiedBonusType.KNOWLEDGE_HISTORY_SKILL);
        SKILL_MAP.put("knowledge (local)", UnifiedBonusType.KNOWLEDGE_LOCAL_SKILL);
        SKILL_MAP.put("knowledge (nature)", UnifiedBonusType.KNOWLEDGE_NATURE_SKILL);
        SKILL_MAP.put("knowledge (nobility)", UnifiedBonusType.KNOWLEDGE_NOBILITY_SKILL);
        SKILL_MAP.put("knowledge (planes)", UnifiedBonusType.KNOWLEDGE_PLANES_SKILL);
        SKILL_MAP.put("knowledge (religion)", UnifiedBonusType.KNOWLEDGE_RELIGION_SKILL);
        SKILL_MAP.put("knowledge", UnifiedBonusType.KNOWLEDGE_SKILL);
        SKILL_MAP.put("linguistics", UnifiedBonusType.LINGUISTICS_SKILL);
        SKILL_MAP.put("perception", UnifiedBonusType.PERCEPTION_SKILL);
        SKILL_MAP.put("perform", UnifiedBonusType.PERFORM_SKILL);
        SKILL_MAP.put("profession", UnifiedBonusType.PROFESSION_SKILL);
        SKILL_MAP.put("ride", UnifiedBonusType.RIDE_SKILL);
        SKILL_MAP.put("sense motive", UnifiedBonusType.SENSE_MOTIVE_SKILL);
        SKILL_MAP.put("sleight of hand", UnifiedBonusType.SLEIGHT_OF_HAND_SKILL);
        SKILL_MAP.put("spellcraft", UnifiedBonusType.SPELLCRAFT_SKILL);
        SKILL_MAP.put("stealth", UnifiedBonusType.STEALTH_SKILL);
        SKILL_MAP.put("survival", UnifiedBonusType.SURVIVAL_SKILL);
        SKILL_MAP.put("swim", UnifiedBonusType.SWIM_SKILL);
        SKILL_MAP.put("use magic device", UnifiedBonusType.USE_MAGIC_DEVICE_SKILL);
    }

    // ==================== Bonus Category Name -> Stacking Type ====================

    private static final Map<String, UnifiedBonusType> CATEGORY_MAP = new LinkedHashMap<>();
    static {
        CATEGORY_MAP.put("dodge", UnifiedBonusType.DODGE_TYPE);
        CATEGORY_MAP.put("morale", UnifiedBonusType.MORALE_TYPE);
        CATEGORY_MAP.put("competence", UnifiedBonusType.COMPETENCE_TYPE);
        CATEGORY_MAP.put("insight", UnifiedBonusType.INSIGHT_TYPE);
        CATEGORY_MAP.put("luck", UnifiedBonusType.LUCK_TYPE);
        CATEGORY_MAP.put("sacred", UnifiedBonusType.SACRED_TYPE);
        CATEGORY_MAP.put("profane", UnifiedBonusType.PROFANE_TYPE);
        CATEGORY_MAP.put("enhancement", UnifiedBonusType.ENHANCEMENT_TYPE);
        CATEGORY_MAP.put("circumstance", UnifiedBonusType.CIRCUMSTANCE_TYPE);
        CATEGORY_MAP.put("alchemical", UnifiedBonusType.ALCHEMICAL_TYPE);
        CATEGORY_MAP.put("racial", UnifiedBonusType.RACIAL_TYPE);
        CATEGORY_MAP.put("armor", UnifiedBonusType.ARMOR_TYPE);
        CATEGORY_MAP.put("shield", UnifiedBonusType.SHIELD_TYPE);
        CATEGORY_MAP.put("deflection", UnifiedBonusType.DEFLECTION_TYPE);
        CATEGORY_MAP.put("natural armor", UnifiedBonusType.NATURAL_TYPE);
        CATEGORY_MAP.put("natural", UnifiedBonusType.NATURAL_TYPE);
        CATEGORY_MAP.put("size", UnifiedBonusType.SIZE_TYPE);
        CATEGORY_MAP.put("resistance", UnifiedBonusType.UNSPECIFIED_TYPE);
    }

    // ==================== Combat Maneuver Name -> UnifiedBonusType ====================

    private static final Map<String, UnifiedBonusType> COMBAT_MANEUVER_MAP = new LinkedHashMap<>();
    static {
        COMBAT_MANEUVER_MAP.put("bull rush", UnifiedBonusType.BULL_RUSH);
        COMBAT_MANEUVER_MAP.put("disarm", UnifiedBonusType.DISARM);
        COMBAT_MANEUVER_MAP.put("drag", UnifiedBonusType.DRAG);
        COMBAT_MANEUVER_MAP.put("grapple", UnifiedBonusType.GRAPPLE);
        COMBAT_MANEUVER_MAP.put("overrun", UnifiedBonusType.OVERRUN);
        COMBAT_MANEUVER_MAP.put("reposition", UnifiedBonusType.REPOSITION);
        COMBAT_MANEUVER_MAP.put("steal", UnifiedBonusType.STEAL);
        COMBAT_MANEUVER_MAP.put("trip", UnifiedBonusType.TRIP);
        COMBAT_MANEUVER_MAP.put("sunder", UnifiedBonusType.SUNDER);
        COMBAT_MANEUVER_MAP.put("feint", UnifiedBonusType.FEINT);
        COMBAT_MANEUVER_MAP.put("dirty trick", UnifiedBonusType.DIRTY_TRICK);
    }

    // ==================== Well-Known Feat Bonuses ====================

    private static final Map<String, List<BonusDef>> WELL_KNOWN_FEAT_BONUSES = new LinkedHashMap<>();
    static {
        // Skill feats (+2 to two skills each)
        WELL_KNOWN_FEAT_BONUSES.put("Acrobatic", List.of(
                new BonusDef(UnifiedBonusType.ACROBATICS_SKILL, 2),
                new BonusDef(UnifiedBonusType.FLY_SKILL, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Alertness", List.of(
                new BonusDef(UnifiedBonusType.PERCEPTION_SKILL, 2),
                new BonusDef(UnifiedBonusType.SENSE_MOTIVE_SKILL, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Animal Affinity", List.of(
                new BonusDef(UnifiedBonusType.HANDLE_ANIMAL_SKILL, 2),
                new BonusDef(UnifiedBonusType.RIDE_SKILL, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Athletic", List.of(
                new BonusDef(UnifiedBonusType.CLIMB_SKILL, 2),
                new BonusDef(UnifiedBonusType.SWIM_SKILL, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Deceitful", List.of(
                new BonusDef(UnifiedBonusType.BLUFF_SKILL, 2),
                new BonusDef(UnifiedBonusType.DISGUISE_SKILL, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Deft Hands", List.of(
                new BonusDef(UnifiedBonusType.DISABLE_DEVICE_SKILL, 2),
                new BonusDef(UnifiedBonusType.SLEIGHT_OF_HAND_SKILL, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Magical Aptitude", List.of(
                new BonusDef(UnifiedBonusType.SPELLCRAFT_SKILL, 2),
                new BonusDef(UnifiedBonusType.USE_MAGIC_DEVICE_SKILL, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Persuasive", List.of(
                new BonusDef(UnifiedBonusType.DIPLOMACY_SKILL, 2),
                new BonusDef(UnifiedBonusType.INTIMIDATE_SKILL, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Self-Sufficient", List.of(
                new BonusDef(UnifiedBonusType.HEAL_SKILL, 2),
                new BonusDef(UnifiedBonusType.SURVIVAL_SKILL, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Stealthy", List.of(
                new BonusDef(UnifiedBonusType.ESCAPE_ARTIST_SKILL, 2),
                new BonusDef(UnifiedBonusType.STEALTH_SKILL, 2)));

        // Save feats
        WELL_KNOWN_FEAT_BONUSES.put("Great Fortitude", List.of(
                new BonusDef(UnifiedBonusType.FORTITUDE_SAVE, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Iron Will", List.of(
                new BonusDef(UnifiedBonusType.WILL_SAVE, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Lightning Reflexes", List.of(
                new BonusDef(UnifiedBonusType.REFLEX_SAVE, 2)));

        // AC feats
        WELL_KNOWN_FEAT_BONUSES.put("Dodge", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 1, UnifiedBonusType.DODGE_TYPE)));

        // Initiative
        WELL_KNOWN_FEAT_BONUSES.put("Improved Initiative", List.of(
                new BonusDef(UnifiedBonusType.INITIATIVE, 4)));

        // HP
        WELL_KNOWN_FEAT_BONUSES.put("Toughness", List.of(
                new BonusDef(UnifiedBonusType.HIT_POINTS, 3)));

        // Attack/damage feats
        WELL_KNOWN_FEAT_BONUSES.put("Weapon Focus", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 1)));
        WELL_KNOWN_FEAT_BONUSES.put("Greater Weapon Focus", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 1)));
        WELL_KNOWN_FEAT_BONUSES.put("Weapon Specialization", List.of(
                new BonusDef(UnifiedBonusType.DAMAGE_BONUS, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Greater Weapon Specialization", List.of(
                new BonusDef(UnifiedBonusType.DAMAGE_BONUS, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Point-Blank Shot", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 1),
                new BonusDef(UnifiedBonusType.DAMAGE_BONUS, 1)));

        // Spell penetration
        WELL_KNOWN_FEAT_BONUSES.put("Spell Penetration", List.of(
                new BonusDef(UnifiedBonusType.CASTER_LEVEL_SPELL_RESISTANCE_OVERCOME, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Greater Spell Penetration", List.of(
                new BonusDef(UnifiedBonusType.CASTER_LEVEL_SPELL_RESISTANCE_OVERCOME, 2)));

        // Concentration
        WELL_KNOWN_FEAT_BONUSES.put("Combat Casting", List.of(
                new BonusDef(UnifiedBonusType.CONCENTRATION_CHECK, 4)));

        // Combat maneuver feats - Improved versions (+2 to maneuver + CMD vs same)
        WELL_KNOWN_FEAT_BONUSES.put("Improved Bull Rush", List.of(
                new BonusDef(UnifiedBonusType.BULL_RUSH, 2),
                new BonusDef(UnifiedBonusType.CMD, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Improved Disarm", List.of(
                new BonusDef(UnifiedBonusType.DISARM, 2),
                new BonusDef(UnifiedBonusType.CMD, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Improved Grapple", List.of(
                new BonusDef(UnifiedBonusType.GRAPPLE, 2),
                new BonusDef(UnifiedBonusType.CMD, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Improved Trip", List.of(
                new BonusDef(UnifiedBonusType.TRIP, 2),
                new BonusDef(UnifiedBonusType.CMD, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Improved Overrun", List.of(
                new BonusDef(UnifiedBonusType.OVERRUN, 2),
                new BonusDef(UnifiedBonusType.CMD, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Improved Sunder", List.of(
                new BonusDef(UnifiedBonusType.SUNDER, 2),
                new BonusDef(UnifiedBonusType.CMD, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Improved Feint", List.of(
                new BonusDef(UnifiedBonusType.FEINT, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Improved Dirty Trick", List.of(
                new BonusDef(UnifiedBonusType.DIRTY_TRICK, 2),
                new BonusDef(UnifiedBonusType.CMD, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Improved Drag", List.of(
                new BonusDef(UnifiedBonusType.DRAG, 2),
                new BonusDef(UnifiedBonusType.CMD, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Improved Reposition", List.of(
                new BonusDef(UnifiedBonusType.REPOSITION, 2),
                new BonusDef(UnifiedBonusType.CMD, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Improved Steal", List.of(
                new BonusDef(UnifiedBonusType.STEAL, 2),
                new BonusDef(UnifiedBonusType.CMD, 2)));

        // Greater combat maneuver feats (+2 stacking with Improved)
        WELL_KNOWN_FEAT_BONUSES.put("Greater Bull Rush", List.of(
                new BonusDef(UnifiedBonusType.BULL_RUSH, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Greater Disarm", List.of(
                new BonusDef(UnifiedBonusType.DISARM, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Greater Grapple", List.of(
                new BonusDef(UnifiedBonusType.GRAPPLE, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Greater Trip", List.of(
                new BonusDef(UnifiedBonusType.TRIP, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Greater Overrun", List.of(
                new BonusDef(UnifiedBonusType.OVERRUN, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Greater Sunder", List.of(
                new BonusDef(UnifiedBonusType.SUNDER, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Greater Dirty Trick", List.of(
                new BonusDef(UnifiedBonusType.DIRTY_TRICK, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Greater Drag", List.of(
                new BonusDef(UnifiedBonusType.DRAG, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Greater Reposition", List.of(
                new BonusDef(UnifiedBonusType.REPOSITION, 2)));
        WELL_KNOWN_FEAT_BONUSES.put("Greater Steal", List.of(
                new BonusDef(UnifiedBonusType.STEAL, 2)));

        // Combat Expertise
        WELL_KNOWN_FEAT_BONUSES.put("Combat Expertise", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 1, UnifiedBonusType.DODGE_TYPE)));

        // Shield Focus
        WELL_KNOWN_FEAT_BONUSES.put("Shield Focus", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 1, UnifiedBonusType.SHIELD_TYPE)));
        WELL_KNOWN_FEAT_BONUSES.put("Greater Shield Focus", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 1, UnifiedBonusType.SHIELD_TYPE)));

        // Spell Focus
        WELL_KNOWN_FEAT_BONUSES.put("Spell Focus", List.of(
                new BonusDef(UnifiedBonusType.SPELL_DC, 1)));
        WELL_KNOWN_FEAT_BONUSES.put("Greater Spell Focus", List.of(
                new BonusDef(UnifiedBonusType.SPELL_DC, 1)));

        // Natural Armor
        WELL_KNOWN_FEAT_BONUSES.put("Improved Natural Armor", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 1, UnifiedBonusType.NATURAL_TYPE)));

        // Channel Energy
        WELL_KNOWN_FEAT_BONUSES.put("Improved Channel", List.of(
                new BonusDef(UnifiedBonusType.CHANNEL_ENERGY, 2)));

        // Familiar/Companion
        WELL_KNOWN_FEAT_BONUSES.put("Improved Familiar", List.of()); // No numeric bonus

        // ===== Stat Override Feats =====
        // These change which ability score is used for a calculation

        // Noble Scion (of War): Use CHA instead of DEX for initiative
        WELL_KNOWN_FEAT_BONUSES.put("Noble Scion", List.of(
                new BonusDef(UnifiedBonusType.KNOWLEDGE_NOBILITY_SKILL, 2),
                BonusDef.override(UnifiedBonusType.INITIATIVE_BONUS_OVERRIDE, AbilityType.CHARISMA)));

        // Steadfast Personality: Use CHA instead of WIS for Will saves
        WELL_KNOWN_FEAT_BONUSES.put("Steadfast Personality", List.of(
                BonusDef.override(UnifiedBonusType.WILL_SAVE_STAT_OVERRIDE, AbilityType.CHARISMA)));

        // Kobold Confidence: Use CHA/INT/WIS instead of CON for Fort saves
        // (player chooses; default to CHA as most common choice)
        WELL_KNOWN_FEAT_BONUSES.put("Kobold Confidence", List.of(
                BonusDef.override(UnifiedBonusType.FORTITUDE_SAVE_STAT_OVERRIDE, AbilityType.CHARISMA)));

        // Weapon Finesse: Use DEX instead of STR for attack rolls (light weapons)
        WELL_KNOWN_FEAT_BONUSES.put("Weapon Finesse", List.of(
                BonusDef.override(UnifiedBonusType.DEX_ATTACK, AbilityType.DEXTERITY)));

        // Agile Maneuvers: Use DEX instead of STR for CMB
        WELL_KNOWN_FEAT_BONUSES.put("Agile Maneuvers", List.of(
                BonusDef.override(UnifiedBonusType.FINESSE, AbilityType.DEXTERITY)));

        // Guided Hand: Use WIS instead of STR/DEX for attack rolls (deity's favored weapon)
        WELL_KNOWN_FEAT_BONUSES.put("Guided Hand", List.of(
                BonusDef.override(UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY, AbilityType.WISDOM)));

        // Erastil's Blessing: Use WIS instead of DEX for ranged attack rolls (bow)
        WELL_KNOWN_FEAT_BONUSES.put("Erastil's Blessing", List.of(
                BonusDef.override(UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY, AbilityType.WISDOM)));

        // Dervish Dance: Use DEX instead of STR for attack and damage (scimitar)
        WELL_KNOWN_FEAT_BONUSES.put("Dervish Dance", List.of(
                BonusDef.override(UnifiedBonusType.DEX_ATTACK, AbilityType.DEXTERITY),
                BonusDef.override(UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY, AbilityType.DEXTERITY)));

        // Slashing Grace: Use DEX for damage (one-handed slashing)
        WELL_KNOWN_FEAT_BONUSES.put("Slashing Grace", List.of(
                BonusDef.override(UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY, AbilityType.DEXTERITY)));

        // Fencing Grace: Use DEX for damage (rapier)
        WELL_KNOWN_FEAT_BONUSES.put("Fencing Grace", List.of(
                BonusDef.override(UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY, AbilityType.DEXTERITY)));

        // Starry Grace: Use DEX for damage (starknife)
        WELL_KNOWN_FEAT_BONUSES.put("Starry Grace", List.of(
                BonusDef.override(UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY, AbilityType.DEXTERITY)));

        // Dance of Chains: Use DEX for damage (spiked chain)
        WELL_KNOWN_FEAT_BONUSES.put("Dance Of Chains", List.of(
                BonusDef.override(UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY, AbilityType.DEXTERITY)));

        // Bladed Brush: Use DEX for attack (glaive, via Weapon Finesse)
        WELL_KNOWN_FEAT_BONUSES.put("Bladed Brush", List.of(
                BonusDef.override(UnifiedBonusType.DEX_ATTACK, AbilityType.DEXTERITY)));

        // Graceful Athlete: Use DEX instead of STR for Climb and Swim
        WELL_KNOWN_FEAT_BONUSES.put("Graceful Athlete", List.of(
                new BonusDef(UnifiedBonusType.CLIMB_SKILL, 0, UnifiedBonusType.UNSPECIFIED_TYPE, AbilityType.DEXTERITY, true),
                new BonusDef(UnifiedBonusType.SWIM_SKILL, 0, UnifiedBonusType.UNSPECIFIED_TYPE, AbilityType.DEXTERITY, true)));

        // Linnorm Style: Use WIS instead of STR for unarmed damage
        WELL_KNOWN_FEAT_BONUSES.put("Linnorm Style", List.of(
                BonusDef.override(UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY, AbilityType.WISDOM)));

        // Diabolical Negotiator: Use INT or WIS (higher) for Diplomacy instead of CHA
        WELL_KNOWN_FEAT_BONUSES.put("Diabolical Negotiator", List.of(
                BonusDef.override(UnifiedBonusType.DIPLOMACY_SKILL, AbilityType.INTELLIGENCE)));

        // Duelist of the Roaring Falls: DEX to damage (Aldori dueling sword)
        WELL_KNOWN_FEAT_BONUSES.put("Duelist Of The Roaring Falls", List.of(
                BonusDef.override(UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY, AbilityType.DEXTERITY)));

        // ===== Skill Stat Override Feats =====
        // These change which ability score is used for specific skill checks

        // Unblinking Flame Feint: Use WIS instead of CHA for Bluff (feint only)
        WELL_KNOWN_FEAT_BONUSES.put("Unblinking Flame Feint", List.of(
                BonusDef.override(UnifiedBonusType.BLUFF_SKILL, AbilityType.WISDOM)));

        // Awe-Inspiring Smash: Use STR instead of CHA for Perform (performance combat)
        WELL_KNOWN_FEAT_BONUSES.put("Awe-Inspiring Smash", List.of(
                BonusDef.override(UnifiedBonusType.PERFORM_SKILL, AbilityType.STRENGTH)));

        // Ironclad Logic: Use INT instead of CHA for associated skill checks
        WELL_KNOWN_FEAT_BONUSES.put("Ironclad Logic", List.of(
                BonusDef.override(UnifiedBonusType.DIPLOMACY_SKILL, AbilityType.INTELLIGENCE)));

        // Whispered Knowledge: +2 enhancement to INT instead of STR (contextual, knowledge-related)
        WELL_KNOWN_FEAT_BONUSES.put("Whispered Knowledge", List.of(
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 2, UnifiedBonusType.ENHANCEMENT_TYPE, AbilityType.INTELLIGENCE)));

        // Bravery In Action: Add bravery bonus to initiative checks
        // (bravery bonus is typically +1 to +5 scaling with fighter level)
        WELL_KNOWN_FEAT_BONUSES.put("Bravery In Action", List.of(
                new BonusDef(UnifiedBonusType.INITIATIVE, 1)));

        // Careful Speaker: +2 Bluff (to fool/pass messages) and +2 Will vs scrying
        WELL_KNOWN_FEAT_BONUSES.put("Careful Speaker", List.of(
                new BonusDef(UnifiedBonusType.BLUFF_SKILL, 2),
                new BonusDef(UnifiedBonusType.WILL_SAVE, 2)));

        // ===== Skill Bonus Feats =====
        // These provide flat bonuses to skill checks

        // Skill Focus: +3 to one skill (+6 at 10 ranks)
        // Generic mapping — specific skill determined at character level
        WELL_KNOWN_FEAT_BONUSES.put("Skill Focus", List.of(
                new BonusDef(UnifiedBonusType.SKILL_CHECK, 3)));

        // Prodigy: +2 to two Craft/Perform/Profession skills
        WELL_KNOWN_FEAT_BONUSES.put("Prodigy", List.of(
                new BonusDef(UnifiedBonusType.CRAFT_SKILL, 2),
                new BonusDef(UnifiedBonusType.PERFORM_SKILL, 2)));

        // Scholar: +2 to two Knowledge skills
        WELL_KNOWN_FEAT_BONUSES.put("Scholar", List.of(
                new BonusDef(UnifiedBonusType.KNOWLEDGE_SKILL, 2)));

        // Breadth of Experience: +2 to all Knowledge and Profession checks
        WELL_KNOWN_FEAT_BONUSES.put("Breadth of Experience", List.of(
                new BonusDef(UnifiedBonusType.KNOWLEDGE_SKILL, 2),
                new BonusDef(UnifiedBonusType.PROFESSION_SKILL, 2)));

        // Master Craftsman: +2 to one Craft or Profession
        WELL_KNOWN_FEAT_BONUSES.put("Master Craftsman", List.of(
                new BonusDef(UnifiedBonusType.CRAFT_SKILL, 2)));

        // Street Smarts: +2 Knowledge (local) and Sense Motive
        WELL_KNOWN_FEAT_BONUSES.put("Street Smarts", List.of(
                new BonusDef(UnifiedBonusType.KNOWLEDGE_LOCAL_SKILL, 2),
                new BonusDef(UnifiedBonusType.SENSE_MOTIVE_SKILL, 2)));

        // Cunning: +1 skill point per Hit Die (marker)
        WELL_KNOWN_FEAT_BONUSES.put("Cunning", List.of(
                new BonusDef(UnifiedBonusType.SKILL_CHECK, 1)));

        // ===== BAB-Scaling Trade-Off Feats =====
        // These scale with BAB: penalty increases by 1 every 4 BAB, bonus by 2 (or 3)

        // Power Attack: -1 attack per 4 BAB, +2 melee damage per 4 BAB
        // At BAB 1: -1/+2, BAB 4: -2/+4, BAB 8: -3/+6, etc.
        WELL_KNOWN_FEAT_BONUSES.put("Power Attack", List.of(
                BonusDef.babScaling(UnifiedBonusType.DERIVED_BONUS_FROM_BAB, 2, 1, 4),     // +2 damage per tier
                BonusDef.babScalingPenalty(UnifiedBonusType.DERIVED_PENALTY_FROM_BAB, 1, 1, 4))); // -1 attack per tier

        // Deadly Aim: -1 ranged attack per 4 BAB, +2 ranged damage per 4 BAB
        WELL_KNOWN_FEAT_BONUSES.put("Deadly Aim", List.of(
                BonusDef.babScaling(UnifiedBonusType.DERIVED_BONUS_FROM_BAB, 2, 1, 4),
                BonusDef.babScalingPenalty(UnifiedBonusType.DERIVED_PENALTY_FROM_BAB, 1, 1, 4)));

        // Piranha Strike: Same as Power Attack but for light weapons
        WELL_KNOWN_FEAT_BONUSES.put("Piranha Strike", List.of(
                BonusDef.babScaling(UnifiedBonusType.DERIVED_BONUS_FROM_BAB, 2, 1, 4),
                BonusDef.babScalingPenalty(UnifiedBonusType.DERIVED_PENALTY_FROM_BAB, 1, 1, 4)));

        // Reckless Rage: Additional -1 attack / +2 damage on top of Power Attack while raging
        WELL_KNOWN_FEAT_BONUSES.put("Reckless Rage", List.of(
                new BonusDef(UnifiedBonusType.DAMAGE_BONUS, 2),
                new BonusDef(UnifiedBonusType.ATTACK, -1)));

        // ===== First-Attack-Only Feats =====

        // Furious Focus: Negates Power Attack penalty on first attack only
        // Modeled as a bonus that cancels the penalty at attack index 0
        WELL_KNOWN_FEAT_BONUSES.put("Furious Focus", List.of(
                BonusDef.babScaling(UnifiedBonusType.DERIVED_BONUS_FROM_BAB, 1, 1, 4))); // Restores the -1/tier penalty on first attack

        // Manyshot: First attack fires two arrows (extra damage die on first attack)
        WELL_KNOWN_FEAT_BONUSES.put("Manyshot", List.of(
                BonusDef.firstAttackOnly(UnifiedBonusType.DAMAGE_BONUS, 0))); // Marker; actual extra arrow is runtime

        // ===== Penalty Trade-Off Feats =====

        // Rapid Shot: One extra ranged attack at -2 to all attack rolls
        WELL_KNOWN_FEAT_BONUSES.put("Rapid Shot", List.of(
                new BonusDef(UnifiedBonusType.ADDITIONAL_MAIN_HAND_ATTACK, 1),
                new BonusDef(UnifiedBonusType.ATTACK, -2)));

        // Lunge: -2 AC for +5 ft reach until next turn
        WELL_KNOWN_FEAT_BONUSES.put("Lunge", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, -2)));

        // Two-Weapon Fighting: Reduces TWF penalties (-2 primary / -2 off-hand with light)
        WELL_KNOWN_FEAT_BONUSES.put("Two-Weapon Fighting", List.of(
                new BonusDef(UnifiedBonusType.ATTACK_PENALTY_ADJUSTMENT_PRIMARY, 2),
                new BonusDef(UnifiedBonusType.ATTACK_PENALTY_ADJUSTMENT_OFF_HAND, 6)));

        // Improved Two-Weapon Fighting: Second off-hand attack at -5
        WELL_KNOWN_FEAT_BONUSES.put("Improved Two-Weapon Fighting", List.of(
                new BonusDef(UnifiedBonusType.ADDITIONAL_OFF_HAND_ATTACK, 1)));

        // Greater Two-Weapon Fighting: Third off-hand attack at -10
        WELL_KNOWN_FEAT_BONUSES.put("Greater Two-Weapon Fighting", List.of(
                new BonusDef(UnifiedBonusType.ADDITIONAL_OFF_HAND_ATTACK, 1)));

        // ===== Level-Scaling Feats =====

        // Arcane Strike: +1 damage, +1 per 5 caster levels (max +5 at CL 20)
        WELL_KNOWN_FEAT_BONUSES.put("Arcane Strike", List.of(
                BonusDef.babScaling(UnifiedBonusType.DERIVED_BONUS_FROM_LEVEL, 1, 1, 5)));

        // ===== Skill Feats with Ability Stacking =====

        // Intimidating Prowess: Add STR mod to Intimidate (in addition to CHA)
        WELL_KNOWN_FEAT_BONUSES.put("Intimidating Prowess", List.of(
                new BonusDef(UnifiedBonusType.INTIMIDATE_SKILL, 0, UnifiedBonusType.UNSPECIFIED_TYPE, AbilityType.STRENGTH)));

        // ===== Vital Strike Chain (extra weapon dice on single attack) =====
        // These are standard-action single attacks with extra weapon damage dice
        // Modeled as first-attack-only damage markers

        // Vital Strike: Roll weapon damage 2x
        WELL_KNOWN_FEAT_BONUSES.put("Vital Strike", List.of(
                BonusDef.firstAttackOnly(UnifiedBonusType.MULTIPLY_FULL, 2)));

        // Improved Vital Strike: Roll weapon damage 3x
        WELL_KNOWN_FEAT_BONUSES.put("Improved Vital Strike", List.of(
                BonusDef.firstAttackOnly(UnifiedBonusType.MULTIPLY_FULL, 3)));

        // Greater Vital Strike: Roll weapon damage 4x
        WELL_KNOWN_FEAT_BONUSES.put("Greater Vital Strike", List.of(
                BonusDef.firstAttackOnly(UnifiedBonusType.MULTIPLY_FULL, 4)));

        // ===== Feats that trigger on specific conditions =====

        // Cornugon Smash: Free Intimidate check when you damage with Power Attack
        // No numeric bonus — marker feat for the trigger
        WELL_KNOWN_FEAT_BONUSES.put("Cornugon Smash", List.of());

        // Hurtful: Swift action melee attack after successful Intimidate in reach
        WELL_KNOWN_FEAT_BONUSES.put("Hurtful", List.of(
                new BonusDef(UnifiedBonusType.ADDITIONAL_MAIN_HAND_ATTACK, 1)));

        // Shatter Defenses: Shaken/frightened foes are flat-footed to your attacks
        // No numeric bonus — condition marker
        WELL_KNOWN_FEAT_BONUSES.put("Shatter Defenses", List.of());

        // Dazzling Display: Intimidate all foes in 30 ft
        // No numeric bonus — action marker
        WELL_KNOWN_FEAT_BONUSES.put("Dazzling Display", List.of());

        // Cleave: Standard action extra attack against adjacent foe
        WELL_KNOWN_FEAT_BONUSES.put("Cleave", List.of(
                new BonusDef(UnifiedBonusType.ADDITIONAL_MAIN_HAND_ATTACK, 1)));

        // Great Cleave: Cleave without limit on additional attacks
        WELL_KNOWN_FEAT_BONUSES.put("Great Cleave", List.of(
                new BonusDef(UnifiedBonusType.ADDITIONAL_MAIN_HAND_ATTACK, 1)));

        // Enforcer: Free Intimidate on nonlethal damage
        WELL_KNOWN_FEAT_BONUSES.put("Enforcer", List.of());

        // Spring Attack: Move + single attack without provoking from target
        WELL_KNOWN_FEAT_BONUSES.put("Spring Attack", List.of());

        // ===== Mounted Combat Feats =====

        // Spirited Charge: Double damage (or triple with lance) on mounted charge
        WELL_KNOWN_FEAT_BONUSES.put("Spirited Charge", List.of(
                BonusDef.firstAttackOnly(UnifiedBonusType.MULTIPLY_FULL, 2)));

        // ===== Two-Weapon/Shield Feats =====

        // Double Slice: Add full STR bonus to off-hand damage (normally half)
        WELL_KNOWN_FEAT_BONUSES.put("Double Slice", List.of(
                BonusDef.override(UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY, AbilityType.STRENGTH)));

        // Shield Master: No penalty on shield bash attacks + shield enhancement to attack/damage
        WELL_KNOWN_FEAT_BONUSES.put("Shield Master", List.of(
                new BonusDef(UnifiedBonusType.ATTACK_PENALTY_ADJUSTMENT_OFF_HAND, 100))); // Effectively removes penalty

        // Bashing Finish: Free shield bash on crit (extra attack)
        WELL_KNOWN_FEAT_BONUSES.put("Bashing Finish", List.of(
                new BonusDef(UnifiedBonusType.ADDITIONAL_OFF_HAND_ATTACK, 1)));

        // ===== Scaling Damage Feats =====

        // Hammer the Gap: +1 damage per consecutive hit (full attack only)
        // First hit = +0, second = +1, third = +2, etc.
        WELL_KNOWN_FEAT_BONUSES.put("Hammer the Gap", List.of(
                new BonusDef(UnifiedBonusType.DAMAGE_BONUS, 1))); // Per-hit scaling marker

        // ===== Ranged Combat Feats =====

        // Precise Shot: Removes -4 penalty for shooting into melee
        WELL_KNOWN_FEAT_BONUSES.put("Precise Shot", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 4))); // Removes -4 melee penalty

        // Far Shot: Range increment penalty reduced from -2 to -1
        WELL_KNOWN_FEAT_BONUSES.put("Far Shot", List.of());

        // Clustered Shots: Total damage before applying DR (no numeric bonus)
        WELL_KNOWN_FEAT_BONUSES.put("Clustered Shots", List.of());

        // ===== Teamwork Feats =====

        // Outflank: Flanking bonus increases to +4 (normally +2)
        WELL_KNOWN_FEAT_BONUSES.put("Outflank", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 4))); // Replaces normal +2 flanking with +4

        // Precise Strike (teamwork): +1d6 precision damage when flanking
        // Note: Name collision handled by CSV row order
        WELL_KNOWN_FEAT_BONUSES.put("Precise Strike", List.of(
                new BonusDef(UnifiedBonusType.DAMAGE_BONUS, 3))); // ~1d6 average

        // Coordinated Maneuvers: +2 competence to all CMB when adjacent to ally with feat
        WELL_KNOWN_FEAT_BONUSES.put("Coordinated Maneuvers", List.of(
                new BonusDef(UnifiedBonusType.CMB, 2, UnifiedBonusType.COMPETENCE_TYPE)));

        // Paired Opportunists: +4 circumstance to AoO against mutually-threatened foes
        WELL_KNOWN_FEAT_BONUSES.put("Paired Opportunists", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 4, UnifiedBonusType.CIRCUMSTANCE_TYPE)));

        // Shield Wall: +2 shield AC when adjacent to ally with shield + this feat
        WELL_KNOWN_FEAT_BONUSES.put("Shield Wall", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 2, UnifiedBonusType.SHIELD_TYPE)));

        // ===== Defensive Feats with Conditions =====

        // Combat Reflexes: Extra AoO per round equal to DEX mod (marker)
        WELL_KNOWN_FEAT_BONUSES.put("Combat Reflexes", List.of());

        // Wind Stance: 20% concealment after moving 5+ ft (no numeric AC bonus)
        WELL_KNOWN_FEAT_BONUSES.put("Wind Stance", List.of());

        // Lightning Stance: 50% concealment after double move/withdraw
        WELL_KNOWN_FEAT_BONUSES.put("Lightning Stance", List.of());
    }

    // ==================== Well-Known Spell Bonuses ====================

    private static final Map<String, List<BonusDef>> WELL_KNOWN_SPELL_BONUSES = new LinkedHashMap<>();
    static {
        // Ability score enhancement spells (+4 enhancement)
        WELL_KNOWN_SPELL_BONUSES.put("Bull's Strength", List.of(
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 4, UnifiedBonusType.ENHANCEMENT_TYPE, AbilityType.STRENGTH)));
        WELL_KNOWN_SPELL_BONUSES.put("Cat's Grace", List.of(
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 4, UnifiedBonusType.ENHANCEMENT_TYPE, AbilityType.DEXTERITY)));
        WELL_KNOWN_SPELL_BONUSES.put("Bear's Endurance", List.of(
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 4, UnifiedBonusType.ENHANCEMENT_TYPE, AbilityType.CONSTITUTION)));
        WELL_KNOWN_SPELL_BONUSES.put("Fox's Cunning", List.of(
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 4, UnifiedBonusType.ENHANCEMENT_TYPE, AbilityType.INTELLIGENCE)));
        WELL_KNOWN_SPELL_BONUSES.put("Owl's Wisdom", List.of(
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 4, UnifiedBonusType.ENHANCEMENT_TYPE, AbilityType.WISDOM)));
        WELL_KNOWN_SPELL_BONUSES.put("Eagle's Splendor", List.of(
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 4, UnifiedBonusType.ENHANCEMENT_TYPE, AbilityType.CHARISMA)));

        // Mass ability score spells (same bonuses)
        WELL_KNOWN_SPELL_BONUSES.put("Mass Bull's Strength", List.of(
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 4, UnifiedBonusType.ENHANCEMENT_TYPE, AbilityType.STRENGTH)));
        WELL_KNOWN_SPELL_BONUSES.put("Mass Cat's Grace", List.of(
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 4, UnifiedBonusType.ENHANCEMENT_TYPE, AbilityType.DEXTERITY)));
        WELL_KNOWN_SPELL_BONUSES.put("Mass Bear's Endurance", List.of(
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 4, UnifiedBonusType.ENHANCEMENT_TYPE, AbilityType.CONSTITUTION)));
        WELL_KNOWN_SPELL_BONUSES.put("Mass Fox's Cunning", List.of(
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 4, UnifiedBonusType.ENHANCEMENT_TYPE, AbilityType.INTELLIGENCE)));
        WELL_KNOWN_SPELL_BONUSES.put("Mass Owl's Wisdom", List.of(
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 4, UnifiedBonusType.ENHANCEMENT_TYPE, AbilityType.WISDOM)));
        WELL_KNOWN_SPELL_BONUSES.put("Mass Eagle's Splendor", List.of(
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 4, UnifiedBonusType.ENHANCEMENT_TYPE, AbilityType.CHARISMA)));

        // AC buff spells
        WELL_KNOWN_SPELL_BONUSES.put("Mage Armor", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 4, UnifiedBonusType.ARMOR_TYPE)));
        WELL_KNOWN_SPELL_BONUSES.put("Shield", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 4, UnifiedBonusType.SHIELD_TYPE)));
        WELL_KNOWN_SPELL_BONUSES.put("Shield of Faith", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 2, UnifiedBonusType.DEFLECTION_TYPE)));
        WELL_KNOWN_SPELL_BONUSES.put("Barkskin", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 2, UnifiedBonusType.ENHANCEMENT_TYPE)));
        WELL_KNOWN_SPELL_BONUSES.put("Magic Vestment", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 1, UnifiedBonusType.ENHANCEMENT_TYPE)));

        // Attack buff spells
        WELL_KNOWN_SPELL_BONUSES.put("Bless", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 1, UnifiedBonusType.MORALE_TYPE)));
        WELL_KNOWN_SPELL_BONUSES.put("Divine Favor", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 1, UnifiedBonusType.LUCK_TYPE),
                new BonusDef(UnifiedBonusType.DAMAGE_BONUS, 1, UnifiedBonusType.LUCK_TYPE)));
        WELL_KNOWN_SPELL_BONUSES.put("Divine Power", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 1, UnifiedBonusType.LUCK_TYPE),
                new BonusDef(UnifiedBonusType.DAMAGE_BONUS, 1, UnifiedBonusType.LUCK_TYPE)));
        WELL_KNOWN_SPELL_BONUSES.put("True Strike", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 20, UnifiedBonusType.INSIGHT_TYPE)));
        WELL_KNOWN_SPELL_BONUSES.put("Magic Weapon", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 1, UnifiedBonusType.ENHANCEMENT_TYPE),
                new BonusDef(UnifiedBonusType.DAMAGE_BONUS, 1, UnifiedBonusType.ENHANCEMENT_TYPE)));
        WELL_KNOWN_SPELL_BONUSES.put("Greater Magic Weapon", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 1, UnifiedBonusType.ENHANCEMENT_TYPE),
                new BonusDef(UnifiedBonusType.DAMAGE_BONUS, 1, UnifiedBonusType.ENHANCEMENT_TYPE)));

        // Multi-bonus buff spells
        WELL_KNOWN_SPELL_BONUSES.put("Prayer", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 1, UnifiedBonusType.LUCK_TYPE),
                new BonusDef(UnifiedBonusType.DAMAGE_BONUS, 1, UnifiedBonusType.LUCK_TYPE),
                new BonusDef(UnifiedBonusType.ALL_SAVES, 1, UnifiedBonusType.LUCK_TYPE),
                new BonusDef(UnifiedBonusType.SKILL_CHECK, 1, UnifiedBonusType.LUCK_TYPE)));
        WELL_KNOWN_SPELL_BONUSES.put("Heroism", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 2, UnifiedBonusType.MORALE_TYPE),
                new BonusDef(UnifiedBonusType.ALL_SAVES, 2, UnifiedBonusType.MORALE_TYPE),
                new BonusDef(UnifiedBonusType.SKILL_CHECK, 2, UnifiedBonusType.MORALE_TYPE)));
        WELL_KNOWN_SPELL_BONUSES.put("Greater Heroism", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 4, UnifiedBonusType.MORALE_TYPE),
                new BonusDef(UnifiedBonusType.ALL_SAVES, 4, UnifiedBonusType.MORALE_TYPE),
                new BonusDef(UnifiedBonusType.SKILL_CHECK, 4, UnifiedBonusType.MORALE_TYPE)));
        WELL_KNOWN_SPELL_BONUSES.put("Good Hope", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 2, UnifiedBonusType.MORALE_TYPE),
                new BonusDef(UnifiedBonusType.DAMAGE_BONUS, 2, UnifiedBonusType.MORALE_TYPE),
                new BonusDef(UnifiedBonusType.ALL_SAVES, 2, UnifiedBonusType.MORALE_TYPE),
                new BonusDef(UnifiedBonusType.SKILL_CHECK, 2, UnifiedBonusType.MORALE_TYPE)));
        WELL_KNOWN_SPELL_BONUSES.put("Haste", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 1),
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 1, UnifiedBonusType.DODGE_TYPE),
                new BonusDef(UnifiedBonusType.REFLEX_SAVE, 1, UnifiedBonusType.DODGE_TYPE),
                new BonusDef(UnifiedBonusType.SPEED, 30)));

        // Save buff spells
        WELL_KNOWN_SPELL_BONUSES.put("Resistance", List.of(
                new BonusDef(UnifiedBonusType.ALL_SAVES, 1)));
        WELL_KNOWN_SPELL_BONUSES.put("Bless Weapon", List.of()); // Enhancement, not a numeric bonus to stats
        WELL_KNOWN_SPELL_BONUSES.put("Aid", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 1, UnifiedBonusType.MORALE_TYPE)));

        // Rage/Strength spells
        WELL_KNOWN_SPELL_BONUSES.put("Rage", List.of(
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 2, UnifiedBonusType.MORALE_TYPE, AbilityType.STRENGTH),
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 2, UnifiedBonusType.MORALE_TYPE, AbilityType.CONSTITUTION),
                new BonusDef(UnifiedBonusType.WILL_SAVE, 1, UnifiedBonusType.MORALE_TYPE)));

        // Size change spells
        WELL_KNOWN_SPELL_BONUSES.put("Enlarge Person", List.of(
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 2, UnifiedBonusType.SIZE_TYPE, AbilityType.STRENGTH)));
        WELL_KNOWN_SPELL_BONUSES.put("Reduce Person", List.of(
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 2, UnifiedBonusType.SIZE_TYPE, AbilityType.DEXTERITY)));
        WELL_KNOWN_SPELL_BONUSES.put("Righteous Might", List.of(
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 4, UnifiedBonusType.SIZE_TYPE, AbilityType.STRENGTH),
                new BonusDef(UnifiedBonusType.ENHANCEMENT, 4, UnifiedBonusType.SIZE_TYPE, AbilityType.CONSTITUTION),
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 2, UnifiedBonusType.NATURAL_TYPE)));

        // Energy resistance spells
        WELL_KNOWN_SPELL_BONUSES.put("Resist Energy", List.of(
                new BonusDef(UnifiedBonusType.FIRE_RESISTANCE, 10)));
        WELL_KNOWN_SPELL_BONUSES.put("Protection from Energy", List.of(
                new BonusDef(UnifiedBonusType.FIRE_RESISTANCE, 12)));
        WELL_KNOWN_SPELL_BONUSES.put("Stoneskin", List.of(
                new BonusDef(UnifiedBonusType.DAMAGE_REDUCTION, 10)));

        // Stealth spells
        WELL_KNOWN_SPELL_BONUSES.put("Invisibility", List.of(
                new BonusDef(UnifiedBonusType.STEALTH_SKILL, 20)));
        WELL_KNOWN_SPELL_BONUSES.put("Greater Invisibility", List.of(
                new BonusDef(UnifiedBonusType.STEALTH_SKILL, 20)));

        // Guidance
        WELL_KNOWN_SPELL_BONUSES.put("Guidance", List.of(
                new BonusDef(UnifiedBonusType.ATTACK, 1, UnifiedBonusType.COMPETENCE_TYPE)));

        // Protection spells
        WELL_KNOWN_SPELL_BONUSES.put("Protection from Evil", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 2, UnifiedBonusType.DEFLECTION_TYPE),
                new BonusDef(UnifiedBonusType.ALL_SAVES, 2)));
        WELL_KNOWN_SPELL_BONUSES.put("Protection from Good", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 2, UnifiedBonusType.DEFLECTION_TYPE),
                new BonusDef(UnifiedBonusType.ALL_SAVES, 2)));
        WELL_KNOWN_SPELL_BONUSES.put("Protection from Chaos", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 2, UnifiedBonusType.DEFLECTION_TYPE),
                new BonusDef(UnifiedBonusType.ALL_SAVES, 2)));
        WELL_KNOWN_SPELL_BONUSES.put("Protection from Law", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 2, UnifiedBonusType.DEFLECTION_TYPE),
                new BonusDef(UnifiedBonusType.ALL_SAVES, 2)));
        WELL_KNOWN_SPELL_BONUSES.put("Magic Circle against Evil", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 2, UnifiedBonusType.DEFLECTION_TYPE),
                new BonusDef(UnifiedBonusType.ALL_SAVES, 2)));
        WELL_KNOWN_SPELL_BONUSES.put("Magic Circle against Good", List.of(
                new BonusDef(UnifiedBonusType.ARMOR_CLASS, 2, UnifiedBonusType.DEFLECTION_TYPE),
                new BonusDef(UnifiedBonusType.ALL_SAVES, 2)));

        // Spell resistance
        WELL_KNOWN_SPELL_BONUSES.put("Spell Resistance", List.of(
                new BonusDef(UnifiedBonusType.SPELL_RESISTANCE, 12)));
    }

    // ==================== Ability Name -> AbilityType ====================

    private static final Map<String, AbilityType> ABILITY_MAP = new LinkedHashMap<>();
    static {
        ABILITY_MAP.put("strength", AbilityType.STRENGTH);
        ABILITY_MAP.put("str", AbilityType.STRENGTH);
        ABILITY_MAP.put("dexterity", AbilityType.DEXTERITY);
        ABILITY_MAP.put("dex", AbilityType.DEXTERITY);
        ABILITY_MAP.put("constitution", AbilityType.CONSTITUTION);
        ABILITY_MAP.put("con", AbilityType.CONSTITUTION);
        ABILITY_MAP.put("intelligence", AbilityType.INTELLIGENCE);
        ABILITY_MAP.put("int", AbilityType.INTELLIGENCE);
        ABILITY_MAP.put("wisdom", AbilityType.WISDOM);
        ABILITY_MAP.put("wis", AbilityType.WISDOM);
        ABILITY_MAP.put("charisma", AbilityType.CHARISMA);
        ABILITY_MAP.put("cha", AbilityType.CHARISMA);
    }

    // Target keyword -> override bonus type for "use X instead of Y" patterns
    private static final Map<String, UnifiedBonusType> OVERRIDE_TARGET_MAP = new LinkedHashMap<>();
    static {
        OVERRIDE_TARGET_MAP.put("initiative", UnifiedBonusType.INITIATIVE_BONUS_OVERRIDE);
        OVERRIDE_TARGET_MAP.put("will sav", UnifiedBonusType.WILL_SAVE_STAT_OVERRIDE);
        OVERRIDE_TARGET_MAP.put("reflex sav", UnifiedBonusType.REFLEX_SAVE_STAT_OVERRIDE);
        OVERRIDE_TARGET_MAP.put("fortitude sav", UnifiedBonusType.FORTITUDE_SAVE_STAT_OVERRIDE);
        OVERRIDE_TARGET_MAP.put("attack roll", UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY);
        OVERRIDE_TARGET_MAP.put("attack", UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY);
        OVERRIDE_TARGET_MAP.put("damage roll", UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY);
        OVERRIDE_TARGET_MAP.put("damage", UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY);
        OVERRIDE_TARGET_MAP.put("cmb", UnifiedBonusType.FINESSE);
        OVERRIDE_TARGET_MAP.put("combat maneuver bonus", UnifiedBonusType.FINESSE);
        OVERRIDE_TARGET_MAP.put("combat maneuver check", UnifiedBonusType.FINESSE);
    }

    // ==================== Regex Patterns ====================

    // Matches: "+N [optional category] bonus to/on [target text]"
    private static final Pattern BONUS_PATTERN = Pattern.compile(
            "\\+(\\d+)\\s+" +
            "(?:(dodge|morale|competence|insight|luck|sacred|profane|enhancement|circumstance|" +
            "alchemical|racial|armor|shield|deflection|natural\\s*armor|natural|size|resistance)\\s+)?" +
            "bonus(?:es)?\\s+(?:to|on)\\s+(?:your\\s+|all\\s+)?(.+?)(?=\\.|,\\s+(?:and\\s+)?\\+|$)",
            Pattern.CASE_INSENSITIVE);

    // Matches: "gain +N hit points" or "+N hit points"
    private static final Pattern HP_PATTERN = Pattern.compile(
            "\\+(\\d+)\\s+hit\\s+points?",
            Pattern.CASE_INSENSITIVE);

    // Matches: "use your X modifier instead of your Y modifier" or
    //          "you can use your X modifier instead of your Y"
    //          "add your X modifier instead of your Y"
    //          "your X modifier instead of your Y modifier"
    private static final Pattern STAT_OVERRIDE_PATTERN = Pattern.compile(
            "(?:use|add|apply)\\s+(?:your\\s+|his\\s+|her\\s+)?" +
            "(strength|dexterity|constitution|intelligence|wisdom|charisma)" +
            "\\s+(?:modifier|bonus)\\s+" +
            "(?:instead\\s+of|in\\s+place\\s+of|rather\\s+than)\\s+" +
            "(?:your\\s+|his\\s+|her\\s+)?" +
            "(strength|dexterity|constitution|intelligence|wisdom|charisma)" +
            "(?:\\s+(?:modifier|bonus))?",
            Pattern.CASE_INSENSITIVE);

    // Matches: "your X modifier instead of your Y modifier on/to [target]"
    //          (catches the reversed pattern where the context comes after)
    private static final Pattern STAT_OVERRIDE_ON_TARGET_PATTERN = Pattern.compile(
            "(strength|dexterity|constitution|intelligence|wisdom|charisma)" +
            "\\s+(?:modifier|bonus)\\s+" +
            "(?:instead\\s+of|in\\s+place\\s+of)\\s+" +
            "(?:your\\s+|his\\s+|her\\s+)?" +
            "(strength|dexterity|constitution|intelligence|wisdom|charisma)" +
            "\\s+(?:modifier|bonus)?" +
            "\\s*(?:on|to|for|when|while)?\\s*" +
            "(.+?)(?:\\.|,|;|$)",
            Pattern.CASE_INSENSITIVE);

    // Matches: "X modifier to adjust Initiative checks instead of your Y modifier"
    //          (Noble Scion pattern)
    private static final Pattern STAT_OVERRIDE_ADJUST_PATTERN = Pattern.compile(
            "(strength|dexterity|constitution|intelligence|wisdom|charisma)" +
            "\\s+(?:modifier|bonus)\\s+" +
            "(?:to\\s+adjust|on|to)\\s+" +
            "(.+?)\\s+" +
            "(?:checks?\\s+)?" +
            "(?:instead\\s+of|in\\s+place\\s+of|rather\\s+than)\\s+" +
            "(?:your\\s+|his\\s+|her\\s+)?" +
            "(strength|dexterity|constitution|intelligence|wisdom|charisma)",
            Pattern.CASE_INSENSITIVE);

    // Matches: "add your X instead of your Y" (short form without "modifier")
    private static final Pattern STAT_OVERRIDE_SHORT_PATTERN = Pattern.compile(
            "(?:use|add|apply|substitute)\\s+(?:your\\s+|his\\s+|her\\s+)?" +
            "(strength|dexterity|constitution|intelligence|wisdom|charisma)" +
            "\\s+(?:instead\\s+of|in\\s+place\\s+of|rather\\s+than)\\s+" +
            "(?:your\\s+|his\\s+|her\\s+)?" +
            "(strength|dexterity|constitution|intelligence|wisdom|charisma)",
            Pattern.CASE_INSENSITIVE);

    // ==================== Public Methods ====================

    /**
     * Populate bonuses for all feats that don't already have bonuses.
     * Uses well-known feat mappings first, then regex parsing of benefit text.
     *
     * @return Summary of population results
     */
    @Transactional
    public Map<String, Object> populateFeatBonuses() {
        logger.info("Starting feat bonus auto-population...");
        long startTime = System.currentTimeMillis();

        List<Feat> feats = featRepository.findAllWithBonuses();
        int totalFeats = feats.size();
        int featsWithExistingBonuses = 0;
        int featsPopulated = 0;
        int bonusesCreated = 0;
        int wellKnownMatches = 0;
        int regexMatches = 0;
        List<String> populatedFeatNames = new ArrayList<>();

        for (int i = 0; i < feats.size(); i++) {
            Feat feat = feats.get(i);
            boolean hasExistingBonuses = feat.getBonuses() != null && !feat.getBonuses().isEmpty();

            // Build set of existing bonus keys for dedup
            Set<String> existingKeys = new HashSet<>();
            if (hasExistingBonuses) {
                for (UnifiedBonus b : feat.getBonuses()) {
                    String key = b.getBonusType() + ":" + b.getAmount() + ":" + (b.getDirectAbilityType() != null ? b.getDirectAbilityType() : "NONE");
                    existingKeys.add(key);
                }
            }

            // Try well-known feat mapping first
            List<BonusDef> wellKnownDefs = WELL_KNOWN_FEAT_BONUSES.get(feat.getName());
            boolean fromWellKnown = wellKnownDefs != null;

            List<BonusDef> bonusDefs;
            if (wellKnownDefs != null) {
                // Filter to only non-override, non-conditional defs not already present
                bonusDefs = new ArrayList<>();
                for (BonusDef def : wellKnownDefs) {
                    if (def.isOverride || def.hasConditionalFields()) continue;
                    String key = def.target + ":" + def.amount + ":" + (def.abilityType != null ? def.abilityType : "NONE");
                    if (!existingKeys.contains(key)) {
                        bonusDefs.add(def);
                    }
                }
            } else if (!hasExistingBonuses) {
                // Fall back to regex parsing only for feats without any bonuses
                String benefit = feat.getBenefit();
                bonusDefs = (benefit != null && !benefit.isEmpty()) ? parseBonusText(benefit) : null;
            } else {
                featsWithExistingBonuses++;
                continue;
            }

            if (bonusDefs != null && !bonusDefs.isEmpty()) {
                for (BonusDef def : bonusDefs) {
                    UnifiedBonus bonus = buildBonus(def, BonusSourceType.FEAT);
                    bonus.setFeat(feat);
                    entityManager.persist(bonus);
                    bonusesCreated++;
                }
                featsPopulated++;
                if (fromWellKnown) {
                    wellKnownMatches++;
                } else {
                    regexMatches++;
                }
                populatedFeatNames.add(feat.getName());

                // Batch flush for memory management
                if (bonusesCreated % BATCH_SIZE == 0) {
                    entityManager.flush();
                    entityManager.clear();
                    logger.debug("Flushed batch at {} bonuses created, {} feats populated", bonusesCreated, featsPopulated);
                }
            } else if (hasExistingBonuses) {
                featsWithExistingBonuses++;
            }
        }

        entityManager.flush();

        long duration = System.currentTimeMillis() - startTime;
        logger.info("Feat bonus population complete: {} feats populated ({} well-known, {} regex), {} bonuses created, {} already had bonuses, {}ms",
                featsPopulated, wellKnownMatches, regexMatches, bonusesCreated, featsWithExistingBonuses, duration);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("totalFeats", totalFeats);
        result.put("featsAlreadyWithBonuses", featsWithExistingBonuses);
        result.put("featsPopulated", featsPopulated);
        result.put("bonusesCreated", bonusesCreated);
        result.put("wellKnownMatches", wellKnownMatches);
        result.put("regexMatches", regexMatches);
        result.put("durationMs", duration);
        result.put("populatedFeats", populatedFeatNames);
        return result;
    }

    /**
     * Populate bonuses for all spells that don't already have bonuses.
     * Uses well-known spell mappings first, then regex parsing of description text.
     *
     * @return Summary of population results
     */
    @Transactional
    public Map<String, Object> populateSpellBonuses() {
        logger.info("Starting spell bonus auto-population...");
        long startTime = System.currentTimeMillis();

        List<Spell> spells = spellRepository.findAllWithBonuses();
        int totalSpells = spells.size();
        int spellsWithExistingBonuses = 0;
        int spellsPopulated = 0;
        int bonusesCreated = 0;
        int wellKnownMatches = 0;
        int regexMatches = 0;
        List<String> populatedSpellNames = new ArrayList<>();

        for (int i = 0; i < spells.size(); i++) {
            Spell spell = spells.get(i);

            // Skip spells that already have bonuses
            if (spell.getBonuses() != null && !spell.getBonuses().isEmpty()) {
                spellsWithExistingBonuses++;
                continue;
            }

            // Try well-known spell mapping first
            List<BonusDef> bonusDefs = WELL_KNOWN_SPELL_BONUSES.get(spell.getName());
            boolean fromWellKnown = bonusDefs != null;

            // Fall back to regex parsing of description text
            if (bonusDefs == null || bonusDefs.isEmpty()) {
                String description = spell.getDescription();
                if (description != null && !description.isEmpty()) {
                    bonusDefs = parseBonusText(description);
                }
            }

            if (bonusDefs != null && !bonusDefs.isEmpty()) {
                for (BonusDef def : bonusDefs) {
                    UnifiedBonus bonus = buildBonus(def, BonusSourceType.BUFF);
                    bonus.setSpell(spell);
                    entityManager.persist(bonus);
                    bonusesCreated++;
                }
                spellsPopulated++;
                if (fromWellKnown) {
                    wellKnownMatches++;
                } else {
                    regexMatches++;
                }
                populatedSpellNames.add(spell.getName());

                if (bonusesCreated % BATCH_SIZE == 0) {
                    entityManager.flush();
                    entityManager.clear();
                    logger.debug("Flushed batch at {} bonuses created, {} spells populated", bonusesCreated, spellsPopulated);
                }
            }
        }

        entityManager.flush();

        long duration = System.currentTimeMillis() - startTime;
        logger.info("Spell bonus population complete: {} spells populated ({} well-known, {} regex), {} bonuses created, {} already had bonuses, {}ms",
                spellsPopulated, wellKnownMatches, regexMatches, bonusesCreated, spellsWithExistingBonuses, duration);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("totalSpells", totalSpells);
        result.put("spellsAlreadyWithBonuses", spellsWithExistingBonuses);
        result.put("spellsPopulated", spellsPopulated);
        result.put("bonusesCreated", bonusesCreated);
        result.put("wellKnownMatches", wellKnownMatches);
        result.put("regexMatches", regexMatches);
        result.put("durationMs", duration);
        result.put("populatedSpells", populatedSpellNames);
        return result;
    }

    /**
     * Populate bonuses for both feats and spells.
     */
    @Transactional
    public Map<String, Object> populateAll() {
        Map<String, Object> featResult = populateFeatBonuses();
        Map<String, Object> spellResult = populateSpellBonuses();

        Map<String, Object> combined = new LinkedHashMap<>();
        combined.put("success", true);
        combined.put("feats", featResult);
        combined.put("spells", spellResult);
        return combined;
    }

    /**
     * Populate stat override bonuses for feats that already have bonuses but are
     * missing override entries. This is a targeted pass that runs after the initial
     * populateFeatBonuses() and adds override bonuses from:
     *   1. Well-known feat override mappings
     *   2. Regex parsing of "use X instead of Y" patterns in benefit text
     *
     * Only adds override bonuses — skips feats that already have an override bonus
     * of the same type.
     */
    @Transactional
    public Map<String, Object> populateOverrideBonuses() {
        logger.info("Starting stat override bonus population...");
        long startTime = System.currentTimeMillis();

        List<Feat> feats = featRepository.findAllWithBonuses();
        int totalFeats = feats.size();
        int featsUpdated = 0;
        int overridesCreated = 0;
        int alreadyHadOverride = 0;
        List<String> updatedFeatNames = new ArrayList<>();

        for (Feat feat : feats) {
            // Collect existing bonus (type, abilityType) pairs for dedup
            Set<String> existingBonusKeys = new HashSet<>();
            if (feat.getBonuses() != null) {
                for (UnifiedBonus b : feat.getBonuses()) {
                    String key = b.getBonusType() + ":" + (b.getDirectAbilityType() != null ? b.getDirectAbilityType() : "NONE");
                    existingBonusKeys.add(key);
                }
            }

            // Collect override defs from well-known mappings
            List<BonusDef> overrideDefs = new ArrayList<>();
            List<BonusDef> wellKnownDefs = WELL_KNOWN_FEAT_BONUSES.get(feat.getName());
            boolean hasWellKnownOverrides = false;
            if (wellKnownDefs != null) {
                for (BonusDef def : wellKnownDefs) {
                    if (def.isOverride) {
                        hasWellKnownOverrides = true;
                        String key = def.target + ":" + (def.abilityType != null ? def.abilityType : "NONE");
                        if (!existingBonusKeys.contains(key)) {
                            overrideDefs.add(def);
                        }
                    }
                }
            }

            // Only fall back to regex if no well-known override mappings exist for this feat
            if (overrideDefs.isEmpty() && !hasWellKnownOverrides) {
                String benefit = feat.getBenefit();
                if (benefit != null && !benefit.isEmpty()) {
                    List<BonusDef> parsedOverrides = parseStatOverrides(benefit);
                    for (BonusDef def : parsedOverrides) {
                        String key = def.target + ":" + (def.abilityType != null ? def.abilityType : "NONE");
                        if (!existingBonusKeys.contains(key)) {
                            overrideDefs.add(def);
                        }
                    }
                }
            }

            if (!overrideDefs.isEmpty()) {
                for (BonusDef def : overrideDefs) {
                    UnifiedBonus bonus = buildBonus(def, BonusSourceType.FEAT);
                    bonus.setFeat(feat);
                    entityManager.persist(bonus);
                    overridesCreated++;
                }
                featsUpdated++;
                updatedFeatNames.add(feat.getName());

                if (overridesCreated % BATCH_SIZE == 0) {
                    entityManager.flush();
                    entityManager.clear();
                }
            } else if (!existingBonusKeys.isEmpty()) {
                alreadyHadOverride++;
            }
        }

        entityManager.flush();

        long duration = System.currentTimeMillis() - startTime;
        logger.info("Override bonus population complete: {} feats updated, {} overrides created, {} already had overrides, {}ms",
                featsUpdated, overridesCreated, alreadyHadOverride, duration);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("totalFeats", totalFeats);
        result.put("featsUpdated", featsUpdated);
        result.put("overridesCreated", overridesCreated);
        result.put("alreadyHadOverrides", alreadyHadOverride);
        result.put("durationMs", duration);
        result.put("updatedFeats", updatedFeatNames);
        return result;
    }

    /**
     * Check if a UnifiedBonusType is an override/meta type.
     */
    private boolean isOverrideType(UnifiedBonusType type) {
        return type == UnifiedBonusType.INITIATIVE_BONUS_OVERRIDE
                || type == UnifiedBonusType.WILL_SAVE_STAT_OVERRIDE
                || type == UnifiedBonusType.REFLEX_SAVE_STAT_OVERRIDE
                || type == UnifiedBonusType.FORTITUDE_SAVE_STAT_OVERRIDE
                || type == UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY
                || type == UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY
                || type == UnifiedBonusType.DEX_ATTACK
                || type == UnifiedBonusType.FINESSE;
    }

    /**
     * Check if a UnifiedBonusType is a conditional/scaling type
     * (BAB-scaling, level-scaling, extra attacks, penalty adjustments).
     */
    private boolean isConditionalType(UnifiedBonusType type) {
        return type == UnifiedBonusType.DERIVED_BONUS_FROM_BAB
                || type == UnifiedBonusType.DERIVED_PENALTY_FROM_BAB
                || type == UnifiedBonusType.DERIVED_BONUS_FROM_LEVEL
                || type == UnifiedBonusType.DERIVED_PENALTY_FROM_LEVEL
                || type == UnifiedBonusType.ADDITIONAL_MAIN_HAND_ATTACK
                || type == UnifiedBonusType.ADDITIONAL_OFF_HAND_ATTACK
                || type == UnifiedBonusType.ATTACK_PENALTY_ADJUSTMENT_PRIMARY
                || type == UnifiedBonusType.ATTACK_PENALTY_ADJUSTMENT_OFF_HAND
                || type == UnifiedBonusType.MULTIPLY_FULL;
    }

    /**
     * Populate conditional/scaling bonuses for feats that have special requirements
     * like first-attack-only, BAB-scaling, penalty trade-offs, or extra attacks.
     * Adds bonuses from well-known mappings to feats even if they already have
     * simple bonuses — only skips if the feat already has a conditional bonus of
     * the same type.
     */
    @Transactional
    public Map<String, Object> populateConditionalBonuses() {
        logger.info("Starting conditional/scaling bonus population...");
        long startTime = System.currentTimeMillis();

        List<Feat> feats = featRepository.findAllWithBonuses();
        int totalFeats = feats.size();
        int featsUpdated = 0;
        int conditionalsCreated = 0;
        int alreadyHadConditional = 0;
        List<String> updatedFeatNames = new ArrayList<>();

        for (Feat feat : feats) {
            // Collect existing conditional bonus types for this feat
            Set<UnifiedBonusType> existingConditionalTypes = new HashSet<>();
            boolean hasApplicableAttackIndex = false;
            if (feat.getBonuses() != null) {
                for (UnifiedBonus b : feat.getBonuses()) {
                    if (isConditionalType(b.getBonusType())) {
                        existingConditionalTypes.add(b.getBonusType());
                    }
                    if (b.getApplicableAttackIndex() != null && b.getApplicableAttackIndex() >= 0) {
                        hasApplicableAttackIndex = true;
                    }
                }
            }

            // Only use well-known mappings for conditional bonuses
            List<BonusDef> conditionalDefs = new ArrayList<>();
            List<BonusDef> wellKnownDefs = WELL_KNOWN_FEAT_BONUSES.get(feat.getName());
            if (wellKnownDefs != null) {
                for (BonusDef def : wellKnownDefs) {
                    // Include if it has conditional fields or is a conditional type
                    boolean isConditional = def.hasConditionalFields() || isConditionalType(def.target);
                    if (isConditional && !existingConditionalTypes.contains(def.target)) {
                        // For first-attack-only, also check if any bonus already has applicableAttackIndex set
                        if (def.applicableAttackIndex >= 0 && hasApplicableAttackIndex) {
                            continue;
                        }
                        conditionalDefs.add(def);
                    }
                }
            }

            if (!conditionalDefs.isEmpty()) {
                for (BonusDef def : conditionalDefs) {
                    UnifiedBonus bonus = buildBonus(def, BonusSourceType.FEAT);
                    bonus.setFeat(feat);
                    entityManager.persist(bonus);
                    conditionalsCreated++;
                }
                featsUpdated++;
                updatedFeatNames.add(feat.getName());

                if (conditionalsCreated % BATCH_SIZE == 0) {
                    entityManager.flush();
                    entityManager.clear();
                }
            } else if (!existingConditionalTypes.isEmpty()) {
                alreadyHadConditional++;
            }
        }

        entityManager.flush();

        long duration = System.currentTimeMillis() - startTime;
        logger.info("Conditional bonus population complete: {} feats updated, {} conditionals created, {} already had conditionals, {}ms",
                featsUpdated, conditionalsCreated, alreadyHadConditional, duration);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("totalFeats", totalFeats);
        result.put("featsUpdated", featsUpdated);
        result.put("conditionalsCreated", conditionalsCreated);
        result.put("alreadyHadConditionals", alreadyHadConditional);
        result.put("durationMs", duration);
        result.put("updatedFeats", updatedFeatNames);
        return result;
    }

    // ==================== Parsing Logic ====================

    /**
     * Parse bonus text (feat benefit or spell description) to extract bonus definitions.
     * Returns a list of identified bonuses, or empty list if none found.
     */
    List<BonusDef> parseBonusText(String text) {
        if (text == null || text.isEmpty()) {
            return Collections.emptyList();
        }

        List<BonusDef> results = new ArrayList<>();
        String normalizedText = text.toLowerCase();

        // Check for HP pattern first ("+N hit points")
        Matcher hpMatcher = HP_PATTERN.matcher(text);
        if (hpMatcher.find()) {
            int amount = Integer.parseInt(hpMatcher.group(1));
            results.add(new BonusDef(UnifiedBonusType.HIT_POINTS, amount));
        }

        // Parse generic "+N [category] bonus to/on [target]" patterns
        Matcher bonusMatcher = BONUS_PATTERN.matcher(text);
        while (bonusMatcher.find()) {
            int amount = Integer.parseInt(bonusMatcher.group(1));
            String categoryStr = bonusMatcher.group(2);
            String targetText = bonusMatcher.group(3).trim().toLowerCase();

            UnifiedBonusType stackingCategory = UnifiedBonusType.UNSPECIFIED_TYPE;
            if (categoryStr != null && !categoryStr.isEmpty()) {
                stackingCategory = CATEGORY_MAP.getOrDefault(
                        categoryStr.toLowerCase().trim(), UnifiedBonusType.UNSPECIFIED_TYPE);
            }

            // Parse target text to identify what the bonus applies to
            List<BonusDef> parsed = parseTargetText(targetText, amount, stackingCategory);
            results.addAll(parsed);
        }

        // Parse stat override patterns ("use X instead of Y")
        results.addAll(parseStatOverrides(text));

        return results;
    }

    /**
     * Parse stat override patterns from text.
     * Looks for "use X instead of Y" type patterns and maps them to override BonusDefs.
     * Tries 4 patterns in priority order:
     *   1. STAT_OVERRIDE_ADJUST_PATTERN — "X modifier to adjust [target] instead of Y" (e.g., Noble Scion)
     *   2. STAT_OVERRIDE_ON_TARGET_PATTERN — "X modifier instead of Y on/to [target]"
     *   3. STAT_OVERRIDE_PATTERN — "use X modifier instead of Y modifier" (no explicit target)
     *   4. STAT_OVERRIDE_SHORT_PATTERN — "use X instead of Y" (abbreviated form)
     */
    private List<BonusDef> parseStatOverrides(String text) {
        List<BonusDef> results = new ArrayList<>();
        String lowerText = text.toLowerCase();

        // Pattern 3: "X modifier to adjust [target] checks instead of Y"
        // Groups: 1=substitute ability, 2=target context, 3=replaced ability
        Matcher adjustMatcher = STAT_OVERRIDE_ADJUST_PATTERN.matcher(text);
        while (adjustMatcher.find()) {
            AbilityType substituteAbility = ABILITY_MAP.get(adjustMatcher.group(1).toLowerCase());
            String targetContext = adjustMatcher.group(2).toLowerCase().trim();
            AbilityType replacedAbility = ABILITY_MAP.get(adjustMatcher.group(3).toLowerCase());

            if (substituteAbility != null && replacedAbility != null) {
                UnifiedBonusType overrideType = resolveOverrideTarget(targetContext);
                if (overrideType == null) {
                    overrideType = inferOverrideFromReplacedAbility(replacedAbility, targetContext);
                }
                if (overrideType != null) {
                    results.add(BonusDef.override(overrideType, substituteAbility));
                }
            }
        }

        if (!results.isEmpty()) return results;

        // Pattern 2: "X modifier instead of Y modifier on/to [target]"
        // Groups: 1=substitute ability, 2=replaced ability, 3=target context
        Matcher onTargetMatcher = STAT_OVERRIDE_ON_TARGET_PATTERN.matcher(text);
        while (onTargetMatcher.find()) {
            AbilityType substituteAbility = ABILITY_MAP.get(onTargetMatcher.group(1).toLowerCase());
            AbilityType replacedAbility = ABILITY_MAP.get(onTargetMatcher.group(2).toLowerCase());
            String targetContext = onTargetMatcher.group(3).toLowerCase().trim();

            if (substituteAbility != null && replacedAbility != null) {
                UnifiedBonusType overrideType = resolveOverrideTarget(targetContext);
                if (overrideType == null) {
                    overrideType = inferOverrideFromReplacedAbility(replacedAbility, targetContext);
                }
                if (overrideType != null) {
                    results.add(BonusDef.override(overrideType, substituteAbility));
                }
            }
        }

        if (!results.isEmpty()) return results;

        // Pattern 1: "use X modifier instead of Y modifier" (no explicit target)
        // Groups: 1=substitute ability, 2=replaced ability
        Matcher overrideMatcher = STAT_OVERRIDE_PATTERN.matcher(text);
        while (overrideMatcher.find()) {
            AbilityType substituteAbility = ABILITY_MAP.get(overrideMatcher.group(1).toLowerCase());
            AbilityType replacedAbility = ABILITY_MAP.get(overrideMatcher.group(2).toLowerCase());

            if (substituteAbility != null && replacedAbility != null) {
                // No explicit target — infer from context using the replaced ability
                // and any keywords in the surrounding text
                UnifiedBonusType overrideType = inferOverrideFromContext(lowerText, replacedAbility);
                if (overrideType != null) {
                    results.add(BonusDef.override(overrideType, substituteAbility));
                }
            }
        }

        if (!results.isEmpty()) return results;

        // Pattern 4: "use X instead of Y" (short form)
        // Groups: 1=substitute ability, 2=replaced ability
        Matcher shortMatcher = STAT_OVERRIDE_SHORT_PATTERN.matcher(text);
        while (shortMatcher.find()) {
            AbilityType substituteAbility = ABILITY_MAP.get(shortMatcher.group(1).toLowerCase());
            AbilityType replacedAbility = ABILITY_MAP.get(shortMatcher.group(2).toLowerCase());

            if (substituteAbility != null && replacedAbility != null) {
                UnifiedBonusType overrideType = inferOverrideFromContext(lowerText, replacedAbility);
                if (overrideType != null) {
                    results.add(BonusDef.override(overrideType, substituteAbility));
                }
            }
        }

        return results;
    }

    /**
     * Resolve an explicit target context string to an override UnifiedBonusType.
     * Checks OVERRIDE_TARGET_MAP and SKILL_MAP for matches.
     */
    private UnifiedBonusType resolveOverrideTarget(String targetContext) {
        // Check override-specific targets first (initiative, saves, attack, damage, CMB)
        for (Map.Entry<String, UnifiedBonusType> entry : OVERRIDE_TARGET_MAP.entrySet()) {
            if (targetContext.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        // Check if it's a skill override
        for (Map.Entry<String, UnifiedBonusType> entry : SKILL_MAP.entrySet()) {
            if (targetContext.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    /**
     * Infer the override target from the replaced ability and surrounding text context.
     * Used when no explicit target is stated (patterns 1 and 4).
     */
    private UnifiedBonusType inferOverrideFromContext(String lowerText, AbilityType replacedAbility) {
        // Check for explicit target keywords in the surrounding text
        if (lowerText.contains("initiative")) {
            return UnifiedBonusType.INITIATIVE_BONUS_OVERRIDE;
        }
        if (lowerText.contains("will sav")) {
            return UnifiedBonusType.WILL_SAVE_STAT_OVERRIDE;
        }
        if (lowerText.contains("reflex sav")) {
            return UnifiedBonusType.REFLEX_SAVE_STAT_OVERRIDE;
        }
        if (lowerText.contains("fortitude sav")) {
            return UnifiedBonusType.FORTITUDE_SAVE_STAT_OVERRIDE;
        }
        if (lowerText.contains("attack roll") || lowerText.contains("attack bonus")) {
            return UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY;
        }
        if (lowerText.contains("damage roll") || lowerText.contains("damage bonus")) {
            return UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY;
        }
        if (lowerText.contains("combat maneuver") || lowerText.contains("cmb")) {
            return UnifiedBonusType.FINESSE;
        }
        // Check for skill mentions
        for (Map.Entry<String, UnifiedBonusType> entry : SKILL_MAP.entrySet()) {
            if (lowerText.contains(entry.getKey())) {
                return entry.getValue();
            }
        }

        // Fallback: infer from which ability is being replaced
        return inferOverrideFromReplacedAbility(replacedAbility, lowerText);
    }

    /**
     * Infer override type from which ability is being replaced.
     * DEX replaced → likely initiative or attack; STR replaced → likely attack or CMB.
     */
    private UnifiedBonusType inferOverrideFromReplacedAbility(AbilityType replacedAbility, String context) {
        switch (replacedAbility) {
            case DEXTERITY:
                if (context.contains("initiative")) return UnifiedBonusType.INITIATIVE_BONUS_OVERRIDE;
                if (context.contains("damage")) return UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY;
                if (context.contains("attack")) return UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY;
                // DEX is used for initiative and ranged attacks — default to initiative if ambiguous
                return UnifiedBonusType.INITIATIVE_BONUS_OVERRIDE;
            case STRENGTH:
                if (context.contains("damage")) return UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY;
                if (context.contains("attack")) return UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY;
                if (context.contains("cmb") || context.contains("combat maneuver")) return UnifiedBonusType.FINESSE;
                // STR is used for melee attack — default to attack if ambiguous
                return UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY;
            case WISDOM:
                if (context.contains("will")) return UnifiedBonusType.WILL_SAVE_STAT_OVERRIDE;
                return null; // WIS being replaced is uncommon, don't guess
            case CONSTITUTION:
                if (context.contains("fortitude") || context.contains("fort")) return UnifiedBonusType.FORTITUDE_SAVE_STAT_OVERRIDE;
                return null;
            default:
                return null;
        }
    }

    /**
     * Parse the target portion of a bonus text to identify specific bonus targets.
     * Handles compound targets like "Acrobatics and Fly skill checks".
     */
    private List<BonusDef> parseTargetText(String targetText, int amount, UnifiedBonusType stackingCategory) {
        List<BonusDef> results = new ArrayList<>();

        // Check for saving throws
        if (targetText.contains("saving throw") || targetText.contains("saves")) {
            if (targetText.contains("fortitude")) {
                results.add(new BonusDef(UnifiedBonusType.FORTITUDE_SAVE, amount, stackingCategory));
            } else if (targetText.contains("reflex")) {
                results.add(new BonusDef(UnifiedBonusType.REFLEX_SAVE, amount, stackingCategory));
            } else if (targetText.contains("will")) {
                results.add(new BonusDef(UnifiedBonusType.WILL_SAVE, amount, stackingCategory));
            } else {
                // "all saving throws"
                results.add(new BonusDef(UnifiedBonusType.ALL_SAVES, amount, stackingCategory));
            }
            return results;
        }

        // Check for AC
        if (targetText.contains("ac") || targetText.contains("armor class")) {
            results.add(new BonusDef(UnifiedBonusType.ARMOR_CLASS, amount, stackingCategory));
            return results;
        }

        // Check for attack rolls
        if (targetText.contains("attack roll") || targetText.contains("attack bonus")) {
            results.add(new BonusDef(UnifiedBonusType.ATTACK, amount, stackingCategory));
            return results;
        }

        // Check for damage rolls
        if (targetText.contains("damage roll") || targetText.contains("damage bonus")) {
            results.add(new BonusDef(UnifiedBonusType.DAMAGE_BONUS, amount, stackingCategory));
            return results;
        }

        // Check for initiative
        if (targetText.contains("initiative")) {
            results.add(new BonusDef(UnifiedBonusType.INITIATIVE, amount, stackingCategory));
            return results;
        }

        // Check for CMB/CMD
        if (targetText.contains("combat maneuver defense") || targetText.contains("cmd")) {
            results.add(new BonusDef(UnifiedBonusType.CMD, amount, stackingCategory));
            return results;
        }
        if (targetText.contains("combat maneuver") || targetText.contains("cmb")) {
            results.add(new BonusDef(UnifiedBonusType.CMB, amount, stackingCategory));
            return results;
        }

        // Check for specific combat maneuvers
        for (Map.Entry<String, UnifiedBonusType> entry : COMBAT_MANEUVER_MAP.entrySet()) {
            if (targetText.contains(entry.getKey())) {
                results.add(new BonusDef(entry.getValue(), amount, stackingCategory));
                return results;
            }
        }

        // Check for concentration
        if (targetText.contains("concentration")) {
            results.add(new BonusDef(UnifiedBonusType.CONCENTRATION_CHECK, amount, stackingCategory));
            return results;
        }

        // Check for caster level (spell resistance)
        if (targetText.contains("caster level check") && targetText.contains("spell resistance")) {
            results.add(new BonusDef(UnifiedBonusType.CASTER_LEVEL_SPELL_RESISTANCE_OVERCOME, amount, stackingCategory));
            return results;
        }
        if (targetText.contains("caster level")) {
            results.add(new BonusDef(UnifiedBonusType.CASTER_LEVEL, amount, stackingCategory));
            return results;
        }

        // Check for spell DC
        if (targetText.contains("spell") && (targetText.contains("dc") || targetText.contains("save dc"))) {
            results.add(new BonusDef(UnifiedBonusType.SPELL_DC, amount, stackingCategory));
            return results;
        }

        // Check for skills - handle compound skills like "Acrobatics and Fly skill checks"
        // Remove "skill checks", "checks", "check" suffix for cleaner matching
        String cleanTarget = targetText
                .replaceAll("\\s*skill\\s*checks?\\s*", " ")
                .replaceAll("\\s*checks?\\s*", " ")
                .trim();

        // Split on " and " to handle compound skills
        String[] parts = cleanTarget.split("\\s+and\\s+");
        boolean foundSkill = false;
        for (String part : parts) {
            part = part.trim();
            // Try each skill name
            for (Map.Entry<String, UnifiedBonusType> entry : SKILL_MAP.entrySet()) {
                if (part.contains(entry.getKey())) {
                    results.add(new BonusDef(entry.getValue(), amount, stackingCategory));
                    foundSkill = true;
                    break;
                }
            }
        }

        if (foundSkill) {
            return results;
        }

        // Check for ability checks
        if (targetText.contains("strength check")) {
            results.add(new BonusDef(UnifiedBonusType.ABILITY_CHECK, amount, stackingCategory, AbilityType.STRENGTH));
            return results;
        }
        if (targetText.contains("dexterity check")) {
            results.add(new BonusDef(UnifiedBonusType.ABILITY_CHECK, amount, stackingCategory, AbilityType.DEXTERITY));
            return results;
        }
        if (targetText.contains("constitution check")) {
            results.add(new BonusDef(UnifiedBonusType.ABILITY_CHECK, amount, stackingCategory, AbilityType.CONSTITUTION));
            return results;
        }

        // No match found - don't create a bonus for unrecognized targets
        return results;
    }

    // ==================== Bonus Building ====================

    /**
     * Build a UnifiedBonus entity from a BonusDef.
     * For override bonuses, sets both directAbilityType and abilityReferenceType
     * to the substitute ability (the calculator reads different fields depending
     * on the source path — setting both ensures it works for feats, buffs, and class features).
     */
    private UnifiedBonus buildBonus(BonusDef def, BonusSourceType sourceType) {
        UnifiedBonus.UnifiedBonusBuilder builder = UnifiedBonus.builder()
                .bonusType(def.target)
                .amount(def.amount)
                .source(sourceType)
                .directAbilityType(def.abilityType != null ? def.abilityType : AbilityType.NONE);

        if (def.stackingCategory != null && def.stackingCategory != UnifiedBonusType.NONE) {
            builder.derivedReferenceBonusType(def.stackingCategory);
        }

        // For stat overrides, set abilityReferenceType too (buff/class feature paths read this field)
        if (def.isOverride && def.abilityType != null && def.abilityType != AbilityType.NONE) {
            builder.abilityReferenceType(def.abilityType);
        }

        // Conditional/scaling fields
        if (def.applicableAttackIndex >= 0) {
            builder.applicableAttackIndex(def.applicableAttackIndex);
        }

        if (def.penaltyType != null) {
            builder.penaltyType(def.penaltyType);
        }
        if (!Double.isNaN(def.penaltyAmount)) {
            builder.penalty(def.penaltyAmount);
        }
        if (!Double.isNaN(def.globalPenaltyAmount)) {
            builder.globalPenalty(def.globalPenaltyAmount);
            builder.penaltyApplicableToAll(def.penaltyApplicableToAll);
        }

        if (def.minLevelApplied > 0) {
            builder.minLevelApplied(def.minLevelApplied);
        }
        if (def.applyEveryNLevels > 0) {
            builder.applyEveryNLevels(def.applyEveryNLevels);
        }

        return builder.build();
    }

    // ==================== Inner Classes ====================

    /**
     * Value holder for a parsed bonus definition.
     *
     * Supports three categories of bonus:
     * 1. Simple: flat amount to a target (e.g., +2 Perception)
     * 2. Override: stat substitution (e.g., CHA instead of DEX for initiative)
     * 3. Conditional/scaling: BAB-scaled, first-attack-only, penalty trade-offs
     *
     * For stat overrides:
     *   target = INITIATIVE_BONUS_OVERRIDE (or *_SAVE_STAT_OVERRIDE)
     *   amount = 0 (calculator resolves the actual modifier at runtime)
     *   abilityType = the substitute ability (e.g., CHARISMA)
     *   isOverride = true
     *
     * For BAB-scaling (e.g., Power Attack):
     *   target = DERIVED_BONUS_FROM_BAB or DERIVED_PENALTY_FROM_BAB
     *   amount = per-tier bonus (e.g., 2 for Power Attack damage)
     *   minLevelApplied = BAB threshold for first tier (e.g., 1)
     *   applyEveryNLevels = BAB interval between tiers (e.g., 4)
     *
     * For first-attack-only:
     *   applicableAttackIndex = 0
     *
     * For penalty trade-offs:
     *   penaltyType = what the penalty applies to (e.g., ATTACK)
     *   penaltyAmount = penalty value (positive number, applied as negative)
     *   globalPenalty = true if penalty applies to all attacks
     */
    static class BonusDef {
        final UnifiedBonusType target;
        final int amount;
        final UnifiedBonusType stackingCategory;
        final AbilityType abilityType;
        final boolean isOverride;
        // Conditional/scaling fields
        final int applicableAttackIndex;   // -1 = all attacks, 0 = first only, etc.
        final UnifiedBonusType penaltyType; // What the penalty targets (null = no penalty)
        final double penaltyAmount;         // Per-attack penalty (NaN = none)
        final double globalPenaltyAmount;   // Global penalty across all attacks (NaN = none)
        final boolean penaltyApplicableToAll;
        final int minLevelApplied;          // Minimum BAB/level for scaling (0 = always)
        final int applyEveryNLevels;        // Tier interval (-1 = no scaling)

        BonusDef(UnifiedBonusType target, int amount) {
            this(target, amount, UnifiedBonusType.UNSPECIFIED_TYPE, AbilityType.NONE, false,
                    -1, null, Double.NaN, Double.NaN, false, 0, -1);
        }

        BonusDef(UnifiedBonusType target, int amount, UnifiedBonusType stackingCategory) {
            this(target, amount, stackingCategory, AbilityType.NONE, false,
                    -1, null, Double.NaN, Double.NaN, false, 0, -1);
        }

        BonusDef(UnifiedBonusType target, int amount, UnifiedBonusType stackingCategory, AbilityType abilityType) {
            this(target, amount, stackingCategory, abilityType, false,
                    -1, null, Double.NaN, Double.NaN, false, 0, -1);
        }

        BonusDef(UnifiedBonusType target, int amount, UnifiedBonusType stackingCategory, AbilityType abilityType, boolean isOverride) {
            this(target, amount, stackingCategory, abilityType, isOverride,
                    -1, null, Double.NaN, Double.NaN, false, 0, -1);
        }

        BonusDef(UnifiedBonusType target, int amount, UnifiedBonusType stackingCategory, AbilityType abilityType, boolean isOverride,
                 int applicableAttackIndex, UnifiedBonusType penaltyType, double penaltyAmount, double globalPenaltyAmount,
                 boolean penaltyApplicableToAll, int minLevelApplied, int applyEveryNLevels) {
            this.target = target;
            this.amount = amount;
            this.stackingCategory = stackingCategory;
            this.abilityType = abilityType;
            this.isOverride = isOverride;
            this.applicableAttackIndex = applicableAttackIndex;
            this.penaltyType = penaltyType;
            this.penaltyAmount = penaltyAmount;
            this.globalPenaltyAmount = globalPenaltyAmount;
            this.penaltyApplicableToAll = penaltyApplicableToAll;
            this.minLevelApplied = minLevelApplied;
            this.applyEveryNLevels = applyEveryNLevels;
        }

        /** Create a stat override bonus def (amount=0, calculator resolves modifier at runtime). */
        static BonusDef override(UnifiedBonusType overrideType, AbilityType substituteAbility) {
            return new BonusDef(overrideType, 0, UnifiedBonusType.UNSPECIFIED_TYPE, substituteAbility, true);
        }

        /** Create a BAB-scaling bonus (amount per tier, scaling every N BAB). */
        static BonusDef babScaling(UnifiedBonusType target, int amountPerTier, int minBAB, int everyN) {
            return new BonusDef(target, amountPerTier, UnifiedBonusType.UNSPECIFIED_TYPE, AbilityType.NONE, false,
                    -1, null, Double.NaN, Double.NaN, false, minBAB, everyN);
        }

        /** Create a BAB-scaling penalty (penalty per tier, scaling every N BAB). */
        static BonusDef babScalingPenalty(UnifiedBonusType target, int amountPerTier, int minBAB, int everyN) {
            return new BonusDef(target, amountPerTier, UnifiedBonusType.UNSPECIFIED_TYPE, AbilityType.NONE, false,
                    -1, null, Double.NaN, Double.NaN, false, minBAB, everyN);
        }

        /** Create a first-attack-only bonus. */
        static BonusDef firstAttackOnly(UnifiedBonusType target, int amount) {
            return new BonusDef(target, amount, UnifiedBonusType.UNSPECIFIED_TYPE, AbilityType.NONE, false,
                    0, null, Double.NaN, Double.NaN, false, 0, -1);
        }

        /** Create a first-attack-only bonus with stacking category. */
        static BonusDef firstAttackOnly(UnifiedBonusType target, int amount, UnifiedBonusType stackingCategory) {
            return new BonusDef(target, amount, stackingCategory, AbilityType.NONE, false,
                    0, null, Double.NaN, Double.NaN, false, 0, -1);
        }

        /** Create a bonus with a global attack penalty trade-off. */
        static BonusDef withGlobalPenalty(UnifiedBonusType target, int amount, UnifiedBonusType penaltyTarget, double penaltyVal) {
            return new BonusDef(target, amount, UnifiedBonusType.UNSPECIFIED_TYPE, AbilityType.NONE, false,
                    -1, penaltyTarget, Double.NaN, penaltyVal, true, 0, -1);
        }

        /** Create a bonus restricted to a specific attack index. */
        static BonusDef atAttackIndex(UnifiedBonusType target, int amount, int attackIndex) {
            return new BonusDef(target, amount, UnifiedBonusType.UNSPECIFIED_TYPE, AbilityType.NONE, false,
                    attackIndex, null, Double.NaN, Double.NaN, false, 0, -1);
        }

        boolean hasConditionalFields() {
            return applicableAttackIndex >= 0
                    || penaltyType != null
                    || !Double.isNaN(penaltyAmount)
                    || !Double.isNaN(globalPenaltyAmount)
                    || minLevelApplied > 0
                    || applyEveryNLevels > 0;
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append(String.format("BonusDef{target=%s, amount=%d, category=%s, ability=%s, override=%s",
                    target, amount, stackingCategory, abilityType, isOverride));
            if (applicableAttackIndex >= 0) sb.append(", attackIdx=").append(applicableAttackIndex);
            if (penaltyType != null) sb.append(", penalty=").append(penaltyType);
            if (minLevelApplied > 0) sb.append(", minLevel=").append(minLevelApplied);
            if (applyEveryNLevels > 0) sb.append(", everyN=").append(applyEveryNLevels);
            sb.append("}");
            return sb.toString();
        }
    }
}

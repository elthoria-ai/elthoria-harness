package ai.elthoria.util;

import ai.elthoria.models.*;
import ai.elthoria.models.hp.CombatantHP;
import ai.elthoria.models.items.Armor;
import ai.elthoria.models.items.InventoryItem;
import ai.elthoria.models.items.Weapon;
import ai.elthoria.models.npc.Attack;
import ai.elthoria.models.npc.Defense;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.models.npc.Offense;
import ai.elthoria.models.npc.Statistics;
import org.junit.jupiter.api.*;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for NPCConverter - converts NPC entities to RPGCharacter objects
 * for bonus calculation purposes.
 */
@DisplayName("NPC Converter")
class NPCConverterTest {

    @Test
    @DisplayName("converts NPC with full statistics to RPGCharacter")
    void testConvertNPCWithFullStats() {
        Statistics stats = Statistics.builder()
                .strength(18)
                .dexterity(14)
                .constitution(16)
                .intelligence(10)
                .wisdom(12)
                .charisma(8)
                .build();

        Defense defense = Defense.builder()
                .ac(20)
                .touchAc(13)
                .flatFootedAc(18)
                .fortitudeSave(8)
                .reflexSave(5)
                .willSave(3)
                .hp("45")
                .build();

        NPC npc = NPC.builder()
                .name("Test Knight")
                .statistics(stats)
                .defense(defense)
                .initiativeModifier("+4")
                .build();

        CombatantHP combatantHP = CombatantHP.builder()
                .maxHP(45)
                .currentHP(45)
                .name("Test Knight")
                .isPlayer(false)
                .build();

        RPGCharacter character = NPCConverter.convertForBonusCalculation(npc, combatantHP);

        assertNotNull(character);
        assertEquals("Test Knight", character.getName());

        assertNotNull(character.getStatBlock());
        assertEquals(45, character.getStatBlock().getHitPoints());

        List<Ability> abilities = character.getStatBlock().getAbilities();
        assertEquals(6, abilities.size());

        Optional<Ability> str = abilities.stream().filter(a -> a.getType() == AbilityType.STRENGTH).findFirst();
        assertTrue(str.isPresent());
        assertEquals(18, str.get().getBaseScore());

        Optional<Ability> cha = abilities.stream().filter(a -> a.getType() == AbilityType.CHARISMA).findFirst();
        assertTrue(cha.isPresent());
        assertEquals(8, cha.get().getBaseScore());

        assertNotNull(character.getStatBlock().getBonusApplications());
        assertFalse(character.getStatBlock().getBonusApplications().isEmpty());

        assertNotNull(character.getInventory());
        assertTrue(character.getInventory().getItems().isEmpty());
    }

    @Test
    @DisplayName("converts NPC with melee attacks to weapons")
    void testConvertNPCWithMeleeAttacks() {
        Attack swordAttack = Attack.builder()
                .name("Longsword")
                .attackBonus("+10")
                .damage("1d8+5")
                .criticalRange("19-20")
                .build();

        Attack biteAttack = Attack.builder()
                .name("Bite")
                .attackBonus("+6")
                .damage("1d6+3")
                .build();

        Offense offense = Offense.builder()
                .speed(30)
                .meleeAttacks(List.of(swordAttack, biteAttack))
                .build();

        NPC npc = NPC.builder()
                .name("Bugbear")
                .offense(offense)
                .defense(Defense.builder().hp("30").ac(16).build())
                .statistics(Statistics.builder().strength(10).dexterity(10).constitution(10)
                        .intelligence(10).wisdom(10).charisma(10).build())
                .build();

        CombatantHP combatantHP = CombatantHP.builder()
                .maxHP(30).currentHP(30).name("Bugbear").isPlayer(false).build();

        RPGCharacter character = NPCConverter.convertForBonusCalculation(npc, combatantHP);

        assertNotNull(character.getInventory());
        assertFalse(character.getInventory().getItems().isEmpty());
    }

    @Test
    @DisplayName("converts NPC with ranged attacks to weapons")
    void testConvertNPCWithRangedAttacks() {
        Attack bowAttack = Attack.builder()
                .name("Longbow")
                .attackBonus("+7")
                .damage("1d8+2")
                .build();

        Offense offense = Offense.builder()
                .speed(30)
                .rangedAttacks(List.of(bowAttack))
                .build();

        NPC npc = NPC.builder()
                .name("Archer")
                .offense(offense)
                .defense(Defense.builder().hp("20").ac(14).build())
                .statistics(Statistics.builder().strength(10).dexterity(10).constitution(10)
                        .intelligence(10).wisdom(10).charisma(10).build())
                .build();

        CombatantHP combatantHP = CombatantHP.builder()
                .maxHP(20).currentHP(20).name("Archer").isPlayer(false).build();

        RPGCharacter character = NPCConverter.convertForBonusCalculation(npc, combatantHP);

        assertNotNull(character.getInventory());
        assertFalse(character.getInventory().getItems().isEmpty());
    }

    @Test
    @DisplayName("converts NPC with armor gear")
    void testConvertNPCWithArmorGear() {
        NPC npc = NPC.builder()
                .name("Guard")
                .combatGear(Set.of("Chainmail armor", "Steel shield"))
                .defense(Defense.builder().hp("25").ac(18).build())
                .statistics(Statistics.builder().strength(10).dexterity(10).constitution(10)
                        .intelligence(10).wisdom(10).charisma(10).build())
                .build();

        CombatantHP combatantHP = CombatantHP.builder()
                .maxHP(25).currentHP(25).name("Guard").isPlayer(false).build();

        RPGCharacter character = NPCConverter.convertForBonusCalculation(npc, combatantHP);

        assertNotNull(character.getInventory());
        assertFalse(character.getInventory().getItems().isEmpty());
    }

    @Test
    @DisplayName("converts NPC with weapon gear")
    void testConvertNPCWithWeaponGear() {
        NPC npc = NPC.builder()
                .name("Fighter")
                .combatGear(Set.of("Longsword", "Short bow"))
                .otherGear(Set.of("Climbing kit", "Torch", "50 gp"))
                .defense(Defense.builder().hp("40").ac(16).build())
                .statistics(Statistics.builder().strength(10).dexterity(10).constitution(10)
                        .intelligence(10).wisdom(10).charisma(10).build())
                .build();

        CombatantHP combatantHP = CombatantHP.builder()
                .maxHP(40).currentHP(40).name("Fighter").isPlayer(false).build();

        RPGCharacter character = NPCConverter.convertForBonusCalculation(npc, combatantHP);

        assertNotNull(character.getInventory());
        int itemCount = character.getInventory().getItems().size();
        assertTrue(itemCount >= 2, "Should have at least combat gear items, got " + itemCount);
    }

    @Test
    @DisplayName("handles NPC with null defense gracefully")
    void testConvertNPCWithNullDefense() {
        NPC npc = NPC.builder()
                .name("Ghost")
                .statistics(Statistics.builder().strength(10).dexterity(10).constitution(10)
                        .intelligence(10).wisdom(10).charisma(10).build())
                .build();

        CombatantHP combatantHP = CombatantHP.builder()
                .maxHP(1).currentHP(1).name("Ghost").isPlayer(false).build();

        RPGCharacter character = NPCConverter.convertForBonusCalculation(npc, combatantHP);

        assertNotNull(character);
        assertEquals("Ghost", character.getName());
        // When defense is null, HP from CombatantHP is NOT applied (defense block skipped)
        assertEquals(0, character.getStatBlock().getHitPoints());
    }

    @Test
    @DisplayName("handles NPC with null statistics")
    void testConvertNPCWithNullStats() {
        Defense defense = Defense.builder()
                .ac(12).hp("10").fortitudeSave(2).reflexSave(1).willSave(0)
                .build();

        NPC npc = NPC.builder()
                .name("Minimal NPC")
                .defense(defense)
                .build();

        CombatantHP combatantHP = CombatantHP.builder()
                .maxHP(10).currentHP(10).name("Minimal NPC").isPlayer(false).build();

        RPGCharacter character = NPCConverter.convertForBonusCalculation(npc, combatantHP);

        assertNotNull(character);
        assertEquals("Minimal NPC", character.getName());
        assertEquals(10, character.getStatBlock().getHitPoints());
    }

    @Test
    @DisplayName("handles HP from combatantHP when defense HP is null")
    void testConvertNPCUsesCombatantHP() {
        Defense defense = Defense.builder().ac(14).build(); // No HP

        NPC npc = NPC.builder()
                .name("HP From Tracker")
                .defense(defense)
                .statistics(Statistics.builder().strength(10).dexterity(10).constitution(10)
                        .intelligence(10).wisdom(10).charisma(10).build())
                .build();

        CombatantHP combatantHP = CombatantHP.builder()
                .maxHP(50).currentHP(35).name("HP From Tracker").isPlayer(false).build();

        RPGCharacter character = NPCConverter.convertForBonusCalculation(npc, combatantHP);

        assertEquals(50, character.getStatBlock().getHitPoints());
    }

    @Test
    @DisplayName("handles non-numeric initiative gracefully")
    void testConvertNPCWithNonNumericInitiative() {
        NPC npc = NPC.builder()
                .name("Slow NPC")
                .initiativeModifier("not-a-number")
                .defense(Defense.builder().hp("15").ac(14).build())
                .statistics(Statistics.builder().strength(10).dexterity(10).constitution(10)
                        .intelligence(10).wisdom(10).charisma(10).build())
                .build();

        CombatantHP combatantHP = CombatantHP.builder()
                .maxHP(15).currentHP(15).name("Slow NPC").isPlayer(false).build();

        assertDoesNotThrow(() -> NPCConverter.convertForBonusCalculation(npc, combatantHP));
    }

    @Test
    @DisplayName("defense HP with non-numeric value falls back to 0")
    void testConvertNPCWithNonNumericHP() {
        Defense defense = Defense.builder()
                .ac(14).hp("not-a-number").build();

        NPC npc = NPC.builder()
                .name("Bad HP NPC")
                .defense(defense)
                .statistics(Statistics.builder().strength(10).dexterity(10).constitution(10)
                        .intelligence(10).wisdom(10).charisma(10).build())
                .build();

        RPGCharacter character = NPCConverter.convertForBonusCalculation(npc, null);

        assertNotNull(character);
        assertEquals(0, character.getStatBlock().getHitPoints());
    }

    @Test
    @DisplayName("sets correct ability modifiers from statistics")
    void testAbilityModifierCalculation() {
        Statistics stats = Statistics.builder()
                .strength(20)  // mod +5
                .dexterity(8)  // mod -1
                .constitution(14) // mod +2
                .intelligence(16) // mod +3
                .wisdom(10)    // mod +0
                .charisma(12)  // mod +1
                .build();

        assertEquals(5, stats.getAbilityModifier("strength"));
        assertEquals(-1, stats.getAbilityModifier("dexterity"));
        assertEquals(2, stats.getAbilityModifier("constitution"));
        assertEquals(3, stats.getAbilityModifier("intelligence"));
        assertEquals(0, stats.getAbilityModifier("wisdom"));
        assertEquals(1, stats.getAbilityModifier("charisma"));
    }

    @Test
    @DisplayName("getAbilityModifier for unknown ability returns default score 0")
    void testUnknownAbilityModifier() {
        Statistics stats = Statistics.builder()
                .strength(10).dexterity(10).constitution(10)
                .intelligence(10).wisdom(10).charisma(10)
                .build();

        // Default score for unknown ability is 0, modifier is (0-10)/2 = -5
        assertEquals(-5, stats.getAbilityModifier("unknown_ability"));
    }

    @Test
    @DisplayName("converts NPC with negative initiative modifier")
    void testConvertNPCWithNegativeInitiative() {
        NPC npc = NPC.builder()
                .name("Sluggish Troll")
                .initiativeModifier("-2")
                .defense(Defense.builder().hp("40").ac(15).build())
                .statistics(Statistics.builder().strength(10).dexterity(10).constitution(10)
                        .intelligence(10).wisdom(10).charisma(10).build())
                .build();

        CombatantHP combatantHP = CombatantHP.builder()
                .maxHP(40).currentHP(40).name("Sluggish Troll").isPlayer(false).build();

        RPGCharacter character = NPCConverter.convertForBonusCalculation(npc, combatantHP);

        assertNotNull(character);
    }
}

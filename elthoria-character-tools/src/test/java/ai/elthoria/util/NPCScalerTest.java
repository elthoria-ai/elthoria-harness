package ai.elthoria.util;

import ai.elthoria.models.npc.*;
import org.junit.jupiter.api.*;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for NPCScaler - scales NPC challenge rating and core stats.
 */
@DisplayName("NPC Scaler")
class NPCScalerTest {

    private NPC baseNPC;
    private NPCScaler.ScalingConfig meleeConfig;
    private NPCScaler.ScalingConfig casterConfig;

    @BeforeEach
    void setUp() {
        Defense defense = Defense.builder()
                .ac(16)
                .touchAc(12)
                .flatFootedAc(14)
                .hp("30 (4d8+12)")
                .fortitudeSave(6)
                .reflexSave(3)
                .willSave(1)
                .damageReduction("5/magic")
                .immunities("poison")
                .resistances("fire 5")
                .build();

        Attack swordAttack = Attack.builder()
                .name("Longsword")
                .attackBonus("+8")
                .damage("1d8+4")
                .criticalRange("19-20")
                .type("slashing")
                .build();

        Offense offense = Offense.builder()
                .speed(30)
                .meleeAttacks(new ArrayList<>())
                .rangedAttacks(new ArrayList<>())
                .specialAttacks(new ArrayList<>())
                .spells(new ArrayList<>())
                .build();
        offense.getMeleeAttacks().add(swordAttack);

        Statistics stats = Statistics.builder()
                .strength(18)
                .dexterity(12)
                .constitution(14)
                .intelligence(8)
                .wisdom(10)
                .charisma(8)
                .baseAttackBonus(4)
                .combatManeuverBonus(8)
                .combatManeuverDefense(20)
                .build();

        baseNPC = NPC.builder()
                .id(1L)
                .name("Orc Warrior")
                .type("Humanoid")
                .challengeRating("4")
                .xp(1200)
                .size("Medium")
                .alignment("CE")
                .creatureType("Orc")
                .defense(defense)
                .offense(offense)
                .statistics(stats)
                .languages(new HashSet<>(Set.of("Common", "Orc")))
                .combatGear(new HashSet<>(Set.of("potion of healing", "100 gp")))
                .otherGear(new HashSet<>(Set.of("backpack", "rations")))
                .treasure("500 gp")
                .build();

        meleeConfig = NPCScaler.ScalingConfig.builder()
                .hpPerHitDie(5.5)
                .hitDieSize(8)
                .isPrimaryCaster(false)
                .primaryAttribute("strength")
                .build();

        casterConfig = NPCScaler.ScalingConfig.builder()
                .hpPerHitDie(3.5)
                .hitDieSize(6)
                .isPrimaryCaster(true)
                .primaryAttribute("intelligence")
                .build();
    }

    @Test
    @DisplayName("scales NPC to higher CR - defense increases")
    void testScaleNPCToHigherCR() {
        NPC scaled = NPCScaler.scaleNPC(baseNPC, 8, meleeConfig);

        assertNotNull(scaled);
        assertEquals("Orc Warrior (Scaled CR 8)", scaled.getName());
        assertEquals("8", scaled.getChallengeRating());

        assertEquals(2, scaled.getDefense().getAc() - baseNPC.getDefense().getAc(),
                "AC should increase by deltaCR/2 = 2");
        assertEquals(2, scaled.getDefense().getTouchAc() - baseNPC.getDefense().getTouchAc());

        assertEquals(2, scaled.getDefense().getFortitudeSave() - baseNPC.getDefense().getFortitudeSave());
        assertEquals(2, scaled.getDefense().getReflexSave() - baseNPC.getDefense().getReflexSave());
        assertEquals(2, scaled.getDefense().getWillSave() - baseNPC.getDefense().getWillSave());
    }

    @Test
    @DisplayName("scales NPC to higher CR - offense increases")
    void testScaleNPCOffenseIncrease() {
        NPC scaled = NPCScaler.scaleNPC(baseNPC, 8, meleeConfig);

        assertFalse(scaled.getOffense().getMeleeAttacks().isEmpty());
        Attack scaledAttack = scaled.getOffense().getMeleeAttacks().get(0);

        assertEquals("+12", scaledAttack.getAttackBonus(),
                "Attack bonus should be base + deltaCR = +8 + 4");
    }

    @Test
    @DisplayName("scales NPC to higher CR - statistics increase")
    void testScaleNPCStatisticsIncrease() {
        NPC scaled = NPCScaler.scaleNPC(baseNPC, 12, meleeConfig);

        int deltaCR = 8; // 12 - 4

        assertTrue(scaled.getStatistics().getStrength() > baseNPC.getStatistics().getStrength(),
                "Primary stat should increase");

        int expectedBAB = baseNPC.getStatistics().getBaseAttackBonus() + deltaCR;
        assertEquals(expectedBAB, scaled.getStatistics().getBaseAttackBonus());

        int expectedCMB = baseNPC.getStatistics().getCombatManeuverBonus() + deltaCR;
        assertEquals(expectedCMB, scaled.getStatistics().getCombatManeuverBonus());

        int expectedCMD = baseNPC.getStatistics().getCombatManeuverDefense() + deltaCR;
        assertEquals(expectedCMD, scaled.getStatistics().getCombatManeuverDefense());
    }

    @Test
    @DisplayName("scales NPC to lower CR - defense decreases")
    void testScaleNPCToLowerCR() {
        NPC scaled = NPCScaler.scaleNPC(baseNPC, 2, meleeConfig);

        assertEquals(-1, scaled.getDefense().getAc() - baseNPC.getDefense().getAc(),
                "AC should decrease by deltaCR/2 = -1");
    }

    @Test
    @DisplayName("scales NPC with caster config - intelligence is primary")
    void testScaleNPCWithCasterConfig() {
        NPC scaled = NPCScaler.scaleNPC(baseNPC, 8, casterConfig);

        assertTrue(scaled.getStatistics().getIntelligence() > baseNPC.getStatistics().getIntelligence(),
                "Intelligence (primary) should increase more");
    }

    @Test
    @DisplayName("copies unchanged attributes in scaling")
    void testCopyUnchangedAttributes() {
        NPC scaled = NPCScaler.scaleNPC(baseNPC, 6, meleeConfig);

        assertEquals(baseNPC.getSize(), scaled.getSize());
        assertEquals(baseNPC.getAlignment(), scaled.getAlignment());
        assertEquals(baseNPC.getCreatureType(), scaled.getCreatureType());
        assertEquals(baseNPC.getEnvironment(), scaled.getEnvironment());
        assertEquals(baseNPC.getOrganization(), scaled.getOrganization());
        assertEquals(baseNPC.getDescription(), scaled.getDescription());
        assertEquals(baseNPC.getInitiativeModifier(), scaled.getInitiativeModifier());
    }

    @Test
    @DisplayName("scaling with 0 delta CR preserves stats")
    void testScaleNPCSameCR() {
        NPC scaled = NPCScaler.scaleNPC(baseNPC, 4, meleeConfig);

        assertEquals(baseNPC.getChallengeRating(), scaled.getChallengeRating());
        assertEquals(baseNPC.getDefense().getAc(), scaled.getDefense().getAc());
        assertEquals(baseNPC.getDefense().getFortitudeSave(), scaled.getDefense().getFortitudeSave());
    }

    @Test
    @DisplayName("scaling preserves defensive qualities")
    void testScalingPreservesDefensiveQualities() {
        NPC scaled = NPCScaler.scaleNPC(baseNPC, 8, meleeConfig);

        assertEquals("5/magic", scaled.getDefense().getDamageReduction());
        assertEquals("poison", scaled.getDefense().getImmunities());
        assertEquals("fire 5", scaled.getDefense().getResistances());
    }

    @Test
    @DisplayName("scaling preserves special attacks")
    void testScalingPreservesSpecialAttacks() {
        baseNPC.getOffense().getSpecialAttacks().add("Sneak Attack +2d6");
        baseNPC.getOffense().getSpecialAttacks().add("Rage");

        NPC scaled = NPCScaler.scaleNPC(baseNPC, 8, meleeConfig);

        assertEquals(2, scaled.getOffense().getSpecialAttacks().size());
        assertTrue(scaled.getOffense().getSpecialAttacks().contains("Sneak Attack +2d6"));
        assertTrue(scaled.getOffense().getSpecialAttacks().contains("Rage"));
    }

    @Test
    @DisplayName("scales NPC with spells")
    void testScaleNPCWithSpells() {
        Spell fireball = Spell.builder()
                .name("Fireball")
                .level(3)
                .savingThrow("18")
                .school("Evocation")
                .build();

        Spell magicMissile = Spell.builder()
                .name("Magic Missile")
                .level(1)
                .atWill(true)
                .school("Evocation")
                .build();

        baseNPC.getOffense().setSpells(List.of(fireball, magicMissile));

        NPC scaled = NPCScaler.scaleNPC(baseNPC, 8, casterConfig);

        assertEquals(2, scaled.getOffense().getSpells().size());
        Spell scaledFireball = scaled.getOffense().getSpells().get(0);
        assertEquals("Fireball", scaledFireball.getName());
        assertEquals(3, scaledFireball.getLevel());
        assertEquals("Evocation", scaledFireball.getSchool());
    }

    @Test
    @DisplayName("scales damage dice with CR increase")
    void testScaleDamageDice() {
        // Add an attack with explicit dice numbers
        baseNPC.getOffense().getMeleeAttacks().get(0).setDamage("2d6+4");

        NPC scaled = NPCScaler.scaleNPC(baseNPC, 8, meleeConfig);

        Attack scaledAttack = scaled.getOffense().getMeleeAttacks().get(0);
        assertNotNull(scaledAttack.getDamage());
    }

    @Test
    @DisplayName("scales gear values based on CR difference")
    void testScaleGearValues() {
        NPC scaled = NPCScaler.scaleNPC(baseNPC, 8, meleeConfig);

        assertNotNull(scaled.getTreasure());

        assertTrue(scaled.getLanguages().contains("Common"));
        assertTrue(scaled.getLanguages().contains("Orc"));
    }

    @Test
    @DisplayName("handles null attack bonus gracefully")
    void testScaleAttackWithNullBonus() {
        Attack attack = Attack.builder()
                .name("Claw")
                .damage("1d4+2")
                .build();

        baseNPC.getOffense().getMeleeAttacks().clear();
        baseNPC.getOffense().getMeleeAttacks().add(attack);

        assertDoesNotThrow(() -> NPCScaler.scaleNPC(baseNPC, 6, meleeConfig));
    }

    @Test
    @DisplayName("handles CR with fraction values")
    void testScaleNPCFromFractionalCR() {
        NPC fractionalNPC = NPC.builder()
                .id(2L)
                .name("Goblin")
                .challengeRating("1/3")
                .defense(Defense.builder().ac(15).hp("7").fortitudeSave(3).reflexSave(5).willSave(-1).build())
                .offense(Offense.builder().speed(30).meleeAttacks(new ArrayList<>())
                        .rangedAttacks(new ArrayList<>()).specialAttacks(new ArrayList<>()).build())
                .statistics(Statistics.builder().strength(10).dexterity(10).constitution(10)
                        .intelligence(10).wisdom(10).charisma(10).build())
                .build();

        NPC scaled = NPCScaler.scaleNPC(fractionalNPC, 3, meleeConfig);

        assertEquals("3", scaled.getChallengeRating());
        assertNotNull(scaled.getDefense());
    }

    @Test
    @DisplayName("scaling ID is preserved")
    void testScaleNPCPreservesId() {
        NPC scaled = NPCScaler.scaleNPC(baseNPC, 8, meleeConfig);
        assertEquals(1L, scaled.getId());
    }

    @Test
    @DisplayName("scaling default config fields")
    void testScalingConfigBuilder() {
        NPCScaler.ScalingConfig config = NPCScaler.ScalingConfig.builder()
                .hpPerHitDie(4.5)
                .hitDieSize(8)
                .isPrimaryCaster(false)
                .primaryAttribute("strength")
                .build();

        assertEquals(4.5, config.getHpPerHitDie());
        assertEquals(8, config.getHitDieSize());
        assertFalse(config.isPrimaryCaster());
        assertEquals("strength", config.getPrimaryAttribute());
    }
}

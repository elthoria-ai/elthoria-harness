package ai.elthoria.util;

import ai.elthoria.models.npc.NPC;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for NPCParser - the text-to-NPC stat block parser.
 */
@DisplayName("NPC Parser")
class NPCParserTest {

    private NPCParser parser;

    @BeforeEach
    void setUp() {
        parser = new NPCParser();
    }

    // === Standard Pathfinder Stat Block Format Tests ===

    @Test
    @DisplayName("parses complete Pathfinder stat block")
    void testParseCompletePathfinderStatBlock() {
        String statBlock = """
            Goblin Scout CR 1/3 XP 135
            NE Small humanoid (goblinoid)
            Init +6; Senses darkvision 60 ft.
            DEFENSE
            AC 16, touch 13, flat-footed 14
            hp 6 (1d10+1)
            Fort +3, Ref +2, Will -1
            DR 2/—
            Immune sleep, fear
            Resist fire 5, cold 5
            OFFENSE
            Speed 30 ft.
            Melee short sword +2 (1d4)
            Ranged short bow +4 (1d4)
            STATISTICS
            Str 11, Dex 13, Con 12, Int 10, Wis 9, Cha 8
            Base Atk +1; CMB +1; CMD 13
            Feats Improved Initiative, Lightning Reflexes
            Skills Perception +5, Stealth +10, Acrobatics +8
            Languages Common, Goblin
            """;

        NPC npc = parser.parseNPCText(statBlock);

        assertNotNull(npc);
        assertEquals("Goblin Scout", npc.getName());
        assertEquals("1/3", npc.getChallengeRating());
        assertEquals(135, npc.getXp());
        assertEquals("NE", npc.getAlignment());
        assertEquals("Small", npc.getSize());
        assertEquals("humanoid", npc.getCreatureType());
        assertEquals("+6", npc.getInitiativeModifier());

        assertNotNull(npc.getDefense());
        assertEquals(16, npc.getDefense().getAc());
        assertEquals(13, npc.getDefense().getTouchAc());
        assertEquals(14, npc.getDefense().getFlatFootedAc());
        assertEquals("6", npc.getDefense().getHp());
        assertEquals(3, npc.getDefense().getFortitudeSave());
        assertEquals(2, npc.getDefense().getReflexSave());
        assertEquals(-1, npc.getDefense().getWillSave());
        assertEquals("2/—", npc.getDefense().getDamageReduction());
        assertEquals("sleep, fear", npc.getDefense().getImmunities());
        assertEquals("fire 5, cold 5", npc.getDefense().getResistances());

        assertNotNull(npc.getOffense());
        assertEquals(30, npc.getOffense().getSpeed());
        assertFalse(npc.getOffense().getMeleeAttacks().isEmpty());

        assertNotNull(npc.getStatistics());
        assertEquals(11, npc.getStatistics().getStrength());
        assertEquals(13, npc.getStatistics().getDexterity());
        assertEquals(12, npc.getStatistics().getConstitution());
        assertEquals(10, npc.getStatistics().getIntelligence());
        assertEquals(9, npc.getStatistics().getWisdom());
        assertEquals(8, npc.getStatistics().getCharisma());
        assertEquals(1, npc.getStatistics().getBaseAttackBonus());
        assertEquals(1, npc.getStatistics().getCombatManeuverBonus());
        assertEquals(13, npc.getStatistics().getCombatManeuverDefense());

        assertTrue(npc.getStatistics().getFeats().contains("Improved Initiative"));
        assertTrue(npc.getStatistics().getFeats().contains("Lightning Reflexes"));

        assertEquals(10, npc.getStatistics().getSkills().get("Stealth"));
        assertEquals(5, npc.getStatistics().getSkills().get("Perception"));
        assertEquals(8, npc.getStatistics().getSkills().get("Acrobatics"));

        assertTrue(npc.getLanguages().contains("Common"));
        assertTrue(npc.getLanguages().contains("Goblin"));
    }

    @Test
    @DisplayName("parses simple AC-only defense")
    void testParseSimpleAC() {
        String statBlock = """
            Giant Rat CR 1/8 XP 50
            N Small animal
            Init +3
            AC 12
            hp 3
            Fort +2, Ref +1, Will +0
            Speed 20 ft.
            Str 8, Dex 15, Con 8, Int 2, Wis 10, Cha 6
            """;

        NPC npc = parser.parseNPCText(statBlock);

        assertEquals(12, npc.getDefense().getAc());
        assertEquals(10, npc.getDefense().getTouchAc());   // estimated: Math.max(10, 12 - 5)
        assertEquals(10, npc.getDefense().getFlatFootedAc()); // estimated: Math.max(10, 12 - 2)
    }

    @Test
    @DisplayName("handles CR without XP")
    void testParseCRWithoutXP() {
        String statBlock = """
            Skeleton CR 1/2
            NE Medium undead
            AC 14
            hp 8
            Speed 30 ft.
            Str 15, Dex 14, Con 0, Int 0, Wis 10, Cha 10
            """;

        NPC npc = parser.parseNPCText(statBlock);
        assertEquals("1/2", npc.getChallengeRating());
        assertEquals(0, npc.getXp());
    }

    // === Markdown / AI Format Tests ===

    @Test
    @DisplayName("parses markdown bold format stat block")
    void testParseMarkdownBoldFormat() {
        String statBlock = """
            **Dragon Wyrmling** (CR 3)
            **LG Small dragon**
            **Init:** +0; **Perception** +7
            **AC** 15, touch 11, flat-footed 15
            **HP** 22 (3d12+3)
            **Fort** +4, **Ref** +3, **Will** +5
            **Speed** 30 ft., fly 60 ft. (good)
            **Melee** bite +5 (1d6+2)
            **Str** 13, **Dex** 10, **Con** 13, **Int** 8, **Wis** 11, **Cha** 12
            """;

        NPC npc = parser.parseNPCText(statBlock);

        assertEquals("Dragon Wyrmling", npc.getName());
        assertEquals("3", npc.getChallengeRating());
        assertEquals("LG", npc.getAlignment());
        assertEquals("Small", npc.getSize());
        assertEquals("dragon", npc.getCreatureType());
        assertEquals("+0", npc.getInitiativeModifier());

        assertEquals(15, npc.getDefense().getAc());
        assertEquals("22", npc.getDefense().getHp());
        assertEquals(4, npc.getDefense().getFortitudeSave());
        assertEquals(3, npc.getDefense().getReflexSave());
        assertEquals(5, npc.getDefense().getWillSave());

        assertEquals(13, npc.getStatistics().getStrength());
        assertEquals(10, npc.getStatistics().getDexterity());
        assertEquals(13, npc.getStatistics().getConstitution());
        assertEquals(8, npc.getStatistics().getIntelligence());
        assertEquals(11, npc.getStatistics().getWisdom());
        assertEquals(12, npc.getStatistics().getCharisma());
    }

    @Test
    @DisplayName("parses markdown heading format")
    void testParseMarkdownHeadingFormat() {
        String statBlock = """
            ### Evil Wizard CR 5 XP 1600
            CE Medium humanoid (human)
            AC 17, touch 12, flat-footed 15
            hp 45 (7d6+21)
            Fort +3, Ref +4, Will +8
            Str 9, Dex 14, Con 10, Int 18, Wis 12, Cha 14
            """;

        NPC npc = parser.parseNPCText(statBlock);

        assertEquals("Evil Wizard", npc.getName());
        assertEquals("5", npc.getChallengeRating());
        assertEquals("CE", npc.getAlignment());
        assertEquals("Medium", npc.getSize());
        assertEquals(18, npc.getStatistics().getIntelligence());
    }

    // === Individual Section Tests ===

    @Test
    @DisplayName("parses defensive qualities comprehensively")
    void testParseAllDefensiveQualities() {
        String statBlock = """
            Ancient Lich CR 15
            CE Medium undead
            AC 30, touch 18, flat-footed 27
            hp 200 (20d8+100)
            Fort +12, Ref +10, Will +18
            DR 15/bludgeoning and magic
            Immune cold, electricity, undead traits
            Resist acid 10, cold 10, fire 10
            SR 28
            Defensive Abilities channel resistance +4, rejuvenation
            Vulnerable to positive energy
            """;

        NPC npc = parser.parseNPCText(statBlock);

        assertEquals("15/bludgeoning and magic", npc.getDefense().getDamageReduction());
        assertEquals("cold, electricity, undead traits", npc.getDefense().getImmunities());
        assertEquals("acid 10, cold 10, fire 10", npc.getDefense().getResistances());
        assertEquals("28", npc.getDefense().getSpellResistance());
        // Parser captures text until next known defensive keyword, may stop at comma
        assertNotNull(npc.getDefense().getDefensiveAbilities());
        assertTrue(npc.getDefense().getDefensiveAbilities().contains("channel"));
        assertEquals("positive energy", npc.getDefense().getVulnerabilities());
    }

    @Test
    @DisplayName("parses melee attacks with multiple iterative attacks")
    void testParseMeleeWithIteratives() {
        String statBlock = """
            Fighter CR 8
            N Medium humanoid
            AC 25
            hp 90
            Fort +10, Ref +7, Will +5
            Melee +2 KEEN ELVEN CURVE BLADE +26/+21/+16 (1d10+13, 15-20/x2)
            Str 20, Dex 14, Con 14, Int 10, Wis 10, Cha 8
            """;

        NPC npc = parser.parseNPCText(statBlock);

        assertNotNull(npc.getOffense());
        assertFalse(npc.getOffense().getMeleeAttacks().isEmpty());

        var attack = npc.getOffense().getMeleeAttacks().get(0);
        assertEquals("+26/+21/+16", attack.getAttackBonus());  // All iteratives stored
        assertEquals("1d10+13, 15-20/x2", attack.getDamage());
    }

    @Test
    @DisplayName("parses multiple melee attacks with 'or' separator")
    void testParseMultipleMeleeAttacks() {
        String statBlock = """
            Chimera CR 7
            CE Large magical beast
            AC 19
            hp 85
            Fort +9, Ref +6, Will +4
            Melee bite +12 (2d6+5), bite +12 (1d8+5), gore +12 (1d8+5) or 2 claws +12 (1d6+5)
            Str 20, Dex 10, Con 10, Int 4, Wis 12, Cha 8
            """;

        NPC npc = parser.parseNPCText(statBlock);

        assertNotNull(npc.getOffense());
        assertFalse(npc.getOffense().getMeleeAttacks().isEmpty());
    }

    @Test
    @DisplayName("parses abilities in individual format")
    void testParseIndividualAbilityScores() {
        String statBlock = """
            Troll CR 5
            CE Large humanoid (giant)
            AC 16
            hp 63
            Fort +11, Ref +4, Will +3
            Str 22, Dex 14, Con 23, Int 6, Wis 9, Cha 6
            """;

        NPC npc = parser.parseNPCText(statBlock);

        assertEquals(22, npc.getStatistics().getStrength());
        assertEquals(14, npc.getStatistics().getDexterity());
        assertEquals(23, npc.getStatistics().getConstitution());
        assertEquals(6, npc.getStatistics().getIntelligence());
        assertEquals(9, npc.getStatistics().getWisdom());
        assertEquals(6, npc.getStatistics().getCharisma());
    }

    @Test
    @DisplayName("parses BAB, CMB, CMD individually when not combined")
    void testParseIndividualCombatStats() {
        String statBlock = """
            Ogre CR 3
            CE Large humanoid (giant)
            AC 17
            hp 30
            Fort +6, Ref +0, Will +3
            Base Atk +3
            CMB +7
            CMD 17
            Str 21, Dex 8, Con 15, Int 6, Wis 10, Cha 7
            """;

        NPC npc = parser.parseNPCText(statBlock);

        assertEquals(3, npc.getStatistics().getBaseAttackBonus());
        assertEquals(7, npc.getStatistics().getCombatManeuverBonus());
        assertEquals(17, npc.getStatistics().getCombatManeuverDefense());
    }

    @Test
    @DisplayName("parses full alignment words and converts to abbreviation")
    void testParseFullAlignmentWords() {
        String statBlock = """
            Paladin CR 8
            Lawful Good Medium humanoid (human)
            AC 22
            hp 76
            Fort +11, Ref +5, Will +8
            Str 16, Dex 10, Con 14, Int 8, Wis 12, Cha 18
            """;

        NPC npc = parser.parseNPCText(statBlock);

        assertEquals("LG", npc.getAlignment());
        assertEquals("Medium", npc.getSize());
        assertEquals("humanoid", npc.getCreatureType());
    }

    @Test
    @DisplayName("parses Chaotic Evil alignment")
    void testParseChaoticEvilAlignment() {
        String statBlock = """
            Demon CR 12
            Chaotic Evil Large outsider
            AC 28
            hp 162
            Fort +15, Ref +10, Will +11
            Str 28, Dex 14, Con 24, Int 16, Wis 16, Cha 22
            """;

        NPC npc = parser.parseNPCText(statBlock);
        assertEquals("CE", npc.getAlignment());
    }

    // === Edge Cases ===

    @ParameterizedTest(name = "handles {0} input gracefully")
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\n\n"})
    @DisplayName("handles null/empty/blank input")
    void testNullAndEmptyInput(String input) {
        NPC npc = parser.parseNPCText(input);
        assertNotNull(npc, "Should return empty NPC, not null");
        assertTrue(npc.getName() == null || npc.getName().isEmpty() || "Unknown".equals(npc.getName()),
                "Should return NPC with empty/unknown name");
    }

    @Test
    @DisplayName("handles missing CR - defaults to CR 1")
    void testMissingCRDefaultsToOne() {
        String statBlock = """
            Unknown Creature
            N Medium humanoid
            AC 12
            hp 10
            Str 10, Dex 10, Con 10, Int 10, Wis 10, Cha 10
            """;

        NPC npc = parser.parseNPCText(statBlock);
        assertEquals("1", npc.getChallengeRating(), "Should default to CR 1");
    }

    @Test
    @DisplayName("extracts name from first non-stat line")
    void testNameExtractionFromFirstLine() {
        String statBlock = """
            Shadow Demon
            CR 7 XP 3200
            CE Medium outsider
            AC 18
            hp 59
            Str 10, Dex 18, Con 10, Int 10, Wis 10, Cha 14
            """;

        NPC npc = parser.parseNPCText(statBlock);
        assertEquals("Shadow Demon", npc.getName());
    }

    @Test
    @DisplayName("handles initiative with various formats")
    void testInitiativeVariants() {
        NPC block1 = parser.parseNPCText("Goblin CR 1/3\nNE Small humanoid\nInit +6\nAC 16\nhp 6\nStr 11, Dex 13, Con 12, Int 10, Wis 9, Cha 8");
        assertEquals("+6", block1.getInitiativeModifier());

        NPC block2 = parser.parseNPCText("Goblin CR 1/3\nNE Small humanoid\nInitiative -1\nAC 16\nhp 6\nStr 11, Dex 13, Con 12, Int 10, Wis 9, Cha 8");
        assertEquals("-1", block2.getInitiativeModifier());
    }

    @Test
    @DisplayName("handles integer CR values")
    void testIntegerCR() {
        String statBlock = """
            Dragon CR 15 XP 51200
            CE Huge dragon
            AC 34
            hp 250
            Fort +18, Ref +12, Will +15
            Str 33, Dex 10, Con 27, Int 18, Wis 17, Cha 18
            """;

        NPC npc = parser.parseNPCText(statBlock);
        assertEquals("15", npc.getChallengeRating());
        assertEquals(51200, npc.getXp());
        assertEquals("Huge", npc.getSize());
    }

    @Test
    @DisplayName("handles stat blocks with dashes in skill values")
    void testNegativeSkillBonuses() {
        String statBlock = """
            Clumsy Ogre CR 3
            CE Large humanoid
            AC 14
            hp 30
            Fort +6, Ref +0, Will +3
            Skills Acrobatics -5, Climb +7, Stealth -5
            Str 20, Dex 6, Con 14, Int 6, Wis 10, Cha 6
            """;

        NPC npc = parser.parseNPCText(statBlock);
        Map<String, Integer> skills = npc.getStatistics().getSkills();
        assertEquals(-5, skills.get("Acrobatics").intValue());
        assertEquals(7, skills.get("Climb").intValue());
        assertEquals(-5, skills.get("Stealth").intValue());
    }

    @Test
    @DisplayName("parses equipment gear items")
    void testParseEquipment() {
        String statBlock = """
            Merchant CR 1
            N Medium humanoid
            AC 12
            hp 10
            Str 10, Dex 10, Con 10, Int 10, Wis 10, Cha 10
            Combat Gear potion of healing, alchemist fire
            Other Gear merchant's scales, 50 gp, silk clothing
            Languages Common, Dwarven, Elven
            """;

        NPC npc = parser.parseNPCText(statBlock);

        assertTrue(npc.getCombatGear().contains("potion of healing"));
        assertTrue(npc.getCombatGear().contains("alchemist fire"));
        assertTrue(npc.getOtherGear().contains("merchant's scales"));
        assertTrue(npc.getOtherGear().contains("50 gp"));
        assertTrue(npc.getOtherGear().contains("silk clothing"));

        assertTrue(npc.getLanguages().contains("Common"));
        assertTrue(npc.getLanguages().contains("Dwarven"));
        assertTrue(npc.getLanguages().contains("Elven"));
    }

    // === Multiple NPC Parsing Tests ===

    @Test
    @DisplayName("parses multiple NPCs from text with headers")
    void testParseMultipleNPCs() {
        String multiBlock = """
            **Goblin Scout** (CR 1/3)
            NE Small humanoid (goblinoid)
            AC 16, touch 13, flat-footed 14
            hp 6 (1d10+1)
            Fort +3, Ref +2, Will -1
            Str 11, Dex 13, Con 12, Int 10, Wis 9, Cha 8

            **Orc Warrior** (CR 1/2)
            CE Medium humanoid (orc)
            AC 13, touch 10, flat-footed 13
            hp 6 (1d10+1)
            Fort +4, Ref +0, Will -2
            Str 17, Dex 10, Con 12, Int 7, Wis 8, Cha 6

            **Ogre** (CR 3)
            CE Large humanoid (giant)
            AC 17, touch 8, flat-footed 17
            hp 30 (4d8+12)
            Fort +6, Ref +0, Will +3
            Str 21, Dex 8, Con 15, Int 6, Wis 10, Cha 7
            """;

        List<NPC> npcs = parser.parseMultipleNPCs(multiBlock);

        assertNotNull(npcs);
        assertEquals(3, npcs.size(), "Should parse 3 NPCs");

        assertEquals("Goblin Scout", npcs.get(0).getName());
        assertEquals("Orc Warrior", npcs.get(1).getName());
        assertEquals("Ogre", npcs.get(2).getName());

        assertEquals("1/3", npcs.get(0).getChallengeRating());
        assertEquals("1/2", npcs.get(1).getChallengeRating());
        assertEquals("3", npcs.get(2).getChallengeRating());
    }

    @Test
    @DisplayName("handles empty text in parseMultipleNPCs")
    void testParseMultipleNPCsEmptyInput() {
        List<NPC> npcs = parser.parseMultipleNPCs(null);
        assertNotNull(npcs);
        assertTrue(npcs.isEmpty());

        npcs = parser.parseMultipleNPCs("");
        assertNotNull(npcs);
        assertTrue(npcs.isEmpty());

        npcs = parser.parseMultipleNPCs("   ");
        assertNotNull(npcs);
        assertTrue(npcs.isEmpty());
    }

    @Test
    @DisplayName("skips non-stat-block content in multiple NPCs")
    void testParseMultipleNPCsSkipsJunk() {
        String mixedText = """
            This is some flavor text about goblins.
            They live in caves and are very aggressive.

            **Goblin** (CR 1/3)
            NE Small humanoid
            AC 16, hp 6
            Fort +3, Ref +2, Will -1
            Str 11, Dex 13, Con 12, Int 10, Wis 9, Cha 8

            More flavor text here that doesn't belong.

            **Orc** (CR 1/2)
            CE Medium humanoid
            AC 13, hp 6
            Fort +4, Ref +0, Will -2
            Str 17, Dex 10, Con 12, Int 7, Wis 8, Cha 6
            """;

        List<NPC> npcs = parser.parseMultipleNPCs(mixedText);

        assertNotNull(npcs);
        assertEquals(2, npcs.size(), "Should find 2 NPCs ignoring flavor text");
    }

    // === Name Extraction Edge Cases ===

    @Test
    @DisplayName("handles name with parenthetical subtitle")
    void testNameWithParenthetical() {
        String statBlock = """
            Elric the Wise (Soul-Echo)
            CR 8 XP 4800
            N Medium humanoid
            AC 18
            hp 65
            Str 10, Dex 14, Con 10, Int 20, Wis 14, Cha 12
            """;

        NPC npc = parser.parseNPCText(statBlock);
        assertEquals("Elric the Wise (Soul-Echo)", npc.getName());
    }

    @Test
    @DisplayName("handles name with trailing pipe content")
    void testNameWithPipeContent() {
        String statBlock = """
            Dragon, Red Wyrm | XP 102,400 CR 20
            CE Huge dragon
            AC 38
            hp 380
            Str 37, Dex 10, Con 29, Int 18, Wis 17, Cha 18
            """;

        NPC npc = parser.parseNPCText(statBlock);
        // Should strip the pipe content
        assertEquals("Dragon, Red Wyrm", npc.getName());
    }

    // === NPCParseException Tests ===

    @Test
    @DisplayName("NPCParseException has expected constructors")
    void testNPCParseException() {
        NPCParser.NPCParseException ex1 = new NPCParser.NPCParseException("test message");
        assertEquals("test message", ex1.getMessage());

        NPCParser.NPCParseException ex2 = new NPCParser.NPCParseException("wrapped", new RuntimeException("cause"));
        assertEquals("wrapped", ex2.getMessage());
        assertNotNull(ex2.getCause());
        assertEquals("cause", ex2.getCause().getMessage());
    }
}

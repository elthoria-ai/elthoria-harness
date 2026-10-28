package ai.elthoria.util;

import ai.elthoria.models.npc.Defense;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.models.npc.Offense;
import ai.elthoria.models.npc.Statistics;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class StatBlockFormatterTest {

    @Test
    void formatsPathfinderStatBlocksWithCoreSections() {
        NPC npc = NPC.builder()
                .name("Goblin Scout")
                .type("goblinoid")
                .challengeRating("1")
                .xp(400)
                .size("Small")
                .alignment("ng")
                .creatureType("humanoid")
                .initiativeModifier("+2")
                .defense(Defense.builder()
                        .ac(16)
                        .touchAc(13)
                        .flatFootedAc(14)
                        .hp("11")
                        .fortitudeSave(3)
                        .reflexSave(4)
                        .willSave(1)
                        .build())
                .offense(Offense.builder().speed(30).build())
                .statistics(Statistics.builder()
                        .strength(12)
                        .dexterity(18)
                        .constitution(12)
                        .intelligence(10)
                        .wisdom(10)
                        .charisma(8)
                        .build())
                .build();

        String output = new StatBlockFormatter().npcToPathfinderText(npc);

        assertTrue(output.contains("Goblin Scout (goblinoid)"));
        assertTrue(output.contains("DEFENSE"));
        assertTrue(output.contains("AC 16, touch 13, flat-footed 14"));
        assertTrue(output.contains("OFFENSE"));
        assertTrue(output.contains("STATISTICS"));
        assertTrue(output.contains("Str 12, Dex 18, Con 12, Int 10, Wis 10, Cha 8"));
    }

    @Test
    void formatsANTLRIdentifiersAndCoreAttributes() {
        NPC npc = NPC.builder()
                .name("Goblin Scout")
                .challengeRating("1")
                .size("Small")
                .alignment("NG")
                .creatureType("humanoid")
                .statistics(Statistics.builder()
                        .strength(12)
                        .dexterity(18)
                        .constitution(12)
                        .intelligence(10)
                        .wisdom(10)
                        .charisma(8)
                        .build())
                .build();

        String output = new StatBlockFormatter().npcToANTLRFormat(npc);

        assertTrue(output.startsWith("stat_goblin_scout: \"Goblin Scout\" cr=1"));
        assertTrue(output.contains("abilities=[STR=12,DEX=18,CON=12,INT=10,WIS=10,CHA=8]"));
        assertTrue(output.contains("size=small type=humanoid alignment=ng"));
    }
}

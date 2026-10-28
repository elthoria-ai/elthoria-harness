package ai.elthoria.contenttooling.csv;

import ai.elthoria.models.Feat;
import ai.elthoria.models.RPGClass;
import ai.elthoria.models.Spell;
import ai.elthoria.models.csv.CSVArmor;
import ai.elthoria.models.csv.CSVFeat;
import ai.elthoria.models.csv.CSVMonster;
import ai.elthoria.models.items.Armor;
import ai.elthoria.models.items.ArmorType;
import ai.elthoria.models.npc.NPC;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TransformerTest {

    @Test
    void spellTransformerUsesResolverAndRetainsEveryResolvedClassLevel() {
        RPGClass wizard = RPGClass.builder().id(1L).name("Wizard").build();
        RPGClass cleric = RPGClass.builder().id(2L).name("Cleric").build();
        Map<String, RPGClass> classes = Map.of("Wizard", wizard, "Cleric", cleric);
        SpellTransformer transformer = new SpellTransformer(
                className -> Optional.ofNullable(classes.get(className)));

        Spell spell = transformer.transformRow(new String[] {
                "Shield", "abjuration", "", "", "1 standard action", "personal",
                "you", "1 min./level", "Will negates", "no", "A protective disk.",
                "Wizard", "1", "Cleric", "2"
        });

        assertEquals("Shield", spell.getName());
        assertEquals(Map.of("Wizard", 1, "Cleric", 2),
                spell.getSpellLevels().stream().collect(Collectors.toMap(
                        level -> level.getRpgClass().getName(),
                        level -> level.getLevel())));
    }

    @Test
    void spellTransformerRejectsMissingClassAndShortRowsExplicitly() {
        SpellTransformer transformer = new SpellTransformer(className -> Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> transformer.transformRow(new String[] {"too", "short"}));
        assertThrows(IllegalArgumentException.class,
                () -> transformer.transformRow(new String[] {
                        "Shield", "abjuration", "", "", "", "", "", "", "", "", "",
                        "Unknown", "1"
                }));
    }

    @Test
    void armorTransformerMapsCsvFieldsWithoutHostServices() {
        CSVArmor row = new CSVArmor();
        row.setName("Padded Armor");
        row.setCategory("Light");
        row.setCost("15 gp");
        row.setArmorBonus("+1");
        row.setMaxDexBonus("+8");
        row.setArmorCheckPenalty("0");
        row.setArcaneSpellFailure("5%");
        row.setWeight("10 lb.");

        Armor armor = new ArmorTransformer().transform(row);

        assertEquals("Padded Armor", armor.getName());
        assertEquals(ArmorType.PADDED, armor.getArmorType());
        assertEquals(1500, armor.getItemValue());
        assertEquals(1, armor.getArmorBonus());
        assertEquals(10, armor.getWeight());
    }

    @Test
    void featAndNpcTransformersMapRepresentativeRowsWithoutRepositories() {
        CSVFeat featRow = new CSVFeat();
        featRow.setId(7L);
        featRow.setName("Steadfast");
        featRow.setType("combat");

        Feat feat = new FeatTransformer().transform(featRow);

        assertEquals(7L, feat.getId());
        assertEquals("Steadfast", feat.getName());
        assertEquals(Feat.FeatType.COMBAT, feat.getType());

        CSVMonster monsterRow = new CSVMonster();
        monsterRow.setName("Clockwork Scout");
        monsterRow.setXp("400");
        monsterRow.setType("construct");
        monsterRow.setCr("2");

        NPC npc = new NPCTransformer().transform(monsterRow);

        assertEquals("Clockwork Scout", npc.getName());
        assertEquals(400, npc.getXp());
        assertEquals("construct", npc.getCreatureType());
    }
}

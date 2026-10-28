package ai.elthoria.contenttooling;

import ai.elthoria.models.RPGClass;
import ai.elthoria.models.Spell;
import ai.elthoria.models.items.Armor;
import ai.elthoria.models.items.ArmorType;
import ai.elthoria.models.items.Weapon;
import ai.elthoria.models.items.WeaponCategory;
import ai.elthoria.models.items.WeaponType;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ContentSourceAndLoaderTest {
    @Test
    void weaponLoaderParsesAndCachesInMemoryContent() throws IOException {
        String csv = String.join("\n",
                "category,subcategory,name,cost,dmg_s,dmg_m,critical,range,weight,type,special,source",
                "Simple,One-Handed Melee Weapons,Longsword,15 gp,1d6,1d8,19-20/×2,30 ft.,4,Weapon,versatile,Core");

        WeaponLoader loader = new WeaponLoader(() -> new StringReader(csv));
        List<Weapon> firstLoad = loader.load();

        assertEquals(1, firstLoad.size());
        assertEquals("Longsword", firstLoad.get(0).getName());
        assertEquals(WeaponType.LONGSWORD, firstLoad.get(0).getWeaponType());
        assertEquals(WeaponCategory.ONE_HANDED_MELEE, firstLoad.get(0).getCategory());
        assertEquals(8, firstLoad.get(0).getDamageDice().getType().getSides());
        assertEquals(30, firstLoad.get(0).getRange());
        assertSame(firstLoad, loader.load());
    }

    @Test
    void armorLoaderParsesInMemoryContent() throws IOException {
        String csv = String.join("\n",
                "category,Armor,cost,Armor_Shield_Bonus,Max_Dex_Bonus,Armor_Check_Penalty,Arcane_Spell_Failure,Speed_30ft,Speed_20ft,Weight,Source",
                "LIGHT_ARMORS,Leather,10 gp,+2,+6,0,10%,30,20,15,Core");

        Armor armor = new ArmorLoader(() -> new StringReader(csv)).load().get(0);

        assertEquals("Leather", armor.getName());
        assertEquals(ArmorType.LEATHER, armor.getArmorType());
        assertEquals(2, armor.getArmorBonus());
        assertEquals(6, armor.getMaxDexBonus());
        assertEquals(10, armor.getArcaneSpellFailureChance());
    }

    @Test
    void spellLoaderUsesTheRepositoryNeutralClassResolver() throws IOException {
        String csv = String.join("\n",
                "name,school,wiz",
                "Shield,abjuration,1");
        RPGClass wizard = RPGClass.builder().name("Wizard").build();
        SpellLoader loader = new SpellLoader(
                () -> new StringReader(csv),
                new PathfinderParseUtils()
        );

        List<Spell> spells = loader.loadWithClasses(className -> "Wizard".equals(className)
                ? Optional.of(wizard)
                : Optional.empty());

        assertEquals(1, spells.size());
        assertEquals(1, spells.get(0).getSpellLevels().size());
        assertSame(wizard, spells.get(0).getSpellLevels().iterator().next().getRpgClass());
    }
}

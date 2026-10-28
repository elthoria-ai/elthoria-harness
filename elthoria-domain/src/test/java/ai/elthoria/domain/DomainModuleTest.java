package ai.elthoria.domain;

import ai.elthoria.models.AbilityType;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.items.Inventory;
import ai.elthoria.util.BonusQuery;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DomainModuleTest {

    @Test
    void exposesCharacterItemsAndBonusContractsFromOneReusableJar() {
        RPGCharacter character = RPGCharacter.builder()
            .name("Module boundary")
            .inventory(new Inventory())
            .build();

        BonusQuery query = BonusQuery.builder()
            .abilityType(AbilityType.STRENGTH)
            .build();

        assertThat(character.getName()).isEqualTo("Module boundary");
        assertThat(character.getInventory()).isNotNull();
        assertThat(query.getAbilityType()).isEqualTo(AbilityType.STRENGTH);
    }
}

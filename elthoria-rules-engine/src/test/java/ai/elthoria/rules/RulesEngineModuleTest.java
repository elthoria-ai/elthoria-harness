package ai.elthoria.rules;

import ai.elthoria.rules.spi.RuleToggleProvider;
import ai.elthoria.services.DiceRollerService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RulesEngineModuleTest {

    private final RuleToggleProvider allEnabled = (gameId, feature) -> true;

    @Test
    void exposesProgressionRulesWithoutTheExecutableApplication() {
        XPLevelingService leveling = new XPLevelingService(allEnabled);

        assertEquals(2_000, leveling.getXPForLevel(2, XPLevelingService.AdvancementTrack.MEDIUM));
        assertEquals(2, leveling.getLevelForXP(2_000, XPLevelingService.AdvancementTrack.MEDIUM));
        assertTrue(leveling.isEnabled(42L));
    }

    @Test
    void ownsAReusableDiceService() {
        int result = new DiceRollerService().rollDice(3, 6);

        assertTrue(result >= 3 && result <= 18);
    }
}

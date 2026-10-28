package ai.elthoria.campaign.api;

import ai.elthoria.application.port.CharacterStatePort;
import ai.elthoria.application.port.CharacterVerificationPort;
import ai.elthoria.application.port.GameLifecyclePort;
import ai.elthoria.application.port.InitiativeTrackerReadPort;
import ai.elthoria.contracts.character.CharacterActiveFeatures;
import ai.elthoria.contracts.character.CharacterArmorClass;
import ai.elthoria.contracts.character.CharacterComparisonResult;
import ai.elthoria.contracts.character.CharacterExpectedAttack;
import ai.elthoria.contracts.character.CharacterExpectedValues;
import ai.elthoria.contracts.character.CharacterFeatureToggle;
import ai.elthoria.contracts.character.CharacterSaves;
import ai.elthoria.contracts.character.CharacterSpellStats;
import ai.elthoria.contracts.character.CharacterVerificationResult;
import ai.elthoria.contracts.character.CharacterVerificationState;
import ai.elthoria.contracts.chat.CampaignParticipant;
import ai.elthoria.contracts.chat.CampaignTurnCommand;
import ai.elthoria.contracts.game.GameDraft;
import ai.elthoria.contracts.game.GameSummary;
import ai.elthoria.contracts.combat.InitiativeTrackerSnapshot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CampaignApiModuleTest {

    private static final Class<?>[] CHARACTER_CONTRACTS = {
            CharacterVerificationResult.class,
            CharacterComparisonResult.class,
            CharacterExpectedAttack.class,
            CharacterArmorClass.class,
            CharacterSpellStats.class,
            CharacterSaves.class,
            CharacterExpectedValues.class,
            CharacterActiveFeatures.class,
            CharacterVerificationState.class,
            CharacterFeatureToggle.class
    };

    @Test
    void exposesCampaignContractsAndPortsFromTheDedicatedArtifact() {
        assertEquals("1", CampaignApi.CONTRACT_VERSION);
        assertTrue(GameDraft.class.isRecord());
        assertTrue(GameSummary.class.isRecord());
        assertTrue(InitiativeTrackerSnapshot.class.isRecord());
        assertTrue(CampaignParticipant.class.isRecord());
        assertTrue(CampaignTurnCommand.class.isRecord());
        for (Class<?> contract : CHARACTER_CONTRACTS) {
            assertTrue(contract.isRecord(), contract.getName() + " must remain a record");
            assertEquals("ai.elthoria.contracts.character", contract.getPackageName());
            assertLoadedFromArtifact(contract, "elthoria-character-tools");
        }
        assertEquals("ai.elthoria.application.port", GameLifecyclePort.class.getPackageName());
        assertEquals("ai.elthoria.application.port", CharacterStatePort.class.getPackageName());
        assertEquals("ai.elthoria.application.port", CharacterVerificationPort.class.getPackageName());
        assertEquals("ai.elthoria.application.port", InitiativeTrackerReadPort.class.getPackageName());
        assertLoadedFromArtifact(CharacterStatePort.class, "elthoria-campaign-api");
        assertLoadedFromArtifact(CharacterVerificationPort.class, "elthoria-campaign-api");
        assertLoadedFromArtifact(InitiativeTrackerSnapshot.class, "elthoria-campaign-api");
        assertLoadedFromArtifact(InitiativeTrackerReadPort.class, "elthoria-campaign-api");
        assertTrue(CampaignApi.class.getProtectionDomain().getCodeSource().getLocation().toString()
                .contains("elthoria-campaign-api"));
    }

    private static void assertLoadedFromArtifact(Class<?> type, String artifactName) {
        String location = type.getProtectionDomain().getCodeSource().getLocation().toString();
        assertTrue(location.contains(artifactName),
                type.getName() + " must load from " + artifactName + " but loaded from " + location);
    }
}

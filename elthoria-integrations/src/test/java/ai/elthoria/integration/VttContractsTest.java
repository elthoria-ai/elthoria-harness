package ai.elthoria.integration;

import ai.elthoria.contracts.vtt.VttCapabilities;
import ai.elthoria.contracts.vtt.VttSceneSyncSnapshot;
import ai.elthoria.contracts.vtt.VttSyncEvent;
import ai.elthoria.contracts.vtt.VttTokenState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class VttContractsTest {

    @Test
    void playerSafeProjectionStripsHiddenTokensAndGmNotes() {
        VttTokenState hero = new VttTokenState("tok-1", "char-1", "Rowan", 2, 3, 0, "FRIENDLY", false, List.of("BLESS"));
        VttTokenState assassin = new VttTokenState("tok-2", "npc-9", "Shadow Rogue", 7, 4, 0, "HOSTILE", true, List.of("INVISIBLE"));

        VttSceneSyncSnapshot gmSnapshot = new VttSceneSyncSnapshot(
                VttSceneSyncSnapshot.SCHEMA_VERSION,
                1L,
                "scene-dock",
                "Greywater Pier",
                "SQUARE",
                20,
                15,
                "rev-4",
                VttSceneSyncSnapshot.AUDIENCE_GM,
                false,
                List.of(hero, assassin),
                "Assassin ambushes when party crosses pier 3");

        VttSceneSyncSnapshot playerSnapshot = gmSnapshot.toPlayerSafe();
        assertTrue(playerSnapshot.playerSafe());
        assertEquals(VttSceneSyncSnapshot.AUDIENCE_PLAYER, playerSnapshot.audience());
        assertNull(playerSnapshot.gmNotes());
        assertEquals(1, playerSnapshot.tokens().size());
        assertEquals("Rowan", playerSnapshot.tokens().get(0).name());
    }

    @Test
    void playerAudienceRejectsHiddenTokensAndGmNotesFailClosed() {
        VttTokenState hidden = new VttTokenState("tok-2", "npc-9", "Shadow Rogue", 7, 4, 0, "HOSTILE", true, List.of());

        assertThrows(IllegalArgumentException.class, () -> new VttSceneSyncSnapshot(
                VttSceneSyncSnapshot.SCHEMA_VERSION,
                1L,
                "scene-dock",
                "Greywater Pier",
                "SQUARE",
                20,
                15,
                "rev-4",
                VttSceneSyncSnapshot.AUDIENCE_PLAYER,
                true,
                List.of(hidden),
                null));

        assertThrows(IllegalArgumentException.class, () -> new VttSceneSyncSnapshot(
                VttSceneSyncSnapshot.SCHEMA_VERSION,
                1L,
                "scene-dock",
                "Greywater Pier",
                "SQUARE",
                20,
                15,
                "rev-4",
                VttSceneSyncSnapshot.AUDIENCE_PLAYER,
                true,
                List.of(),
                "Secret trap door at (5,5)"));
    }

    @Test
    void foundryCapabilitiesAndSyncEventValidateCleanly() {
        VttCapabilities caps = VttCapabilities.foundryAcpBridge();
        assertEquals("foundry-vtt", caps.vttType());
        assertEquals("acp-v1-ws", caps.protocol());
        assertTrue(caps.supportsTokens());
        assertTrue(caps.supportsChatWhispers());

        VttSyncEvent event = new VttSyncEvent(
                VttSyncEvent.SCHEMA_VERSION,
                VttSyncEvent.EventType.TOKEN_MOVED,
                1L,
                "scene-dock",
                "foundry-vtt",
                VttSceneSyncSnapshot.AUDIENCE_GM,
                "rev-5",
                Map.of("tokenId", "tok-1", "x", 4, "y", 5));
        assertEquals(VttSyncEvent.EventType.TOKEN_MOVED, event.eventType());
        assertEquals(4, event.payload().get("x"));
    }
}

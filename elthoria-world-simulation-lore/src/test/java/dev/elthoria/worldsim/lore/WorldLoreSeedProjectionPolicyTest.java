package dev.elthoria.worldsim.lore;

import ai.elthoria.models.LorebookEntry;
import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.lore.WorldLoreSeedProjectionPolicy;
import ai.elthoria.worldsim.engine.lore.LoreConstraintCompiler;
import ai.elthoria.worldsim.engine.lore.LoreConstraintManifest;
import ai.elthoria.worldsim.engine.lore.LoreConstraintValidator;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldLoreSeedProjectionPolicyTest {

    @Test
    void seedsRequiredEntitiesAndRelationsDeterministically() {
        LoreConstraintManifest manifest = new LoreConstraintCompiler().compile(List.of(entry(
                201L,
                "Blackfen Marsh, Marsh Cult",
                "The Marsh Cult is located in Blackfen Marsh.")));
        WorldLoreSeedProjectionPolicy policy =
                new WorldLoreSeedProjectionPolicy(new LoreConstraintValidator());
        WorldSimState state = WorldSimState.builder().seed("seed").build();

        policy.seedRequiredEntities(state, manifest, new SimRng("seed", "1", 0), null);
        policy.applyRequiredRelations(state, manifest);

        assertFalse(state.getRegions().isEmpty());
        assertFalse(state.getFactions().isEmpty());
        assertEquals(1, state.getFactions().values().iterator().next().getTerritoryRegionIds().size());
        assertTrue(state.getFactions().values().iterator().next().getTerritoryRegionIds()
                .contains(state.getRegions().keySet().iterator().next()));
    }

    @Test
    void repeatedProjectionIsIdempotentForEntityStores() {
        LoreConstraintManifest manifest = new LoreConstraintCompiler().compile(List.of(entry(
                202L, "Frost Coast", "Frost Coast")));
        WorldLoreSeedProjectionPolicy policy =
                new WorldLoreSeedProjectionPolicy(new LoreConstraintValidator());
        WorldSimState state = WorldSimState.builder().seed("same").build();
        SimRng rng = new SimRng("same", "1", 0);

        policy.seedRequiredEntities(state, manifest, rng, null);
        int regions = state.getRegions().size();
        policy.seedRequiredEntities(state, manifest, rng, null);

        assertEquals(regions, state.getRegions().size());
        assertEquals(1, regions);
    }

    private LorebookEntry entry(Long id, String keys, String content) {
        return LorebookEntry.builder()
                .id(id)
                .lorebookId(1L)
                .keys(keys)
                .content(content)
                .enabled(true)
                .insertionOrder(10)
                .build();
    }
}

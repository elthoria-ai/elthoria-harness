package ai.elthoria.models;

import ai.elthoria.models.dto.RaceDTO;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import javax.persistence.Column;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RaceMovementPolicyTest {
    private static final ArmorLoadMovementPolicy[] NULLABLE_POLICIES = {
            null,
            ArmorLoadMovementPolicy.UNREVIEWED,
            ArmorLoadMovementPolicy.STANDARD,
            ArmorLoadMovementPolicy.IGNORE_ARMOR_AND_LOAD_REDUCTION
    };

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void enumHasExactlyTheThreeReviewedPolicyStates() {
        assertArrayEquals(new ArmorLoadMovementPolicy[]{
                ArmorLoadMovementPolicy.UNREVIEWED,
                ArmorLoadMovementPolicy.STANDARD,
                ArmorLoadMovementPolicy.IGNORE_ARMOR_AND_LOAD_REDUCTION
        }, ArmorLoadMovementPolicy.values());
    }

    @Test
    void entityAndDtoDefaultsRemainNullableIncludingBuilders() {
        assertNull(new Race().getArmorLoadMovementPolicy());
        assertNull(Race.builder().build().getArmorLoadMovementPolicy());
        assertNull(new RaceDTO().getArmorLoadMovementPolicy());
        assertNull(RaceDTO.builder().build().getArmorLoadMovementPolicy());
    }

    @Test
    void originalPublicConstructorsRemainAvailableWithoutInventingAReview() {
        List<UnifiedBonus> bonuses = new ArrayList<>();
        Map<String, String> abilities = new HashMap<>();
        Race race = new Race(41L, null, "Legacy", "Description", "Physical", "Culture", "History",
                bonuses, 20, 1, abilities);
        RaceDTO dto = new RaceDTO(41L, "Legacy", "Description", "Physical", "Culture", "History",
                new ArrayList<>(), 20, 1, abilities);

        assertNull(race.getArmorLoadMovementPolicy());
        assertNull(dto.getArmorLoadMovementPolicy());
        assertEquals(41L, race.getId());
        assertEquals(41L, dto.getId());
        assertEquals(20, race.getSpeed());
        assertEquals(20, dto.getSpeed());
        assertEquals(1, race.getBonusSkillPointsPerLevel());
        assertEquals(1, dto.getBonusSkillPointsPerLevel());
        assertSame(bonuses, race.getBonuses());
        assertSame(abilities, race.getSpecialAbilities());
        assertSame(abilities, dto.getSpecialAbilities());
    }

    @Test
    void policyPersistsAsANullableStringWithoutADatabaseDefault() throws Exception {
        Field field = Race.class.getDeclaredField("armorLoadMovementPolicy");
        assertSame(ArmorLoadMovementPolicy.class, field.getType());
        assertEquals(EnumType.STRING, field.getAnnotation(Enumerated.class).value());
        Column column = field.getAnnotation(Column.class);
        assertEquals("armor_load_movement_policy", column.name());
        assertEquals(40, column.length());
        assertTrue(column.nullable());
        assertEquals("", column.columnDefinition());
    }

    @Test
    void nullableAndAllExplicitPoliciesRoundTripWithEitherIdMode() {
        for (ArmorLoadMovementPolicy policy : NULLABLE_POLICIES) {
            Race source = Race.builder().id(41L).name("Reviewed race").speed(20)
                    .armorLoadMovementPolicy(policy).build();
            for (boolean exportIds : new boolean[]{false, true}) {
                RaceDTO dto = source.mapToDTO(exportIds);
                assertSame(policy, dto.getArmorLoadMovementPolicy());
                assertEquals(exportIds ? 41L : 0L, dto.getId());
                for (boolean importIds : new boolean[]{false, true}) {
                    Race restored = dto.mapToEntity(importIds);
                    assertSame(policy, restored.getArmorLoadMovementPolicy());
                    assertEquals(exportIds && importIds ? 41L : 0L, restored.getId());
                    assertEquals(20, restored.getSpeed());
                    assertEquals("Reviewed race", restored.getName());
                }
            }
            Race defaultRoundTrip = source.mapToDTO().mapToEntity();
            assertSame(policy, defaultRoundTrip.getArmorLoadMovementPolicy());
            assertEquals(41L, defaultRoundTrip.getId());
        }
    }

    @Test
    void updateFromEntityCopiesEveryPolicyIncludingNullIntoAnExistingDto() {
        for (ArmorLoadMovementPolicy policy : NULLABLE_POLICIES) {
            RaceDTO dto = RaceDTO.builder()
                    .armorLoadMovementPolicy(ArmorLoadMovementPolicy.IGNORE_ARMOR_AND_LOAD_REDUCTION).build();
            Race entity = Race.builder().armorLoadMovementPolicy(policy).build();
            dto.updateFromEntity(entity);
            assertSame(policy, dto.getArmorLoadMovementPolicy());
        }
    }

    @Test
    void omittedAndNullDtoUpdatesPreserveEveryStoredPolicy() throws Exception {
        for (ArmorLoadMovementPolicy stored : NULLABLE_POLICIES) {
            for (String json : new String[]{"{}", "{\"armorLoadMovementPolicy\":null}"}) {
                Race race = Race.builder().armorLoadMovementPolicy(stored).build();
                RaceDTO update = mapper.readValue(json, RaceDTO.class);
                assertNull(update.getArmorLoadMovementPolicy());
                race.updateFromDTO(update);
                assertSame(stored, race.getArmorLoadMovementPolicy(), json);
            }
            Race race = Race.builder().armorLoadMovementPolicy(stored).build();
            race.updateFromDTO(new RaceDTO());
            race.updateFromDTO(RaceDTO.builder().build());
            assertSame(stored, race.getArmorLoadMovementPolicy());
        }
    }

    @Test
    void nonNullDtoUpdatesReplaceReviewAndUnreviewedExplicitlyResetsIt() throws Exception {
        for (ArmorLoadMovementPolicy stored : NULLABLE_POLICIES) {
            for (ArmorLoadMovementPolicy update : ArmorLoadMovementPolicy.values()) {
                Race race = Race.builder().armorLoadMovementPolicy(stored).build();
                RaceDTO dto = mapper.readValue("{\"armorLoadMovementPolicy\":\"" + update.name() + "\"}",
                        RaceDTO.class);
                race.updateFromDTO(dto);
                assertSame(update, race.getArmorLoadMovementPolicy());
            }
        }
    }

    @Test
    void actualJacksonRoundTripsExactEnumNamesAndTheOptionalDtoProperty() throws Exception {
        for (ArmorLoadMovementPolicy policy : ArmorLoadMovementPolicy.values()) {
            String expected = "\"" + policy.name() + "\"";
            assertEquals(expected, mapper.writeValueAsString(policy));
            assertSame(policy, mapper.readValue(expected, ArmorLoadMovementPolicy.class));
            RaceDTO dto = RaceDTO.builder().armorLoadMovementPolicy(policy).build();
            String json = mapper.writeValueAsString(dto);
            JsonNode tree = mapper.readTree(json);
            assertEquals(policy.name(), tree.get("armorLoadMovementPolicy").textValue());
            assertSame(policy, mapper.readValue(json, RaceDTO.class).getArmorLoadMovementPolicy());
        }
    }

    @Test
    void legacyJsonAndExplicitJsonNullDoNotBecomeAnImplicitPolicy() throws Exception {
        assertNull(mapper.readValue("null", ArmorLoadMovementPolicy.class));
        for (String json : new String[]{"{}", "{\"armorLoadMovementPolicy\":null}"}) {
            RaceDTO dto = mapper.readValue(json, RaceDTO.class);
            assertNull(dto.getArmorLoadMovementPolicy());
            assertNull(dto.mapToEntity(true).getArmorLoadMovementPolicy());
            assertNull(dto.mapToEntity(false).getArmorLoadMovementPolicy());
            assertFalse(mapper.readTree(mapper.writeValueAsString(dto)).has("armorLoadMovementPolicy"));
        }
    }

    @Test
    void actualJacksonRejectsOrdinalsOtherShapesUnknownNamesAndAliases() {
        String[] invalidJson = {
                "0", "1", "2", "-1", "3", "2147483648", "0.0", "1.5", "1e0",
                "true", "false", "{}", "{\"name\":\"STANDARD\"}", "[]", "[\"STANDARD\"]", "[null]",
                "\"\"", "\"UNKNOWN\"", "\"NORMAL\"", "\"IGNORE_ARMOR\"", "\"null\"", "\"0\"",
                "\"unreviewed\"", "\"standard\"", "\"Standard\"", "\"ignore_armor_and_load_reduction\"",
                "\" STANDARD\"", "\"STANDARD \"", "\"\\tSTANDARD\"", "\"STANDARD\\n\"",
                "\"IGNORE ARMOR AND LOAD REDUCTION\"", "\"IGNORE-ARMOR-AND-LOAD-REDUCTION\""
        };
        for (String json : invalidJson) {
            assertThrows(JsonMappingException.class,
                    () -> mapper.readValue(json, ArmorLoadMovementPolicy.class), json);
            String dtoJson = "{\"armorLoadMovementPolicy\":" + json + "}";
            assertThrows(JsonMappingException.class,
                    () -> mapper.readValue(dtoJson, RaceDTO.class), dtoJson);
        }
    }

    @Test
    void raceNamesAndSpecialAbilityProseNeverInferOrOverrideAReview() {
        List<Map<String, String>> traits = Arrays.asList(null, Map.of(),
                Map.of("Slow and Steady", "Speed is never modified by armor or encumbrance."),
                Map.of("Ordinary movement", "Armor and heavy loads reduce speed normally."));
        for (ArmorLoadMovementPolicy policy : NULLABLE_POLICIES) {
            for (String name : new String[]{"Dwarf", "dwarf", "Human", "IGNORE_ARMOR_AND_LOAD_REDUCTION"}) {
                for (Map<String, String> abilities : traits) {
                    Race race = Race.builder().name(name).specialAbilities(abilities)
                            .armorLoadMovementPolicy(policy).build();
                    assertSame(policy, race.getArmorLoadMovementPolicy());
                    RaceDTO dto = race.mapToDTO();
                    assertSame(policy, dto.getArmorLoadMovementPolicy());
                    assertSame(policy, dto.mapToEntity(true).getArmorLoadMovementPolicy());
                    assertSame(policy, dto.mapToEntity(false).getArmorLoadMovementPolicy());
                    RaceDTO refreshed = new RaceDTO();
                    refreshed.updateFromEntity(race);
                    assertSame(policy, refreshed.getArmorLoadMovementPolicy());
                }
            }
        }
    }

    @Test
    void editingRacialNamesAndAbilitiesDoesNotChangeTheStoredReview() {
        for (ArmorLoadMovementPolicy policy : NULLABLE_POLICIES) {
            Race race = Race.builder().name("Human").armorLoadMovementPolicy(policy).build();
            race.setName("Dwarf");
            race.addSpecialAbility("Slow and Steady", "Speed is never modified by armor or encumbrance.");
            assertSame(policy, race.getArmorLoadMovementPolicy());
            race.removeSpecialAbility("Slow and Steady");
            assertSame(policy, race.getArmorLoadMovementPolicy());
            race.updateFromDTO(RaceDTO.builder().name("Human")
                    .specialAbilities(Map.of("Movement", "Armor reduces speed normally.")).build());
            assertSame(policy, race.getArmorLoadMovementPolicy());
        }
    }
}

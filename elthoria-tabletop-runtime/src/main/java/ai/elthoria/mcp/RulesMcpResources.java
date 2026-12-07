package ai.elthoria.mcp;

import ai.elthoria.models.*;
import ai.elthoria.models.items.Accessory;
import ai.elthoria.models.items.Armor;
import ai.elthoria.models.items.Item;
import ai.elthoria.models.items.Weapon;
import ai.elthoria.repositories.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.*;
import ai.elthoria.models.*;
import ai.elthoria.models.items.*;
import ai.elthoria.models.Spell;
import ai.elthoria.repositories.*;
import ai.elthoria.services.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * MCP Resources for Game Rules/Mechanics data.
 *
 * Provides read-only access to:
 * - rules://classes - All RPG classes
 * - rules://races - All races
 * - rules://feats - All feats
 * - rules://spells - All spells
 * - rules://items - All items
 * - rules://buffs - All buffs
 */
@Component
public class RulesMcpResources {

    @Autowired
    private RPGClassRepository rpgClassRepository;

    @Autowired
    private RaceRepository raceRepository;

    @Autowired
    private FeatRepository featRepository;

    @Autowired
    private SpellRepository spellRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private BuffRepository buffRepository;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncResourceSpecification> getResourceSpecifications() {
        return List.of(
                listClassesResource(),
                listRacesResource(),
                listFeatsResource(),
                listSpellsResource(),
                listItemsResource(),
                listBuffsResource()
        );
    }

    private McpServerFeatures.SyncResourceSpecification listClassesResource() {
        Resource resource = new Resource(
                "rules://classes",
                "RPG Classes",
                "List all available RPG classes with their features",
                "application/json",
                null
        );

        return new McpServerFeatures.SyncResourceSpecification(
                resource,
                (exchange, request) -> {
                    try {
                        List<RPGClass> classes = StreamSupport
                                .stream(rpgClassRepository.findAll().spliterator(), false)
                                .collect(Collectors.toList());

                        List<Map<String, Object>> results = classes.stream()
                                .map(this::createClassSummary)
                                .collect(Collectors.toList());

                        String json = objectMapper.writeValueAsString(results);
                        return new ReadResourceResult(List.of(new TextResourceContents(
                                "rules://classes",
                                "application/json",
                                json
                        )));
                    } catch (Exception e) {
                        return errorResult("rules://classes", e);
                    }
                }
        );
    }

    private McpServerFeatures.SyncResourceSpecification listRacesResource() {
        Resource resource = new Resource(
                "rules://races",
                "Races",
                "List all available races with their bonuses and abilities",
                "application/json",
                null
        );

        return new McpServerFeatures.SyncResourceSpecification(
                resource,
                (exchange, request) -> {
                    try {
                        List<Race> races = StreamSupport
                                .stream(raceRepository.findAll().spliterator(), false)
                                .collect(Collectors.toList());

                        List<Map<String, Object>> results = races.stream()
                                .map(this::createRaceSummary)
                                .collect(Collectors.toList());

                        String json = objectMapper.writeValueAsString(results);
                        return new ReadResourceResult(List.of(new TextResourceContents(
                                "rules://races",
                                "application/json",
                                json
                        )));
                    } catch (Exception e) {
                        return errorResult("rules://races", e);
                    }
                }
        );
    }

    private McpServerFeatures.SyncResourceSpecification listFeatsResource() {
        Resource resource = new Resource(
                "rules://feats",
                "Feats",
                "List all available feats",
                "application/json",
                null
        );

        return new McpServerFeatures.SyncResourceSpecification(
                resource,
                (exchange, request) -> {
                    try {
                        List<Feat> feats = StreamSupport
                                .stream(featRepository.findAll().spliterator(), false)
                                .collect(Collectors.toList());

                        List<Map<String, Object>> results = feats.stream()
                                .map(this::createFeatSummary)
                                .collect(Collectors.toList());

                        String json = objectMapper.writeValueAsString(results);
                        return new ReadResourceResult(List.of(new TextResourceContents(
                                "rules://feats",
                                "application/json",
                                json
                        )));
                    } catch (Exception e) {
                        return errorResult("rules://feats", e);
                    }
                }
        );
    }

    private McpServerFeatures.SyncResourceSpecification listSpellsResource() {
        Resource resource = new Resource(
                "rules://spells",
                "Spells",
                "List all available spells",
                "application/json",
                null
        );

        return new McpServerFeatures.SyncResourceSpecification(
                resource,
                (exchange, request) -> {
                    try {
                        List<Spell> spells = StreamSupport
                                .stream(spellRepository.findAll().spliterator(), false)
                                .collect(Collectors.toList());

                        List<Map<String, Object>> results = spells.stream()
                                .map(this::createSpellSummary)
                                .collect(Collectors.toList());

                        String json = objectMapper.writeValueAsString(results);
                        return new ReadResourceResult(List.of(new TextResourceContents(
                                "rules://spells",
                                "application/json",
                                json
                        )));
                    } catch (Exception e) {
                        return errorResult("rules://spells", e);
                    }
                }
        );
    }

    private McpServerFeatures.SyncResourceSpecification listItemsResource() {
        Resource resource = new Resource(
                "rules://items",
                "Items",
                "List all items (weapons, armor, accessories)",
                "application/json",
                null
        );

        return new McpServerFeatures.SyncResourceSpecification(
                resource,
                (exchange, request) -> {
                    try {
                        List<Item> items = StreamSupport
                                .stream(itemRepository.findAll().spliterator(), false)
                                .collect(Collectors.toList());

                        List<Map<String, Object>> results = items.stream()
                                .map(this::createItemSummary)
                                .collect(Collectors.toList());

                        String json = objectMapper.writeValueAsString(results);
                        return new ReadResourceResult(List.of(new TextResourceContents(
                                "rules://items",
                                "application/json",
                                json
                        )));
                    } catch (Exception e) {
                        return errorResult("rules://items", e);
                    }
                }
        );
    }

    private McpServerFeatures.SyncResourceSpecification listBuffsResource() {
        Resource resource = new Resource(
                "rules://buffs",
                "Buffs",
                "List all available buffs and their effects",
                "application/json",
                null
        );

        return new McpServerFeatures.SyncResourceSpecification(
                resource,
                (exchange, request) -> {
                    try {
                        List<Buff> buffs = StreamSupport
                                .stream(buffRepository.findAll().spliterator(), false)
                                .collect(Collectors.toList());

                        List<Map<String, Object>> results = buffs.stream()
                                .map(this::createBuffSummary)
                                .collect(Collectors.toList());

                        String json = objectMapper.writeValueAsString(results);
                        return new ReadResourceResult(List.of(new TextResourceContents(
                                "rules://buffs",
                                "application/json",
                                json
                        )));
                    } catch (Exception e) {
                        return errorResult("rules://buffs", e);
                    }
                }
        );
    }

    // Helper methods

    private Map<String, Object> createClassSummary(RPGClass rpgClass) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", rpgClass.getId());
        summary.put("name", rpgClass.getName());
        summary.put("description", rpgClass.getDescription());
        if (rpgClass.getHitDice() != null) {
            summary.put("hit_dice", "d" + rpgClass.getHitDice().getType().getSides());
        }
        summary.put("skill_points_per_level", rpgClass.getSkillPointsPerLevel());
        summary.put("bab_progression", rpgClass.getBaseAttackBonusProgression() != null ?
                rpgClass.getBaseAttackBonusProgression().name() : null);
        summary.put("caster_type", rpgClass.getCasterType() != null ?
                rpgClass.getCasterType().name() : "NON_CASTER");
        return summary;
    }

    private Map<String, Object> createRaceSummary(Race race) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", race.getId());
        summary.put("name", race.getName());
        summary.put("description", race.getDescription());
        summary.put("speed", race.getSpeed());

        if (race.getBonuses() != null && !race.getBonuses().isEmpty()) {
            List<Map<String, Object>> bonuses = new ArrayList<>();
            for (UnifiedBonus bonus : race.getBonuses()) {
                Map<String, Object> bonusInfo = new LinkedHashMap<>();
                bonusInfo.put("type", bonus.getBonusType() != null ? bonus.getBonusType().name() : null);
                bonusInfo.put("amount", bonus.getAmount());
                bonuses.add(bonusInfo);
            }
            summary.put("bonuses", bonuses);
        }

        return summary;
    }

    private Map<String, Object> createFeatSummary(Feat feat) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", feat.getId());
        summary.put("name", feat.getName());
        summary.put("description", feat.getDescription());
        summary.put("prerequisites", feat.getPrerequisites());
        return summary;
    }

    private Map<String, Object> createSpellSummary(Spell spell) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", spell.getId());
        summary.put("name", spell.getName());
        summary.put("level", spell.getLevel());
        summary.put("school", spell.getSchool() != null ? spell.getSchool().name() : null);
        summary.put("casting_time", spell.getCastingTime());
        summary.put("range", spell.getRange());
        summary.put("duration", spell.getDuration());
        return summary;
    }

    private Map<String, Object> createItemSummary(Item item) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", item.getId());
        summary.put("name", item.getName());
        summary.put("description", item.getDescription());
        summary.put("value", item.getItemValue());
        summary.put("weight", item.getWeight());

        if (item instanceof Weapon) {
            Weapon weapon = (Weapon) item;
            summary.put("item_type", "WEAPON");
            summary.put("damage", weapon.getDamageDice() != null ? weapon.getDamageDice().toString() : null);
            summary.put("damage_type", weapon.getDamageType() != null ? weapon.getDamageType().name() : null);
        } else if (item instanceof Armor) {
            Armor armor = (Armor) item;
            summary.put("item_type", "ARMOR");
            summary.put("ac_bonus", armor.getArmorBonus());
            summary.put("max_dex", armor.getMaxDexBonus());
            summary.put("armor_check_penalty", armor.getArmorCheckPenalty());
        } else if (item instanceof Accessory) {
            summary.put("item_type", "ACCESSORY");
        } else {
            summary.put("item_type", "GENERIC");
        }

        return summary;
    }

    private Map<String, Object> createBuffSummary(Buff buff) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", buff.getId());
        summary.put("name", buff.getName());
        summary.put("description", buff.getDescription());
        summary.put("duration", buff.getDuration());

        if (buff.getEffects() != null && !buff.getEffects().isEmpty()) {
            List<Map<String, Object>> effects = new ArrayList<>();
            for (UnifiedBonus bonus : buff.getEffects()) {
                Map<String, Object> bonusInfo = new LinkedHashMap<>();
                bonusInfo.put("type", bonus.getBonusType() != null ? bonus.getBonusType().name() : null);
                bonusInfo.put("amount", bonus.getAmount());
                bonusInfo.put("source", bonus.getSource() != null ?
                        bonus.getSource().name() : "NONE");
                effects.add(bonusInfo);
            }
            summary.put("effects", effects);
        }

        return summary;
    }

    private ReadResourceResult errorResult(String uri, Exception e) {
        return new ReadResourceResult(List.of(new TextResourceContents(
                uri,
                "text/plain",
                "Error: " + e.getMessage()
        )));
    }
}

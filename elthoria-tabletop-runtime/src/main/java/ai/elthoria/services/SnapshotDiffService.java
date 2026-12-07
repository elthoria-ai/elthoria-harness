package ai.elthoria.services;

import ai.elthoria.models.*;
import ai.elthoria.repositories.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ai.elthoria.models.*;
import ai.elthoria.models.items.Item;
import ai.elthoria.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for comparing snapshots and generating diffs.
 */
@Service
public class SnapshotDiffService {

    @Autowired
    private RulesSnapshotRepository snapshotRepository;

    @Autowired
    private SnapshotFeatRepository snapshotFeatRepository;

    @Autowired
    private SnapshotSpellRepository snapshotSpellRepository;

    @Autowired
    private SnapshotClassRepository snapshotClassRepository;

    @Autowired
    private SnapshotRaceRepository snapshotRaceRepository;

    @Autowired
    private SnapshotItemRepository snapshotItemRepository;

    @Autowired
    private FeatRepository featRepository;

    @Autowired
    private SpellRepository spellRepository;

    @Autowired
    private RPGClassRepository rpgClassRepository;

    @Autowired
    private RaceRepository raceRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Compares two snapshots.
     *
     * @param sourceSnapshotId Source snapshot ID
     * @param targetSnapshotId Target snapshot ID
     * @return Diff showing changes from source to target
     */
    public SnapshotDiff compareSnapshots(Long sourceSnapshotId, Long targetSnapshotId) {
        RulesSnapshot source = snapshotRepository.findById(sourceSnapshotId)
                .orElseThrow(() -> new IllegalArgumentException("Source snapshot not found"));
        RulesSnapshot target = snapshotRepository.findById(targetSnapshotId)
                .orElseThrow(() -> new IllegalArgumentException("Target snapshot not found"));

        SnapshotDiff diff = SnapshotDiff.builder()
                .sourceLabel(source.getName() + " v" + source.getVersion())
                .targetLabel(target.getName() + " v" + target.getVersion())
                .sourceTimestamp(source.getCreatedAt())
                .targetTimestamp(target.getCreatedAt())
                .build();

        // Compare feats
        Map<Long, String> sourceFeats = loadSnapshotFeats(sourceSnapshotId);
        Map<Long, String> targetFeats = loadSnapshotFeats(targetSnapshotId);
        diff.setFeatChanges(compareRules(sourceFeats, targetFeats, "feat"));

        // Compare spells
        Map<Long, String> sourceSpells = loadSnapshotSpells(sourceSnapshotId);
        Map<Long, String> targetSpells = loadSnapshotSpells(targetSnapshotId);
        diff.setSpellChanges(compareRules(sourceSpells, targetSpells, "spell"));

        // Compare classes
        Map<Long, String> sourceClasses = loadSnapshotClasses(sourceSnapshotId);
        Map<Long, String> targetClasses = loadSnapshotClasses(targetSnapshotId);
        diff.setClassChanges(compareRules(sourceClasses, targetClasses, "class"));

        // Compare races
        Map<Long, String> sourceRaces = loadSnapshotRaces(sourceSnapshotId);
        Map<Long, String> targetRaces = loadSnapshotRaces(targetSnapshotId);
        diff.setRaceChanges(compareRules(sourceRaces, targetRaces, "race"));

        // Compare items
        Map<Long, String> sourceItems = loadSnapshotItems(sourceSnapshotId);
        Map<Long, String> targetItems = loadSnapshotItems(targetSnapshotId);
        diff.setItemChanges(compareRules(sourceItems, targetItems, "item"));

        return diff;
    }

    /**
     * Compares a snapshot to live rules.
     *
     * @param snapshotId Snapshot ID
     * @return Diff showing changes from snapshot to live rules
     */
    public SnapshotDiff compareSnapshotToLive(Long snapshotId) {
        RulesSnapshot snapshot = snapshotRepository.findById(snapshotId)
                .orElseThrow(() -> new IllegalArgumentException("Snapshot not found"));

        SnapshotDiff diff = SnapshotDiff.builder()
                .sourceLabel(snapshot.getName() + " v" + snapshot.getVersion())
                .targetLabel("Live Rules")
                .sourceTimestamp(snapshot.getCreatedAt())
                .targetTimestamp(null)
                .build();

        // Compare feats
        Map<Long, String> snapshotFeats = loadSnapshotFeats(snapshotId);
        Map<Long, String> liveFeats = loadLiveFeats();
        diff.setFeatChanges(compareRules(snapshotFeats, liveFeats, "feat"));

        // Compare spells
        Map<Long, String> snapshotSpells = loadSnapshotSpells(snapshotId);
        Map<Long, String> liveSpells = loadLiveSpells();
        diff.setSpellChanges(compareRules(snapshotSpells, liveSpells, "spell"));

        // Compare classes
        Map<Long, String> snapshotClasses = loadSnapshotClasses(snapshotId);
        Map<Long, String> liveClasses = loadLiveClasses();
        diff.setClassChanges(compareRules(snapshotClasses, liveClasses, "class"));

        // Compare races
        Map<Long, String> snapshotRaces = loadSnapshotRaces(snapshotId);
        Map<Long, String> liveRaces = loadLiveRaces();
        diff.setRaceChanges(compareRules(snapshotRaces, liveRaces, "race"));

        // Compare items
        Map<Long, String> snapshotItems = loadSnapshotItems(snapshotId);
        Map<Long, String> liveItems = loadLiveItems();
        diff.setItemChanges(compareRules(snapshotItems, liveItems, "item"));

        return diff;
    }

    /**
     * Compares live rules to a snapshot.
     *
     * @param snapshotId Snapshot ID
     * @return Diff showing changes from live rules to snapshot
     */
    public SnapshotDiff compareLiveToSnapshot(Long snapshotId) {
        RulesSnapshot snapshot = snapshotRepository.findById(snapshotId)
                .orElseThrow(() -> new IllegalArgumentException("Snapshot not found"));

        SnapshotDiff diff = SnapshotDiff.builder()
                .sourceLabel("Live Rules")
                .targetLabel(snapshot.getName() + " v" + snapshot.getVersion())
                .sourceTimestamp(null)
                .targetTimestamp(snapshot.getCreatedAt())
                .build();

        // Compare feats
        Map<Long, String> liveFeats = loadLiveFeats();
        Map<Long, String> snapshotFeats = loadSnapshotFeats(snapshotId);
        diff.setFeatChanges(compareRules(liveFeats, snapshotFeats, "feat"));

        // Compare spells
        Map<Long, String> liveSpells = loadLiveSpells();
        Map<Long, String> snapshotSpells = loadSnapshotSpells(snapshotId);
        diff.setSpellChanges(compareRules(liveSpells, snapshotSpells, "spell"));

        // Compare classes
        Map<Long, String> liveClasses = loadLiveClasses();
        Map<Long, String> snapshotClasses = loadSnapshotClasses(snapshotId);
        diff.setClassChanges(compareRules(liveClasses, snapshotClasses, "class"));

        // Compare races
        Map<Long, String> liveRaces = loadLiveRaces();
        Map<Long, String> snapshotRaces = loadSnapshotRaces(snapshotId);
        diff.setRaceChanges(compareRules(liveRaces, snapshotRaces, "race"));

        // Compare items
        Map<Long, String> liveItems = loadLiveItems();
        Map<Long, String> snapshotItems = loadSnapshotItems(snapshotId);
        diff.setItemChanges(compareRules(liveItems, snapshotItems, "item"));

        return diff;
    }

    /**
     * Compares two sets of rules and generates diffs.
     *
     * @param sourceRules Map of rule ID to JSON
     * @param targetRules Map of rule ID to JSON
     * @param ruleType Type of rule (feat, spell, etc.)
     * @return List of diffs
     */
    private List<SnapshotDiff.RuleDiff> compareRules(Map<Long, String> sourceRules,
                                                       Map<Long, String> targetRules,
                                                       String ruleType) {
        List<SnapshotDiff.RuleDiff> diffs = new ArrayList<>();

        Set<Long> allIds = new HashSet<>();
        allIds.addAll(sourceRules.keySet());
        allIds.addAll(targetRules.keySet());

        for (Long id : allIds) {
            String sourceJson = sourceRules.get(id);
            String targetJson = targetRules.get(id);

            if (sourceJson == null && targetJson != null) {
                // Added in target
                diffs.add(createAddedDiff(id, targetJson, ruleType));
            } else if (sourceJson != null && targetJson == null) {
                // Removed in target
                diffs.add(createRemovedDiff(id, sourceJson, ruleType));
            } else if (sourceJson != null && targetJson != null) {
                // Potentially modified
                SnapshotDiff.RuleDiff diff = createModifiedDiff(id, sourceJson, targetJson, ruleType);
                if (diff != null && !diff.getFieldChanges().isEmpty()) {
                    diffs.add(diff);
                }
            }
        }

        return diffs;
    }

    /**
     * Creates a diff for an added rule.
     */
    private SnapshotDiff.RuleDiff createAddedDiff(Long id, String json, String ruleType) {
        String name = extractName(json);
        return SnapshotDiff.RuleDiff.builder()
                .changeType(SnapshotDiff.ChangeType.ADDED)
                .ruleType(ruleType)
                .ruleId(id)
                .ruleName(name)
                .sourceValue(null)
                .targetValue(json)
                .build();
    }

    /**
     * Creates a diff for a removed rule.
     */
    private SnapshotDiff.RuleDiff createRemovedDiff(Long id, String json, String ruleType) {
        String name = extractName(json);
        return SnapshotDiff.RuleDiff.builder()
                .changeType(SnapshotDiff.ChangeType.REMOVED)
                .ruleType(ruleType)
                .ruleId(id)
                .ruleName(name)
                .sourceValue(json)
                .targetValue(null)
                .build();
    }

    /**
     * Creates a diff for a modified rule by comparing JSON field by field.
     */
    private SnapshotDiff.RuleDiff createModifiedDiff(Long id, String sourceJson, String targetJson, String ruleType) {
        try {
            JsonNode sourceNode = objectMapper.readTree(sourceJson);
            JsonNode targetNode = objectMapper.readTree(targetJson);

            List<SnapshotDiff.FieldChange> fieldChanges = compareJsonNodes(sourceNode, targetNode, "");

            if (fieldChanges.isEmpty()) {
                return null; // No actual changes
            }

            String name = extractName(targetJson);
            return SnapshotDiff.RuleDiff.builder()
                    .changeType(SnapshotDiff.ChangeType.MODIFIED)
                    .ruleType(ruleType)
                    .ruleId(id)
                    .ruleName(name)
                    .sourceValue(sourceJson)
                    .targetValue(targetJson)
                    .fieldChanges(fieldChanges)
                    .build();
        } catch (Exception e) {
            System.err.println("Error comparing JSON for " + ruleType + " " + id + ": " + e.getMessage());
            return null;
        }
    }

    /**
     * Recursively compares JSON nodes and extracts field changes.
     */
    private List<SnapshotDiff.FieldChange> compareJsonNodes(JsonNode source, JsonNode target, String path) {
        List<SnapshotDiff.FieldChange> changes = new ArrayList<>();

        // Get all field names from both nodes
        Set<String> allFields = new HashSet<>();
        if (source != null && source.isObject()) {
            source.fieldNames().forEachRemaining(allFields::add);
        }
        if (target != null && target.isObject()) {
            target.fieldNames().forEachRemaining(allFields::add);
        }

        for (String fieldName : allFields) {
            String fieldPath = path.isEmpty() ? fieldName : path + "." + fieldName;

            JsonNode sourceField = source != null ? source.get(fieldName) : null;
            JsonNode targetField = target != null ? target.get(fieldName) : null;

            if (sourceField == null && targetField != null) {
                // Field added
                changes.add(SnapshotDiff.FieldChange.builder()
                        .fieldName(fieldPath)
                        .oldValue(null)
                        .newValue(nodeToString(targetField))
                        .changeType(SnapshotDiff.FieldChangeType.ADDED)
                        .build());
            } else if (sourceField != null && targetField == null) {
                // Field removed
                changes.add(SnapshotDiff.FieldChange.builder()
                        .fieldName(fieldPath)
                        .oldValue(nodeToString(sourceField))
                        .newValue(null)
                        .changeType(SnapshotDiff.FieldChangeType.REMOVED)
                        .build());
            } else if (sourceField != null && targetField != null) {
                // Both exist - compare
                if (sourceField.isObject() && targetField.isObject()) {
                    // Recurse into nested objects
                    changes.addAll(compareJsonNodes(sourceField, targetField, fieldPath));
                } else if (sourceField.isArray() && targetField.isArray()) {
                    // Compare arrays
                    if (!sourceField.equals(targetField)) {
                        changes.add(SnapshotDiff.FieldChange.builder()
                                .fieldName(fieldPath)
                                .oldValue(nodeToString(sourceField))
                                .newValue(nodeToString(targetField))
                                .changeType(SnapshotDiff.FieldChangeType.MODIFIED)
                                .build());
                    }
                } else {
                    // Compare primitive values
                    if (!sourceField.equals(targetField)) {
                        changes.add(SnapshotDiff.FieldChange.builder()
                                .fieldName(fieldPath)
                                .oldValue(nodeToString(sourceField))
                                .newValue(nodeToString(targetField))
                                .changeType(SnapshotDiff.FieldChangeType.MODIFIED)
                                .build());
                    }
                }
            }
        }

        return changes;
    }

    /**
     * Converts a JSON node to a readable string.
     */
    private String nodeToString(JsonNode node) {
        if (node == null) {
            return "null";
        }
        if (node.isTextual()) {
            return node.asText();
        }
        if (node.isNumber()) {
            return node.asText();
        }
        if (node.isBoolean()) {
            return String.valueOf(node.asBoolean());
        }
        if (node.isArray() || node.isObject()) {
            return node.toString();
        }
        return node.asText();
    }

    /**
     * Extracts the name field from JSON.
     */
    private String extractName(String json) {
        try {
            JsonNode node = objectMapper.readTree(json);
            JsonNode nameNode = node.get("name");
            return nameNode != null ? nameNode.asText() : "Unknown";
        } catch (Exception e) {
            return "Unknown";
        }
    }

    // ==================== Snapshot Loading Methods ====================

    private Map<Long, String> loadSnapshotFeats(Long snapshotId) {
        return snapshotFeatRepository.findBySnapshotId(snapshotId).stream()
                .collect(Collectors.toMap(SnapshotFeat::getOriginalFeatId, SnapshotFeat::getFeatData));
    }

    private Map<Long, String> loadSnapshotSpells(Long snapshotId) {
        return snapshotSpellRepository.findBySnapshotId(snapshotId).stream()
                .collect(Collectors.toMap(SnapshotSpell::getOriginalSpellId, SnapshotSpell::getSpellData));
    }

    private Map<Long, String> loadSnapshotClasses(Long snapshotId) {
        return snapshotClassRepository.findBySnapshotId(snapshotId).stream()
                .collect(Collectors.toMap(SnapshotClass::getOriginalClassId, SnapshotClass::getClassData));
    }

    private Map<Long, String> loadSnapshotRaces(Long snapshotId) {
        return snapshotRaceRepository.findBySnapshotId(snapshotId).stream()
                .collect(Collectors.toMap(SnapshotRace::getOriginalRaceId, SnapshotRace::getRaceData));
    }

    private Map<Long, String> loadSnapshotItems(Long snapshotId) {
        return snapshotItemRepository.findBySnapshotId(snapshotId).stream()
                .collect(Collectors.toMap(SnapshotItem::getOriginalItemId, SnapshotItem::getItemData));
    }

    // ==================== Live Rules Loading Methods ====================

    private Map<Long, String> loadLiveFeats() {
        return featRepository.findAll().stream()
                .collect(Collectors.toMap(Feat::getId, this::toJson));
    }

    private Map<Long, String> loadLiveSpells() {
        return spellRepository.findAll().stream()
                .collect(Collectors.toMap(Spell::getId, this::toJson));
    }

    private Map<Long, String> loadLiveClasses() {
        return rpgClassRepository.findAll().stream()
                .collect(Collectors.toMap(RPGClass::getId, this::toJson));
    }

    private Map<Long, String> loadLiveRaces() {
        return raceRepository.findAll().stream()
                .collect(Collectors.toMap(Race::getId, this::toJson));
    }

    private Map<Long, String> loadLiveItems() {
        return itemRepository.findAll().stream()
                .collect(Collectors.toMap(Item::getId, this::toJson));
    }

    /**
     * Converts an object to JSON.
     */
    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            System.err.println("Error serializing object to JSON: " + e.getMessage());
            return "{}";
        }
    }
}

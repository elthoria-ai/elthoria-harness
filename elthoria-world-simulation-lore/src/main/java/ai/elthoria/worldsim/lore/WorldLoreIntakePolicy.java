package ai.elthoria.worldsim.lore;

import ai.elthoria.worldsim.dto.LoreIntakeApplyRequest;
import ai.elthoria.worldsim.dto.LoreIntakePreview;
import ai.elthoria.worldsim.dto.LoreIntakeRequest;
import ai.elthoria.worldsim.dto.LoreIntakeResult;
import ai.elthoria.worldsim.dto.WorldEntityRequest;
import ai.elthoria.worldsim.dto.LoreConstraintResolutionResult;
import ai.elthoria.worldsim.WorldSimManualEditor;
import ai.elthoria.worldsim.engine.lore.LoreConstraintCompiler;
import ai.elthoria.worldsim.engine.lore.LoreConstraintManifest;
import ai.elthoria.worldsim.engine.lore.LoreConstraintValidator;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Free-text lore intake: turns pasted campaign lore into a reviewable proposal of
 * sim entities and relations (preview), then materializes the confirmed proposal
 * into live world state and persists the prose as campaign lorebook entries (apply).
 * Deterministic by design — tagged lines and the lore-constraint patterns do the
 * extraction; the preview/confirm step is where judgment (human or AI GM) comes in.
 */
public class WorldLoreIntakePolicy {

    private final LoreConstraintCompiler compiler;
    private final LoreConstraintValidator validator;
    private final WorldSimManualEditor manualEditor;
    private final WorldLoreReconciliationPolicy reconciliationPolicy;

    public WorldLoreIntakePolicy(LoreConstraintCompiler compiler,
                                 LoreConstraintValidator validator,
                                 WorldSimManualEditor manualEditor,
                                 WorldLoreReconciliationPolicy reconciliationPolicy) {
        this.compiler = compiler;
        this.validator = validator;
        this.manualEditor = manualEditor;
        this.reconciliationPolicy = reconciliationPolicy;
    }

    private static final String SOURCE_KEY = "lore.intake";

    /** Marker stored in the lorebook description so intake finds its own book. */
    private static final int MAX_CANDIDATES = 15;

    /** Explicit "Kind: Name — description" lines override pattern classification. */
    private static final Pattern TAGGED_LINE = Pattern.compile(
            "^\\s*(agent|person|npc|character|faction|organization|region|place|settlement|city|town|village"
                    + "|house|artifact|relic|item|deity|god|goddess|rumor|rumour|secret)\\s*:\\s*(.+)$",
            Pattern.CASE_INSENSITIVE);

    /** Capitalized multi-word phrases considered entity candidates when repeated. */
    private static final Pattern PROPER_PHRASE = Pattern.compile(
            "\\b([A-Z][a-z0-9']+(?:\\s+(?:of|the|[A-Z][a-z0-9']+)){1,3})\\b");

    private static final Set<String> CANDIDATE_STOP_FIRST_WORDS = Set.of(
            "when", "then", "after", "before", "during", "meanwhile", "however", "perhaps",
            "though", "although", "once", "since", "if", "unless", "beyond", "within");

    private static final Map<String, String> KIND_ALIASES = Map.ofEntries(
            Map.entry("agent", "agent"), Map.entry("person", "agent"), Map.entry("npc", "agent"),
            Map.entry("character", "agent"),
            Map.entry("faction", "faction"), Map.entry("organization", "faction"),
            Map.entry("region", "region"), Map.entry("place", "region"),
            Map.entry("settlement", "settlement"), Map.entry("city", "settlement"),
            Map.entry("town", "settlement"), Map.entry("village", "settlement"),
            Map.entry("house", "house"),
            Map.entry("artifact", "artifact"), Map.entry("relic", "artifact"), Map.entry("item", "artifact"),
            Map.entry("deity", "deity"), Map.entry("god", "deity"), Map.entry("goddess", "deity"),
            Map.entry("rumor", "rumor"), Map.entry("rumour", "rumor"),
            Map.entry("secret", "secret"));

    private static final Map<String, String> KIND_TO_ONTOLOGY = Map.of(
            "agent", "Person",
            "faction", "Faction",
            "region", "Region",
            "settlement", "Settlement",
            "house", "House",
            "artifact", "Artifact",
            "deity", "Deity");

    // ------------------------------------------------------------------
    // Preview
    // ------------------------------------------------------------------

    /** Extract a reviewable proposal from pasted lore; never mutates state. */
    public LoreIntakePreview preview(WorldSimState state, LoreIntakeRequest request) {
        String text = request == null || request.getText() == null ? "" : request.getText();
        LoreIntakePreview preview = LoreIntakePreview.builder().build();
        if (text.isBlank()) {
            preview.getWarnings().add("No lore text provided.");
            return preview;
        }

        Map<String, LoreIntakePreview.Entity> entities = new LinkedHashMap<>();
        collectTaggedEntities(text, entities);
        List<String> skipped = collectPatternEntities(text, entities);
        collectCandidateEntities(text, entities, skipped);

        for (LoreIntakePreview.Entity entity : entities.values()) {
            LoreConstraintManifest.RequiredEntity required = requiredEntity(entity);
            if (required != null && state != null) {
                entity.setMatchedEntityId(validator.resolveWorldId(required, state));
            }
        }
        preview.getEntities().addAll(entities.values());
        preview.getRelations().addAll(extractRelations(text, entities.values()));
        preview.getSkippedNames().addAll(skipped.stream().distinct().toList());
        if (preview.getEntities().isEmpty()) {
            preview.getWarnings().add("Nothing recognized. Tag lines explicitly, e.g. "
                    + "\"Faction: The Vermilion Accord — a spy network\".");
        }
        return preview;
    }

    private void collectTaggedEntities(String text, Map<String, LoreIntakePreview.Entity> entities) {
        for (String line : text.split("\\r?\\n")) {
            Matcher matcher = TAGGED_LINE.matcher(line.trim());
            if (!matcher.matches()) {
                continue;
            }
            String kind = KIND_ALIASES.get(matcher.group(1).toLowerCase(Locale.ROOT));
            String remainder = matcher.group(2).trim();
            String[] nameAndDescription = splitNameAndDescription(remainder, kind);
            String name = nameAndDescription[0];
            if (name.isBlank()) {
                continue;
            }
            LoreIntakePreview.Entity entity = LoreIntakePreview.Entity.builder()
                    .key(intakeKey(kind, name))
                    .kind(kind)
                    .name(name)
                    .description(nameAndDescription[1])
                    .confidence(0.95)
                    .source("tagged")
                    .build();
            entities.put(entity.getKey(), entity);
        }
    }

    private List<String> collectPatternEntities(String text, Map<String, LoreIntakePreview.Entity> entities) {
        List<String> skipped = new ArrayList<>();
        for (String rawName : compiler.extractNames(text)) {
            String name = compiler.cleanName(rawName);
            if (name.length() < 3) {
                continue;
            }
            String ontologyType = compiler.classify(name);
            if (ontologyType == null) {
                skipped.add(name);
                continue;
            }
            String kind = kindForOntology(ontologyType);
            if (kind == null) {
                skipped.add(name);
                continue;
            }
            String key = intakeKey(kind, name);
            if (!entities.containsKey(key) && !knownByName(entities, name)) {
                entities.put(key, LoreIntakePreview.Entity.builder()
                        .key(key)
                        .kind(kind)
                        .name(name)
                        .confidence(0.74)
                        .source("pattern")
                        .build());
            }
        }
        return skipped;
    }

    private void collectCandidateEntities(String text, Map<String, LoreIntakePreview.Entity> entities,
                                          List<String> skipped) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        Matcher matcher = PROPER_PHRASE.matcher(text);
        while (matcher.find()) {
            String name = compiler.cleanName(matcher.group(1));
            if (name.length() < 3 || name.split("\\s+").length < 2) {
                continue;
            }
            counts.merge(name, 1, Integer::sum);
        }
        int added = 0;
        for (Map.Entry<String, Integer> count : counts.entrySet()) {
            if (added >= MAX_CANDIDATES || count.getValue() < 2) {
                continue;
            }
            String name = count.getKey();
            String firstWord = name.split("\\s+")[0].toLowerCase(Locale.ROOT);
            if (CANDIDATE_STOP_FIRST_WORDS.contains(firstWord)
                    || compiler.classify(name) != null
                    || knownByName(entities, name)
                    || containedInKnownName(entities, name)) {
                continue;
            }
            String key = intakeKey("unknown", name);
            entities.put(key, LoreIntakePreview.Entity.builder()
                    .key(key)
                    .kind("unknown")
                    .name(name)
                    .confidence(0.4)
                    .source("candidate")
                    .build());
            skipped.remove(name);
            added++;
        }
    }

    private List<LoreIntakePreview.Relation> extractRelations(
            String text, Iterable<LoreIntakePreview.Entity> entities) {
        Map<String, LoreConstraintManifest.RequiredEntity> byKey = new LinkedHashMap<>();
        Map<String, String> requiredKeyToIntakeKey = new LinkedHashMap<>();
        for (LoreIntakePreview.Entity entity : entities) {
            LoreConstraintManifest.RequiredEntity required = requiredEntity(entity);
            if (required != null) {
                byKey.putIfAbsent(required.key(), required);
                requiredKeyToIntakeKey.putIfAbsent(required.key(), entity.getKey());
            }
        }
        List<LoreIntakePreview.Relation> relations = new ArrayList<>();
        for (LoreConstraintManifest.RequiredRelation relation
                : compiler.extractRelations(text, byKey, SOURCE_KEY)) {
            relations.add(LoreIntakePreview.Relation.builder()
                    .relationType(relation.relationType())
                    .subjectKey(requiredKeyToIntakeKey.get(relation.subjectKey()))
                    .objectKey(requiredKeyToIntakeKey.get(relation.objectKey()))
                    .confidence(relation.confidence())
                    .build());
        }
        return relations;
    }

    // ------------------------------------------------------------------
    // Apply
    // ------------------------------------------------------------------

    /** Materialize a confirmed proposal into live state; persists lore when requested. */
    public LoreIntakeResult apply(WorldSimState state, LoreIntakeApplyRequest request) {
        LoreIntakeResult result = LoreIntakeResult.builder().build();
        if (request == null || (request.getEntities().isEmpty() && request.getRelations().isEmpty())) {
            result.setMessage("Nothing to apply.");
            return result;
        }

        Map<String, LoreConstraintManifest.RequiredEntity> byIntakeKey = new LinkedHashMap<>();
        List<String> acceptedNames = new ArrayList<>();
        for (LoreIntakePreview.Entity entity : request.getEntities()) {
            String kind = entity.getKind() == null ? "" : entity.getKind().toLowerCase(Locale.ROOT).trim();
            String name = entity.getName() == null ? "" : entity.getName().trim();
            if ("rumor".equals(kind) || "secret".equals(kind)) {
                String created = manualEditor.addEntity(state, WorldEntityRequest.builder()
                        .kind(kind)
                        .name(name.isBlank() ? null : name)
                        .summary(firstNonBlank(entity.getDescription(), name))
                        .build());
                result.getCreatedEntityIds().add(created);
                continue;
            }
            String ontologyType = KIND_TO_ONTOLOGY.get(kind);
            if (ontologyType == null || name.isBlank()) {
                result.getSkippedEntityNames().add(name.isBlank() ? "(unnamed)" : name);
                continue;
            }
            acceptedNames.add(name);
            byIntakeKey.put(entity.getKey() == null ? intakeKey(kind, name) : entity.getKey(),
                    new LoreConstraintManifest.RequiredEntity(
                            compiler.keyFor(ontologyType, name), name, ontologyType, SOURCE_KEY,
                            entity.getConfidence() <= 0 ? 0.9 : entity.getConfidence()));
        }

        List<LoreConstraintManifest.RequiredRelation> relations = new ArrayList<>();
        for (LoreIntakePreview.Relation relation : request.getRelations()) {
            LoreConstraintManifest.RequiredEntity subject = byIntakeKey.get(relation.getSubjectKey());
            LoreConstraintManifest.RequiredEntity object = byIntakeKey.get(relation.getObjectKey());
            if (subject == null || object == null || relation.getRelationType() == null) {
                result.getFailedRelationKeys().add(relation.getSubjectKey() + "|"
                        + relation.getRelationType() + "|" + relation.getObjectKey());
                continue;
            }
            relations.add(new LoreConstraintManifest.RequiredRelation(
                    relation.getRelationType(), subject.key(), object.key(), SOURCE_KEY,
                    relation.getConfidence() <= 0 ? 0.7 : relation.getConfidence()));
        }

        LoreConstraintManifest manifest = new LoreConstraintManifest(
                new ArrayList<>(byIntakeKey.values()), relations);
        LoreConstraintResolutionResult applied = reconciliationPolicy.applyManifest(state, manifest);
        result.getCreatedEntityIds().addAll(applied.getCreatedEntityIds());
        result.getUpdatedEntityIds().addAll(applied.getUpdatedEntityIds());
        result.getFailedRelationKeys().addAll(applied.getRemainingIssueKeys());
        result.setAppliedRelationCount(relations.size() - applied.getRemainingIssueKeys().size());

        result.setMessage("Created " + result.getCreatedEntityIds().size() + ", updated "
                + result.getUpdatedEntityIds().size() + " entities; applied "
                + result.getAppliedRelationCount() + "/"
                + (result.getAppliedRelationCount() + result.getFailedRelationKeys().size())
                + " relations.");
        return result;
    }

    /** Names represented by world entities and therefore suitable as lorebook keys. */
    public List<String> acceptedNames(LoreIntakeApplyRequest request) {
        if (request == null || request.getEntities() == null) {
            return List.of();
        }
        return request.getEntities().stream()
                .filter(entity -> entity != null && entity.getName() != null && !entity.getName().isBlank())
                .filter(entity -> KIND_TO_ONTOLOGY.containsKey(
                        entity.getKind() == null ? "" : entity.getKind().toLowerCase(Locale.ROOT).trim()))
                .map(entity -> entity.getName().trim())
                .toList();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private LoreConstraintManifest.RequiredEntity requiredEntity(LoreIntakePreview.Entity entity) {
        String ontologyType = KIND_TO_ONTOLOGY.get(entity.getKind());
        if (ontologyType == null || entity.getName() == null || entity.getName().isBlank()) {
            return null;
        }
        return new LoreConstraintManifest.RequiredEntity(
                compiler.keyFor(ontologyType, entity.getName()), entity.getName(), ontologyType,
                SOURCE_KEY, entity.getConfidence());
    }

    private String[] splitNameAndDescription(String remainder, String kind) {
        if ("rumor".equals(kind) || "secret".equals(kind)) {
            String label = remainder.length() > 80 ? remainder.substring(0, 80).trim() : remainder;
            return new String[]{label, remainder};
        }
        for (String separator : List.of(" — ", " – ", " -- ", " - ", "; ", ": ")) {
            int index = remainder.indexOf(separator);
            if (index > 0) {
                return new String[]{limitName(remainder.substring(0, index)),
                        remainder.substring(index + separator.length()).trim()};
            }
        }
        if (remainder.length() > 80) {
            int cut = firstIndexOfAny(remainder, ",", ".");
            if (cut > 0) {
                return new String[]{limitName(remainder.substring(0, cut)),
                        remainder.substring(cut + 1).trim()};
            }
        }
        return new String[]{limitName(remainder), null};
    }

    private int firstIndexOfAny(String text, String... needles) {
        int best = -1;
        for (String needle : needles) {
            int index = text.indexOf(needle);
            if (index >= 0 && (best < 0 || index < best)) {
                best = index;
            }
        }
        return best;
    }

    private String limitName(String name) {
        String trimmed = name.trim();
        return trimmed.length() > 120 ? trimmed.substring(0, 120).trim() : trimmed;
    }

    private boolean knownByName(Map<String, LoreIntakePreview.Entity> entities, String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return entities.values().stream()
                .anyMatch(entity -> entity.getName() != null
                        && entity.getName().toLowerCase(Locale.ROOT).equals(lower));
    }

    private boolean containedInKnownName(Map<String, LoreIntakePreview.Entity> entities, String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return entities.values().stream()
                .anyMatch(entity -> entity.getName() != null
                        && entity.getName().toLowerCase(Locale.ROOT).contains(lower));
    }

    private String kindForOntology(String ontologyType) {
        for (Map.Entry<String, String> mapping : KIND_TO_ONTOLOGY.entrySet()) {
            if (mapping.getValue().equals(ontologyType)) {
                return mapping.getKey();
            }
        }
        return null;
    }

    private String intakeKey(String kind, String name) {
        return kind + "." + name.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }
}

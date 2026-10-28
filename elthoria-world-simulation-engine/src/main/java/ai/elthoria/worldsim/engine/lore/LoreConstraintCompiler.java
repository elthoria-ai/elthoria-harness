package ai.elthoria.worldsim.engine.lore;

import ai.elthoria.models.LorebookEntry;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Compiles lorebook prose into deterministic creation-time constraints. */
@Component
public class LoreConstraintCompiler {

    private static final String NAME_TAIL = "[A-Z][A-Za-z0-9']+(?:\\s+(?:of|the|[A-Z][A-Za-z0-9']+)){0,3}";

    private static final List<Pattern> ENTITY_PATTERNS = List.of(
            Pattern.compile("\\b(House\\s+" + NAME_TAIL + ")\\b"),
            Pattern.compile("\\b((?:Duchy|Kingdom|Empire|Province|March)\\s+of\\s+" + NAME_TAIL + ")\\b"),
            Pattern.compile("\\b((?:Duchy|Kingdom|Empire|Province|March)\\s+" + NAME_TAIL + ")\\b"),
            Pattern.compile("\\b((?:Temple|Cult|Order|Guild|Clan|Court|Church|Academy|Legion|Company)\\s+(?:of\\s+)?" + NAME_TAIL + ")\\b"),
            Pattern.compile("\\b((?:God|Goddess|Deity)\\s+" + NAME_TAIL + ")\\b"),
            Pattern.compile("\\b((?:God|Goddess|Deity)\\s+of\\s+" + NAME_TAIL + ")\\b"),
            Pattern.compile("\\b((?:Crown|Blade|Sword|Relic|Artifact)\\s+of\\s+" + NAME_TAIL + ")\\b"),
            Pattern.compile("\\b(" + NAME_TAIL + "\\s+(?:Cult|Guild|Order|Temple|Marsh|Swamp|Forest|Woods|Mountains|Coast|Valley|City|Town|Village|Keep|Fortress|Port|Ward|Enclave|God|Goddess|Deity|Crown|Blade|Sword|Relic|Artifact))\\b"),
            Pattern.compile("\\b((?:Duke|Duchess|Lord|Lady|Sir|Dame|Queen|King|Prince|Princess|Archmage|High Priest|High Priestess)\\s+" + NAME_TAIL + ")\\b")
    );

    private static final List<RelationRule> RELATION_RULES = List.of(
            new RelationRule("located_in", List.of("located in", "based in", "hidden in", "buried in", "dwells in", "lair in"), 0.72),
            new RelationRule("serves", List.of("serves", "sworn to", "loyal to", "ally of", "allied with", "agent of"), 0.68),
            new RelationRule("opposes", List.of("opposes", "enemy of", "rival of", "at war with", "hates", "betrayed"), 0.66),
            new RelationRule("descended_from", List.of("descended from", "heir of", "bloodline of", "child of", "son of", "daughter of"), 0.70),
            new RelationRule("worships", List.of("worships", "worship", "cult of", "priest of", "devoted to"), 0.62),
            new RelationRule("owns_artifact", List.of("owns", "wields", "carries", "possesses", "bears"), 0.58)
    );

    public LoreConstraintManifest compile(List<LorebookEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return LoreConstraintManifest.empty();
        }
        List<CompiledEntry> compiledEntries = entries.stream()
                .filter(entry -> entry != null && entry.isEnabled())
                .sorted(Comparator
                        .comparing((LorebookEntry entry) -> entry.getLorebookId() == null ? Long.MAX_VALUE : entry.getLorebookId())
                        .thenComparingInt(LorebookEntry::getInsertionOrder)
                        .thenComparing(entry -> entry.getId() == null ? Long.MAX_VALUE : entry.getId()))
                .map(entry -> new CompiledEntry(sourceKey(entry), entry.getKeys(), entry.getContent(),
                        entry.getComment(), entry.isUseRegex()))
                .toList();

        Map<String, LoreConstraintManifest.RequiredEntity> entities = new LinkedHashMap<>();
        for (CompiledEntry entry : compiledEntries) {
            if (!entry.useRegex()) {
                for (String key : splitKeys(entry.keys())) {
                    addEntity(entities, key, entry.sourceKey(), entry.comment(), 0.85);
                }
            }
            for (String name : extractNames(entry.content())) {
                addEntity(entities, name, entry.sourceKey(), entry.comment(), 0.74);
            }
        }

        Map<String, LoreConstraintManifest.RequiredRelation> relations = new LinkedHashMap<>();
        for (CompiledEntry entry : compiledEntries) {
            extractRelations(entry, entities, relations);
        }
        return new LoreConstraintManifest(new ArrayList<>(entities.values()), new ArrayList<>(relations.values()));
    }

    private void addEntity(Map<String, LoreConstraintManifest.RequiredEntity> entities,
                           String rawName, String sourceKey, String comment, double confidence) {
        String name = cleanName(rawName);
        if (name.length() < 3) {
            return;
        }
        String type = classify(name);
        if (type == null) {
            return;
        }
        String key = keyFor(type, name);
        if (constraintIgnored(comment, key)) {
            return;
        }
        LoreConstraintManifest.RequiredEntity existing = entities.get(key);
        if (existing == null || confidence > existing.confidence()) {
            entities.put(key, new LoreConstraintManifest.RequiredEntity(
                    key, name, type, existing == null ? sourceKey : existing.sourceKey(), confidence));
        }
    }

    private void extractRelations(CompiledEntry entry,
                                  Map<String, LoreConstraintManifest.RequiredEntity> entities,
                                  Map<String, LoreConstraintManifest.RequiredRelation> relations) {
        for (LoreConstraintManifest.RequiredRelation relation
                : extractRelations(entry.content(), entities, entry.sourceKey())) {
            if (constraintIgnored(entry.comment(), relation.key())) {
                continue;
            }
            relations.putIfAbsent(relation.key(), relation);
        }
    }

    /** Extract relation constraints from free text against a fixed entity map (lore intake reuses this). */
    public List<LoreConstraintManifest.RequiredRelation> extractRelations(
            String content,
            Map<String, LoreConstraintManifest.RequiredEntity> entities,
            String sourceKey) {
        List<LoreConstraintManifest.RequiredRelation> found = new ArrayList<>();
        if (isBlank(content) || entities.isEmpty()) {
            return found;
        }
        for (String sentence : content.split("[.!?;\\n]+")) {
            if (sentence.isBlank()) {
                continue;
            }
            for (RelationRule rule : RELATION_RULES) {
                for (String phrase : rule.phrases()) {
                    int index = indexOfPhrase(sentence, phrase);
                    if (index < 0) {
                        continue;
                    }
                    LoreConstraintManifest.RequiredEntity subject = findLastMention(
                            sentence.substring(0, index), entities);
                    LoreConstraintManifest.RequiredEntity object = findFirstMention(
                            sentence.substring(index + phrase.length()), entities);
                    if (subject == null || object == null || subject.key().equals(object.key())) {
                        continue;
                    }
                    LoreConstraintManifest.RequiredRelation relation = new LoreConstraintManifest.RequiredRelation(
                            rule.relationType(), subject.key(), object.key(), sourceKey, rule.confidence());
                    if (found.stream().noneMatch(existing -> existing.key().equals(relation.key()))) {
                        found.add(relation);
                    }
                }
            }
        }
        return found;
    }

    private LoreConstraintManifest.RequiredEntity findFirstMention(
            String text, Map<String, LoreConstraintManifest.RequiredEntity> entities) {
        String haystack = text.toLowerCase(Locale.ROOT);
        LoreConstraintManifest.RequiredEntity best = null;
        int bestIndex = Integer.MAX_VALUE;
        int bestLength = -1;
        for (LoreConstraintManifest.RequiredEntity entity : entities.values()) {
            int index = haystack.indexOf(entity.displayName().toLowerCase(Locale.ROOT));
            if (index >= 0 && (index < bestIndex
                    || (index == bestIndex && entity.displayName().length() > bestLength))) {
                best = entity;
                bestIndex = index;
                bestLength = entity.displayName().length();
            }
        }
        return best;
    }

    private LoreConstraintManifest.RequiredEntity findLastMention(
            String text, Map<String, LoreConstraintManifest.RequiredEntity> entities) {
        String haystack = text.toLowerCase(Locale.ROOT);
        LoreConstraintManifest.RequiredEntity best = null;
        int bestIndex = -1;
        int bestLength = -1;
        for (LoreConstraintManifest.RequiredEntity entity : entities.values()) {
            int index = haystack.lastIndexOf(entity.displayName().toLowerCase(Locale.ROOT));
            if (index >= 0 && (index > bestIndex
                    || (index == bestIndex && entity.displayName().length() > bestLength))) {
                best = entity;
                bestIndex = index;
                bestLength = entity.displayName().length();
            }
        }
        return best;
    }

    /** Names matching the fantasy-title entity patterns in free text (lore intake reuses this). */
    public List<String> extractNames(String text) {
        if (isBlank(text)) {
            return List.of();
        }
        List<String> names = new ArrayList<>();
        for (Pattern pattern : ENTITY_PATTERNS) {
            Matcher matcher = pattern.matcher(text);
            while (matcher.find()) {
                String name = cleanName(matcher.group(1));
                if (!name.isBlank()) {
                    names.add(name);
                }
            }
        }
        return names;
    }

    private List<String> splitKeys(String keys) {
        if (isBlank(keys)) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (String key : keys.split(",")) {
            String name = cleanName(key);
            if (!name.isBlank()) {
                result.add(name);
            }
        }
        return result;
    }

    public String cleanName(String rawName) {
        if (rawName == null) {
            return "";
        }
        String name = rawName.replace('\n', ' ').replace('\r', ' ').trim();
        name = name.replaceAll("^[\\s\\p{Punct}]+|[\\s\\p{Punct}]+$", "");
        for (String delimiter : List.of(
                " is located in ", " located in ", " based in ", " hidden in ", " buried in ",
                " serves ", " sworn to ", " loyal to ", " ally of ", " allied with ", " agent of ",
                " opposes ", " enemy of ", " rival of ", " at war with ", " hates ", " betrayed ",
                " descended from ", " heir of ", " bloodline of ", " worships ", " devoted to ",
                " owns ", " wields ", " carries ", " possesses ", " bears ")) {
            int index = name.toLowerCase(Locale.ROOT).indexOf(delimiter);
            if (index > 0) {
                name = name.substring(0, index).trim();
            }
        }
        name = name.replaceAll("(?i)^the\\s+", "");
        name = name.replaceAll("(?i)\\b(that|who|which|while|but|because)\\b.*$", "").trim();
        return name.replaceAll("\\s+", " ").trim();
    }

    /** Ontology type (House/Region/Faction/Settlement/Person/Artifact/Deity) or null when unrecognized. */
    public String classify(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.startsWith("house ")) {
            return "House";
        }
        if (startsWithAny(lower, "duchy ", "kingdom ", "empire ", "province ", "march ")
                || endsWithAny(lower, " duchy", " kingdom", " empire", " province", " march")) {
            return "Region";
        }
        if (containsAny(lower, " temple", "cult", " guild", " order", " clan", " court", " church",
                " academy", " legion", " company")
                || startsWithAny(lower, "temple ", "cult ", "guild ", "order ", "clan ", "court ",
                "church ", "academy ", "legion ", "company ")) {
            return "Faction";
        }
        if (containsAny(lower, " city", " town", " village", " keep", " fortress", " port", " ward", " enclave")
                || endsWithAny(lower, " city", " town", " village", " keep", " fortress", " port", " ward", " enclave")) {
            return "Settlement";
        }
        if (containsAny(lower, " marsh", " swamp", " forest", " woods", " mountains", " coast", " valley", " region")
                || endsWithAny(lower, " marsh", " swamp", " forest", " woods", " mountains", " coast", " valley", " region")) {
            return "Region";
        }
        if (startsWithAny(lower, "duke ", "duchess ", "lord ", "lady ", "sir ", "dame ", "queen ",
                "king ", "prince ", "princess ", "archmage ", "high priest ", "high priestess ")) {
            return "Person";
        }
        if (startsWithAny(lower, "artifact ", "relic ", "crown ", "blade ", "sword ")
                || containsAny(lower, " artifact", " relic", " crown", " blade", " sword")) {
            return "Artifact";
        }
        if (startsWithAny(lower, "deity ", "god ", "goddess ")
                || containsAny(lower, " deity", " god", " goddess")) {
            return "Deity";
        }
        return null;
    }

    public String keyFor(String type, String name) {
        String prefix = switch (type) {
            case "House" -> "house";
            case "Faction" -> "faction";
            case "Region" -> "region";
            case "Settlement" -> "settlement";
            case "Person" -> "agent";
            case "Artifact" -> "artifact";
            case "Deity" -> "deity";
            default -> "entity";
        };
        return prefix + "." + slug(name);
    }

    private String slug(String raw) {
        String slug = raw == null ? "" : raw.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        return slug.isBlank() ? "unknown" : slug;
    }

    private String sourceKey(LorebookEntry entry) {
        if (entry.getId() != null) {
            return "lore.entry." + entry.getId();
        }
        int hash = Math.abs((String.valueOf(entry.getLorebookId()) + ":"
                + String.valueOf(entry.getInsertionOrder()) + ":"
                + String.valueOf(entry.getKeys()) + ":"
                + String.valueOf(entry.getContent())).hashCode());
        return "lore.entry.generated." + hash;
    }

    private int indexOfPhrase(String sentence, String phrase) {
        String normalizedSentence = " " + sentence.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ") + " ";
        String normalizedPhrase = " " + phrase.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ") + " ";
        int normalizedIndex = normalizedSentence.indexOf(normalizedPhrase);
        if (normalizedIndex < 0) {
            return -1;
        }
        return sentence.toLowerCase(Locale.ROOT).indexOf(phrase.toLowerCase(Locale.ROOT));
    }

    private boolean startsWithAny(String text, String... prefixes) {
        for (String prefix : prefixes) {
            if (text.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private boolean endsWithAny(String text, String... suffixes) {
        for (String suffix : suffixes) {
            if (text.endsWith(suffix)) {
                return true;
            }
        }
        return false;
    }

    private boolean containsAny(String text, String... fragments) {
        for (String fragment : fragments) {
            if (text.contains(fragment)) {
                return true;
            }
        }
        return false;
    }

    private boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    private boolean constraintIgnored(String comment, String key) {
        if (isBlank(comment) || isBlank(key)) {
            return false;
        }
        String lower = comment.toLowerCase(Locale.ROOT);
        if (lower.contains("[world-sim:ignore-lore-constraints]")
                || lower.contains("[world-sim:sim-over-lore]")) {
            return true;
        }
        return lower.contains("[world-sim:ignore-constraint:" + key.toLowerCase(Locale.ROOT) + "]");
    }

    private record CompiledEntry(String sourceKey, String keys, String content, String comment, boolean useRegex) {
    }

    private record RelationRule(String relationType, List<String> phrases, double confidence) {
    }
}

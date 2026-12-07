package ai.elthoria.services.importexport;

import ai.elthoria.contenttooling.usage.ContentUsageKind;
import ai.elthoria.contenttooling.usage.ContentUsageReference;
import ai.elthoria.contenttooling.usage.ContentUsageSnapshot;
import ai.elthoria.contenttooling.usage.UsageSubject;
import ai.elthoria.models.CharacterBuff;
import ai.elthoria.models.CharacterClass;
import ai.elthoria.models.CharacterFeat;
import ai.elthoria.models.CharacterSpell;
import ai.elthoria.models.ClassFeature;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.RPGClass;
import ai.elthoria.models.items.InventoryItem;
import ai.elthoria.repositories.CharacterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Materializes repository-backed character relationships into the immutable,
 * repository-neutral usage snapshot consumed by content-tooling.
 */
@Service
public class RepositoryContentUsageSnapshotCollector {

    private static final Comparator<ContentUsageReference> REFERENCE_ORDER =
            Comparator.comparing((ContentUsageReference reference) -> reference.target().kind().ordinal())
                    .thenComparing(reference -> reference.target().id())
                    .thenComparing(reference -> reference.dependent().id())
                    .thenComparing(
                            reference -> reference.dependent().characterClass(),
                            Comparator.nullsFirst(Comparator.naturalOrder()));

    private final CharacterRepository characterRepository;

    public RepositoryContentUsageSnapshotCollector(CharacterRepository characterRepository) {
        this.characterRepository = Objects.requireNonNull(characterRepository, "characterRepository");
    }

    /**
     * Collects the global content-usage view inside one read transaction.
     */
    @Transactional(readOnly = true)
    public ContentUsageSnapshot collect() {
        List<ContentUsageReference> references = new ArrayList<>();

        characterRepository.findAll().stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingLong(RPGCharacter::getId))
                .forEach(character -> collectCharacter(character, references));

        return ContentUsageSnapshot.of(references.stream()
                .distinct()
                .sorted(REFERENCE_ORDER)
                .toList());
    }

    private static void collectCharacter(
            RPGCharacter character,
            List<ContentUsageReference> references) {
        List<CharacterClass> characterClasses = stream(character.getCharacterClasses())
                .filter(characterClass -> characterClass.getRpgClass() != null)
                .sorted(Comparator
                        .comparing(
                                (CharacterClass characterClass) -> normalizedName(
                                        characterClass.getRpgClass().getName()),
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparingLong(characterClass -> characterClass.getRpgClass().getId()))
                .toList();

        int level = characterClasses.stream().mapToInt(CharacterClass::getLevel).sum();
        String primaryClass = characterClasses.stream()
                .map(CharacterClass::getRpgClass)
                .map(RPGClass::getName)
                .map(RepositoryContentUsageSnapshotCollector::normalizedName)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        UsageSubject subject = new UsageSubject(
                character.getId(),
                characterName(character),
                level,
                primaryClass);

        if (character.getRace() != null) {
            add(references, ContentUsageKind.RACE, character.getRace().getId(), subject);
        }

        for (CharacterClass characterClass : characterClasses) {
            RPGClass rpgClass = characterClass.getRpgClass();
            String className = normalizedName(rpgClass.getName());
            UsageSubject classSubject = new UsageSubject(
                    subject.id(),
                    subject.name(),
                    subject.level(),
                    className != null ? className : primaryClass);
            add(references, ContentUsageKind.RPG_CLASS, rpgClass.getId(), classSubject);

            stream(rpgClass.getClassFeatures())
                    .filter(Objects::nonNull)
                    .forEach(feature -> addClassFeature(references, feature, classSubject));
        }

        stream(character.getCharacterFeats())
                .map(CharacterFeat::getFeat)
                .filter(Objects::nonNull)
                .forEach(feat -> add(references, ContentUsageKind.FEAT, feat.getId(), subject));

        stream(character.getCharacterSpells())
                .map(CharacterSpell::getSpell)
                .filter(Objects::nonNull)
                .forEach(spell -> add(references, ContentUsageKind.SPELL, spell.getId(), subject));

        stream(character.getCharacterBuffs())
                .map(CharacterBuff::getBuff)
                .filter(Objects::nonNull)
                .forEach(buff -> add(references, ContentUsageKind.BUFF, buff.getId(), subject));

        if (character.getInventory() != null) {
            stream(character.getInventory().getItems())
                    .map(InventoryItem::getItem)
                    .filter(Objects::nonNull)
                    .forEach(item -> add(references, ContentUsageKind.ITEM, item.getId(), subject));
        }
    }

    private static void addClassFeature(
            List<ContentUsageReference> references,
            ClassFeature feature,
            UsageSubject subject) {
        add(references, ContentUsageKind.CLASS_FEATURE, feature.getId(), subject);
    }

    private static void add(
            List<ContentUsageReference> references,
            ContentUsageKind kind,
            long targetId,
            UsageSubject subject) {
        references.add(ContentUsageReference.of(kind, targetId, subject));
    }

    private static String characterName(RPGCharacter character) {
        String name = normalizedName(character.getName());
        return name != null ? name : "Character #" + character.getId();
    }

    private static String normalizedName(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    private static <T> Stream<T> stream(Collection<T> values) {
        return values == null ? Stream.empty() : values.stream().filter(Objects::nonNull);
    }
}

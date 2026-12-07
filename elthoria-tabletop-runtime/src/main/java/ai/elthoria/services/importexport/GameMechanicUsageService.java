package ai.elthoria.services.importexport;

import ai.elthoria.contenttooling.usage.ContentUsageAnalysis;
import ai.elthoria.contenttooling.usage.ContentUsageAnalyzer;
import ai.elthoria.contenttooling.usage.ContentUsageKind;
import ai.elthoria.contenttooling.usage.ContentUsageQuery;
import ai.elthoria.models.dto.importexport.BulkUsageCheckRequest;
import ai.elthoria.models.dto.importexport.BulkUsageCheckResponse;
import ai.elthoria.models.dto.importexport.CharacterSummary;
import ai.elthoria.models.dto.importexport.GameMechanicUsageDTO;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Application facade that maps repository-neutral usage analysis back to the
 * existing import/export API DTOs.
 */
@Service
public class GameMechanicUsageService {

    private final RepositoryContentUsageSnapshotCollector snapshotCollector;
    private final ContentUsageAnalyzer analyzer;

    public GameMechanicUsageService(
            RepositoryContentUsageSnapshotCollector snapshotCollector,
            ContentUsageAnalyzer analyzer) {
        this.snapshotCollector = Objects.requireNonNull(snapshotCollector, "snapshotCollector");
        this.analyzer = Objects.requireNonNull(analyzer, "analyzer");
    }

    public GameMechanicUsageDTO checkRPGClassUsage(Long classId, String className) {
        return analyze(ContentUsageKind.RPG_CLASS, classId, className);
    }

    public GameMechanicUsageDTO checkRaceUsage(Long raceId, String raceName) {
        return analyze(ContentUsageKind.RACE, raceId, raceName);
    }

    public GameMechanicUsageDTO checkFeatUsage(Long featId, String featName) {
        return analyze(ContentUsageKind.FEAT, featId, featName);
    }

    public GameMechanicUsageDTO checkSpellUsage(Long spellId, String spellName) {
        return analyze(ContentUsageKind.SPELL, spellId, spellName);
    }

    public GameMechanicUsageDTO checkBuffUsage(Long buffId, String buffName) {
        return analyze(ContentUsageKind.BUFF, buffId, buffName);
    }

    /**
     * Items are the canonical usage target for weapons, armor, and accessories.
     */
    public GameMechanicUsageDTO checkItemUsage(Long itemId, String itemName) {
        return analyze(ContentUsageKind.ITEM, itemId, itemName);
    }

    public GameMechanicUsageDTO checkWeaponUsage(Long weaponId, String weaponName) {
        return checkItemUsage(weaponId, weaponName);
    }

    public GameMechanicUsageDTO checkArmorUsage(Long armorId, String armorName) {
        return checkItemUsage(armorId, armorName);
    }

    public GameMechanicUsageDTO checkAccessoryUsage(Long accessoryId, String accessoryName) {
        return checkItemUsage(accessoryId, accessoryName);
    }

    public GameMechanicUsageDTO checkClassFeatureUsage(Long featureId, String featureName) {
        return analyze(ContentUsageKind.CLASS_FEATURE, featureId, featureName);
    }

    /**
     * Resolves a bulk request against one immutable repository snapshot.
     */
    public BulkUsageCheckResponse checkBulkUsage(BulkUsageCheckRequest request) {
        Objects.requireNonNull(request, "request");
        List<BulkUsageCheckRequest.MechanicIdentifier> requestedMechanics =
                request.getMechanics() == null ? List.of() : request.getMechanics();
        List<BulkUsageCheckRequest.MechanicIdentifier> supportedMechanics = new ArrayList<>();
        List<ContentUsageQuery> queries = new ArrayList<>();

        for (BulkUsageCheckRequest.MechanicIdentifier mechanic : requestedMechanics) {
            if (mechanic == null) {
                continue;
            }
            ContentUsageKind kind = kindForExternalType(mechanic.getType());
            if (kind == null) {
                continue;
            }
            supportedMechanics.add(mechanic);
            queries.add(ContentUsageQuery.of(kind, mechanic.getId(), mechanic.getName()));
        }

        BulkUsageCheckResponse response = new BulkUsageCheckResponse();
        if (!queries.isEmpty()) {
            List<ContentUsageAnalysis> analyses = analyzer.analyzeAll(snapshotCollector.collect(), queries);
            for (int index = 0; index < analyses.size(); index++) {
                response.addUsage(
                        supportedMechanics.get(index).getType(),
                        toLegacyDto(analyses.get(index)));
            }
        }
        response.calculateStats();
        return response;
    }

    private GameMechanicUsageDTO analyze(
            ContentUsageKind kind,
            Long mechanicId,
            String mechanicName) {
        return toLegacyDto(analyzer.analyze(
                snapshotCollector.collect(),
                ContentUsageQuery.of(kind, mechanicId, mechanicName)));
    }

    private static GameMechanicUsageDTO toLegacyDto(ContentUsageAnalysis analysis) {
        ContentUsageQuery query = analysis.query();
        ContentUsageKind kind = query.target().kind();
        GameMechanicUsageDTO usage = new GameMechanicUsageDTO(
                query.target().id(),
                query.name(),
                kind.externalName());
        usage.setUsedByCharacters(new ArrayList<>(analysis.dependents().stream()
                .map(subject -> new CharacterSummary(
                        subject.id(),
                        subject.name(),
                        subject.level(),
                        subject.characterClass()))
                .toList()));
        usage.setCanDelete(analysis.canDelete());
        usage.setCanUpdate(analysis.canUpdate());
        usage.setRecommendedAction(analysis.recommendedAction().externalName());
        if (analysis.inUse()) {
            usage.setWarningMessage(
                    "This " + warningSubject(kind) + " is in use by "
                            + analysis.dependencyCount() + " character(s)");
        }
        return usage;
    }

    private static ContentUsageKind kindForExternalType(String type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case "rpgClasses" -> ContentUsageKind.RPG_CLASS;
            case "races" -> ContentUsageKind.RACE;
            case "feats" -> ContentUsageKind.FEAT;
            case "spells" -> ContentUsageKind.SPELL;
            case "buffs" -> ContentUsageKind.BUFF;
            case "items" -> ContentUsageKind.ITEM;
            case "weapons" -> ContentUsageKind.WEAPON;
            case "armors" -> ContentUsageKind.ARMOR;
            case "accessories" -> ContentUsageKind.ACCESSORY;
            case "classFeatures" -> ContentUsageKind.CLASS_FEATURE;
            default -> null;
        };
    }

    private static String warningSubject(ContentUsageKind kind) {
        return switch (kind.canonical()) {
            case RPG_CLASS -> "class";
            case RACE -> "race";
            case FEAT -> "feat";
            case SPELL -> "spell";
            case BUFF -> "buff";
            case CLASS_FEATURE -> "class feature";
            case ITEM -> "item";
            default -> throw new IllegalArgumentException("Unsupported canonical usage kind: " + kind);
        };
    }
}

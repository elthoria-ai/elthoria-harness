package ai.elthoria.services.importexport;

import ai.elthoria.authoring.api.AuthoringImportValidation;
import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.contenttooling.importvalidation.ImportBatch;
import ai.elthoria.contenttooling.importvalidation.ImportDecision;
import ai.elthoria.contenttooling.importvalidation.ImportItemSnapshot;
import ai.elthoria.contenttooling.importvalidation.ImportMode;
import ai.elthoria.contenttooling.importvalidation.ImportValidationResult;
import ai.elthoria.contenttooling.importvalidation.UsageReference;
import ai.elthoria.models.dto.importexport.CharacterSummary;
import ai.elthoria.models.dto.importexport.GameMechanicUsageDTO;
import ai.elthoria.models.dto.importexport.ImportItemValidation;
import ai.elthoria.models.dto.importexport.ImportValidationRequest;
import ai.elthoria.models.dto.importexport.ImportValidationResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Application facade that maps legacy import DTOs and repository snapshots to
 * the repository-neutral import validator.
 */
@Service
public class ImportValidationService {

    private final AuthoringImportValidation validation;

    public ImportValidationService(AuthoringImportValidation validation) {
        this.validation = Objects.requireNonNull(validation, "validation");
    }

    /**
     * Validates an import request without applying any mutation.
     */
    public ImportValidationResponse validateImport(ImportValidationRequest request) {
        if (request == null || request.getGameState() == null) {
            return toLegacyResponse(validation.validate(null));
        }
        return toLegacyResponse(validation.validate(toBatch(request)));
    }

    private static ImportBatch toBatch(ImportValidationRequest request) {
        List<ImportItemSnapshot> items = new ArrayList<>();
        List<String> types = new ArrayList<>(request.getGameState().keySet());
        types.sort(Comparator.comparingInt(ImportValidationService::typeOrder)
                .thenComparing(Comparator.nullsLast(Comparator.naturalOrder())));

        int sourceIndex = 0;
        for (String type : types) {
            List<Map<String, Object>> mechanics = request.getGameState().get(type);
            if (mechanics == null) {
                items.add(new ImportItemSnapshot(type, null, null, sourceIndex++));
                continue;
            }
            for (Map<String, Object> mechanic : mechanics) {
                if (mechanic == null) {
                    items.add(null);
                    sourceIndex++;
                    continue;
                }
                Object rawName = mechanic.get("name");
                items.add(new ImportItemSnapshot(
                        type,
                        asLong(mechanic.get("id")),
                        rawName == null ? null : String.valueOf(rawName),
                        sourceIndex++));
            }
        }

        ImportMode mode = ImportMode.fromWireValue(request.getMode()).orElse(null);
        return new ImportBatch(mode, items);
    }

    private static ImportValidationResponse toLegacyResponse(ImportValidationResult result) {
        ImportValidationResponse response = new ImportValidationResponse();
        ImportValidationResponse.ImportSummary summary = new ImportValidationResponse.ImportSummary();
        summary.setTotalItems(result.summary().totalItems());
        summary.setItemsToAdd(result.summary().itemsToAdd());
        summary.setItemsToUpdate(result.summary().itemsToUpdate());
        summary.setItemsToArchive(result.summary().itemsToArchive());
        summary.setItemsToDelete(result.summary().itemsToDelete());
        summary.setItemsWithConflicts(result.summary().itemsWithConflicts());
        summary.setItemsSkipped(result.summary().itemsSkipped());
        summary.setItemsWithErrors(result.summary().itemsWithErrors());

        response.setSummary(summary);
        response.setItems(result.items().stream()
                .map(ImportValidationService::toLegacyItem)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new)));
        response.setWarnings(new ArrayList<>(result.warnings()));
        response.setErrors(new ArrayList<>(result.errors()));
        response.setHasConflicts(result.hasConflicts());
        response.setCanProceed(result.canProceed());
        return response;
    }

    private static ImportItemValidation toLegacyItem(ImportDecision decision) {
        ImportItemValidation item = new ImportItemValidation(
                decision.type(),
                decision.name(),
                decision.newItem());
        item.setExistingId(decision.existingId());
        item.setAction(decision.actionValue());
        item.setRecommendedAction(decision.recommendedAction());
        item.setHasConflict(decision.hasConflict());
        item.setConflictReason(decision.conflictReason());
        item.setWarningMessage(decision.warningMessage());
        if (decision.existingId() != null) {
            item.setUsageInfo(toLegacyUsage(decision));
        }
        return item;
    }

    private static GameMechanicUsageDTO toLegacyUsage(ImportDecision decision) {
        GameMechanicUsageDTO usage = new GameMechanicUsageDTO(
                decision.existingId(),
                decision.name(),
                canonicalUsageType(decision.type()));
        usage.setUsedByCharacters(decision.usage().stream()
                .map(ImportValidationService::toCharacterSummary)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new)));
        usage.setCanDelete(decision.usage().isEmpty());
        usage.setCanUpdate(true);
        usage.setRecommendedAction(decision.usage().isEmpty() ? "safe_delete" : "archive");
        if (!decision.usage().isEmpty()) {
            usage.setWarningMessage(
                    "This " + warningSubject(decision.type()) + " is in use by "
                            + decision.usage().size() + " character(s)");
        }
        return usage;
    }

    private static CharacterSummary toCharacterSummary(UsageReference reference) {
        return new CharacterSummary(
                reference.ownerId(),
                reference.ownerName(),
                reference.ownerLevel(),
                reference.ownerClass());
    }

    private static Long asLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text) {
            try {
                return Long.valueOf(text.trim());
            } catch (NumberFormatException ignored) {
                return -1L;
            }
        }
        return -1L;
    }

    private static int typeOrder(String type) {
        return ContentType.fromWireType(type)
                .map(Enum::ordinal)
                .orElse(Integer.MAX_VALUE);
    }

    private static String canonicalUsageType(String type) {
        return switch (type) {
            case "weapons", "armors", "accessories" -> ContentType.ITEMS.wireType();
            default -> type;
        };
    }

    private static String warningSubject(String type) {
        return switch (type) {
            case "rpgClasses" -> "class";
            case "classFeatures" -> "class feature";
            case "races" -> "race";
            case "feats" -> "feat";
            case "spells" -> "spell";
            case "buffs" -> "buff";
            default -> "item";
        };
    }
}

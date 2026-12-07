package ai.elthoria.worldsim;

import ai.elthoria.models.Lorebook;
import ai.elthoria.models.LorebookEntry;
import ai.elthoria.repositories.LorebookEntryRepository;
import ai.elthoria.repositories.LorebookRepository;
import ai.elthoria.worldsim.dto.LoreConstraintResolutionRequest;
import ai.elthoria.worldsim.dto.LoreConstraintResolutionResult;
import ai.elthoria.worldsim.dto.LoreConstraintValidationResult;
import ai.elthoria.worldsim.engine.lore.LoreConstraintCompiler;
import ai.elthoria.worldsim.engine.lore.LoreConstraintManifest;
import ai.elthoria.worldsim.lore.WorldLoreReconciliationPolicy;
import ai.elthoria.worldsim.model.WorldSimState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Host facade for lorebook loading and persistence-backed lore annotation.
 * Deterministic validation, retcon, dismissal, and manifest projection live in the lore artifact.
 */
@Slf4j
@Component
public class WorldSimLoreReconciliationService {

    private static final String LIVING_WORLD_BOOK = "Living World";
    private static final String IGNORE_MARKER_PREFIX = "[world-sim:ignore-constraint:";

    @Autowired(required = false)
    private LorebookRepository lorebookRepository;
    @Autowired(required = false)
    private LorebookEntryRepository lorebookEntryRepository;
    @Autowired
    private LoreConstraintCompiler loreConstraintCompiler;
    @Autowired
    private WorldLoreReconciliationPolicy reconciliationPolicy;

    public LoreConstraintManifest loadManifest(Long gameId) {
        if (lorebookRepository == null || lorebookEntryRepository == null || loreConstraintCompiler == null) {
            return LoreConstraintManifest.empty();
        }
        try {
            List<Lorebook> books = new ArrayList<>();
            books.addAll(lorebookRepository.findByScopeAndEnabled(Lorebook.LorebookScope.GLOBAL, true));
            if (gameId != null) {
                books.addAll(lorebookRepository.findByScopeAndCampaignIdAndEnabled(
                        Lorebook.LorebookScope.CAMPAIGN, gameId, true));
            }
            List<Long> lorebookIds = books.stream()
                    .filter(book -> book.getId() != null)
                    .filter(book -> book.getName() == null
                            || !LIVING_WORLD_BOOK.equalsIgnoreCase(book.getName().trim()))
                    .sorted(Comparator
                            .comparingInt(Lorebook::getPriority).reversed()
                            .thenComparing(book -> book.getName() == null ? "" : book.getName())
                            .thenComparing(Lorebook::getId))
                    .map(Lorebook::getId)
                    .toList();
            if (lorebookIds.isEmpty()) {
                return LoreConstraintManifest.empty();
            }
            return loreConstraintCompiler.compile(
                    lorebookEntryRepository.findEnabledEntriesForLorebooks(lorebookIds));
        } catch (RuntimeException e) {
            log.warn("Lore reconciliation manifest load skipped for game {}: {}", gameId, e.getMessage());
            return LoreConstraintManifest.empty();
        }
    }

    public LoreConstraintValidationResult validate(Long gameId, WorldSimState state) {
        Objects.requireNonNull(state, "state is required");
        return reconciliationPolicy.validate(state, loadManifest(gameId));
    }

    public LoreConstraintResolutionResult resolve(
            Long gameId,
            WorldSimState state,
            LoreConstraintResolutionRequest request) {
        Objects.requireNonNull(state, "state is required");
        LoreConstraintResolutionRequest safeRequest = request == null
                ? new LoreConstraintResolutionRequest() : request;
        LoreConstraintResolutionRequest.Action action = safeRequest.getAction() == null
                ? LoreConstraintResolutionRequest.Action.RETCON_SIM
                : safeRequest.getAction();
        LoreConstraintManifest manifest = loadManifest(gameId);
        if (action != LoreConstraintResolutionRequest.Action.FLAG_LORE) {
            return reconciliationPolicy.resolve(state, manifest, safeRequest);
        }
        return flagLoreConstraint(gameId, state, manifest, safeRequest);
    }

    /**
     * Materialize user-confirmed intake proposals through the reusable deterministic policy.
     */
    public LoreConstraintResolutionResult applyManifest(
            WorldSimState state, LoreConstraintManifest manifest) {
        return reconciliationPolicy.applyManifest(state, manifest);
    }

    private LoreConstraintResolutionResult flagLoreConstraint(
            Long gameId,
            WorldSimState state,
            LoreConstraintManifest manifest,
            LoreConstraintResolutionRequest request) {
        if (lorebookEntryRepository == null) {
            throw new IllegalStateException("Lorebook entries are not available for annotation");
        }
        String constraintKey = firstNonBlank(
                request.getConstraintKey(), keyFromAtom(request.getAtomKey()));
        if (constraintKey == null) {
            throw new IllegalArgumentException("constraintKey or atomKey is required");
        }

        LoreConstraintValidationResult validation = reconciliationPolicy.validate(state, manifest);
        LoreConstraintValidationResult.Issue issue = validation.getIssues().stream()
                .filter(candidate -> constraintKey.equals(candidate.getKey()))
                .findFirst()
                .orElse(null);
        LoreConstraintResolutionResult result = LoreConstraintResolutionResult.builder()
                .action(LoreConstraintResolutionRequest.Action.FLAG_LORE)
                .issueType(issue == null ? null : issue.getType())
                .constraintKey(constraintKey)
                .sourceKey(issue == null ? null : issue.getSourceKey())
                .message(issue == null
                        ? "No active lore constraint issue matched '" + constraintKey + "'."
                        : issue.getMessage())
                .build();

        Long entryId = request.getLoreEntryId();
        if (entryId == null && issue != null) {
            entryId = entryIdFromSourceKey(issue.getSourceKey());
        }
        if (entryId == null) {
            entryId = entryIdFromSourceKey(sourceKeyForConstraint(manifest, constraintKey));
        }
        if (entryId == null) {
            throw new IllegalArgumentException(
                    "No lore entry could be identified for constraint: " + constraintKey);
        }

        Long targetEntryId = entryId;
        LorebookEntry entry = lorebookEntryRepository.findById(targetEntryId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown lore entry: " + targetEntryId));
        String marker = IGNORE_MARKER_PREFIX + constraintKey + "]";
        String comment = entry.getComment() == null ? "" : entry.getComment().trim();
        if (!comment.toLowerCase(Locale.ROOT).contains(marker.toLowerCase(Locale.ROOT))) {
            String note = firstNonBlank(
                    request.getNote(),
                    "GM adjudicated simulation state as canonical for this constraint.");
            String addition = marker + " " + note;
            entry.setComment(comment.isBlank() ? addition : comment + "\n" + addition);
        }
        if (request.isDisableLoreEntry()) {
            entry.setEnabled(false);
        }
        lorebookEntryRepository.save(entry);
        result.getFlaggedLoreEntryIds().add(entryId);
        result.setSourceKey("lore.entry." + entryId);
        result.setMessage(
                "Flagged lore entry " + entryId + " so this compiled world-sim constraint is ignored.");

        LoreConstraintValidationResult postValidation =
                reconciliationPolicy.validate(state, loadManifest(gameId));
        result.getRemainingIssueKeys().addAll(postValidation.getIssues().stream()
                .map(LoreConstraintValidationResult.Issue::getKey)
                .toList());
        result.setResolved(postValidation.getIssues().stream()
                .noneMatch(candidate -> constraintKey.equals(candidate.getKey())));
        result.getRemovedFactAtomKeys().addAll(
                reconciliationPolicy.removeConstraintFacts(
                        state, constraintKey, request.getAtomKey()));
        return result;
    }

    private String sourceKeyForConstraint(
            LoreConstraintManifest manifest, String constraintKey) {
        if (manifest == null || constraintKey == null) {
            return null;
        }
        String relationSource = manifest.requiredRelations().stream()
                .filter(relation -> constraintKey.equals(relation.key()))
                .map(LoreConstraintManifest.RequiredRelation::sourceKey)
                .findFirst()
                .orElse(null);
        if (relationSource != null) {
            return relationSource;
        }
        return manifest.requiredEntities().stream()
                .filter(entity -> constraintKey.equals(entity.key()))
                .map(LoreConstraintManifest.RequiredEntity::sourceKey)
                .findFirst()
                .orElse(null);
    }

    private Long entryIdFromSourceKey(String sourceKey) {
        if (sourceKey == null || !sourceKey.startsWith("lore.entry.")) {
            return null;
        }
        String raw = sourceKey.substring("lore.entry.".length());
        if (raw.startsWith("generated.")) {
            return null;
        }
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String keyFromAtom(String atomKey) {
        if (atomKey == null) {
            return null;
        }
        int start = atomKey.indexOf('(');
        int end = atomKey.lastIndexOf(')');
        if (start < 0 || end <= start) {
            return null;
        }
        String value = atomKey.substring(start + 1, end).trim();
        return value.isBlank() ? null : value;
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }
}

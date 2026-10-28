package ai.elthoria.contenttooling.importvalidation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable action proposed for one incoming item.
 */
public final class ImportDecision {
    private final String type;
    private final Long incomingId;
    private final String name;
    private final Long existingId;
    private final boolean newItem;
    private final ImportAction action;
    private final boolean conflict;
    private final String conflictReason;
    private final List<UsageReference> usage;
    private final String warningMessage;
    private final int sourceIndex;

    public ImportDecision(
            String type,
            Long incomingId,
            String name,
            Long existingId,
            boolean newItem,
            ImportAction action,
            boolean conflict,
            String conflictReason,
            List<UsageReference> usage,
            String warningMessage,
            int sourceIndex) {
        this.type = type;
        this.incomingId = incomingId;
        this.name = name;
        this.existingId = existingId;
        this.newItem = newItem;
        this.action = Objects.requireNonNull(action, "action");
        this.conflict = conflict;
        this.conflictReason = conflictReason;
        this.usage = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(usage, "usage")));
        this.warningMessage = warningMessage;
        this.sourceIndex = sourceIndex;
    }

    public String type() {
        return type;
    }

    public String getType() {
        return type;
    }

    public Long incomingId() {
        return incomingId;
    }

    public Long id() {
        return incomingId;
    }

    public Long getId() {
        return incomingId;
    }

    public String name() {
        return name;
    }

    public String getName() {
        return name;
    }

    public Long existingId() {
        return existingId;
    }

    public Long getExistingId() {
        return existingId;
    }

    public boolean newItem() {
        return newItem;
    }

    public boolean isNew() {
        return newItem;
    }

    public ImportAction action() {
        return action;
    }

    public ImportAction getAction() {
        return action;
    }

    public String actionValue() {
        return action.wireValue();
    }

    public String getActionValue() {
        return actionValue();
    }

    public boolean conflict() {
        return conflict;
    }

    public boolean hasConflict() {
        return conflict;
    }

    public boolean isHasConflict() {
        return conflict;
    }

    public String conflictReason() {
        return conflictReason;
    }

    public String getConflictReason() {
        return conflictReason;
    }

    public List<UsageReference> usage() {
        return usage;
    }

    public List<UsageReference> usageInfo() {
        return usage;
    }

    public List<UsageReference> getUsage() {
        return usage;
    }

    public String warningMessage() {
        return warningMessage;
    }

    public String getWarningMessage() {
        return warningMessage;
    }

    public String recommendedAction() {
        return actionValue();
    }

    public String getRecommendedAction() {
        return recommendedAction();
    }

    public int sourceIndex() {
        return sourceIndex;
    }

    public int getSourceIndex() {
        return sourceIndex;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ImportDecision that)) {
            return false;
        }
        return newItem == that.newItem
                && conflict == that.conflict
                && sourceIndex == that.sourceIndex
                && java.util.Objects.equals(type, that.type)
                && java.util.Objects.equals(incomingId, that.incomingId)
                && java.util.Objects.equals(name, that.name)
                && java.util.Objects.equals(existingId, that.existingId)
                && action == that.action
                && java.util.Objects.equals(conflictReason, that.conflictReason)
                && java.util.Objects.equals(usage, that.usage)
                && java.util.Objects.equals(warningMessage, that.warningMessage);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(
                type, incomingId, name, existingId, newItem, action, conflict,
                conflictReason, usage, warningMessage, sourceIndex);
    }
}

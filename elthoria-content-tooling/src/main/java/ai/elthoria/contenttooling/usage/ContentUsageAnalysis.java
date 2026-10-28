package ai.elthoria.contenttooling.usage;

import java.util.List;
import java.util.Objects;

/**
 * Immutable result of one content usage query.
 */
public record ContentUsageAnalysis(
        ContentUsageQuery query,
        List<UsageSubject> dependents,
        ContentUsageAction recommendedAction) {

    public ContentUsageAnalysis {
        query = Objects.requireNonNull(query, "query");
        dependents = List.copyOf(Objects.requireNonNull(dependents, "dependents"));
        recommendedAction = Objects.requireNonNull(recommendedAction, "recommendedAction");
    }

    public boolean inUse() {
        return !dependents.isEmpty();
    }

    public boolean isInUse() {
        return inUse();
    }

    public int dependencyCount() {
        return dependents.size();
    }

    public int getDependencyCount() {
        return dependencyCount();
    }

    public boolean canDelete() {
        return !inUse();
    }

    public boolean isCanDelete() {
        return canDelete();
    }

    /**
     * Updating content is safe for both unused and used targets; hosts may add
     * stricter domain policy around this pure result.
     */
    public boolean canUpdate() {
        return true;
    }

    public boolean isCanUpdate() {
        return canUpdate();
    }

    public ContentUsageQuery getQuery() {
        return query();
    }

    public List<UsageSubject> getDependents() {
        return dependents();
    }

    public ContentUsageAction getRecommendedAction() {
        return recommendedAction();
    }
}

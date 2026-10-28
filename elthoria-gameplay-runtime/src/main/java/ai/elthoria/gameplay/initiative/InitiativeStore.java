package ai.elthoria.gameplay.initiative;

import ai.elthoria.models.initiative.InitiativeEntry;
import ai.elthoria.models.initiative.InitiativeTracker;
import java.util.List;
import java.util.Optional;

/**
 * Host persistence boundary. Commands must run in one host transaction. forUpdate
 * must serialize competing writes; campaign validation with forUpdate also locks
 * the campaign so concurrent starts cannot create two active trackers.
 * Null gameId selects legacy, null-owned rows only, never a global lookup.
 */
public interface InitiativeStore {
    void requireCampaign(Long gameId, boolean forUpdate);
    Optional<InitiativeTracker> find(Long trackerId, Long gameId, boolean forUpdate);
    /** Newest active first; all returned rows must be locked when forUpdate is true. */
    List<InitiativeTracker> active(Long gameId, boolean forUpdate);
    InitiativeTracker save(InitiativeTracker tracker);
    default void saveAll(List<InitiativeTracker> trackers) {
        trackers.forEach(this::save);
    }
    /** Hosts may explicitly persist the child before flushing its owning aggregate. */
    default InitiativeTracker saveAdded(InitiativeTracker tracker, InitiativeEntry entry) {
        return save(tracker);
    }
    void delete(InitiativeTracker tracker);
}

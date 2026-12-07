package ai.elthoria.services;

import ai.elthoria.gameplay.effects.TimedEffectPolicy;
import ai.elthoria.gameplay.initiative.RoundAdvanceListener;
import ai.elthoria.models.CharacterBuff;
import ai.elthoria.models.initiative.InitiativeEntry;
import ai.elthoria.models.initiative.InitiativeTracker;
import ai.elthoria.repositories.CharacterBuffRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;

/** Ages applied character effects once per completed round, atomically with initiative. */
@Service
public class CombatRoundEffectsService implements RoundAdvanceListener {
    private final CharacterBuffRepository effects;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    @org.springframework.beans.factory.annotation.Qualifier("combatSheetCacheManager")
    private org.springframework.cache.CacheManager combatSheetCacheManager;

    public CombatRoundEffectsService(CharacterBuffRepository effects) {
        this.effects = effects;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void onRoundAdvanced(InitiativeTracker tracker, int previousRound) {
        // Legacy browser-only trackers have no campaign authority. They cannot age persisted actors.
        if (tracker == null || tracker.getGameId() == null || !tracker.isActive()
                || previousRound < 1 || tracker.getRoundNumber() != previousRound + 1) return;
        int processed = tracker.getEffectsProcessedThroughRound() == null
                ? 0 : tracker.getEffectsProcessedThroughRound();
        if (previousRound <= processed) return; // Rewind/re-advance never spends duration twice.

        var ids = new LinkedHashSet<Long>();
        if (tracker.getEntries() != null) {
            for (InitiativeEntry actor : tracker.getEntries()) {
                if (actor.getVerifiedCharacterId() != null && actor.getVerifiedCharacterId() > 0
                        && actor.getVerifiedCharacterId() == actor.getEntityId()) {
                    ids.add(actor.getVerifiedCharacterId());
                }
            }
        }
        if (!ids.isEmpty()) {
            List<CharacterBuff> applied = effects.findEnabledForRound(tracker.getGameId(), ids);
            for (CharacterBuff effect : applied) {
                var tick = TimedEffectPolicy.completeRound(effect.getRemainingRounds());
                effect.setRemainingRounds(tick.remainingRounds());
                if (tick.expired()) effect.setEnabled(false);
            }
            effects.saveAll(applied);
            CombatSheetCacheInvalidation.afterCommit(combatSheetCacheManager, ids);
        }
        // Persisted by the initiative store in the same transaction as the applied-effect writes.
        tracker.setEffectsProcessedThroughRound(previousRound);
    }
}

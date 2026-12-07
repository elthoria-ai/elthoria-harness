package ai.elthoria.services;

import ai.elthoria.gameplay.initiative.ActorKey;
import ai.elthoria.gameplay.initiative.D20Roller;
import ai.elthoria.gameplay.initiative.InitiativeRoster;
import ai.elthoria.gameplay.initiative.InitiativeRuntime;
import ai.elthoria.gameplay.initiative.InitiativeStore;
import ai.elthoria.gameplay.initiative.RoundAdvanceListener;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.repositories.GameRepository;
import ai.elthoria.repositories.InitiativeEntryRepository;
import ai.elthoria.repositories.NPCEncounterEntryRepository;
import javax.persistence.EntityNotFoundException;
import ai.elthoria.repositories.InitiativeTrackerRepository;
import ai.elthoria.models.initiative.InitiativeTracker;
import ai.elthoria.models.initiative.InitiativeEntry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import javax.servlet.http.HttpSession;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** Transactional/JPA and legacy browser-session adapter for the headless initiative runtime. */
@Service
public class InitiativeTrackerService {
    private static final String CURRENT_TRACKER_ID = "currentTrackerId";

    @Autowired
    private InitiativeTrackerRepository repository;
    @Autowired
    private InitiativeEntryRepository entryRepository;
    @Autowired
    private NPCEncounterService encounterService;
    @Autowired
    private NPCEncounterEntryRepository encounterEntryRepository;
    @Autowired
    private CharacterRepository characterRepository;
    @Autowired
    private GameRepository gameRepository;
    @Autowired(required = false)
    private RoundAdvanceListener roundAdvanceListener = RoundAdvanceListener.NOOP;
    @Autowired(required = false)
    private D20Roller d20Roller = () -> ThreadLocalRandom.current().nextInt(1, 21);

    private InitiativeRuntime runtime() {
        return new InitiativeRuntime(new InitiativeStore() {
            @Override
            public void requireCampaign(Long gameId, boolean forUpdate) {
                if (gameId == null || (forUpdate ? gameRepository.findByIdForUpdate(gameId).isEmpty()
                        : !gameRepository.existsById(gameId))) {
                    throw new IllegalArgumentException("Campaign not found");
                }
            }
            @Override
            public Optional<InitiativeTracker> find(Long id, Long gameId, boolean forUpdate) {
                if (gameId == null) return forUpdate
                        ? repository.findOneByIdAndGameIdIsNullAndIsActiveTrue(id)
                        : repository.findByIdAndGameIdIsNullAndIsActiveTrue(id);
                return forUpdate ? repository.findOneByIdAndGameIdAndIsActiveTrue(id, gameId)
                        : repository.findByIdAndGameIdAndIsActiveTrue(id, gameId);
            }
            @Override
            public List<InitiativeTracker> active(Long gameId, boolean forUpdate) {
                return forUpdate ? repository.findAllByGameIdAndIsActiveTrueOrderByUpdatedAtDescIdDesc(gameId)
                        : repository.findFirstByGameIdAndIsActiveTrueOrderByUpdatedAtDescIdDesc(gameId)
                                .map(List::of).orElseGet(List::of);
            }
            @Override
            public InitiativeTracker save(InitiativeTracker tracker) {
                return repository.save(tracker);
            }
            @Override
            public void saveAll(List<InitiativeTracker> trackers) {
                repository.saveAll(trackers);
            }
            @Override
            public InitiativeTracker saveAdded(InitiativeTracker tracker, InitiativeEntry entry) {
                // Explicit child persistence avoids transient-child flush failures on MCP adds.
                entryRepository.saveAndFlush(entry);
                tracker.setUpdatedAt(java.time.LocalDateTime.now());
                return repository.saveAndFlush(tracker);
            }
            @Override
            public void delete(InitiativeTracker tracker) {
                repository.delete(tracker);
            }
        }, new InitiativeRoster() {
            @Override
            public Optional<Combatant> character(Long gameId, long characterId) {
                return (gameId == null ? characterRepository.findById(characterId)
                        : characterRepository.findByIdAndGameId(characterId, gameId))
                        .map(character -> new Combatant(new ActorKey(true, characterId),
                                character.getName(), character.calculateInitiativeBonus(), 1));
            }
            @Override
            public List<Combatant> encounter(Long gameId, long encounterId) {
                return encounterService.getEncounterById(gameId, encounterId).map(encounter -> {
                    List<Combatant> result = new ArrayList<>();
                    if (encounter.getEntries() != null) {
                        for (var entry : encounter.getEntries()) {
                            if (entry != null && entry.getNpc() != null) {
                                result.add(new Combatant(new ActorKey(false, entry.getNpc().getId(), entry.getId()),
                                        entry.getNpc().getName(), entry.getCurrentInitiative(), entry.getQuantity()));
                            }
                        }
                    }
                    return result;
                }).orElseGet(List::of);
            }
        }, d20Roller, roundAdvanceListener);
    }

    @Transactional
    public InitiativeTracker getCurrentTracker() {
        try {
            HttpSession session = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes())
                    .getRequest().getSession();
            Long id = (Long) session.getAttribute(CURRENT_TRACKER_ID);
            if (id != null) {
                Optional<InitiativeTracker> current = runtime().find(id, null, false);
                if (current.isPresent()) return current.get();
                session.removeAttribute(CURRENT_TRACKER_ID);
            }
            return createNewTracker();
        } catch (Exception ignored) {
            // External stdio clients intentionally have no servlet session.
            return null;
        }
    }

    @Transactional
    public InitiativeTracker createNewTracker() {
        InitiativeTracker tracker = runtime().create(null);
        rememberCurrentTracker(tracker.getId());
        return tracker;
    }

    @Transactional
    public InitiativeTracker createNewTracker(Long gameId) {
        requireCampaignId(gameId);
        return runtime().create(gameId);
    }

    @Transactional
    public InitiativeTracker startInitiativeTracker(Long encounterId, List<Long> playerIds,
                                                     Map<Long, Integer> multipleTurns) {
        InitiativeTracker tracker = runtime().startLegacyTurns(null, encounterId, playerIds, multipleTurns, true);
        rememberCurrentTracker(tracker.getId());
        return tracker;
    }

    @Transactional
    public InitiativeTracker startInitiativeTracker(Long gameId, Long encounterId, List<Long> playerIds,
                                                     Map<Long, Integer> multipleTurns) {
        return startInitiativeTracker(gameId, encounterId, playerIds, multipleTurns, true);
    }

    @Transactional
    public InitiativeTracker startInitiativeTracker(Long gameId, Long encounterId, List<Long> playerIds,
                                                     Map<Long, Integer> multipleTurns, boolean rollInitiative) {
        requireCampaignId(gameId);
        return runtime().startLegacyTurns(gameId, encounterId, playerIds, multipleTurns, rollInitiative);
    }

    @Transactional
    public InitiativeTracker startActorTurns(Long gameId, Long encounterId, List<Long> playerIds,
                                             Map<ActorKey, Integer> counts) {
        InitiativeTracker tracker = runtime().start(gameId, encounterId, playerIds, counts, true);
        if (gameId == null) rememberCurrentTracker(tracker.getId());
        return tracker;
    }

    @Transactional
    public InitiativeTracker updateActorTurnsForCurrentSession(Long trackerId, Map<ActorKey, Integer> counts) {
        requireCurrentSessionTracker(trackerId);
        return runtime().updateTurns(trackerId, null, counts);
    }

    @Transactional
    public InitiativeTracker updateTurns(Long trackerId, Map<Long, Integer> counts) {
        if (trackerId == null || counts == null) throw new IllegalArgumentException(
                "Tracker ID and turn counts must not be null");
        return runtime().updateLegacyTurns(trackerId, null, counts);
    }

    @Transactional
    public InitiativeTracker updateTurns(Long trackerId, Long gameId, Map<Long, Integer> counts) {
        requireCampaignId(gameId);
        return runtime().updateLegacyTurns(trackerId, gameId, counts);
    }

    @Transactional
    public InitiativeTracker updateTurnsForCurrentSession(Long trackerId, Map<Long, Integer> counts) {
        requireCurrentSessionTracker(trackerId);
        return runtime().updateLegacyTurns(trackerId, null, counts);
    }

    @Transactional
    public InitiativeTracker updateActorTurns(Long trackerId, Long gameId, Map<ActorKey, Integer> counts) {
        requireCampaignId(gameId);
        return runtime().updateTurns(trackerId, gameId, counts);
    }

    @Transactional
    public InitiativeTracker nextTurn(Long trackerId) {
        return runtime().advance(trackerId, null);
    }

    @Transactional
    public InitiativeTracker nextTurn(Long trackerId, Long gameId) {
        requireCampaignId(gameId);
        return runtime().advance(trackerId, gameId);
    }

    @Transactional
    public InitiativeTracker nextTurnForCurrentSession(Long trackerId) {
        requireCurrentSessionTracker(trackerId);
        return runtime().advance(trackerId, null);
    }

    @Transactional
    public InitiativeTracker previousTurn(Long trackerId) {
        return runtime().rewind(trackerId, null);
    }

    @Transactional
    public InitiativeTracker previousTurn(Long trackerId, Long gameId) {
        requireCampaignId(gameId);
        return runtime().rewind(trackerId, gameId);
    }

    @Transactional
    public InitiativeTracker previousTurnForCurrentSession(Long trackerId) {
        requireCurrentSessionTracker(trackerId);
        return runtime().rewind(trackerId, null);
    }

    @Transactional
    public void clearInitiative(Long trackerId) {
        if (trackerId == null) return;
        runtime().find(trackerId, null, true).ifPresent(tracker -> runtime().clear(trackerId, null));
        forgetCurrentTracker(trackerId);
    }

    @Transactional
    public void clearInitiative(Long trackerId, Long gameId) {
        requireCampaignId(gameId);
        runtime().clear(trackerId, gameId);
        forgetCurrentTracker(trackerId);
    }

    @Transactional
    public void clearInitiativeForCurrentSession(Long trackerId) {
        requireCurrentSessionTracker(trackerId);
        runtime().clear(trackerId, null);
        forgetCurrentTracker(trackerId);
    }

    @Transactional(readOnly = true)
    public Optional<InitiativeTracker> findActiveForGame(Long gameId) {
        requireCampaignId(gameId);
        return runtime().active(gameId, false);
    }

    @Transactional(readOnly = true)
    public Optional<InitiativeTracker> findForGame(Long trackerId, Long gameId) {
        requireCampaignId(gameId);
        return runtime().find(trackerId, gameId, false);
    }

    @Transactional(readOnly = true)
    public InitiativeTracker requireForGame(Long trackerId, Long gameId) {
        requireCampaignId(gameId);
        return runtime().require(trackerId, gameId, false);
    }

    @Transactional
    public Optional<InitiativeTracker> findActiveForGameForUpdate(Long gameId) {
        requireCampaignId(gameId);
        return runtime().active(gameId, true);
    }

    @Transactional
    public InitiativeTracker getOrCreateActiveForGameForUpdate(Long gameId) {
        requireCampaignId(gameId);
        return runtime().getOrCreateActive(gameId);
    }

    @Transactional
    public InitiativeTracker addEntry(Long trackerId, Long gameId, InitiativeEntry entry) {
        return addEntry(trackerId, gameId, entry, false);
    }

    @Transactional
    public InitiativeTracker addEntry(Long trackerId, Long gameId, InitiativeEntry entry, boolean rollInitiative) {
        requireCampaignId(gameId);
        if (entry.getEncounterEntryId() != null) {
            if (entry.isPlayer()) throw new IllegalArgumentException("Encounter entries are NPC instances");
            var source = encounterEntryRepository.findById(entry.getEncounterEntryId())
                    .filter(e -> e.getEncounter() != null && e.getEncounter().getGame() != null
                            && gameId.equals(e.getEncounter().getGame().getId()) && e.getNpc() != null)
                    .orElseThrow(() -> new EntityNotFoundException("Encounter entry not found"));
            entry.setEntityId(source.getNpc().getId());
            entry.setName(source.getNpc().getName());
            entry.setInitiativeBonus(source.getCurrentInitiative());
        }
        return runtime().add(trackerId, gameId, entry, rollInitiative);
    }

    @Transactional
    public InitiativeTracker removeEntry(Long trackerId, Long gameId, long entryId) {
        requireCampaignId(gameId);
        return runtime().remove(trackerId, gameId, entryId);
    }

    @Transactional
    public InitiativeEntry rollInitiative(Long trackerId, Long gameId, long entryId) {
        requireCampaignId(gameId);
        return runtime().roll(trackerId, gameId, entryId);
    }

    @Transactional
    public InitiativeTracker rerollInitiative(Long trackerId, Long gameId) {
        requireCampaignId(gameId);
        return runtime().reroll(trackerId, gameId);
    }

    @Transactional
    public InitiativeEntry setInitiative(Long trackerId, Long gameId, long entryId, Integer roll, Integer total) {
        requireCampaignId(gameId);
        return runtime().set(trackerId, gameId, entryId, roll, total);
    }

    public InitiativeEntry findEntry(InitiativeTracker tracker, Long entryId, Long entityId, String name) {
        return runtime().select(tracker, entryId, entityId, name);
    }

    public InitiativeEntry findEntry(InitiativeTracker tracker, Long entryId, Long entityId, String name,
                                     Long encounterEntryId) {
        return runtime().select(tracker, entryId, entityId, name, encounterEntryId);
    }

    @Transactional
    public InitiativeTracker requireForGameForUpdate(Long trackerId, Long gameId) {
        requireCampaignId(gameId);
        return runtime().require(trackerId, gameId, true);
    }

    @Transactional
    public InitiativeTracker requireCurrentSessionTracker(Long trackerId) {
        if (trackerId == null || !Objects.equals(trackerId, currentSessionTrackerId())) {
            throw new IllegalArgumentException("Tracker is not active in this browser session");
        }
        return runtime().find(trackerId, null, true).orElseThrow(() -> new IllegalArgumentException(
                "Tracker is not active in this browser session"));
    }

    private static void requireCampaignId(Long gameId) {
        if (gameId == null) throw new IllegalArgumentException("Campaign not found");
    }

    private void rememberCurrentTracker(Long trackerId) {
        try {
            HttpSession session = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes())
                    .getRequest().getSession();
            session.setAttribute(CURRENT_TRACKER_ID, trackerId);
        } catch (Exception ignored) {
            // External MCP clients intentionally have no servlet session.
        }
    }

    private Long currentSessionTrackerId() {
        try {
            HttpSession session = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes())
                    .getRequest().getSession();
            return (Long) session.getAttribute(CURRENT_TRACKER_ID);
        } catch (Exception ignored) {
            return null;
        }
    }

    private void forgetCurrentTracker(Long trackerId) {
        try {
            HttpSession session = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes())
                    .getRequest().getSession();
            if (Objects.equals(session.getAttribute(CURRENT_TRACKER_ID), trackerId)) {
                session.removeAttribute(CURRENT_TRACKER_ID);
            }
        } catch (Exception ignored) {
            // External MCP clients intentionally have no servlet session.
        }
    }
}

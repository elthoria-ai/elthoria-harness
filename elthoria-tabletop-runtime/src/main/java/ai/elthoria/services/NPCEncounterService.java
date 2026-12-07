package ai.elthoria.services;

import ai.elthoria.models.Game;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.repositories.GameRepository;
import ai.elthoria.repositories.NPCEncounterEntryRepository;
import ai.elthoria.repositories.NPCEncounterRepository;
import ai.elthoria.repositories.NPCRepository;
import ai.elthoria.models.dto.NPCEncounterDTO;
import ai.elthoria.models.dto.NPCEncounterEntryDTO;
import ai.elthoria.models.dto.NPCDTO;
import ai.elthoria.models.dto.hp.CombatantHPDTO;
import ai.elthoria.models.hp.CombatantHP;
import ai.elthoria.models.npc.NPCEncounter;
import ai.elthoria.models.npc.NPCEncounterEntry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.persistence.EntityNotFoundException;
import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class NPCEncounterService {
    private static final Logger logger = LoggerFactory.getLogger(NPCEncounterService.class);
    private static final String CURRENT_SESSION_ID = "currentSessionId";

    @Autowired
    private NPCEncounterRepository encounterRepository;


    @Autowired
    private NPCEncounterEntryRepository entryRepository;

    @Autowired
    private NPCRepository npcRepository;

    @Autowired
    private GameRepository gameRepository;

    // Encounter HP writes carry before/after HP to the shared death rules.
    @Autowired
    private CombatOutcomeService combatOutcomeService;

    /**
     * Scoped lookup: a null gameId selects only legacy null-owned rows, so a
     * foreign id is indistinguishable from a missing one in every scope.
     */
    private Optional<NPCEncounter> scoped(Long gameId, Long encounterId) {
        return gameId == null
                ? encounterRepository.findLockedLegacy(encounterId, null)
                : encounterRepository.findLockedForGame(encounterId, gameId);
    }

    /** Resolves and validates the owning campaign for scoped writes. */
    private Game requireGame(Long gameId) {
        if (gameId == null || gameId < 1) {
            throw new IllegalArgumentException("gameId required");
        }
        return gameRepository.findById(gameId)
                .orElseThrow(() -> new EntityNotFoundException("Campaign not found: " + gameId));
    }

    public List<NPCEncounterEntryDTO> getEntriesByNPC(NPCDTO npcDTO) {
        return entryRepository.entriesByNPC(npcDTO.getId())
                .stream()
                .map(input -> input.mapToDTO())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<NPCEncounterDTO> getAllEncounters(Long gameId) {
        return (gameId == null
                        ? encounterRepository.findByGameIsNullOrderByIdDesc()
                        : encounterRepository.findByGameIdOrderByIdDesc(gameId)).stream()
                .map(NPCEncounter::mapToDTO)
                .collect(Collectors.toList());
    }

    /** Scoped read: a null gameId reads only legacy null-owned rows. */
    @Transactional(readOnly = true)
    public Optional<NPCEncounterDTO> getEncounterById(Long gameId, Long id) {
        return (gameId == null
                        ? encounterRepository.findLockedLegacy(id, null)
                        : encounterRepository.findLockedForGame(id, gameId))
                .map(NPCEncounter::mapToDTO);
    }

    private HttpSession currentSession() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? attributes.getRequest().getSession() : null;
    }

    /** Browser selection when available; otherwise the latest encounter in this scope. */
    @Transactional
    public NPCEncounterDTO getCurrentEncounter(Long gameId) {
        HttpSession session = currentSession();
        String attribute = CURRENT_SESSION_ID + (gameId == null ? "" : ":" + gameId);
        Long currentEncounterId = session == null ? null : (Long) session.getAttribute(attribute);
        NPCEncounterDTO current = null;

        if (currentEncounterId != null) {
            Optional<NPCEncounter> existing = gameId == null
                    ? encounterRepository.findLockedLegacy(currentEncounterId, null)
                    : encounterRepository.findLockedForGame(currentEncounterId, gameId);
            if (existing.isPresent()) {
                current = existing.get().mapToDTO();
            }
        }

        if (current == null) {
            // No current encounter for this scope: fall back to the newest row the
            // scope owns, else create a new one owned by this scope.
            Optional<NPCEncounter> newest = gameId == null
                    ? encounterRepository.findFirstByGameIsNullOrderByIdDesc()
                    : encounterRepository.findFirstByGameIdOrderByIdDesc(gameId);
            NPCEncounter saved = newest.orElseGet(() -> encounterRepository.save(NPCEncounter.builder()
                    .entries(new ArrayList<>())
                    .name("Default")
                    .game(gameId == null ? null : requireGame(gameId))
                    .build()));
            if (session != null) {
                session.setAttribute(attribute, saved.getId());
            }
            current = saved.mapToDTO();
        }

        return current;
    }

    @Transactional
    public NPCEncounterDTO createEncounter(Long gameId, NPCEncounterDTO encounterDTO) {
        // Ownership comes from the authenticated/scope layer, never the DTO.
        // Always create a fresh aggregate. Client ids must never merge/reparent an
        // existing encounter, entry or HP row from another campaign.
        NPCEncounter encounter = NPCEncounter.builder()
                .name(encounterDTO.getName())
                .description(encounterDTO.getDescription())
                .active(encounterDTO.isActive())
                .game(gameId == null ? null : requireGame(gameId))
                .build();
        if (encounterDTO.getEntries() != null) {
            List<NPCEncounterEntry> entries = encounterDTO.getEntries().stream()
                    .map(entryDTO -> {
                        NPC npc = resolveNpc(entryDTO.getNpc());
                        NPCEncounterEntry entry = NPCEncounterEntry.builder()
                                .encounter(encounter).npc(npc)
                                .currentHitPoints(entryDTO.getCurrentHitPoints())
                                .currentInitiative(entryDTO.getCurrentInitiative())
                                .currentStatus(entryDTO.getCurrentStatus())
                                .combatNotes(entryDTO.getCombatNotes())
                                .quantity(1).build();
                        if (entryDTO.getCombatantHP() != null) {
                            CombatantHP hp = entryDTO.getCombatantHP().mapToEntity(false);
                            hp.setEntry(entry);
                            hp.setEntityId(npc.getId());
                            hp.setPlayer(false);
                            entry.setCombatantHP(hp);
                        }
                        return entry;
                    })
                    .collect(Collectors.toList());
            encounter.setEntries(entries);
        } else {
            encounter.setEntries(new ArrayList<>());
        }

        logger.info("Creating encounter: {}", encounter);
        NPCEncounter saved = encounterRepository.save(encounter);

        // Always set new encounter as current
        HttpSession session = currentSession();
        if (session != null) {
            session.setAttribute(CURRENT_SESSION_ID + (gameId == null ? "" : ":" + gameId), saved.getId());
        }

        logger.info("Created encounter: {}", saved);
        return saved.mapToDTO();
    }

    @Transactional
    public NPCEncounterDTO createEncounterDefault(Long gameId) {
        NPCEncounter encounter = NPCEncounter.builder()
                .entries(new ArrayList<>())
                .name("Default")
                .game(gameId == null ? null : requireGame(gameId))
                .build();

        logger.info("Creating encounter with default scope (game={})", gameId);
        NPCEncounter saved = encounterRepository.save(encounter);

        // Always set new default encounter as current
        HttpSession session = currentSession();
        if (session != null) {
            session.setAttribute(CURRENT_SESSION_ID + (gameId == null ? "" : ":" + gameId), saved.getId());
        }

        logger.info("Created encounter: {}", saved);
        return saved.mapToDTO();
    }

    @Transactional
    public NPCEncounterDTO removeNPCFromEncounter(Long gameId, Long encounterId, NPCDTO npcDTO) {
        logger.info("Removing NPC {} from encounter {} (game={})", npcDTO, encounterId, gameId);
        NPCEncounter encounter = scoped(gameId, encounterId)
                .orElseThrow(() -> new EntityNotFoundException("Encounter not found: " + encounterId));

        NPC npc = npcDTO.mapToEntity();
        encounter.removeEntry(npc);

        NPCEncounter saved = encounterRepository.save(encounter);
        logger.info("Updated encounter after removing NPC: {}", saved);
        return saved.mapToDTO();
    }

    @Transactional
    public NPCEncounterDTO clearEncounter(Long gameId, Long encounterId) {
        logger.info("Clearing encounter {} (game={})", encounterId, gameId);
        NPCEncounter encounter = scoped(gameId, encounterId)
                .orElseThrow(() -> new EntityNotFoundException("Encounter not found: " + encounterId));

        encounter.clearEntries();
        NPCEncounter saved = encounterRepository.save(encounter);
        return saved.mapToDTO();
    }

    /** Scoped delete: only the owning campaign (or the legacy owner) can delete. */
    @Transactional
    public void deleteEncounter(Long gameId, Long id) {
        logger.info("Deleting encounter {} (game={})", id, gameId);
        NPCEncounter encounter = scoped(gameId, id)
                .orElseThrow(() -> new EntityNotFoundException("Encounter not found: " + id));
        encounterRepository.delete(encounter);

        // If this was the current encounter, clear the session scope.
        HttpSession session = currentSession();
        String attribute = CURRENT_SESSION_ID + (gameId == null ? "" : ":" + gameId);
        Long currentId = session == null ? null : (Long) session.getAttribute(attribute);
        if (currentId != null && currentId.equals(id)) {
            session.removeAttribute(attribute);
        }
    }

    @Transactional
    public NPCEncounterDTO setCurrentEncounter(Long gameId, Long id) {
        HttpSession session = currentSession();
        NPCEncounter encounter = scoped(gameId, id)
                .orElseThrow(() -> new EntityNotFoundException("Encounter not found: " + id));

        if (session != null) {
            session.setAttribute(CURRENT_SESSION_ID + (gameId == null ? "" : ":" + gameId), encounter.getId());
        }
        return encounter.mapToDTO();
    }

    @Transactional
    public NPCEncounterDTO getCurrent() {
        return getCurrentEncounter(null);
    }

    /**
     * Scoped HP write: the entry must belong to an encounter owned by the given
     * campaign (or a legacy null-owned one when gameId is null). A scoped request
     * never mutates a foreign or legacy row.
     */
    @Transactional
    public NPCEncounterEntryDTO updateEntryHP(Long gameId, Long entryId, CombatantHPDTO hpUpdate) {
        NPCEncounterEntry entry = entryRepository.findById(entryId)
                .orElseThrow(() -> new EntityNotFoundException("Encounter entry not found"));
        if (gameId == null) {
            if (entry.getEncounter() != null && entry.getEncounter().getGame() != null) {
                throw new EntityNotFoundException("Encounter entry not found");
            }
        } else if (entry.getEncounter() == null || entry.getEncounter().getGame() == null
                || !gameId.equals(entry.getEncounter().getGame().getId())) {
            throw new EntityNotFoundException("Encounter entry not found");
        }

        CombatantHP hp = entry.getCombatantHP();
        if (hp == null) {
            hp = CombatantHP.builder()
                    .entry(entry)
                    .name(entry.getNpc().getName())
                    .maxHP(Integer.parseInt(entry.getNpc().getDefense().getHp()))
                    .currentHP(Integer.parseInt(entry.getNpc().getDefense().getHp()))
                    .temporaryHP(0)
                    .entityId(entry.getNpc().getId())
                    .isPlayer(false)
                    .notes("")
                    .build();
        }

        int priorHP = hp.getCurrentHP();

        // Update HP values
        hp.setCurrentHP(hpUpdate.getCurrentHP());
        hp.setTemporaryHP(hpUpdate.getTemporaryHP());
        hp.setNotes(hpUpdate.getNotes());
        hp.setMaxHP(hpUpdate.getMaxHP());
        entry.setCombatantHP(hp);

        NPCEncounterEntry savedEntry = entryRepository.save(entry);
        notifyIfSlain(savedEntry, priorHP, hpUpdate.getCurrentHP());
        return savedEntry.mapToDTO();
    }

    /**
     * Lets the shared rules classify an entry's before/after HP and records the
     * outcome on the per-entry tracker.
     *
     * <p>Legacy null-owned encounters keep the old global-bestuary notification
     * path (one shared world). A campaign-owned encounter never mutates the
     * global bestiary: its entries are campaign instances, so the death is
     * recorded per entry (a [defeated] notes marker) and no global world event
     * fires. The world cascade cannot yet represent campaign-scoped NPC death —
     * per-entry state keeps the encounter UI correct until the world model grows
     * campaign-scoped NPC instances.</p>
     *
     * <p>Never throws: encounter HP bookkeeping must survive a failed notification.</p>
     */
    private void notifyIfSlain(NPCEncounterEntry entry, int priorHP, int newHP) {
        if (entry == null) {
            return;
        }
        NPC npc = entry.getNpc();
        if (npc == null || npc.getId() <= 0) {
            return;
        }
        try {
            CombatantHP hp = entry.getCombatantHP();
            int maxHP = hp != null ? hp.getMaxHP() : 0;
            Long gameId = entry.getEncounter() != null && entry.getEncounter().getGame() != null
                    ? entry.getEncounter().getGame().getId() : null;
            if (gameId != null) {
                // Campaign-scoped instance: record on the entry, never the global NPC.
                if (hp != null && priorHP > 0 && newHP <= 0 && !isEntryMarkedDead(hp)) {
                    String notes = hp.getNotes() == null ? "" : hp.getNotes();
                    hp.setNotes((notes + " [defeated]").trim());
                    entryRepository.save(entry);
                }
                return;
            }
            // Legacy global encounter: unchanged fan-out to the shared world.
            combatOutcomeService.onHpUpdated(npc.getId(), priorHP, newHP, maxHP, null);
        } catch (RuntimeException e) {
            logger.warn("Encounter death dispatch failed for NPC {}: {}",
                    npc != null ? npc.getId() : null, e.getMessage());
        }
    }

    private static boolean isEntryMarkedDead(CombatantHP hp) {
        return hp.getNotes() != null && hp.getNotes().contains("[defeated]");
    }

    /** Non-disclosing scope check: a foreign entry is indistinguishable from a missing one. */
    private static void requireEntryScope(Long gameId, NPCEncounterEntry entry) {
        Long owner = entry.getEncounter() != null && entry.getEncounter().getGame() != null
                ? entry.getEncounter().getGame().getId() : null;
        if (gameId == null ? owner != null : !gameId.equals(owner)) {
            throw new EntityNotFoundException("Encounter entry not found");
        }
    }

    @Transactional
    public NPCEncounterEntryDTO initializeEntryHP(Long gameId, Long entryId) {
        NPCEncounterEntry entry = entryRepository.findById(entryId)
                .orElseThrow(() -> new EntityNotFoundException("Encounter entry not found"));
        requireEntryScope(gameId, entry);

        if (entry.getCombatantHP() == null) {
            CombatantHP hp = CombatantHP.builder()
                    .entry(entry)
                    .name(entry.getNpc().getName())
                    .maxHP(Integer.parseInt(entry.getNpc().getDefense().getHp()))
                    .currentHP(Integer.parseInt(entry.getNpc().getDefense().getHp()))
                    .temporaryHP(0)
                    .entityId(entry.getNpc().getId())
                    .isPlayer(false)
                    .notes("")
                    .build();
            entry.setCombatantHP(hp);
            entry = entryRepository.save(entry);
        }

        return entry.mapToDTO();
    }

    @Transactional
    public List<NPCEncounterEntryDTO> initializeEncounterHP(Long gameId, Long encounterId) {
        NPCEncounter encounter = scoped(gameId, encounterId)
                .orElseThrow(() -> new EntityNotFoundException("Encounter not found"));

        List<NPCEncounterEntry> updatedEntries = encounter.getEntries().stream()
                .map(entry -> {
                    if (entry.getCombatantHP() == null) {
                        CombatantHP hp = CombatantHP.builder()
                                .entry(entry)
                                .name(entry.getNpc().getName())
                                .maxHP(Integer.parseInt(entry.getNpc().getDefense().getHp()))
                                .currentHP(Integer.parseInt(entry.getNpc().getDefense().getHp()))
                                .temporaryHP(0)
                                .entityId(entry.getNpc().getId())
                                .isPlayer(false)
                                .notes("")
                                .build();
                        entry.setCombatantHP(hp);
                        return entryRepository.save(entry);
                    }
                    return entry;
                })
                .collect(Collectors.toList());

        return updatedEntries.stream()
                .map(NPCEncounterEntry::mapToDTO)
                .collect(Collectors.toList());
    }

    private NPC resolveNpc(NPCDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("NPC required");
        }
        // A template reference supplies identity, not a writable copy of its state.
        return dto.getId() > 0
                ? npcRepository.findById(dto.getId())
                    .orElseThrow(() -> new EntityNotFoundException("NPC not found"))
                : npcRepository.save(dto.mapToEntity(false));
    }

    @Transactional
    public NPCEncounterDTO addNPCToEncounter(Long gameId, Long encounterId, NPCDTO npcDTO) {
        logger.info("Starting addNPCToEncounter with encounterId: {} (game={}) and NPC: {}",
                encounterId, gameId, npcDTO.getName());

        // Use a pessimistic write lock when fetching the encounter to prevent concurrent modifications
        NPCEncounter encounter = scoped(gameId, encounterId)
                .orElseThrow(() -> new EntityNotFoundException("Encounter not found: " + encounterId));

        logger.info("Current entries before modification: {}", encounter.getEntries().size());

        NPC npc = resolveNpc(npcDTO);

        // Create the new entry
        NPCEncounterEntry newEntry = new NPCEncounterEntry();
        CombatantHP newTracker = new CombatantHP();

        // Set up HP tracker
        newTracker.setEntry(newEntry);
        newTracker.setName(npc.getName());
        newTracker.setMaxHP(npc.getDefense() == null || npc.getDefense().getHp() == null ? 0 :
                Integer.parseInt(npc.getDefense().getHp()));
        newTracker.setCurrentHP(npc.getDefense() == null || npc.getDefense().getHp() == null ? 0 :
                Integer.parseInt(npc.getDefense().getHp()));
        newTracker.setEntityId(npc.getId());
        newTracker.setPlayer(false);

        // Set up entry
        newEntry.setEncounter(encounter);
        newEntry.setNpc(npc);
        newEntry.setCombatantHP(newTracker);

        // Save the new entry first
        NPCEncounterEntry savedEntry = entryRepository.save(newEntry);
        logger.info("Saved new entry with ID: {}", savedEntry.getId());

        // Add the saved entry to the encounter
        encounter.getEntries().add(savedEntry);

        // Save and flush the encounter
        NPCEncounter saved = encounterRepository.saveAndFlush(encounter);
        logger.info("Saved encounter. Final entry count: {}", saved.getEntries().size());

        NPCEncounterDTO result = saved.mapToDTO();
        logger.info("Mapped to DTO, returning with {} entries", result.getEntries().size());
        return result;
    }


}

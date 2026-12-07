package ai.elthoria.services.combat;

import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.PreparedSpell;
import ai.elthoria.models.Spell;
import ai.elthoria.models.Buff;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.models.dto.HitPointsDTO;
import ai.elthoria.models.initiative.InitiativeEntry;
import ai.elthoria.models.initiative.InitiativeTracker;
import ai.elthoria.models.npc.NPCEncounterEntry;
import ai.elthoria.models.combat.CombatCommandReceipt;
import ai.elthoria.repositories.*;
import ai.elthoria.rules.ActionEconomyTracker;
import ai.elthoria.rules.ActionType;
import ai.elthoria.rules.CombatResolutionService;
import ai.elthoria.rules.CombatResolutionService.AttackRollResult;
import ai.elthoria.rules.NpcMeleeProfile;
import ai.elthoria.rules.NpcMeleeRoutine;
import ai.elthoria.services.CharacterService;
import ai.elthoria.services.CombatSheetCacheInvalidation;
import ai.elthoria.services.NPCEncounterService;
import ai.elthoria.services.PreparedSpellService;
import ai.elthoria.services.InitiativeTrackerService;
import ai.elthoria.services.combat.CombatCommands.*;
import ai.elthoria.services.board.TacticalBoardService;
import ai.elthoria.services.board.TacticalBoardException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.CacheManager;
import org.springframework.transaction.annotation.Transactional;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.LockModeType;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/** Atomic trusted-GM commands over the existing initiative aggregate, not a second combat snapshot. */
@Service
public class CombatCommandService {
    private static final long MAX_ID = 9_007_199_254_740_991L;
    private static final List<ActionType> COSTS = List.of(ActionType.STANDARD, ActionType.MOVE, ActionType.FULL_ROUND, ActionType.SWIFT);
    private final InitiativeTrackerRepository trackers;
    private final GameRepository games;
    private final CharacterRepository characters;
    private final NPCEncounterEntryRepository npcs;
    private final PreparedSpellRepository prepared;
    private final CharacterBuffRepository buffs;
    private final CombatCommandReceiptRepository receipts;
    private final InitiativeTrackerService initiative;
    private final CharacterService characterService;
    private final NPCEncounterService encounterService;
    private final PreparedSpellService spellService;
    private final ObjectMapper json;
    private final NpcMeleeAuthority melee;
    private final CombatResolutionService combatRules;
    private final NpcMovementAuthority movementAuthority;
    private final PcMovementAuthority pcMovementAuthority;
    private final TacticalBoardService boards;
    @PersistenceContext private EntityManager entityManager;
    @Autowired(required = false) @Qualifier("combatSheetCacheManager")
    private CacheManager combatSheetCacheManager;

    public CombatCommandService(InitiativeTrackerRepository trackers, GameRepository games, CharacterRepository characters,
            NPCEncounterEntryRepository npcs, PreparedSpellRepository prepared, CharacterBuffRepository buffs, CombatCommandReceiptRepository receipts,
            InitiativeTrackerService initiative, CharacterService characterService, NPCEncounterService encounterService,
            PreparedSpellService spellService, ObjectMapper json, NpcMeleeAuthority melee, CombatResolutionService combatRules,
            NpcMovementAuthority movementAuthority, TacticalBoardService boards, PcMovementAuthority pcMovementAuthority) {
        this.trackers = trackers; this.games = games; this.characters = characters; this.npcs = npcs;
        this.prepared = prepared; this.buffs = buffs; this.receipts = receipts; this.initiative = initiative;
        this.characterService = characterService; this.encounterService = encounterService; this.spellService = spellService;
        this.json = json.copy();
        this.melee = melee; this.combatRules = combatRules;
        this.movementAuthority = movementAuthority; this.boards = boards; this.pcMovementAuthority = pcMovementAuthority;
    }

    @Transactional
    public State get(long trackerId, Long campaignId) {
        return state(lockedTracker(trackerId, campaignId));
    }

    @Transactional
    public Result execute(long trackerId, Command command) {
        validate(command);
        InitiativeTracker tracker = lockedTracker(trackerId, command.campaignId());
        String requestHash = digest(encode(command));
        var retained = receipts.findByTrackerIdAndCommandKey(trackerId, command.commandId());
        if (retained.isPresent()) {
            if (!retained.get().getRequestHash().equals(requestHash)) throw conflict("command_id_reused", "Command ID already belongs to a different request");
            try { return json.readValue(retained.get().getResultJson(), Result.class); }
            catch (Exception error) { throw new IllegalStateException("Invalid committed combat receipt", error); }
        }
        if (!tracker.isActive()) throw conflict("combat_inactive", "Combat is no longer active");
        State before = state(tracker);
        if (!before.revision().equals(command.expectedRevision())) throw conflict("stale_revision", "Combat state changed; refresh before issuing a new command");
        if (!Objects.equals(before.activeEntryId(), command.actorEntryId())) throw conflict("not_current_actor", "Command actor is not the active initiative entry");
        InitiativeEntry actor = findEntry(tracker, command.actorEntryId());
        String turnKey = turnKey(tracker, actor);
        ActionType cost = "end_turn".equals(command.type()) ? null
                : "adjudicate_npc_full_attack".equals(command.type()) ? ActionType.FULL_ROUND
                : isGroundMove(command.type()) ? ActionType.MOVE : cost(command.actionType());
        if (cost != null && !budget(tracker.getId(), turnKey).canUse(cost)) throw conflict("action_unavailable", "Action budget is already spent for this actor turn");
        Set<Long> affectedCharacters = new HashSet<>();
        Map<String, Object> effect = new LinkedHashMap<>();
        effect.put("type", command.type()); effect.put("actorEntryId", actor.getId());
        switch (command.type()) {
            case "end_turn" -> initiative.nextTurn(trackerId, command.campaignId());
            case "spend_action" -> effect.put("actionType", cost.name());
            case "adjudicate_npc_move", "adjudicate_pc_move" -> {
                Actor source = before.actors().stream().filter(a -> a.entryId() == actor.getId()).findFirst().orElseThrow();
                if (source.currentHp() == null || source.currentHp() <= 0) throw invalid("Ground movement requires a conscious verified combatant");
                Long characterId = null, instanceId = null;
                int allowance;
                if ("adjudicate_pc_move".equals(command.type())) {
                    if (!actor.isPlayer() || source.characterId() == null) throw invalid("PC movement requires a verified campaign character");
                    if (source.ordinaryGroundAllowanceFeet() == null)
                        throw invalid("PC movement requires supported recorded Small/Medium speed, plain Strength, ordinary armor/load and no unresolved movement exceptions");
                    characterId = source.characterId(); allowance = source.ordinaryGroundAllowanceFeet();
                } else {
                    if (actor.isPlayer() || actor.getEncounterEntryId() == null) throw invalid("NPC movement requires a verified encounter instance");
                    NPCEncounterEntry instance = npcs.findOneByIdAndEncounterGameId(actor.getEncounterEntryId(), command.campaignId())
                            .orElseThrow(CombatCommandService::missing);
                    instanceId = instance.getId();
                    try { allowance = movementAuthority.allowance(instance.getNpc()); }
                    catch (IllegalArgumentException error) { throw invalid(error.getMessage()); }
                }
                Movement movement = command.movement();
                try {
                    effect.put("movement", boards.moveForCombat(movement.savedGridId(), command.campaignId(),
                            movement.boardRevision(), movement.subjectId(), characterId, instanceId, movement.path(),
                            allowance, priorDiagonalParity(tracker.getId(), turnKey)));
                } catch (TacticalBoardException error) { throw new Failure(error.status(), error.code(), error.getMessage()); }
                effect.put("adjudication", "Ordinary single-cell ground move using the revision-bound recorded allowance; GM authorizes posture, opportunities and special situational legality");
            }
            case "adjudicate_damage", "adjudicate_healing", "adjudicate_npc_melee", "adjudicate_npc_full_attack" -> {
                InitiativeEntry target = findEntry(tracker, command.targetEntryId());
                Actor snapshot = before.actors().stream().filter(a -> a.entryId() == target.getId()).findFirst().orElseThrow();
                if (snapshot.currentHp() == null) throw invalid("Target has no authoritative HP source; custom/template-only actors cannot receive effects");
                int current = snapshot.currentHp();
                int temporary = snapshot.temporaryHp() == null ? 0 : snapshot.temporaryHp();
                int amount;
                if ("adjudicate_npc_full_attack".equals(command.type())) {
                    List<RoutineStrike> rolls = resolveRoutine(command, actor, snapshot, before);
                    effect.put("attacks", rolls);
                    amount = rolls.stream().mapToInt(strike -> strike.roll().getDamage()).sum();
                    effect.put("damage", amount);
                    effect.put("adjudication", "Complete persisted ordinary NPC routine against one normal-AC target; GM authorizes reach, targeting, concealment and other situational legality");
                    if (amount == 0) {
                        effect.put("targetEntryId", target.getId());
                        effect.put("beforeHp", current); effect.put("afterHp", current); effect.put("temporaryHp", temporary);
                        break; // All misses still consume the full-round action, with no HP write.
                    }
                } else if ("adjudicate_npc_melee".equals(command.type())) {
                    var roll = resolveMelee(command, actor, snapshot, before);
                    effect.put("attack", roll);
                    effect.put("meleeAttackIndex", command.meleeAttackIndex());
                    effect.put("adjudication", "Single persisted NPC strike against normal AC; GM authorizes reach, targeting, concealment and other situational legality");
                    amount = roll.getDamage();
                    if (!roll.isHit()) {
                        effect.put("targetEntryId", target.getId());
                        effect.put("beforeHp", current); effect.put("afterHp", current); effect.put("temporaryHp", temporary);
                        break; // A miss spends the standard action but never invokes an HP writer.
                    }
                } else amount = command.amount();
                int next;
                if (!"adjudicate_healing".equals(command.type())) {
                    int absorbed = Math.min(temporary, amount);
                    temporary -= absorbed;
                    next = Math.subtractExact(current, amount - absorbed);
                } else {
                    if (snapshot.maxHp() == null || snapshot.maxHp() < 1) throw invalid("Healing requires an explicitly recorded maximum HP");
                    // Healing cannot damage a target already above its recorded ceiling.
                    next = Math.max(current, Math.min(snapshot.maxHp(), Math.addExact(current, amount)));
                }
                if (snapshot.characterId() != null) {
                    characterService.updateHitPoints(snapshot.characterId(), HitPointsDTO.builder().currentHp(next).build());
                    affectedCharacters.add(snapshot.characterId());
                } else {
                    NPCEncounterEntry source = npcs.findOneByIdAndEncounterGameId(snapshot.encounterEntryId(), command.campaignId())
                            .orElseThrow(CombatCommandService::missing);
                    var hp = source.getCombatantHP().mapToDTO();
                    hp.setNotes(source.getCombatantHP().getNotes());
                    hp.setCurrentHP(next); hp.setTemporaryHP(temporary);
                    encounterService.updateEntryHP(command.campaignId(), source.getId(), hp);
                }
                effect.putIfAbsent("adjudication", "GM supplied amount; no attack, resistance, spell or targeting rules inferred");
                effect.put("targetEntryId", target.getId()); effect.put("beforeHp", current);
                effect.put("afterHp", next); effect.put("temporaryHp", temporary);
            }
            case "expend_prepared_spell" -> {
                Actor source = before.actors().stream().filter(a -> a.entryId() == actor.getId()).findFirst().orElseThrow();
                if (source.characterId() == null) throw invalid("Prepared spell expenditure requires a verified campaign character");
                PreparedSpell spell = prepared.findOneById(command.preparedSpellId()).orElseThrow(CombatCommandService::missing);
                if (spell.getCharacter() == null || spell.getCharacter().getId() != source.characterId()
                        || !spell.isPrepared() || spell.getCopies() < 1 || spell.getUsedCopies() < 0
                        || spell.getUsedCopies() >= spell.getCopies() || spell.getSpell() == null) throw invalid("Prepared resource is unavailable for this actor");
                spellService.useSpell(spell.getId());
                affectedCharacters.add(source.characterId());
                effect.put("preparedSpellId", spell.getId()); effect.put("usedCopies", spell.getUsedCopies());
                effect.put("adjudication", "Prepared-copy expenditure and existing triggered buff only; not automatic spell resolution");
            }
            default -> throw invalid("Unsupported combat command");
        }
        entityManager.flush();
        CombatCommandReceipt receipt = CombatCommandReceipt.builder().tracker(tracker).commandKey(command.commandId())
                .requestHash(requestHash).turnKey(turnKey).actionType(cost == null ? null : cost.name()).resultJson("{}").build();
        receipts.saveAndFlush(receipt);
        Result result = new Result("elthoria.combat-result.v1", command.commandId(), before.revision(), effect, state(tracker));
        receipt.setResultJson(encode(result));
        receipts.saveAndFlush(receipt);
        CombatSheetCacheInvalidation.afterCommit(combatSheetCacheManager, affectedCharacters);
        // Canonicalize generic effect-map numbers identically for the first response and replay.
        try { return json.readValue(receipt.getResultJson(), Result.class); }
        catch (Exception error) { throw new IllegalStateException("Cannot decode committed response shape", error); }
    }

    private record MeleeContext(NPC source, int armorClass) {}
    private record RoutineStrike(String name, NpcMeleeProfile profile, AttackRollResult roll) {}

    private MeleeContext authorizeMelee(Command command, InitiativeEntry actor, Actor target, State before) {
        Actor source = before.actors().stream().filter(a -> a.entryId() == actor.getId()).findFirst().orElseThrow();
        if (actor.isPlayer() || actor.getEncounterEntryId() == null || source.currentHp() == null || source.currentHp() <= 0)
            throw invalid("An active conscious encounter NPC instance is required for melee");
        if (actor.getId() == target.entryId() || Objects.equals(actor.getEncounterEntryId(), target.encounterEntryId()))
            throw invalid("A melee strike must select a different combatant instance, not another turn row for itself");
        NPCEncounterEntry npc = npcs.findOneByIdAndEncounterGameId(actor.getEncounterEntryId(), command.campaignId()).orElseThrow(CombatCommandService::missing);
        // Resolve against exactly the defense snapshot that passed the expected-revision check.
        NpcMeleeAuthority.TargetDefense defense = target.meleeDefense();
        if (defense == null || !defense.ordinary() || defense.armorClass() == null)
            throw invalid("Target requires special defense adjudication or has no bounded normal AC");
        return new MeleeContext(npc.getNpc(), defense.armorClass());
    }

    private AttackRollResult resolveMelee(Command command, InitiativeEntry actor, Actor target, State before) {
        MeleeContext context = authorizeMelee(command, actor, target, before);
        NpcMeleeProfile profile;
        try { profile = melee.select(context.source(), command.meleeAttackIndex()); }
        catch (IllegalArgumentException error) { throw invalid(error.getMessage()); }
        requireDamageRange(target, List.of(profile));
        return roll(profile, context.armorClass());
    }

    private List<RoutineStrike> resolveRoutine(Command command, InitiativeEntry actor, Actor target, State before) {
        MeleeContext context = authorizeMelee(command, actor, target, before);
        // Parse and validate the ENTIRE persisted routine before the first random roll.
        var routine = parseRoutine(context.source());
        requireDamageRange(target, routine.strikes().stream().map(strike -> strike.profile()).toList());
        List<RoutineStrike> results = new ArrayList<>();
        for (var strike : routine.strikes()) {
            results.add(new RoutineStrike(strike.name(), strike.profile(), roll(strike.profile(), context.armorClass())));
        }
        return List.copyOf(results);
    }

    private NpcMeleeRoutine parseRoutine(NPC source) {
        try { return melee.routine(source); }
        catch (IllegalArgumentException error) { throw invalid(error.getMessage()); }
    }

    private AttackRollResult roll(NpcMeleeProfile profile, int armorClass) {
        return combatRules.resolveAttack(profile.attackBonus(), armorClass, profile.criticalRange(),
                profile.criticalMultiplier(), profile.damageDice(), profile.damageSides(), profile.damageBonus());
    }

    private static void requireDamageRange(Actor target, List<NpcMeleeProfile> profiles) {
        long maximum = profiles.stream().mapToLong(p -> ((long) p.damageDice() * p.damageSides() + p.damageBonus())
                * p.criticalMultiplier()).sum();
        long temporary = target.temporaryHp() == null ? 0 : target.temporaryHp();
        if ((long) target.currentHp() - Math.max(0, maximum - temporary) < Integer.MIN_VALUE)
            throw invalid("Recorded target HP is outside the supported attack arithmetic range");
    }

    private InitiativeTracker lockedTracker(long id, Long campaignId) {
        safe(id); safe(campaignId);
        games.findByIdForUpdate(campaignId).orElseThrow(CombatCommandService::missing);
        InitiativeTracker tracker = trackers.findOneByIdAndGameId(id, campaignId).orElseThrow(CombatCommandService::missing);
        // A lock alone does not replace stale objects preloaded by an outer transaction.
        entityManager.refresh(tracker, LockModeType.PESSIMISTIC_WRITE);
        return tracker;
    }

    private State state(InitiativeTracker tracker) {
        // Stable lock order for actor rows, independent of the current initiative ordering.
        Map<Long, Actor> resolved = new HashMap<>();
        List<Object> effectInputs = new ArrayList<>();
        tracker.getEntries().stream().sorted(Comparator.comparing((InitiativeEntry e) -> e.isPlayer() ? 0 : 1)
                .thenComparingLong(InitiativeEntry::getEntityId)
                .thenComparingLong(e -> e.getEncounterEntryId() == null ? 0 : e.getEncounterEntryId()))
                .forEach(e -> resolved.put(e.getId(), actor(tracker.getGameId(), e, effectInputs)));
        List<Actor> actors = tracker.getEntries().stream().map(e -> resolved.get(e.getId())).toList();
        InitiativeEntry active = current(tracker);
        ActionEconomyTracker actionBudget = active == null ? new ActionEconomyTracker() : budget(tracker.getId(), turnKey(tracker, active));
        List<ActionType> available = active == null ? List.of() : COSTS.stream().filter(actionBudget::canUse).toList();
        long sequence = receipts.countByTrackerId(tracker.getId());
        State basis = new State("elthoria.combat-state.v1", tracker.getId(), tracker.getGameId(), "",
                tracker.isActive(), tracker.getRoundNumber(), tracker.getCurrentTurn(), active == null ? null : active.getId(),
                sequence, available, actors);
        String revision = "combat-" + digest(encode(Arrays.asList(basis, tracker.getEffectsProcessedThroughRound(), effectInputs)));
        return new State(basis.schemaVersion(), basis.trackerId(), basis.campaignId(), revision, basis.active(),
                basis.roundNumber(), basis.currentTurn(), basis.activeEntryId(), sequence, available, actors);
    }

    private Actor actor(Long campaignId, InitiativeEntry entry, List<Object> effectInputs) {
        Integer hp = null, max = null, temporary = null;
        Long characterId = null;
        List<Resource> resources = List.of();
        NpcMeleeAuthority.TargetDefense defense = null;
        Integer ordinaryGroundAllowanceFeet = null;
        if (entry.isPlayer() && entry.getVerifiedCharacterId() != null
                && entry.getEntityId() == entry.getVerifiedCharacterId()) {
            RPGCharacter character = characters.findOneByIdAndGameId(entry.getVerifiedCharacterId(), campaignId).orElseThrow(CombatCommandService::missing);
            entityManager.refresh(character, LockModeType.PESSIMISTIC_WRITE);
            characterId = character.getId();
            if (character.getStatBlock() != null) {
                entityManager.refresh(character.getStatBlock(), LockModeType.PESSIMISTIC_WRITE);
                hp = character.getStatBlock().getHitPoints(); max = character.getStatBlock().getMaximumHitPoints(); temporary = 0;
            }
            List<PreparedSpell> slots = prepared.findAllByCharacterIdOrderByIdAsc(characterId);
            slots.forEach(p -> entityManager.refresh(p, LockModeType.PESSIMISTIC_WRITE));
            resources = slots.stream().map(p -> new Resource(p.getId(),
                    p.getSpell() == null ? null : p.getSpell().getId(), p.isPrepared(), p.getCopies(), p.getUsedCopies())).toList();
            List<Object> triggers = slots.stream().map(PreparedSpell::getSpell).filter(Objects::nonNull)
                    .distinct().sorted(Comparator.comparingLong(Spell::getId)).map(this::triggerInputs).toList();
            List<Object> effects = buffs.findAllForCombatRevision(characterId).stream().map(effect -> {
                entityManager.refresh(effect, LockModeType.PESSIMISTIC_WRITE);
                return (Object) Arrays.asList(effect.getId(), effect.getBuff() == null ? null : effect.getBuff().getId(),
                        effect.isEnabled(), effect.getRemainingRounds());
            }).toList();
            effectInputs.add(Arrays.asList(entry.getId(), character.getStatBlock() == null ? null
                    : character.getStatBlock().getConstitution(), triggers, effects));
            defense = melee.defense(character);
            var movement = pcMovementAuthority.snapshot(character);
            ordinaryGroundAllowanceFeet = movement.allowanceFeet();
            effectInputs.add(Arrays.asList(entry.getId(), movement.revisionInputs()));
        } else if (!entry.isPlayer() && entry.getEncounterEntryId() != null) {
            NPCEncounterEntry npc = npcs.findOneByIdAndEncounterGameId(entry.getEncounterEntryId(), campaignId).orElseThrow(CombatCommandService::missing);
            entityManager.refresh(npc, LockModeType.PESSIMISTIC_WRITE);
            if (npc.getNpc() == null || npc.getNpc().getId() != entry.getEntityId()) throw invalid("Encounter instance does not match initiative provenance");
            entityManager.refresh(npc.getNpc(), LockModeType.PESSIMISTIC_WRITE);
            effectInputs.add(Arrays.asList(entry.getId(), melee.revisionInputs(npc.getNpc()), movementAuthority.revisionInputs(npc.getNpc())));
            defense = melee.defense(npc.getNpc());
            if (npc.getCombatantHP() != null) {
                entityManager.refresh(npc.getCombatantHP(), LockModeType.PESSIMISTIC_WRITE);
                effectInputs.add(Arrays.asList(entry.getId(), npc.getCombatantHP().getNotes()));
                hp = npc.getCombatantHP().getCurrentHP(); max = npc.getCombatantHP().getMaxHP();
                temporary = npc.getCombatantHP().getTemporaryHP();
                if (temporary < 0) throw invalid("Recorded temporary HP must not be negative");
            }
        }
        return new Actor(entry.getId(), entry.isPlayer(), entry.getEntityId(), entry.getEncounterEntryId(), characterId,
                entry.getName(), entry.getTurnNumber(), entry.getTotalTurns(), entry.getTotalInitiative(), hp, max, temporary, resources, defense, ordinaryGroundAllowanceFeet);
    }

    private Object triggerInputs(Spell spell) {
        entityManager.refresh(spell, LockModeType.PESSIMISTIC_WRITE);
        Buff trigger = spell.getTriggeredBuff();
        if (trigger != null) entityManager.refresh(trigger, LockModeType.PESSIMISTIC_WRITE);
        return Arrays.asList(spell.getId(), trigger == null ? null : trigger.getId(),
                trigger == null ? null : trigger.getDuration());
    }

    private int priorDiagonalParity(long trackerId, String turnKey) {
        int parity = 0;
        for (CombatCommandReceipt receipt : receipts.findByTrackerIdAndTurnKeyOrderByIdAsc(trackerId, turnKey)) {
            try {
                var movement = json.readTree(receipt.getResultJson()).path("effect").path("movement");
                if (!movement.isMissingNode()) {
                    var steps = movement.path("diagonalSteps");
                    if (!steps.isIntegralNumber() || !steps.canConvertToInt() || steps.intValue() < 0 || steps.intValue() > 200)
                        throw new IllegalStateException("Invalid committed movement parity");
                    parity ^= steps.intValue() & 1;
                }
            } catch (IllegalStateException error) { throw error; }
            catch (Exception error) { throw new IllegalStateException("Cannot read committed movement ledger", error); }
        }
        return parity;
    }

    private ActionEconomyTracker budget(long trackerId, String turnKey) {
        ActionEconomyTracker budget = new ActionEconomyTracker();
        for (CombatCommandReceipt receipt : receipts.findByTrackerIdAndTurnKeyOrderByIdAsc(trackerId, turnKey)) {
            if (receipt.getActionType() != null && !budget.useAction(cost(receipt.getActionType()))) {
                throw new IllegalStateException("Invalid committed action budget ledger");
            }
        }
        return budget;
    }

    private static String turnKey(InitiativeTracker tracker, InitiativeEntry actor) {
        boolean verifiedPc = actor.isPlayer() && actor.getVerifiedCharacterId() != null
                && actor.getEntityId() == actor.getVerifiedCharacterId();
        return tracker.getRoundNumber() + ":" + (verifiedPc ? "pc:" + actor.getEntityId()
                : !actor.isPlayer() && actor.getEncounterEntryId() != null ? "instance:" + actor.getEncounterEntryId() : "custom:" + actor.getId())
                + ":slot:" + actor.getTurnNumber();
    }
    private static InitiativeEntry current(InitiativeTracker tracker) {
        int index = tracker.getCurrentTurn();
        return index < 0 || index >= tracker.getEntries().size() ? null : tracker.getEntries().get(index);
    }
    private static InitiativeEntry findEntry(InitiativeTracker tracker, Long id) {
        return tracker.getEntries().stream().filter(e -> Objects.equals(id, e.getId())).findFirst()
                .orElseThrow(() -> invalid("Entry is not a combatant in this tracker"));
    }
    private static ActionType cost(String value) {
        try {
            ActionType type = ActionType.valueOf(value == null ? "STANDARD" : value);
            if (!COSTS.contains(type)) throw invalid("Only standard, move, full-round and swift actions are supported");
            return type;
        } catch (IllegalArgumentException error) { throw invalid("Unsupported action cost"); }
    }
    private static boolean isGroundMove(String type) {
        return "adjudicate_npc_move".equals(type) || "adjudicate_pc_move".equals(type);
    }
    private static void validate(Command c) {
        if (c == null || !CombatCommands.SCHEMA.equals(c.schemaVersion())) throw invalid("Unsupported command schema");
        safe(c.campaignId()); safe(c.actorEntryId());
        if (c.commandId() == null || !c.commandId().matches("[A-Za-z0-9][A-Za-z0-9._:-]{0,127}")
                || c.expectedRevision() == null || c.expectedRevision().isBlank() || c.expectedRevision().length() > 200) throw invalid("Command ID and expected revision required");
        boolean hp = "adjudicate_damage".equals(c.type()) || "adjudicate_healing".equals(c.type());
        boolean spell = "expend_prepared_spell".equals(c.type());
        boolean melee = "adjudicate_npc_melee".equals(c.type());
        boolean fullAttack = "adjudicate_npc_full_attack".equals(c.type());
        boolean move = isGroundMove(c.type());
        if (!hp && !spell && !melee && !fullAttack && !move && !"spend_action".equals(c.type()) && !"end_turn".equals(c.type())) throw invalid("Unsupported combat command");
        if (move) {
            Movement movement = c.movement();
            if (movement == null || movement.boardRevision() == null || movement.boardRevision().isBlank()
                    || movement.boardRevision().length() > 200 || movement.subjectId() == null || movement.subjectId().isBlank()
                    || movement.subjectId().length() > 256 || movement.path() == null || movement.path().size() < 2
                    || movement.path().size() > 201 || (c.actionType() != null && !"MOVE".equals(c.actionType())))
                throw invalid("Ground movement requires an explicit board revision, bound subject, bounded path and MOVE action");
            safe(movement.savedGridId());
        } else if (c.movement() != null) throw invalid("Movement payload is only valid for ordinary ground movement");
        if (hp) { safe(c.targetEntryId()); if (c.amount() == null || c.amount() < 1 || c.amount() > 1_000_000) throw invalid("Positive bounded adjudicated amount required"); }
        else if (melee) {
            safe(c.targetEntryId());
            if (c.amount() != null || c.meleeAttackIndex() == null || c.meleeAttackIndex() < 0 || c.meleeAttackIndex() > 63
                    || (c.actionType() != null && !"STANDARD".equals(c.actionType())))
                throw invalid("NPC melee requires one recorded attack index and a STANDARD action, without supplied damage");
        } else if (fullAttack) {
            safe(c.targetEntryId());
            if (c.amount() != null || (c.actionType() != null && !"FULL_ROUND".equals(c.actionType())))
                throw invalid("A complete NPC routine requires a FULL_ROUND action without supplied damage");
        } else if (c.targetEntryId() != null || c.amount() != null) throw invalid("Target/amount is only valid for adjudicated HP commands");
        if (!melee && c.meleeAttackIndex() != null) throw invalid("Melee profile selector is only valid for NPC melee");
        if (spell) safe(c.preparedSpellId());
        else if (c.preparedSpellId() != null) throw invalid("Prepared spell selector is only valid for expenditure");
        if ("end_turn".equals(c.type()) && c.actionType() != null) throw invalid("End turn cannot spend an action");
        if (!"end_turn".equals(c.type())) cost(c.actionType());
    }
    private String encode(Object value) {
        try {
            String text = json.writeValueAsString(value);
            if (text.length() > 1_000_000) throw invalid("Combat result exceeds the bounded snapshot limit");
            return text;
        } catch (Failure error) { throw error; }
        catch (Exception error) { throw new IllegalStateException("Cannot encode combat state", error); }
    }
    private static String digest(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException error) { throw new IllegalStateException(error); }
    }
    private static void safe(Long id) { if (id == null || id < 1 || id > MAX_ID) throw invalid("Positive safe-integer identity required"); }
    private static Failure invalid(String message) { return new Failure(400, "invalid_combat_command", message); }
    private static Failure conflict(String code, String message) { return new Failure(409, code, message); }
    private static Failure missing() { return new Failure(404, "combat_not_found", "Combat or actor not found for campaign"); }
}

package ai.elthoria.services;

import ai.elthoria.models.CombatSessionEntity;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.AbilityType;
import ai.elthoria.util.BonusCalculator;
import ai.elthoria.util.BonusQuery;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.repositories.NPCRepository;
import ai.elthoria.rules.DeathDyingService;
import ai.elthoria.worldsim.event.NpcWorldStatusChangedEvent;
import ai.elthoria.worldsim.event.PartyMemberStatusChangedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reacts to HP changes in combat and triggers the world-state / journal cascade.
 *
 * <p>Cascade: {@code onHpUpdated} → {@link WorldStateService#updateNPCWorldStatus} →
 * {@link org.springframework.context.ApplicationEventPublisher} fires
 * {@link NpcWorldStatusChangedEvent} →
 * {@link ai.elthoria.worldsim.event.WorldSimIngestionListener} (no-op when no sim is RUNNING) +
 * {@link JournalAutomationService} (creates a {@code [Fact]} journal entry).</p>
 *
 * <p>Idempotency: if the NPC's {@code worldStatus} is already {@code "dead"} when
 * {@code onHpUpdated} is called, the method is a no-op — no additional events are fired
 * and no additional journal entries are created.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CombatOutcomeService {

    private final NPCRepository npcRepository;
    private final WorldStateService worldStateService;
    private final ApplicationEventPublisher eventPublisher;
    private final CharacterRepository characterRepository;
    private final DeathDyingService deathDyingService;

    /**
     * Called after a tracked combatant's HP is written. Linked characters are resolved
     * inside the session's game, never by their editable combat display name.
     *
     * <p>CombatSessionEntity has no NPC identity or Constitution field. A bestiary name
     * is not a campaign-scoped identity, so unlinked combatants cannot certify a world
     * NPC's death. NPC encounters use the explicit-ID onHpUpdated path instead.
     *
     * @param entity   the combatant as saved, with its post-update HP
     * @param priorHp  HP before this update; null when the combatant had none recorded
     */
    @Transactional
    public void onCombatEntityHpChanged(CombatSessionEntity entity, Integer priorHp) {
        if (entity == null || entity.getCurrentHp() == null) {
            return;
        }
        if (entity.getCharacterId() != null && entity.getCombatSession() != null
                && entity.getCombatSession().getGame() != null) {
            onCharacterHpChanged(entity.getCharacterId(), entity.getName(), priorHp,
                    entity.getCurrentHp(), entity.getCombatSession().getGame().getId());
        }
    }

    /**
     * Called after a player character's hit points are written — from the sheet, the REST
     * endpoint, or the GM's own tool call. Compatibility entry point for callers with
     * only an ID: obtain Constitution from the character in the specified game.
     *
     * <p>A missing campaign or character does not authorize a name-based match or a
     * broadcast to unrelated games. The stored character name is authoritative.
     *
     * @param priorHp HP before this write; null when none was recorded
     * @param newHp   HP after this write
     * @param gameId  required campaign context
     */
    @Transactional
    public void onCharacterHpChanged(Long characterId, String name,
                                     Integer priorHp, Integer newHp, Long gameId) {
        if (characterId == null || gameId == null || newHp == null) {
            return;
        }
        try {
            characterRepository.findByIdAndGameId(characterId, gameId)
                    .filter(character -> character.getGame() != null
                            && gameId.equals(character.getGame().getId()))
                    .ifPresent(character -> onCharacterHpChanged(character, priorHp, newHp));
        } catch (RuntimeException e) {
            log.warn("Character death dispatch failed for character {}: {}", characterId, e.getMessage());
        }
    }

    /**
     * Prefer the just-saved character when available, so HP writers supply the actual
     * Constitution and campaign without an extra lookup. Only an observed transition
     * into rules DEAD is announced. Missing prior HP, absent/nonpositive Constitution,
     * or a missing campaign leaves the outcome unconfirmed, not dead.
     */
    @Transactional
    public void onCharacterHpChanged(RPGCharacter character, Integer priorHp, Integer newHp) {
        if (character == null || character.getId() <= 0 || character.getGame() == null
                || character.getGame().getId() == null || character.getStatBlock() == null) {
            return;
        }
        try {
            // Use the same effective score as the character/combat sheet, including active modifiers.
            if (character.getConstitution() <= 0) return; // No recorded base score is not evidence of death.
            double effectiveConstitution = new BonusCalculator(character).calculateBonus(BonusQuery.builder()
                    .abilityType(AbilityType.CONSTITUTION).build()).calculateTotalBonus();
            if (!Double.isFinite(effectiveConstitution) || effectiveConstitution > Integer.MAX_VALUE
                    || !enteredDeath(priorHp, newHp, (int) effectiveConstitution)) {
                return;
            }
            String name = character.getName();
            String who = name != null && !name.isBlank() ? name : "A party member";
            eventPublisher.publishEvent(new PartyMemberStatusChangedEvent(
                    character.getId(), name, "dead", character.getGame().getId(), who + " has fallen."));
            log.info("Character {} (id {}) died at {} HP; world notified", name, character.getId(), newHp);
        } catch (RuntimeException e) {
            log.warn("Character death dispatch failed for character {}: {}", character.getId(), e.getMessage());
        }
    }

    private boolean enteredDeath(Integer priorHp, Integer newHp, int constitution) {
        return priorHp != null && newHp != null && isDead(newHp, constitution)
                && !isDead(priorHp, constitution);
    }

    private boolean isDead(int hp, int constitution) {
        // Zero is also the models' missing-score default; never invent Constitution.
        // Stability affects DYING vs STABLE, not DEAD; no stabilization state is changed here.
        return constitution > 0
                && deathDyingService.getHPState(hp, constitution, false) == DeathDyingService.HPState.DEAD;
    }

    /**
     * Compatibility API without prior HP. Persisted worldStatus provides its idempotency
     * guard; only a rules-DEAD result can change that status. New HP writers should use
     * the overload carrying prior HP to require an observed transition.
     *
     * @param npcId     the NPC whose HP changed
     * @param currentHp the NPC's current HP after the update
     * @param maxHp     the NPC's maximum HP (informational; not used for death determination)
     * @param gameId    must be null for this global NPC API; a campaign-scoped NPC
     *                  cannot be confirmed by the current global bestiary model
     */
    @Transactional
    public void onHpUpdated(Long npcId, int currentHp, int maxHp, Long gameId) {
        updateNpcOutcome(npcId, null, currentHp, gameId, false);
    }

    /** Explicit global NPC identity and before/after HP; campaign-scoped requests remain unconfirmed. */
    @Transactional
    public void onHpUpdated(Long npcId, Integer priorHp, int currentHp, int maxHp, Long gameId) {
        updateNpcOutcome(npcId, priorHp, currentHp, gameId, true);
    }

    private void updateNpcOutcome(Long npcId, Integer priorHp, int currentHp, Long gameId, boolean requireTransition) {
        // NPC and NpcWorldStatusChangedEvent have no game identity. Do not turn an
        // apparently scoped request into a global mutation/broadcast across campaigns.
        if (npcId == null || gameId != null) {
            return;
        }
        NPC npc = npcRepository.findById(npcId).orElse(null);
        if (npc == null) {
            log.warn("CombatOutcomeService.onHpUpdated: NPC {} not found — skipping", npcId);
            return;
        }

        // Idempotency guard: already dead → nothing to do
        if ("dead".equalsIgnoreCase(npc.getWorldStatus())) {
            log.debug("NPC {} is already dead — onHpUpdated is a no-op", npcId);
            return;
        }

        if (npc.getStatistics() == null) {
            return;
        }
        int constitution = npc.getStatistics().getConstitution();
        if (requireTransition ? enteredDeath(priorHp, currentHp, constitution) : isDead(currentHp, constitution)) {
            log.info("NPC {} ({}) has died (currentHp={}); updating world status", npcId, npc.getName(), currentHp);
            worldStateService.updateNPCWorldStatus(npcId, "dead");
        }
    }
}

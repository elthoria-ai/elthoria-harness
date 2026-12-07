package ai.elthoria.worldsim.event;

/**
 * Published when something happens to a player character the world should know about:
 * they fall in combat, go missing, retire. Carries the campaign RPGCharacter id so the
 * sim can match the member it seeded, and the name so it can still speak of them when
 * the id is unknown.
 *
 * @param characterId campaign RPGCharacter id; may be null for an unlinked combatant
 * @param memberName  display name, used for narration and as the fallback match
 * @param status      alive|dead|dying|missing|retired
 * @param gameId      the game whose running sims should hear about it
 * @param description one-line account of what happened, for the chronicle
 */
public record PartyMemberStatusChangedEvent(Long characterId, String memberName, String status,
                                            Long gameId, String description) {
}

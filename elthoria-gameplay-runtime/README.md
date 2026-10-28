# Shared gameplay runtime — initiative and stealth tranches

`org.example:elthoria-gameplay-runtime` owns reusable initiative commands,
per-application timed-effect policy, and the stealth/perception state machine.
It is aligned by `elthoria-bom` and consumed by the standalone game using
`elthoria.version`.

## Authority and host integration

- `InitiativeRuntime` owns creation/roster loading, rolling, ordering, setting,
  adding/removing entries, multi-turn allocation, advance, rewind and clear.
- `InitiativeStore` and `InitiativeRoster` supply persistence/ownership and actor
  data. `D20Roller` is injectable for deterministic play/tests. `ActorKey` keeps
  PC and NPC numeric IDs in distinct namespaces, and an optional encounter-entry
  ID distinguishes separate instances of one bestiary template. `entityId` stays
  the template reference; `encounterEntryId` is persisted and round-tripped in
  initiative DTOs. Ambiguous legacy IDs/names fail rather than picking an instance.
- Control code has no HTTP, Spring or JPA annotations. It reuses existing domain
  entities; the domain artifact still carries persistence/framework dependencies.
- The game's `InitiativeTrackerService` is the Spring/JPA/session adapter.
  REST and MCP writes delegate through the same runtime. Its pessimistic
  campaign/tracker locks and write transaction encompass command side effects.
- Ties use persisted entry identity after total initiative, so database reloads
  do not change an existing turn order. New tied rows follow existing rows.
  Adding/removing or changing a row's initiative preserves the active row; removing
  that active row selects its successor without fabricating a completed round.

## Encounter instance commands

The host resolves instance references against the owning campaign before adding
an actor. REST start accepts `actorTurnCounts` (a list of `{player, entityId,
encounterEntryId, turns}`), and `/api/initiative/{id}/actor-turns` updates those
counts without merging two instances of the same template. Numeric `turnCounts`
remain compatible only when unambiguous. Existing rows keep a null instance ID;
no bestiary ID is guessed into a new authority link during migration.

MCP `add_combatant`, `remove_combatant`, `roll_initiative` and `set_initiative`
accept `encounter_entry_id`; `entry_id` still targets a specific initiative row.
Turn-count rebuilding preserves the active instance and its remaining turn slot.

## Round effects

`RoundAdvanceListener` is called once on a nonempty forward round wrap, before
saving the tracker. The game listener ages enabled **PC** CharacterBuff rows
whose character belongs to the tracker campaign, with an internal persisted
`verifiedCharacterId` established by scoped roster loading or an explicitly
validated character command. A custom actor's player label is not character
identity. NPC IDs never become character IDs, and null-owned legacy browser
trackers cannot age campaign characters. Legacy rows keep this link null; restart
with a scoped roster (or explicitly add the character) to establish authority.

`CharacterBuff.remainingRounds` is per application; the shared Buff template is
never decremented. Null is permanent/legacy, zero is expired, and positive values
count down once per completed round. New applications initialize from positive
template duration; historical rows remain null, without inventing elapsed time.
Explicitly re-enabling an expired application refreshes its own clock. Generic
character DTO updates preserve authoritative counters instead of merging stale
copies. Combat-sheet projections are evicted after successful round commits,
not after a rollback.

`effectsProcessedThroughRound` is a persisted high-water mark. Rewind changes
initiative navigation, **not history**: going forward over an already processed
round does not spend duration again. Tracker and effect writes commit/rollback
together. This is not a replacement for command IDs/revision receipts; retrying
an unkeyed next-turn command can still advance another turn. The standalone game
now wraps supported combat commands with a transactional durable receipt ledger
and live-state revision. Its browser end-turn path uses that gateway; legacy
unkeyed tools remain explicit GM overrides. See the game README for the bounded
HP/resource/action slice, retry protocol and trust limitations.

## Stealth and perception

`StealthRuntime` owns AI-stealth NPC mechanics with explicit ports:
`StealthStateStore` (host persistence) and a d20 roller. All state is
persisted and campaign-scoped (`gameId + npcId`); there is no global npcId
lookup and legacy session-only state is invisible to campaign commands. The
runtime and DTO projections share `StealthRules`: invisible moving +20 /
stationary +40 modifiers, DC 20 detection floor, −1 Perception per 10 ft
distance, 50% miss chance for invisibility classes, and normal (not greater)
invisibility breaking on attack. Perception records only the successful observer;
it never changes physical visibility or removes concealment/miss chance for others.
The game validates character campaign ownership before consuming dice or state.

Manual visibility, rehide, perception and dismissal use the same scoped backend
as queued moves. A rehide starts a fresh detection episode and rolls stationary
stealth without cancelling an active invisibility effect, consuming queued moves,
or deleting execution history. REST exposes `POST /api/stealth-npc/{id}/rehide`;
MCP accepts `rehide:true` in `set_stealth_visibility`, mutually exclusive with an
explicit `visibility`. The browser consumes server-derived DC/modifier/miss-chance
values and applies only successful snapshots. Observer failures never reveal the
NPC to other characters or erase another observer's prior success.

Legacy whole-NPC `detected` snapshots cannot recover their former concealment;
they read as visible, never guessed invisibility. Existing stored roll totals are
not retroactively rerolled: start a fresh hide attempt after a rules change.
The game's `StealthNpcAiService` retains prompting/planning, with corrected rule
hints; every state mutation uses the shared runtime and transactional JPA store.

## Saved-board visual geometry

`SquarePerceptionGeometry` provides bounded, deterministic square-grid distance
and a conservative closed-cell supercover ray. Diagonal costs alternate one/two
cells; opaque endpoint and corner-touch cells block, with symmetric sorted evidence.
The game supplies canonical positions from a campaign-owned, revision-locked board,
explicit feet-per-cell, typed actor bindings and GM-declared opaque cells (`#`
walls also block). No names, template IDs or rendering pixel sizes establish actor
identity or physical scale. The shared primitive has no persistence/transport code.

This is an explicitly selected **2D point-centre visual model** only. Missing
configuration, stale revisions or unsupported layouts reject rather than assume
clear sight. Blocked rays consume no perception roll and do not mutate stealth.
The manual GM-distance path remains explicit; board mode never falls back to it.
Hex/3D/lighting/hearing/cover/large-creature footprints and authoritative skill
bonus derivation are not inferred by this geometry primitive. The game README
shows configuration and REST/MCP calls.

## Validation

```sh
mvn -pl elthoria-gameplay-runtime -am install
```

Core tests use in-memory store/roster ports and deterministic dice, without an
application context. Game tests additionally exercise real H2/JPA transactions,
fresh façade reloads, rewind/replay, effect expiry, rollback, campaign isolation
and after-commit cache eviction.

## Explicit remaining boundary

This is not the complete GM encounter engine. CombatSession snapshots and
initiative trackers remain separate models. Spell-resource recovery, ongoing
HP damage, stabilization, and NPC effect JSON are not processed by this
listener. Encounter-entry identity is now carried through initiative, but
campaign-world death/consequence projection is still separate; instance deaths
must never be inferred into global bestiary events. HP writers now
use the existing death/dying rules (with effective PC Constitution) instead
of treating every zero-HP crossing as death; missing identity/Constitution
remains unconfirmed rather than guessed. Stealth AI move generation is
prompt-only; the runtime validates and persists what hosts submit, and does
not itself schedule AI turns.

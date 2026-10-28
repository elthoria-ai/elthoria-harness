package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A campaign-side event bound for the simulation.
 *
 * <p>Two-phase by design. The <em>local</em> truth of an event (this NPC is dead, this
 * settlement burned) is applied the moment the event arrives, so the AI GM and the UI
 * see it in the same breath as the thing that caused it. The world's <em>reaction</em>
 * — rumors, pressure, grief, succession, delayed consequences — is deferred to the next
 * weekly tick, where ordering and seeded RNG make it reproducible.
 *
 * <p>{@code immediateApplied} records that phase one already ran, so the tick applies
 * only the reaction and never double-writes the local mutation.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class InboundWorldEvent {

    public enum Type {
        NPC_DEATH, NPC_STATUS_CHANGE, LOCATION_STATUS_CHANGE, FACTION_EVENT, CUSTOM_GM_EVENT,
        PARTY_MEMBER_DEATH, PARTY_MEMBER_STATUS
    }

    public enum Source {
        API, AUTO_HOOK, UI
    }

    private String id;

    @Builder.Default
    private Type type = Type.CUSTOM_GM_EVENT;

    @Builder.Default
    private Source source = Source.API;

    /** Campaign NPC id (NPC.id) for NPC events. */
    private Long npcId;

    /** New campaign world status for NPC_STATUS_CHANGE: alive|dead|missing|allied|hostile. */
    private String npcStatus;

    /** Campaign HexLocation id / region reference for location events. */
    private Long locationId;

    /** Location display name, resolved at queue time so the engine can match by name. */
    private String locationRef;

    /** New campaign world status for LOCATION_STATUS_CHANGE: intact|damaged|destroyed|discovered|hidden. */
    private String locationStatus;

    /** Sim faction id or campaign faction name for faction events. */
    private String factionRef;

    /** Optional hex coordinate "x,y". */
    private String hexCoordinate;

    /** Campaign RPGCharacter id for PARTY_MEMBER_* events. */
    private Long characterId;

    /** Party member display name, resolved at queue time so the engine can match by name. */
    private String memberName;

    /**
     * New party-member state for PARTY_MEMBER_*: alive|dead|dying|missing|retired.
     * PARTY_MEMBER_DEATH implies "dead" when this is blank.
     */
    private String memberStatus;

    private String description;

    @Builder.Default
    private double severity = 0.5;

    @Builder.Default
    private int submittedWeek = 0;

    /**
     * True once the local truth of this event has been written to the world state on
     * arrival. The next weekly tick then applies only the world's reaction to it.
     */
    @Builder.Default
    private boolean immediateApplied = false;
}

package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Mythic-GME-style table oracle woven into the deterministic world sim: a global chaos
 * factor (1..9), GM-injected rollable tables (snapshotted mythic/custom/inline entries with
 * a concept and magnitude), and the oracle events rolled this week. All rolls are driven by
 * SimRng in TableOracleSystem — table content is snapshotted at injection time so replays
 * stay deterministic even if the source table is later edited in the campaign DB.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TableOracleState {

    public static final int MIN_CHAOS = 1;
    public static final int MAX_CHAOS = 9;

    /** Mythic-style global chaos factor, 1 (calm) .. 9 (unhinged). */
    @Builder.Default
    private int chaosFactor = 5;

    /** When true the sim nudges chaos up/down each week from world upheaval. */
    @Builder.Default
    private boolean autoAdjustChaos = true;

    /** Set once chaos has been seeded from GameSettings.Oracle (or set explicitly by the GM). */
    @Builder.Default
    private boolean initialized = false;

    /** Chaos delta applied by the most recent auto-adjust pass (for the week summary). */
    @Builder.Default
    private int lastChaosDelta = 0;

    @Builder.Default
    private List<InjectedTable> tables = new ArrayList<>();

    /** Oracle events rolled during the current engine tick (cleared at the top of each week). */
    @Builder.Default
    private List<OracleEvent> currentWeekEvents = new ArrayList<>();

    /** Rolling history of oracle events, oldest first, capped by TableOracleSystem. */
    @Builder.Default
    private List<OracleEvent> eventHistory = new ArrayList<>();

    /** Chaos factor normalized to [0,1]; not a bean getter so it stays out of the state JSON. */
    public double chaosNorm() {
        int clamped = Math.max(MIN_CHAOS, Math.min(MAX_CHAOS, chaosFactor));
        return (clamped - MIN_CHAOS) / (double) (MAX_CHAOS - MIN_CHAOS);
    }

    /** A rollable table snapshotted into the simulation. */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class InjectedTable {

        /** Stable sim-local id, e.g. "oracle.plot_twists". */
        private String id;

        /** Display / source table name. */
        private String name;

        /** mythic | custom | inline */
        @Builder.Default
        private String source = "inline";

        /** GM concept this table injects into the world, e.g. "Betrayal", "Wild Magic". */
        private String concept;

        /** How hard results from this table hit the world, 0..1. */
        @Builder.Default
        private double magnitude = 0.5;

        /** Selection weight among injected tables when an oracle event fires. */
        @Builder.Default
        private double weight = 1.0;

        /** world | npc | both — which halves of the sim this table may influence. */
        @Builder.Default
        private String applyTo = "both";

        /** Optional PressurePacket.Source hints (war, famine, rumor, scheme, ...). */
        @Builder.Default
        private List<String> domains = new ArrayList<>();

        @Builder.Default
        private List<Entry> entries = new ArrayList<>();

        public boolean appliesToWorld() {
            return applyTo == null || !"npc".equalsIgnoreCase(applyTo);
        }

        public boolean appliesToNpcs() {
            return applyTo == null || !"world".equalsIgnoreCase(applyTo);
        }

        @Data
        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        public static class Entry {
            private String value;
            @Builder.Default
            private int weight = 1;
        }
    }

    /** One triggered oracle event: focus + meaning + a rolled table entry, applied to the world. */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class OracleEvent {

        /** "oracle.{week}.{n}" */
        private String id;

        @Builder.Default
        private int week = 0;

        private String tableId;

        private String tableName;

        private String concept;

        /** Mythic event focus, e.g. "NPC Action", "Remote Event". */
        private String focus;

        /** Mythic meaning pair, e.g. "Oppose Allies". */
        private String meaning;

        /** The rolled table entry value (null when no injected table matched). */
        private String entry;

        @Builder.Default
        private double magnitude = 0.4;

        /** world | npc */
        @Builder.Default
        private String scope = "world";

        /** Agent/region/party id the event landed on, when any. */
        private String targetId;

        private String targetName;

        /** PressurePacket.Source name used for the world pressure, when a packet was emitted. */
        private String pressureSource;

        @Builder.Default
        private int chaosAtRoll = 5;

        /** Agents that pick this event's concept up as a goal candidate this week. */
        @Builder.Default
        private List<String> conceptAgentIds = new ArrayList<>();
    }
}

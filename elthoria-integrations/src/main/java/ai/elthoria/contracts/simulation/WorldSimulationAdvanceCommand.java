package ai.elthoria.contracts.simulation;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Versioned, transport-neutral command for advancing a playable world's clock.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldSimulationAdvanceCommand(
        String schemaVersion,
        PartyActionInput partyAction,
        int weeks,
        String source
) {
    public static final String SCHEMA_VERSION = "elthoria.world-simulation-advance-command.v1";
    public static final List<String> ACTION_IDS = List.of(
            "WaitAndObserve",
            "GatherInformation",
            "StudyOrTrain",
            "RestAndRecover",
            "SocialVisit",
            "SpendTimeWithNpc",
            "HostGathering",
            "CourtAudience",
            "AidCommoners",
            "FundRelief",
            "InvestigateRumor",
            "SpreadRumor",
            "SuppressRumor",
            "ProtectTarget",
            "ConfrontRival",
            "NegotiateAlliance",
            "TradeVenture",
            "ManageAssets",
            "PayDownDebt",
            "RecruitAlly",
            "TravelToRegion",
            "FortifyBase",
            "PetitionTemple",
            "BribeOfficial",
            "HuntQuestClue"
    );

    @JsonCreator
    public static WorldSimulationAdvanceCommand fromJson(
            @JsonProperty("schemaVersion") String schemaVersion,
            @JsonProperty("partyAction") PartyActionInput partyAction,
            @JsonProperty("weeks") Integer weeks,
            @JsonProperty("source") String source
    ) {
        if (schemaVersion == null || schemaVersion.isBlank()) {
            throw new IllegalArgumentException(
                    "World-simulation advance command requires schemaVersion.");
        }
        return new WorldSimulationAdvanceCommand(
                schemaVersion,
                partyAction,
                weeks == null ? 1 : weeks,
                source);
    }

    public WorldSimulationAdvanceCommand {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        partyAction = partyAction == null ? PartyActionInput.waitAndObserve() : partyAction;
        weeks = Math.max(1, Math.min(8, weeks));
    }

    public static WorldSimulationAdvanceCommand singleWeek(String source) {
        return new WorldSimulationAdvanceCommand(null, null, 1, source);
    }

    /**
     * Provider-neutral form of the party action applied during the turn.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PartyActionInput(
            String actionId,
            String targetId,
            Double intensity,
            String note,
            String choiceId,
            String choiceLabel,
            String branchKey,
            List<String> sourceEventIds,
            List<String> sourcePressurePacketIds,
            List<String> sourceSituationIds,
            List<String> tags
    ) {
        public PartyActionInput {
            actionId = actionId == null || actionId.isBlank() ? "WaitAndObserve" : actionId;
            intensity = intensity == null ? 0.5 : intensity;
            sourceEventIds = sourceEventIds == null ? List.of() : List.copyOf(sourceEventIds);
            sourcePressurePacketIds = sourcePressurePacketIds == null
                    ? List.of() : List.copyOf(sourcePressurePacketIds);
            sourceSituationIds = sourceSituationIds == null
                    ? List.of() : List.copyOf(sourceSituationIds);
            tags = tags == null ? List.of() : List.copyOf(tags);
        }

        public static PartyActionInput waitAndObserve() {
            return new PartyActionInput(
                    null, null, null, null, null, null, null,
                    null, null, null, null
            );
        }
    }
}

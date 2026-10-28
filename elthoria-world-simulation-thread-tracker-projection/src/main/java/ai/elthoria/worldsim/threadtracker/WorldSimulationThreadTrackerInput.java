package ai.elthoria.worldsim.threadtracker;

import ai.elthoria.contracts.simulation.RuleWeightVersionHistory;
import ai.elthoria.worldsim.model.WeekResult;

import java.util.List;

public record WorldSimulationThreadTrackerInput(
        Long simulationId,
        Long gameId,
        String simulationName,
        int currentWeek,
        WeekResult latestWeek,
        RuleWeightVersionHistory weightHistory,
        List<CampaignThread> campaignThreads
) {
    public WorldSimulationThreadTrackerInput {
        campaignThreads = campaignThreads == null ? List.of() : campaignThreads.stream()
                .filter(value -> value != null)
                .toList();
    }

    public static final class CampaignThread {
        private final Long id;
        private final String name;
        private final String description;
        private final String status;

        public CampaignThread(Long id, String name, String description, String status) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.status = status;
        }

        public Long getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public String getDescription() {
            return description;
        }

        public String getStatus() {
            return status;
        }
    }
}

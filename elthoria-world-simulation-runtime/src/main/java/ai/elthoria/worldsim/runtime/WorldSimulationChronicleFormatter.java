package ai.elthoria.worldsim.runtime;

import ai.elthoria.worldsim.model.WeekResult;

import java.util.List;

/**
 * Formats a week result into the stable markdown chronicle used by player-facing surfaces.
 *
 * <p>Journal persistence, notifications, and transport concerns stay outside this formatter.</p>
 */
public final class WorldSimulationChronicleFormatter {

    public Chronicle format(WeekResult result) {
        if (result == null) {
            return new Chronicle("World Sim", "");
        }
        StringBuilder markdown = new StringBuilder();
        markdown.append("## World Simulation — Week ").append(result.getWeek() + 1).append("\n\n");
        if (result.getTitle() != null) {
            markdown.append("*").append(result.getTitle()).append("*\n\n");
        }
        appendSection(markdown, "What happened", result.getMajorEvents().stream()
                .map(WeekResult.VisibleEvent::getSummary).toList());
        appendSection(markdown, "Reports and whispers", result.getNewIncidents().stream()
                .map(WeekResult.VisibleEvent::getSummary).toList());
        appendSection(markdown, "The realm shifts", result.getWorldChanges());
        appendSection(markdown, "Quest threads", result.getQuestStorySignals().stream()
                .map(signal -> signal.getTitle() + ": " + signal.getDescription())
                .toList());
        appendSection(markdown, "Between people", result.getRelationshipChanges());
        if (!result.getNpcConversations().isEmpty()) {
            markdown.append("### Overheard\n");
            result.getNpcConversations().stream().limit(3).forEach(beat ->
                    markdown.append("- *\\\"").append(beat.getLine()).append("\\\"* — ")
                            .append(beat.getSpeakerName()).append("\n"));
            markdown.append('\n');
        }
        if (result.getWorldSensitivity() != null) {
            markdown.append("> The world currently hinges on: **")
                    .append(result.getWorldSensitivity().getHingesOn()).append("**\n");
        }
        return new Chronicle(
                "World Sim — Week " + (result.getWeek() + 1)
                        + (result.getTitle() != null ? ": " + result.getTitle() : ""),
                markdown.toString());
    }

    private void appendSection(StringBuilder markdown, String heading, List<String> lines) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        markdown.append("### ").append(heading).append("\n");
        lines.stream().limit(8).forEach(line -> markdown.append("- ").append(line).append("\n"));
        markdown.append('\n');
    }

    public record Chronicle(String title, String markdown) {
    }
}

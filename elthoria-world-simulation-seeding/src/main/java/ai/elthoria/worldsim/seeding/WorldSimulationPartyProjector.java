package ai.elthoria.worldsim.seeding;

import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.Comparator;
import java.util.List;

/**
 * Reusable projection of campaign RPG-character membership into the simulation
 * party snapshot. Persistence traversal and character entity adaptation remain
 * at the application edge.
 */
public final class WorldSimulationPartyProjector {

    public record PartyMemberInput(Long characterId, String name, int level) {
    }

    public void project(WorldSimState state, List<PartyMemberInput> members) {
        if (state == null || members == null || members.isEmpty()) {
            return;
        }
        List<PartyMemberInput> ordered = members.stream()
                .sorted(Comparator.comparing(PartyMemberInput::characterId,
                        Comparator.nullsLast(Long::compareTo)))
                .toList();
        double totalLevel = 0.0;
        for (PartyMemberInput member : ordered) {
            state.getParty().getMemberCharacterIds().add(member.characterId());
            state.getParty().getMemberNames().add(member.name());
            totalLevel += Math.max(1, member.level());
        }
        double averageLevel = totalLevel / ordered.size();
        state.getParty().setPartyLevel(averageLevel);

        SimAgent party = state.partyAgent();
        if (party == null) {
            return;
        }
        if (!state.getParty().getMemberNames().isEmpty()) {
            party.setName("The Party (" + String.join(", ",
                    state.getParty().getMemberNames().stream().limit(4).toList())
                    + (state.getParty().getMemberNames().size() > 4 ? ", …" : "") + ")");
        }
        double capability = clamp01(0.3 + averageLevel / 20.0 * 0.5);
        for (String key : List.of("swordplay", "magic", "politics", "resilience")) {
            party.getSkills().merge(key, capability, Math::max);
        }
        party.getResources().merge("reputation",
                clamp01(0.3 + averageLevel / 30.0), Math::max);
    }

    private double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}

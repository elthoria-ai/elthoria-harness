package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.engine.policy.GeneCatalog;
import ai.elthoria.worldsim.engine.policy.PolicyCollisionSearch;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.PlanGene;
import ai.elthoria.worldsim.model.PolicyArbitration;
import ai.elthoria.worldsim.model.PolicyProposal;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Stateless incident system: generates observable incidents from situations and NPC plans,
 * then resolves their visibility and presentation mode.
 *
 * Module id for SimRng: "sim.incident"
 */
@Component
public class IncidentSystem {

    private static final String MODULE = "sim.incident";

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    /**
     * Remove stale incidents (> 4 weeks old) and generate new ones this week.
     * Budget: 3 + 1 if primary polity collapseRisk > 0.5.
     * Sources: (a) active situations sorted by intensity desc then id, then
     * (b) NPC plans with COERCION/SUBTERFUGE genes that pass a visibility roll.
     * IDs are deterministic: "inc.{week}.{n}".
     */
    public void generateObservableIncidents(WorldSimState state, SimRng rng) {
        int week = state.getWeek();

        // Expire old incidents
        state.getActiveIncidents().removeIf(inc -> week - inc.getWeek() > 4);

        // Budget
        PolityState polity = state.primaryPolity();
        int budget = 3 + (polity != null && polity.getCollapseRisk() > 0.5 ? 1 : 0);

        String partyRegionId = state.getParty() != null
                ? state.getParty().getCurrentRegionId() : null;
        int created = 0;
        int n = 0;

        // (a) Situations — sorted by intensity desc, then id asc
        List<CharacterSituation> situations = state.getActiveSituations().stream()
                .filter(s -> !situationHasIncidentThisWeek(state, s.getId(), week))
                .sorted(Comparator.comparingDouble(CharacterSituation::getIntensity).reversed()
                        .thenComparing(CharacterSituation::getId))
                .toList();

        for (CharacterSituation situation : situations) {
            if (created >= budget) break;

            String incType = incidentTypeFromSituation(situation.getSource());
            double severity = situation.getIntensity() * 0.8 + situation.getUrgency() * 0.2;

            List<String> participants = new ArrayList<>(
                    situation.getAffectedCharacterIds().stream()
                            .sorted()
                            .limit(3)
                            .toList());

            String locationId = situation.getAffectedRegions().stream()
                    .sorted()
                    .findFirst()
                    .orElse(partyRegionId);

            String incidentId = "inc." + week + "." + n++;

            ObservableIncident.ObservableIncidentBuilder builder = ObservableIncident.builder()
                    .id(incidentId)
                    .type(incType)
                    .sourceSituationId(situation.getId())
                    .locationId(locationId)
                    .participants(participants)
                    .severity(severity)
                    .urgency(situation.getUrgency())
                    .emotionalHeat(clamp01(severity * 0.7 + 0.2))
                    .politicalWeight(situation.getPoliticalWeight() > 0
                            ? situation.getPoliticalWeight() : 0.4)
                    .sourcePressureTags(new ArrayList<>(situation.getSourcePressureTags()))
                    .visibility(0.5)
                    .week(week);

            // Hex binding
            SimRegion region = locationId != null ? state.getRegions().get(locationId) : null;
            if (region != null && !region.getHexCoordinates().isEmpty()) {
                String hex = rng.pickOne(MODULE, incidentId, "hex", region.getHexCoordinates());
                builder.hexCoordinate(hex);
            }

            ObservableIncident incident = builder.build();
            state.getActiveIncidents().add(incident);
            created++;

            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.OBSERVABLE_INCIDENT)
                    .severity(severity)
                    .visibility(incident.getVisibility())
                    .sourceId(situation.getId())
                    .build());
        }

        // (b) NPC plans with COERCION or SUBTERFUGE genes — sorted agents
        if (created < budget) {
            for (String agentId : state.sortedAgentIds()) {
                if (created >= budget) break;

                SimAgent agent = state.getAgents().get(agentId);
                if (!agent.isActive() || agent.getRole() == AgentRole.PARTY) continue;

                PolicyArbitration arb = agent.getLastArbitration();
                if (arb == null || arb.getWeek() != week) continue;

                List<PlanGene> genes = PolicyCollisionSearch.selectedGenes(arb);
                boolean hasCoercion = genes.stream().anyMatch(
                        g -> GeneCatalog.meta(g).getGroup() == GeneCatalog.Group.COERCION);
                boolean hasSubterfuge = genes.stream().anyMatch(
                        g -> GeneCatalog.meta(g).getGroup() == GeneCatalog.Group.SUBTERFUGE);
                if (!hasCoercion && !hasSubterfuge) continue;

                double drama = genes.stream()
                        .mapToDouble(g -> GeneCatalog.meta(g).getDrama())
                        .average().orElse(0.3);

                double roll = rng.rollFloat(MODULE, agentId, "observable");
                if (roll >= 0.4 + drama * 0.3) continue;

                String incType = hasSubterfuge ? "ForgedDocumentSurfaces" : "SuspiciousMeeting";
                double avgRisk = genes.stream()
                        .mapToDouble(g -> GeneCatalog.meta(g).getRisk())
                        .average().orElse(0.3);

                String targetId = proposalTargetId(arb);
                List<String> participants = new ArrayList<>();
                participants.add(agentId);
                if (targetId != null) participants.add(targetId);
                participants.sort(String::compareTo);

                String incidentId = "inc." + week + "." + n++;

                SimRegion region = agent.getLocationId() != null
                        ? state.getRegions().get(agent.getLocationId()) : null;
                String hexCoord = null;
                if (region != null && !region.getHexCoordinates().isEmpty()) {
                    hexCoord = rng.pickOne(MODULE, incidentId, "hex",
                            region.getHexCoordinates());
                }

                ObservableIncident incident = ObservableIncident.builder()
                        .id(incidentId)
                        .type(incType)
                        .locationId(agent.getLocationId())
                        .hexCoordinate(hexCoord)
                        .participants(participants)
                        .severity(avgRisk)
                        .urgency(avgRisk * 0.8)
                        .emotionalHeat(clamp01(avgRisk * 0.7 + 0.2))
                        .politicalWeight(0.4)
                        .visibility(0.5)
                        .week(week)
                        .build();

                state.getActiveIncidents().add(incident);
                created++;

                state.appendEvent(SimEvent.builder()
                        .type(SimEvent.Type.OBSERVABLE_INCIDENT)
                        .severity(avgRisk)
                        .visibility(0.5)
                        .actorId(agentId)
                        .build());
            }
        }
    }

    /**
     * Update visibility and PresentationMode for every incident generated this week.
     * Visibility is boosted by local gossip heat and participant public attention.
     */
    public void resolveIncidentVisibility(WorldSimState state, SimRng rng) {
        int week = state.getWeek();

        for (ObservableIncident incident : state.getActiveIncidents()) {
            if (incident.getWeek() != week) continue;

            SimRegion region = incident.getLocationId() != null
                    ? state.getRegions().get(incident.getLocationId()) : null;
            double gossipHeat = region != null ? region.getLocalGossipHeat() : 0.0;

            double avgAttention = incident.getParticipants().stream()
                    .map(pid -> state.getAgents().get(pid))
                    .filter(a -> a != null)
                    .mapToDouble(a -> a.getPublicVector().getAttention())
                    .average().orElse(0.2);

            double visibility = clamp01(incident.getVisibility()
                    + gossipHeat * 0.2
                    + avgAttention * 0.2);
            incident.setVisibility(visibility);
            incident.setPresentationMode(presentationMode(visibility));
        }
    }

    // -----------------------------------------------------------------------
    // Private helpers
    // -----------------------------------------------------------------------

    private boolean situationHasIncidentThisWeek(WorldSimState state,
                                                  String situationId, int week) {
        return state.getActiveIncidents().stream()
                .anyMatch(inc -> week == inc.getWeek()
                        && situationId.equals(inc.getSourceSituationId()));
    }

    private String incidentTypeFromSituation(CharacterSituation.Source source) {
        if (source == null) return "PublicArgument";
        return switch (source) {
            case family_debt -> "DebtCollectorArrival";
            case court_scandal -> "PublicArgument";
            case uprising -> "MarketRiot";
            case war -> "WarMobilizationOrder";
            case temple_crisis -> "TempleCensureNotice";
            case succession -> "CourtProclamation";
            case corruption_purge -> "OfficialArrest";
            case famine -> "GrainLineClash";
            case collapse -> "ProvinceDefianceNotice";
            case romantic_scandal -> "SalonWhispers";
            case assassination_threat -> "ShadowedCourier";
            default -> "PublicArgument";
        };
    }

    private ObservableIncident.PresentationMode presentationMode(double visibility) {
        if (visibility >= 0.75) return ObservableIncident.PresentationMode.Direct;
        if (visibility >= 0.55) return ObservableIncident.PresentationMode.Report;
        if (visibility >= 0.40) return ObservableIncident.PresentationMode.SecondhandRumor;
        if (visibility >= 0.25) return ObservableIncident.PresentationMode.Trace;
        if (visibility >= 0.12) return ObservableIncident.PresentationMode.DistantTrace;
        return ObservableIncident.PresentationMode.Hidden;
    }

    private String proposalTargetId(PolicyArbitration arb) {
        if (arb == null || arb.getSelectedProposalId() == null) return null;
        return arb.getProposals().stream()
                .filter(p -> arb.getSelectedProposalId().equals(p.getProposalId()))
                .findFirst()
                .map(PolicyProposal::getTargetId)
                .orElse(null);
    }
}

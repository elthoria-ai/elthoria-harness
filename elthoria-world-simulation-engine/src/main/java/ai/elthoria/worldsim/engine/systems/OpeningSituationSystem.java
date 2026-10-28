package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.QuestNode;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Keeps a concrete first-week situation visible, adapted from the source opening frame system.
 * The tabletop port frames quests/world pressure rather than romance-route openings.
 */
@Component
public class OpeningSituationSystem {

    private static final String OPENING_TAG = "opening_frame";

    public void ensureOpeningSituationVisible(WorldSimState state) {
        if (state == null || state.getWeek() > 1) {
            return;
        }
        CharacterSituation existing = state.getActiveSituations().stream()
                .filter(this::isOpeningSituation)
                .findFirst()
                .orElse(null);
        if (existing == null) {
            OpeningFrame frame = createFrame(state);
            CharacterSituation situation = toSituation(state, frame);
            state.getActiveSituations().add(0, situation);
            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.SITUATION_CREATED)
                    .sourceId(frame.sourceId)
                    .targetId(situation.getId())
                    .severity(situation.getIntensity())
                    .visibility(situation.getVisibility())
                    .tags(new ArrayList<>(situation.getSourcePressureTags()))
                    .payload(Map.of("summary", situation.getSummary(), "opening", true))
                    .build());
            ensureIncident(state, frame);
            return;
        }
        ensureIncident(state, frameFromSituation(state, existing));
    }

    private void ensureIncident(WorldSimState state, OpeningFrame frame) {
        if (frame == null) {
            return;
        }
        boolean exists = state.getActiveIncidents().stream()
                .anyMatch(incident -> Objects.equals(incident.getId(), frame.incidentId));
        if (exists) {
            return;
        }
        ObservableIncident incident = ObservableIncident.builder()
                .id(frame.incidentId)
                .type(frame.incidentType)
                .sourceSituationId(frame.situationId)
                .locationId(frame.locationId)
                .participants(new ArrayList<>(frame.actorIds))
                .severity(frame.intensity)
                .urgency(frame.urgency)
                .visibility(frame.visibility)
                .volatility(frame.volatility)
                .emotionalHeat(clamp01(frame.intensity * 0.52 + frame.volatility * 0.24))
                .politicalWeight(frame.politicalWeight)
                .presentationMode(ObservableIncident.PresentationMode.Report)
                .sourcePressureTags(new ArrayList<>(frame.tags))
                .week(state.getWeek())
                .build();
        state.getActiveIncidents().add(0, incident);
    }

    private OpeningFrame createFrame(WorldSimState state) {
        QuestNode quest = topQuest(state);
        PressurePacket pressure = topPressure(state);
        String sourceId = quest != null && quest.getStoryPressure() >= pressureMagnitude(pressure)
                ? quest.getId() : pressure == null ? null : pressure.getId();
        String driverLabel = quest != null && quest.getStoryPressure() >= pressureMagnitude(pressure)
                ? questLabel(quest) : pressure == null ? "the first campaign pressure" : readable(pressure.getSource().name());
        String regionId = firstKnownLocation(state, quest, pressure);
        String locationLabel = labelForLocation(state, regionId);
        List<String> actorIds = visibleActorIds(state, quest, pressure);
        double intensity = clamp01(Math.max(0.42, Math.max(quest == null ? 0.0 : quest.getStoryPressure(), pressureMagnitude(pressure))));
        double urgency = clamp01(0.48 + intensity * 0.28 + topUrgency(pressure) * 0.24);
        double visibility = clamp01(0.62 + intensity * 0.12);
        String base = "opening." + state.getWeek();
        Set<String> tags = new LinkedHashSet<>();
        tags.add(OPENING_TAG);
        tags.add("opening_fantasy_tabletop");
        if (quest != null) tags.add("quest." + safeId(quest.getId()));
        if (pressure != null && pressure.getSource() != null) tags.add("pressure." + pressure.getSource().name());
        if (sourceId != null) tags.add("source." + safeId(sourceId));
        return new OpeningFrame(
                base + ".situation",
                base + ".incident",
                sourceId,
                regionId,
                actorIds,
                new ArrayList<>(tags),
                mapSource(pressure),
                incidentType(pressure),
                "Opening pressure: " + driverLabel,
                "The campaign opens with " + driverLabel + " already pressing on " + locationLabel + ".",
                "The party can investigate, negotiate, protect, travel, or wait while this pressure develops.",
                locationLabel,
                intensity,
                urgency,
                visibility,
                0.48,
                politicalWeight(pressure),
                0.55);
    }

    private OpeningFrame frameFromSituation(WorldSimState state, CharacterSituation situation) {
        String base = situation.getId() == null ? "opening." + state.getWeek() + ".situation" : situation.getId();
        String incidentId = base.replace("situation", "incident");
        if (Objects.equals(incidentId, base)) {
            incidentId = base + ".incident";
        }
        return new OpeningFrame(
                situation.getId(),
                incidentId,
                situation.getSourcePressurePacketId(),
                situation.getAffectedRegions().stream().findFirst().orElse(state.getParty().getCurrentRegionId()),
                new ArrayList<>(situation.getAffectedCharacterIds()),
                withOpeningTag(situation.getSourcePressureTags()),
                situation.getSource(),
                incidentType(null),
                situation.getTitle(),
                situation.getSummary(),
                situation.getStakes(),
                situation.getLocationLabel(),
                situation.getIntensity(),
                situation.getUrgency(),
                situation.getVisibility(),
                situation.getVolatility(),
                situation.getPoliticalWeight(),
                situation.getMoralWeight());
    }

    private CharacterSituation toSituation(WorldSimState state, OpeningFrame frame) {
        return CharacterSituation.builder()
                .id(frame.situationId)
                .source(frame.source)
                .title(frame.title)
                .summary(frame.summary)
                .stakes(frame.stakes)
                .locationLabel(frame.locationLabel)
                .sourcePressurePacketId(frame.sourceId)
                .sourcePressureTags(new ArrayList<>(frame.tags))
                .intensity(frame.intensity)
                .urgency(frame.urgency)
                .visibility(frame.visibility)
                .volatility(frame.volatility)
                .moralWeight(frame.moralWeight)
                .politicalWeight(frame.politicalWeight)
                .affectedCharacterIds(new ArrayList<>(frame.actorIds))
                .affectedFactionIds(visibleFactionIds(state, frame.actorIds))
                .affectedRegions(frame.locationId == null ? new ArrayList<>() : new ArrayList<>(List.of(frame.locationId)))
                .createdWeek(state.getWeek())
                .build();
    }

    private boolean isOpeningSituation(CharacterSituation situation) {
        return situation != null && situation.getSourcePressureTags() != null
                && situation.getSourcePressureTags().contains(OPENING_TAG);
    }

    private QuestNode topQuest(WorldSimState state) {
        return state.getQuests().values().stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingDouble(QuestNode::getStoryPressure).reversed()
                        .thenComparing(quest -> quest.getId() == null ? "" : quest.getId()))
                .findFirst()
                .orElse(null);
    }

    private PressurePacket topPressure(WorldSimState state) {
        return state.getPressurePackets().stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingDouble(PressurePacket::getMagnitude).reversed()
                        .thenComparing(packet -> packet.getId() == null ? "" : packet.getId()))
                .findFirst()
                .orElse(null);
    }

    private String firstKnownLocation(WorldSimState state, QuestNode quest, PressurePacket pressure) {
        String questLocation = questLocation(state, quest);
        if (questLocation != null) return questLocation;
        if (pressure != null) {
            for (String locationId : pressure.getAffectedLocations()) {
                if (knownLocation(state, locationId)) return locationId;
            }
        }
        if (state.getParty() != null && knownLocation(state, state.getParty().getCurrentRegionId())) {
            return state.getParty().getCurrentRegionId();
        }
        return state.sortedRegionIds().stream().findFirst().orElse(null);
    }

    private String questLocation(WorldSimState state, QuestNode quest) {
        if (quest == null || quest.getLocationSettlementId() == null) {
            return null;
        }
        SimSettlement settlement = state.getSettlements().get(quest.getLocationSettlementId());
        if (settlement != null) {
            return settlement.getRegionId() == null ? settlement.getId() : settlement.getRegionId();
        }
        return knownLocation(state, quest.getLocationSettlementId()) ? quest.getLocationSettlementId() : null;
    }

    private boolean knownLocation(WorldSimState state, String locationId) {
        if (locationId == null || locationId.isBlank()) return false;
        return state.getRegions().containsKey(locationId)
                || state.getSettlements().containsKey(locationId)
                || state.getAgents().values().stream().anyMatch(agent -> Objects.equals(locationId, agent.getLocationId()))
                || locationId.startsWith("region.")
                || locationId.startsWith("settlement.")
                || locationId.startsWith("location.");
    }

    private String labelForLocation(WorldSimState state, String locationId) {
        if (locationId == null) return "the party's current region";
        SimRegion region = state.getRegions().get(locationId);
        if (region != null && region.getName() != null) return region.getName();
        SimSettlement settlement = state.getSettlements().get(locationId);
        if (settlement != null && settlement.getName() != null) return settlement.getName();
        return readable(locationId);
    }

    private List<String> visibleActorIds(WorldSimState state, QuestNode quest, PressurePacket pressure) {
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        if (state.partyAgent() != null) ids.add(state.partyAgent().getId());
        if (quest != null) {
            addIfKnownAgent(state, ids, quest.getTargetAgentId());
            addIfKnownAgent(state, ids, quest.getGiverAgentId());
        }
        if (pressure != null) {
            for (String agentId : pressure.getAffectedAgents()) {
                addIfKnownAgent(state, ids, agentId);
                if (ids.size() >= 4) break;
            }
        }
        if (ids.size() < 2) {
            state.sortedAgentIds().stream().limit(3).forEach(id -> addIfKnownAgent(state, ids, id));
        }
        return new ArrayList<>(ids);
    }

    private void addIfKnownAgent(WorldSimState state, Set<String> target, String agentId) {
        if (agentId != null && state.getAgents().containsKey(agentId)) {
            target.add(agentId);
        }
    }

    private List<String> visibleFactionIds(WorldSimState state, List<String> actorIds) {
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        for (String actorId : actorIds) {
            SimAgent agent = state.getAgents().get(actorId);
            if (agent != null && agent.getFactionId() != null) ids.add(agent.getFactionId());
        }
        return new ArrayList<>(ids);
    }

    private List<String> withOpeningTag(List<String> tags) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        result.add(OPENING_TAG);
        if (tags != null) result.addAll(tags);
        return new ArrayList<>(result);
    }

    private CharacterSituation.Source mapSource(PressurePacket pressure) {
        if (pressure == null || pressure.getSource() == null) return CharacterSituation.Source.court_scandal;
        return switch (pressure.getSource()) {
            case war -> CharacterSituation.Source.war;
            case famine -> CharacterSituation.Source.famine;
            case debt -> CharacterSituation.Source.family_debt;
            case succession -> CharacterSituation.Source.succession;
            case temple -> CharacterSituation.Source.temple_crisis;
            case trade_blockade -> CharacterSituation.Source.trade_blockade;
            case uprising -> CharacterSituation.Source.uprising;
            case corruption -> CharacterSituation.Source.corruption_purge;
            case collapse -> CharacterSituation.Source.collapse;
            case deadline -> pressure.getUrgency() > 0.8
                    ? CharacterSituation.Source.assassination_threat : CharacterSituation.Source.court_scandal;
            case relationship, rumor, scheme -> CharacterSituation.Source.court_scandal;
        };
    }

    private String incidentType(PressurePacket pressure) {
        if (pressure == null || pressure.getSource() == null) return "OpeningSituation";
        return switch (pressure.getSource()) {
            case war -> "WarMobilizationOrder";
            case famine -> "FoodShortageReport";
            case debt -> "CreditorDemand";
            case rumor -> "RumorSurfaces";
            case scheme -> "CovertSchemeTrace";
            case relationship -> "SocialTension";
            case deadline -> "DeadlineWarning";
            case succession -> "SuccessionDispute";
            case temple -> "TempleNotice";
            case trade_blockade -> "TradeDisruption";
            case uprising -> "UnrestReport";
            case corruption -> "CorruptionAllegation";
            case collapse -> "AuthorityWeakens";
        };
    }

    private double politicalWeight(PressurePacket pressure) {
        if (pressure == null || pressure.getSource() == null) return 0.45;
        return switch (pressure.getSource()) {
            case war, succession, scheme, corruption, collapse -> 0.72;
            case temple, uprising, trade_blockade -> 0.62;
            default -> 0.48;
        };
    }

    private double pressureMagnitude(PressurePacket pressure) {
        return pressure == null ? 0.0 : pressure.getMagnitude();
    }

    private double topUrgency(PressurePacket pressure) {
        return pressure == null ? 0.0 : pressure.getUrgency();
    }

    private String questLabel(QuestNode quest) {
        return quest.getName() == null || quest.getName().isBlank() ? quest.getId() : quest.getName();
    }

    private String readable(String value) {
        if (value == null || value.isBlank()) return "campaign pressure";
        String text = value.replaceAll("^[a-z]+\\.", "")
                .replace('_', ' ')
                .replace('-', ' ')
                .replaceAll("\\s+", " ")
                .trim();
        if (text.isBlank()) return value;
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private String safeId(String value) {
        if (value == null || value.isBlank()) return "run";
        return value.replaceAll("[^A-Za-z0-9_.-]", "_");
    }

    private record OpeningFrame(
            String situationId,
            String incidentId,
            String sourceId,
            String locationId,
            List<String> actorIds,
            List<String> tags,
            CharacterSituation.Source source,
            String incidentType,
            String title,
            String summary,
            String stakes,
            String locationLabel,
            double intensity,
            double urgency,
            double visibility,
            double volatility,
            double politicalWeight,
            double moralWeight) {
    }
}

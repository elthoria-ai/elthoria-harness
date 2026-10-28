package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimMath;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.FactionRelation;
import ai.elthoria.worldsim.model.DeadlineState;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WorldFact;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Stateless system that generates and decays PressurePackets and synthesizes
 * CharacterSituations from them. All iteration consuming deterministic state is
 * performed over sorted id views. No RNG is consumed; outputs are deterministic
 * given the same WorldSimState. Tunables are read from state.getGameSettings().
 */
@Component
public class PressureSystem {

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    /**
     * Decay all existing pressure packets by ×0.9, prune ones older than 6 weeks
     * or with magnitude &lt; 0.05, then produce new threshold-driven packets for
     * the current week (at most one packet per global source per week; per-entity
     * sources such as uprising and debt iterate sorted ids).
     */
    public void generatePressurePackets(WorldSimState state) {
        int week = state.getWeek();
        List<PressurePacket> packets = state.getPressurePackets();

        // 1. Decay magnitudes first, then prune.
        for (PressurePacket p : packets) {
            p.setMagnitude(p.getMagnitude() * 0.9);
        }
        packets.removeIf(p -> p.getCreatedWeek() < week - 6 || p.getMagnitude() < 0.05);

        // Track global source slots: only one packet per global source per week.
        Set<PressurePacket.Source> usedGlobal = new HashSet<>();

        // 2. War
        double warPrev = state.getMacro().getWarPrevalence();
        if (warPrev > 0.22 && usedGlobal.add(PressurePacket.Source.war)) {
            List<String> warRegions = state.sortedRegionIds().stream()
                    .filter(id -> state.getRegions().get(id).getMilitaryPresence() > 0.4)
                    .collect(Collectors.toList());
            double mag = SimMath.clamp01(warPrev * 0.84);
            emit(state, PressurePacket.Source.war, mag, 0.65, 0.5,
                    List.of(), List.of("war", "mobilization"), warRegions, List.of());
        }

        // 3. Global famine
        if (state.getMacro().getFaminePressure() > 0.18 && usedGlobal.add(PressurePacket.Source.famine)) {
            double mag = SimMath.clamp01(state.getMacro().getFaminePressure() * 0.72);
            emit(state, PressurePacket.Source.famine, mag, 0.5, 0.5,
                    List.of(), List.of("famine", "grain"), List.of(), List.of());
        }

        // 4. Regional grain — one packet per qualifying region (source famine, different tags)
        for (String regionId : state.sortedRegionIds()) {
            SimRegion region = state.getRegions().get(regionId);
            if (region.getGrainPrice() > 0.46) {
                double mag = SimMath.clamp01(region.getGrainPrice() * 0.62);
                emit(state, PressurePacket.Source.famine, mag, 0.4, 0.5,
                        List.of(), List.of("grain_price", "region:" + regionId),
                        List.of(regionId), List.of());
            }
        }

        // 5. Debt — sorted houses, cap at 3 packets total
        int debtCount = 0;
        for (String houseId : state.sortedHouseIds()) {
            if (debtCount >= 3) break;
            SimHouse house = state.getHouses().get(houseId);
            if (house.getDebt() > 0.55) {
                double mag = SimMath.clamp01(house.getDebt() * 0.58);
                List<String> memberIds = new ArrayList<>(house.getMemberAgentIds());
                Collections.sort(memberIds);
                emit(state, PressurePacket.Source.debt, mag, 0.5, 0.5,
                        memberIds, List.of("house_debt"), List.of(), List.of());
                debtCount++;
            }
        }

        // 6. Succession
        PolityState polity = state.primaryPolity();
        if (polity != null && polity.getSuccessionPressure() > 0.4
                && usedGlobal.add(PressurePacket.Source.succession)) {
            double mag = SimMath.clamp01(polity.getSuccessionPressure() * 0.7);
            emit(state, PressurePacket.Source.succession, mag, 0.5, 0.5,
                    List.of(), List.of("succession"), List.of(), List.of());
        }

        // 7. Corruption — sorted factions
        for (String factionId : state.sortedFactionIds()) {
            SimFaction faction = state.getFactions().get(factionId);
            double exposure = faction.getCorruption().getBriberyExposure();
            if (exposure > 0.55) {
                double mag = SimMath.clamp01(exposure * 0.6);
                emit(state, PressurePacket.Source.corruption, mag, 0.3, 0.25,
                        List.of(), List.of("corruption", "faction:" + factionId),
                        List.of(), List.of());
            }
        }

        // 8. Collapse
        if (polity != null && polity.getCollapseRisk() > 0.5
                && usedGlobal.add(PressurePacket.Source.collapse)) {
            double mag = SimMath.clamp01(polity.getCollapseRisk() * 0.9);
            emit(state, PressurePacket.Source.collapse, mag, 0.8, 0.5,
                    List.of(), List.of("collapse"), List.of(), List.of());
        }

        // 9. Uprising — sorted regions
        for (String regionId : state.sortedRegionIds()) {
            SimRegion region = state.getRegions().get(regionId);
            if (region.getLocalUnrest() > 0.55) {
                double mag = SimMath.clamp01(region.getLocalUnrest() * 0.75);
                emit(state, PressurePacket.Source.uprising, mag, 0.5, 0.5,
                        List.of(), List.of("uprising", "region:" + regionId),
                        List.of(regionId), List.of());
            }
        }

        // 10. Faction relations with tension > 0.6 — sorted by relation key
        List<String> relationKeys = new ArrayList<>(state.getFactionRelations().keySet());
        Collections.sort(relationKeys);
        for (String key : relationKeys) {
            FactionRelation rel = state.getFactionRelations().get(key);
            if (rel.getTension() > 0.6) {
                double mag = SimMath.clamp01(rel.getTension() * 0.55);
                List<String> tags = new ArrayList<>(rel.getPressureTags());
                tags.add("faction_tension");
                List<String> affectedFactions = new ArrayList<>();
                if (rel.getSourceFactionId() != null) affectedFactions.add(rel.getSourceFactionId());
                if (rel.getTargetFactionId() != null) affectedFactions.add(rel.getTargetFactionId());
                emit(state, PressurePacket.Source.scheme, mag, 0.5, rel.getVisibility(),
                        List.of(), tags, List.of(), affectedFactions);
            }
        }

        // 11. Deadlines imminently due (currentDeadlineWeek - week <= 2) — sorted by id
        List<DeadlineState> deadlines = new ArrayList<>(state.getActiveDeadlines());
        deadlines.sort((a, b) -> {
            String ia = a.getId() != null ? a.getId() : "";
            String ib = b.getId() != null ? b.getId() : "";
            return ia.compareTo(ib);
        });
        for (DeadlineState deadline : deadlines) {
            if (deadline.getCurrentDeadlineWeek() - week <= 2) {
                List<String> tags = new ArrayList<>(deadline.getTags());
                tags.add("deadline");
                emit(state, PressurePacket.Source.deadline,
                        deadline.getPressure(), 0.85, deadline.getVisibility(),
                        List.of(), tags, List.of(), List.of());
            }
        }
    }

    /**
     * Cap active situations at 12, expire ones older than 8 weeks, then synthesize
     * new CharacterSituations from pressure packets with magnitude &ge; 0.3 that
     * are not yet represented. Also creates situations for FOL-derived world facts
     * (LeverageChain, ConflictOfInterest, DoubleAgentRisk) that have no corresponding
     * situation yet.
     */
    public void synthesizeCharacterSituations(WorldSimState state) {
        int week = state.getWeek();
        List<CharacterSituation> situations = state.getActiveSituations();

        // Expire situations older than 8 weeks.
        situations.removeIf(s -> s.getCreatedWeek() < week - 8);

        // Build index of already-represented pressure packets and atom keys.
        Set<String> existingPacketIds = situations.stream()
                .filter(s -> s.getSourcePressurePacketId() != null)
                .map(CharacterSituation::getSourcePressurePacketId)
                .collect(Collectors.toCollection(HashSet::new));
        Set<String> existingAtomKeys = situations.stream()
                .flatMap(s -> s.getSourcePressureTags().stream())
                .collect(Collectors.toCollection(HashSet::new));

        // Synthesize from pressure packets (magnitude >= 0.3, not already represented).
        for (PressurePacket packet : new ArrayList<>(state.getPressurePackets())) {
            if (situations.size() >= 12) break;
            if (packet.getMagnitude() < 0.3) continue;
            if (packet.getId() != null && existingPacketIds.contains(packet.getId())) continue;

            CharacterSituation.Source source = mapPacketSource(packet);
            String sitId = "sit." + week + "." + situations.size();
            String regionLabel = regionLabelFromTags(state, packet.getTags(), packet.getAffectedLocations());
            String factionLabel = factionLabelFromContext(state, packet.getTags(), packet.getAffectedFactions());
            String contextLabel = regionLabel != null ? regionLabel
                    : factionLabel != null ? factionLabel
                    : toTitleCase(packet.getSource().name());
            String title = toTitleCase(source.name().replace("_", " ")) + " — " + contextLabel;
            String summary = toTitleCase(source.name().replace("_", " "))
                    + " pressure active" + (contextLabel != null ? " near " + contextLabel : "") + ".";

            CharacterSituation sit = CharacterSituation.builder()
                    .id(sitId)
                    .source(source)
                    .title(title)
                    .summary(summary)
                    .stakes("Magnitude " + Math.round(packet.getMagnitude() * 100)
                            + "%, urgency " + Math.round(packet.getUrgency() * 100)
                            + "%, visibility " + Math.round(packet.getVisibility() * 100) + "%.")
                    .locationLabel(regionLabel)
                    .sourcePressurePacketId(packet.getId())
                    .sourcePressureTags(new ArrayList<>(packet.getTags()))
                    .intensity(packet.getMagnitude())
                    .urgency(packet.getUrgency())
                    .visibility(packet.getVisibility())
                    .volatility(packet.getVolatility())
                    .moralWeight(packet.getSource() == PressurePacket.Source.famine
                            || packet.getSource() == PressurePacket.Source.war ? 0.62 : 0.28)
                    .politicalWeight(packet.getSource() == PressurePacket.Source.collapse
                            || packet.getSource() == PressurePacket.Source.succession
                            || packet.getSource() == PressurePacket.Source.rumor ? 0.68 : 0.32)
                    .affectedCharacterIds(new ArrayList<>(packet.getAffectedAgents()))
                    .affectedFactionIds(new ArrayList<>(packet.getAffectedFactions()))
                    .affectedRegions(new ArrayList<>(packet.getAffectedLocations()))
                    .createdWeek(week)
                    .build();

            situations.add(sit);
            if (packet.getId() != null) existingPacketIds.add(packet.getId());

            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.SITUATION_CREATED)
                    .sourceId(packet.getId())
                    .severity(sit.getIntensity())
                    .visibility(sit.getVisibility())
                    .tags(new ArrayList<>(packet.getTags()))
                    .build());
        }

        // FOL-derived situations for LeverageChain, ConflictOfInterest, DoubleAgentRisk facts.
        for (WorldFact fact : state.getWorldFacts()) {
            if (situations.size() >= 12) break;
            String atomKey = fact.getAtomKey();
            if (atomKey == null) continue;
            if (!atomKey.startsWith("LeverageChain(")
                    && !atomKey.startsWith("ConflictOfInterest(")
                    && !atomKey.startsWith("DoubleAgentRisk(")) continue;
            if (existingAtomKeys.contains(atomKey)) continue;

            CharacterSituation.Source source = atomKey.startsWith("DoubleAgentRisk(")
                    ? CharacterSituation.Source.assassination_threat
                    : CharacterSituation.Source.court_scandal;
            double intensity = SimMath.clamp01(fact.getConfidence() * 0.6);
            String sitId = "sit." + week + "." + situations.size();

            CharacterSituation sit = CharacterSituation.builder()
                    .id(sitId)
                    .source(source)
                    .title("FOL: " + atomKey)
                    .summary(atomKey + " inferred from world facts.")
                    .intensity(intensity)
                    .urgency(0.5)
                    .visibility(0.4)
                    .volatility(0.3)
                    .moralWeight(0.3)
                    .politicalWeight(0.5)
                    .sourcePressureTags(new ArrayList<>(List.of(atomKey)))
                    .affectedCharacterIds(new ArrayList<>())
                    .affectedFactionIds(new ArrayList<>())
                    .affectedRegions(new ArrayList<>())
                    .createdWeek(week)
                    .build();

            situations.add(sit);
            existingAtomKeys.add(atomKey);

            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.SITUATION_CREATED)
                    .severity(intensity)
                    .visibility(0.4)
                    .tags(new ArrayList<>(List.of(atomKey)))
                    .build());
        }
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /**
     * Create a PressurePacket, add it to state, and append a PRESSURE_PACKET_CREATED event.
     * emotionalCharge and volatility are derived from magnitude and urgency.
     */
    private void emit(WorldSimState state,
                      PressurePacket.Source source,
                      double magnitude,
                      double urgency,
                      double visibility,
                      List<String> affectedAgents,
                      List<String> tags,
                      List<String> affectedLocations,
                      List<String> affectedFactions) {
        int week = state.getWeek();
        double emotionalCharge = SimMath.clamp01(magnitude * 0.7 + urgency * 0.3);
        double volatility = SimMath.clamp01(magnitude * 0.5 + 0.2);
        String id = "pp." + week + "." + state.getPressurePackets().size();

        PressurePacket packet = PressurePacket.builder()
                .id(id)
                .source(source)
                .magnitude(magnitude)
                .urgency(urgency)
                .visibility(visibility)
                .emotionalCharge(emotionalCharge)
                .volatility(volatility)
                .createdWeek(week)
                .tags(new ArrayList<>(tags))
                .affectedAgents(new ArrayList<>(affectedAgents))
                .affectedLocations(new ArrayList<>(affectedLocations))
                .affectedFactions(new ArrayList<>(affectedFactions))
                .build();

        state.getPressurePackets().add(packet);

        state.appendEvent(SimEvent.builder()
                .type(SimEvent.Type.PRESSURE_PACKET_CREATED)
                .sourceId(id)
                .severity(magnitude)
                .visibility(visibility)
                .tags(new ArrayList<>(tags))
                .build());
    }

    private CharacterSituation.Source mapPacketSource(PressurePacket packet) {
        return switch (packet.getSource()) {
            case war -> CharacterSituation.Source.war;
            case famine -> CharacterSituation.Source.famine;
            case debt -> CharacterSituation.Source.family_debt;
            case succession -> CharacterSituation.Source.succession;
            case temple -> CharacterSituation.Source.temple_crisis;
            case trade_blockade -> CharacterSituation.Source.trade_blockade;
            case uprising -> CharacterSituation.Source.uprising;
            case corruption -> CharacterSituation.Source.corruption_purge;
            case collapse -> CharacterSituation.Source.collapse;
            case rumor -> CharacterSituation.Source.court_scandal;
            case scheme -> CharacterSituation.Source.court_scandal;
            case relationship -> CharacterSituation.Source.romantic_scandal;
            case deadline -> packet.getUrgency() > 0.8
                    ? CharacterSituation.Source.assassination_threat
                    : CharacterSituation.Source.court_scandal;
        };
    }

    private String regionLabelFromTags(WorldSimState state, List<String> tags, List<String> affectedLocations) {
        for (String tag : tags) {
            if (tag.startsWith("region:")) {
                String rid = tag.substring(7);
                SimRegion r = state.getRegions().get(rid);
                return r != null && r.getName() != null ? r.getName() : rid;
            }
        }
        if (!affectedLocations.isEmpty()) {
            String rid = affectedLocations.get(0);
            SimRegion r = state.getRegions().get(rid);
            return r != null && r.getName() != null ? r.getName() : rid;
        }
        return null;
    }

    private String factionLabelFromContext(WorldSimState state, List<String> tags, List<String> affectedFactions) {
        for (String tag : tags) {
            if (tag.startsWith("faction:")) {
                String fid = tag.substring(8);
                SimFaction f = state.getFactions().get(fid);
                return f != null && f.getName() != null ? f.getName() : fid;
            }
        }
        if (!affectedFactions.isEmpty()) {
            String fid = affectedFactions.get(0);
            SimFaction f = state.getFactions().get(fid);
            return f != null && f.getName() != null ? f.getName() : fid;
        }
        return null;
    }

    private String toTitleCase(String s) {
        if (s == null || s.isEmpty()) return s;
        String[] parts = s.split("[ _]+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) sb.append(part.substring(1).toLowerCase());
        }
        return sb.toString();
    }
}

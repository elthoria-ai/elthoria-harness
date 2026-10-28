package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimMath;
import ai.elthoria.worldsim.model.CollapseState;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * Evaluates collapse stages for primary polity, tracked factions, and noble houses.
 * Port of simulationEngine.ts evaluateCollapseStates (lines 857–1175).
 */
@Component
public class CollapseSystem {

    /** Faction types that are tracked for collapse. */
    private static final Set<String> TRACKED_FACTION_TYPES = Set.of(
            "government", "royal_court", "temple", "military",
            "merchant_guild", "province_government", "noble_house");

    /**
     * Evaluate and update collapse stages for the primary polity, tracked factions,
     * and all noble houses.  Emits stage-change events.
     */
    public void evaluateCollapseStates(WorldSimState state) {
        GameSettings.Faction fs = state.getGameSettings().getFaction();

        // ---- Primary polity ----
        PolityState polity = state.primaryPolity();
        if (polity != null) {
            evaluatePolityCollapse(state, polity, fs);
        }

        // ---- Tracked factions ----
        for (String fid : state.sortedFactionIds()) {
            SimFaction f = state.getFactions().get(fid);
            if (!TRACKED_FACTION_TYPES.contains(f.getType())) {
                continue;
            }
            evaluateFactionCollapse(state, f, polity, fs);
        }

        // ---- Houses ----
        String partyHouseId = state.getParty() != null ? state.getParty().getPartyHouseId() : null;
        for (String hid : state.sortedHouseIds()) {
            SimHouse h = state.getHouses().get(hid);
            evaluateHouseCollapse(state, h, fs, partyHouseId);
        }
    }

    // -----------------------------------------------------------------------

    private void evaluatePolityCollapse(WorldSimState state, PolityState polity, GameSettings.Faction fs) {
        double risk = polity.getCollapseRisk();
        CollapseState.Stage newStage = stageForRisk(risk);
        double pressure = SimMath.clamp01(risk * 0.72 + (1 - polity.getStability()) * 0.28);
        double recoverability = SimMath.clamp01(1 - risk * 0.7 - pressure * 0.2);
        CollapseState.Cause cause = primaryPolityCause(polity);

        CollapseState current = polity.getCollapseState();
        CollapseState.Stage previousStage = current != null ? current.getStage() : null;
        boolean stageChanged = current == null || current.getStage() != newStage;

        CollapseState next = buildCollapseState(
                newStage, previousStage, cause, risk, pressure, recoverability,
                current, state.getWeek());
        polity.setCollapseState(next);

        if (stageChanged && stageRank(newStage) >= stageRank(CollapseState.Stage.Crisis)) {
            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.GOVERNMENT_COLLAPSE_UPDATED)
                    .severity(risk)
                    .visibility(0.45)
                    .targetId(polity.getId())
                    .tags(List.of("collapse", "stage." + newStage.name()))
                    .build());
        }
    }

    private void evaluateFactionCollapse(WorldSimState state, SimFaction f,
                                          PolityState polity, GameSettings.Faction fs) {
        double polityCollapse = polity != null ? polity.getCollapseRisk() : 0.0;
        // Simplified faction risk: sigmoid of key stress factors (spec-defined formula)
        double factionRisk = SimMath.sigmoid(
                fs.getCollapseBaseBias() * 0.8
                + (1 - f.getLegitimacy()) * 0.9
                + f.getDesperation() * 0.8
                + (1 - f.getMorale().getCurrent()) * 0.7
                + (1 - f.getWealth()) * 0.5);

        // Smooth risk using settings bounds
        CollapseState current = f.getCollapseState();
        double oldRisk = current != null ? current.getRisk() : 0.0;
        double smoothedRisk = SimMath.clamp01(
                oldRisk + SimMath.clamp(factionRisk - oldRisk,
                        -fs.getCollapseBaseDecrease(), fs.getCollapseBaseIncrease()));

        CollapseState.Stage newStage = stageForRisk(smoothedRisk);
        double pressure = SimMath.clamp01(smoothedRisk * 0.72 + f.getDesperation() * 0.28);
        double recoverability = SimMath.clamp01(1 - smoothedRisk * 0.7 - pressure * 0.2);

        CollapseState.Stage previousStage = current != null ? current.getStage() : null;
        boolean stageChanged = current == null || current.getStage() != newStage;

        CollapseState next = buildCollapseState(
                newStage, previousStage, CollapseState.Cause.ExternalShock,
                smoothedRisk, pressure, recoverability, current, state.getWeek());
        f.setCollapseState(next);

        if (stageChanged && stageRank(newStage) >= stageRank(CollapseState.Stage.Crisis)) {
            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.FACTION_COLLAPSE_UPDATED)
                    .severity(smoothedRisk)
                    .visibility(0.4)
                    .targetId(f.getId())
                    .tags(List.of("collapse", "stage." + newStage.name()))
                    .build());
        }
    }

    private void evaluateHouseCollapse(WorldSimState state, SimHouse h,
                                        GameSettings.Faction fs, String partyHouseId) {
        // sigmoid(-2.2 + debt*1.6 + scandalExposure*1.1 + (1-wealth)*0.8 + marriagePressure*0.4 + (1-servantLoyalty)*0.4)
        double houseRisk = SimMath.sigmoid(
                -2.2
                + h.getDebt() * 1.6
                + h.getScandalExposure() * 1.1
                + (1 - h.getWealth()) * 0.8
                + h.getMarriagePressure() * 0.4
                + (1 - h.getServantLoyalty()) * 0.4);

        CollapseState current = h.getCollapseState();
        double oldRisk = current != null ? current.getRisk() : 0.0;
        double smoothedRisk = SimMath.clamp01(
                oldRisk + SimMath.clamp(houseRisk - oldRisk,
                        -fs.getCollapseBaseDecrease(), fs.getCollapseBaseIncrease()));

        CollapseState.Stage newStage = stageForRisk(smoothedRisk);
        double pressure = SimMath.clamp01(smoothedRisk * 0.8 + h.getDebt() * 0.2);
        double recoverability = SimMath.clamp01(1 - smoothedRisk * 0.7 - pressure * 0.2);

        CollapseState.Stage previousStage = current != null ? current.getStage() : null;
        boolean stageChanged = current == null || current.getStage() != newStage;

        CollapseState next = buildCollapseState(
                newStage, previousStage, CollapseState.Cause.ExternalShock,
                smoothedRisk, pressure, recoverability, current, state.getWeek());
        h.setCollapseState(next);

        if (stageChanged && stageRank(newStage) >= stageRank(CollapseState.Stage.Crisis)) {
            boolean isPartyHouse = h.getId().equals(partyHouseId);
            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.HOUSE_COLLAPSE_UPDATED)
                    .severity(smoothedRisk)
                    .visibility(isPartyHouse ? 0.5 : 0.35)
                    .targetId(h.getId())
                    .tags(List.of("collapse", "stage." + newStage.name()))
                    .build());
        }

        // Wealth/status decay for Collapsing/Collapsed
        if (newStage == CollapseState.Stage.Collapsing || newStage == CollapseState.Stage.Collapsed) {
            h.setWealth(SimMath.clamp01(h.getWealth() * 0.97));
            h.setStatus(SimMath.clamp01(h.getStatus() * 0.97));
        }
    }

    // -----------------------------------------------------------------------

    /** Map risk value to collapse stage using spec-defined thresholds. */
    private CollapseState.Stage stageForRisk(double risk) {
        if (risk < 0.35) return CollapseState.Stage.Stable;
        if (risk < 0.55) return CollapseState.Stage.Strained;
        if (risk < 0.72) return CollapseState.Stage.Crisis;
        if (risk < 0.88) return CollapseState.Stage.Collapsing;
        return CollapseState.Stage.Collapsed;
    }

    /** Ordinal rank of a collapse stage for threshold comparisons. */
    private int stageRank(CollapseState.Stage stage) {
        return switch (stage) {
            case Stable -> 0;
            case Strained -> 1;
            case Crisis -> 2;
            case Collapsing -> 3;
            case Collapsed -> 4;
        };
    }

    /** Build a CollapseState from computed values, preserving startedWeek/collapsedWeek. */
    private CollapseState buildCollapseState(
            CollapseState.Stage stage, CollapseState.Stage previousStage,
            CollapseState.Cause cause, double risk, double pressure,
            double recoverability, CollapseState previous, int week) {

        Integer startedWeek = previous != null ? previous.getStartedWeek() : null;
        if (startedWeek == null && stageRank(stage) >= stageRank(CollapseState.Stage.Crisis)) {
            startedWeek = week;
        }
        Integer collapsedWeek = previous != null ? previous.getCollapsedWeek() : null;
        if (collapsedWeek == null && stage == CollapseState.Stage.Collapsed) {
            collapsedWeek = week;
        }

        CollapseState cs = new CollapseState();
        cs.setStage(stage);
        cs.setPreviousStage(previousStage);
        cs.setCause(cause);
        cs.setRisk(risk);
        cs.setPressure(pressure);
        cs.setRecoverability(recoverability);
        cs.setStartedWeek(startedWeek);
        cs.setCollapsedWeek(collapsedWeek);
        cs.setLastUpdatedWeek(week);
        return cs;
    }

    /**
     * Determine the dominant collapse cause for the primary polity
     * from a priority-ordered list of threshold checks.
     */
    private CollapseState.Cause primaryPolityCause(PolityState polity) {
        if (polity.getDebt() > 0.6)                        return CollapseState.Cause.DebtDefault;
        if (polity.getLegitimacy() < 0.35)                 return CollapseState.Cause.LegitimacyFailure;
        if (polity.getSuccessionPressure() > 0.5)          return CollapseState.Cause.SuccessionCrisis;
        if (polity.getWarExhaustion() > 0.55)              return CollapseState.Cause.WarExhaustion;
        if (polity.getCommonerSupport() < 0.3)             return CollapseState.Cause.PublicRevolt;
        if (polity.getCorruption() > 0.6)                  return CollapseState.Cause.CorruptionExposure;
        if (polity.getFoodStockpile() < 0.3)               return CollapseState.Cause.ResourceFailure;
        return CollapseState.Cause.ExternalShock;
    }
}

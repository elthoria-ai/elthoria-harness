package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimMath;
import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.GoodsMarket;
import ai.elthoria.worldsim.model.MacroFeedback;
import ai.elthoria.worldsim.model.MacroWorldState;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WarState;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Updates macro-world pressures (wars, trade, famine, plague, refugee),
 * primary-polity financials, and kingdom collapse risk.
 * Port of simulationEngine.ts updateMacroWorld / updateCollapseRisk (lines 206–334).
 */
@Component
public class MacroWorldSystem {

    /**
     * Advance all macro-world pressures for one week.
     * Iteration order over wars is deterministic (sorted by warId).
     */
    public void updateMacroWorld(WorldSimState state, SimRng rng) {
        MacroWorldState macro = state.getMacro();

        // ---- Wars (sorted by warId for determinism) ----
        List<String> sortedWarIds = new ArrayList<>(macro.getActiveWars().keySet());
        sortedWarIds.sort(String::compareTo);

        double avgIntensity = 0.0;
        for (String warId : sortedWarIds) {
            WarState war = macro.getActiveWars().get(warId);
            double momentumShock = rng.rollFloat("sim.macro", warId, "war.momentum") - 0.5;
            double newMomentum = SimMath.clamp01(
                    war.getMomentum() + momentumShock * 0.08 + macro.getWarPrevalence() * 0.02);
            war.setMomentum(newMomentum);
            double newIntensity = SimMath.clamp01(
                    war.getIntensity() + (war.getMomentum() - 0.5) * 0.04);
            war.setIntensity(newIntensity);
            avgIntensity += newIntensity;
        }
        if (!sortedWarIds.isEmpty()) {
            avgIntensity /= sortedWarIds.size();
        }

        macro.setWarPrevalence(SimMath.clamp01(macro.getWarPrevalence() * 0.92 + avgIntensity * 0.08));

        // ---- Snapshot collapse risk before updating polity ----
        PolityState polity = state.primaryPolity();
        double oldCollapseRisk = polity != null ? polity.getCollapseRisk() : 0.0;

        // ---- Macro pressures ----
        double warPrev = macro.getWarPrevalence();
        double famine = macro.getFaminePressure();
        double plague = macro.getPlaguePressure();
        double trade = macro.getTradeConnectivity();
        double refugee = macro.getRefugeePressure();

        macro.setTradeConnectivity(SimMath.moveUnitToward(
                trade,
                SimMath.clamp01(0.84 - warPrev * 0.22 - famine * 0.08 - plague * 0.04 - oldCollapseRisk * 0.08),
                0.025, 0.018));

        macro.setRefugeePressure(SimMath.moveUnitToward(
                refugee,
                SimMath.clamp01(0.07 + warPrev * 0.34 + famine * 0.14 + oldCollapseRisk * 0.08),
                0.026, 0.02));

        // Re-read updated values for dependent calculations
        double newTrade = macro.getTradeConnectivity();
        double newRefugee = macro.getRefugeePressure();

        macro.setFaminePressure(SimMath.moveUnitToward(
                famine,
                SimMath.clamp01(0.08 + (1 - newTrade) * 0.24 + newRefugee * 0.14 + plague * 0.06),
                0.022, 0.018));

        double newFamine = macro.getFaminePressure();

        macro.setPlaguePressure(SimMath.moveUnitToward(
                plague,
                SimMath.clamp01(0.035 + newRefugee * 0.13 + newFamine * 0.1),
                0.018, 0.014));

        macro.setMagicCatastrophePressure(SimMath.clamp01(macro.getMagicCatastrophePressure() * 0.985));

        // ---- Primary-polity financials ----
        if (polity != null) {
            double currentWarPrev = macro.getWarPrevalence();
            double currentFamine = macro.getFaminePressure();
            double currentRefugee = macro.getRefugeePressure();
            double currentTrade = macro.getTradeConnectivity();

            polity.setDebt(SimMath.moveUnitToward(
                    polity.getDebt(),
                    SimMath.clamp01(0.24 + currentWarPrev * 0.32 + currentFamine * 0.12
                            + (1 - polity.getTreasury()) * 0.08),
                    0.022, 0.012));

            polity.setFoodStockpile(SimMath.moveUnitToward(
                    polity.getFoodStockpile(),
                    SimMath.clamp01(0.78 - currentFamine * 0.42 - currentRefugee * 0.16
                            + currentTrade * 0.06),
                    0.014, 0.026));

            polity.setTreasury(SimMath.moveUnitToward(
                    polity.getTreasury(),
                    SimMath.clamp01(0.62 - currentWarPrev * 0.22 - polity.getDebt() * 0.18
                            - currentFamine * 0.08),
                    0.014, 0.022));

            polity.setWarExhaustion(SimMath.moveUnitToward(
                    polity.getWarExhaustion(),
                    SimMath.clamp01(currentWarPrev * 0.78),
                    0.024, 0.012));

            polity.setLegitimacy(SimMath.moveUnitToward(
                    polity.getLegitimacy(),
                    SimMath.clamp01(0.76 - polity.getCorruption() * 0.22 - currentFamine * 0.12
                            - polity.getDebt() * 0.08 - oldCollapseRisk * 0.08),
                    0.012, 0.018));

            polity.setCommonerSupport(SimMath.moveUnitToward(
                    polity.getCommonerSupport(),
                    SimMath.clamp01(0.7 - currentFamine * 0.32 - currentRefugee * 0.18
                            - polity.getDebt() * 0.08),
                    0.014, 0.022));

            polity.setNobleLoyalty(SimMath.moveUnitToward(
                    polity.getNobleLoyalty(),
                    SimMath.clamp01(0.68 - polity.getDebt() * 0.22
                            - polity.getSuccessionPressure() * 0.18 - oldCollapseRisk * 0.08),
                    0.014, 0.018));

            // ---- Collapse risk via settings-weighted sigmoid ----
            GameSettings.Faction fs = state.getGameSettings().getFaction();
            double target = SimMath.sigmoid(
                    fs.getCollapseBaseBias()
                    + fs.getCollapseInstabilityWeight() * (1.0 - polity.getStability())
                    + fs.getCollapseIllegitimacyWeight() * (1.0 - polity.getLegitimacy())
                    + fs.getCollapseDebtWeight() * polity.getDebt()
                    + fs.getCollapseWarExhaustionWeight() * polity.getWarExhaustion()
                    + fs.getCollapseSuccessionWeight() * polity.getSuccessionPressure()
                    + fs.getCollapseCorruptionWeight() * polity.getCorruption()
                    + fs.getCollapseFoodShortageWeight() * (1.0 - polity.getFoodStockpile())
                    + fs.getCollapseNobleDisloyaltyWeight() * (1.0 - polity.getNobleLoyalty())
                    + fs.getCollapseCommonerDiscontentWeight() * (1.0 - polity.getCommonerSupport()));

            double maxIncrease = fs.getCollapseBaseIncrease()
                    + polity.getWarExhaustion() * fs.getCollapseWarIncreaseScale()
                    + polity.getSuccessionPressure() * fs.getCollapseSuccessionIncreaseScale()
                    + (1.0 - polity.getFoodStockpile()) * fs.getCollapseFoodStressIncreaseScale();

            double maxDecrease = fs.getCollapseBaseDecrease()
                    + polity.getAdministrativeCapacity() * fs.getCollapseAdministrativeRecoveryScale()
                    + polity.getLegitimacy() * fs.getCollapseLegitimacyRecoveryScale()
                    + polity.getFoodStockpile() * fs.getCollapseFoodDecreaseScale();

            double oldRisk = polity.getCollapseRisk();
            double newRisk = SimMath.clamp01(
                    oldRisk + SimMath.clamp(target - oldRisk, -maxDecrease, maxIncrease));
            polity.setCollapseRisk(newRisk);

            polity.setStability(SimMath.clamp01(polity.getStability() * 0.94 + (1 - newRisk) * 0.06));
            macro.setContinentStability(
                    SimMath.clamp01(macro.getContinentStability() * 0.95 + polity.getStability() * 0.05));

            // ---- Threshold-crossing events ----
            if (SimMath.crossed(oldCollapseRisk, newRisk, 0.65)) {
                state.appendEvent(SimEvent.builder()
                        .type(SimEvent.Type.MACRO_EVENT)
                        .targetId(polity.getId())
                        .severity(newRisk)
                        .visibility(0.5)
                        .tags(List.of("collapse", "royal_authority_weakens"))
                        .build());
            }
            if (SimMath.crossed(oldCollapseRisk, newRisk, 0.8)) {
                state.appendEvent(SimEvent.builder()
                        .type(SimEvent.Type.MACRO_EVENT)
                        .targetId(polity.getId())
                        .severity(newRisk)
                        .visibility(0.58)
                        .tags(List.of("collapse", "provincial_lords_defy_capital"))
                        .build());
            }
        }
    }

    /**
     * Fold MacroFeedback accumulators into macro/polity/factions/settlements,
     * then clear them.  Emits MACRO_FEEDBACK_APPLIED when any |x| > 0.01.
     */
    public void applyMacroFeedback(WorldSimState state, SimRng rng) {
        MacroFeedback fb = state.getFeedback();
        MacroWorldState macro = state.getMacro();
        PolityState polity = state.primaryPolity();
        Map<String, Double> acc = fb.getAccumulators();

        double maxAbs = 0.0;
        boolean anySignificant = false;

        for (Map.Entry<String, Double> entry : acc.entrySet()) {
            double x = entry.getValue();
            if (Math.abs(x) > 0.01) {
                anySignificant = true;
                if (Math.abs(x) > maxAbs) {
                    maxAbs = Math.abs(x);
                }
            }
        }

        // commonerUnrestPressure
        double commonerUnrest = fb.get("commonerUnrestPressure");
        if (polity != null) {
            polity.setCommonerSupport(SimMath.clamp01(
                    polity.getCommonerSupport() - commonerUnrest * 0.05));
        }
        for (String rid : state.sortedRegionIds()) {
            SimRegion r = state.getRegions().get(rid);
            r.setLocalUnrest(SimMath.clamp01(r.getLocalUnrest() + commonerUnrest * 0.03));
        }

        // gossipHeatPressure
        double gossipHeat = fb.get("gossipHeatPressure");
        for (String rid : state.sortedRegionIds()) {
            SimRegion r = state.getRegions().get(rid);
            r.setLocalGossipHeat(SimMath.clamp01(r.getLocalGossipHeat() + gossipHeat * 0.04));
        }

        // royalLegitimacyPressure
        double royalLegit = fb.get("royalLegitimacyPressure");
        if (polity != null) {
            polity.setLegitimacy(SimMath.clamp01(polity.getLegitimacy() - royalLegit * 0.05));
        }

        // templeAuthorityPressure
        double templeAuth = fb.get("templeAuthorityPressure");
        if (polity != null) {
            polity.setTempleSupport(SimMath.clamp01(polity.getTempleSupport() - templeAuth * 0.04));
        }

        // militaryMoralePressure → first military faction morale fatigue
        double militaryMorale = fb.get("militaryMoralePressure");
        for (String fid : state.sortedFactionIds()) {
            SimFaction f = state.getFactions().get(fid);
            if ("military".equals(f.getType())) {
                SimFaction.MoraleProfile mp = f.getMorale();
                mp.setFatigue(SimMath.clamp01(mp.getFatigue() + militaryMorale * 0.05));
                break;
            }
        }

        // merchantConfidencePressure
        double merchantConf = fb.get("merchantConfidencePressure");
        macro.getKingdomEconomy().setMarketIntegration(
                SimMath.clamp01(macro.getKingdomEconomy().getMarketIntegration() - merchantConf * 0.03));

        // medicineScarcityPressure
        double medicineScarcity = fb.get("medicineScarcityPressure");
        GoodsMarket medMarket = macro.getKingdomEconomy().getGoods().get("medicine");
        if (medMarket != null) {
            medMarket.setScarcity(SimMath.clamp01(medMarket.getScarcity() + medicineScarcity * 0.05));
        }

        // magicInstabilityPressure
        double magicInstab = fb.get("magicInstabilityPressure");
        macro.setMagicCatastrophePressure(
                SimMath.clamp01(macro.getMagicCatastrophePressure() + magicInstab * 0.04));

        // informationDiscoveryPressure → all factions informationNetwork +x*0.01 capped
        double infoDisc = fb.get("informationDiscoveryPressure");
        double infoCap = state.getGameSettings().getWorld().getFactionReactionPressureSoftCap();
        for (String fid : state.sortedFactionIds()) {
            SimFaction f = state.getFactions().get(fid);
            f.setInformationNetwork(SimMath.clamp01(
                    Math.min(infoCap, f.getInformationNetwork() + infoDisc * 0.01)));
        }

        if (anySignificant) {
            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.MACRO_FEEDBACK_APPLIED)
                    .severity(maxAbs)
                    .visibility(0.1)
                    .tags(List.of("macro_feedback"))
                    .build());
        }

        fb.clear();
    }
}

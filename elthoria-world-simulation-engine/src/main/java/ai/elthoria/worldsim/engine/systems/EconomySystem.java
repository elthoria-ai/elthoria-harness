package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimMath;
import ai.elthoria.worldsim.model.GoodsMarket;
import ai.elthoria.worldsim.model.KingdomEconomy;
import ai.elthoria.worldsim.model.MacroWorldState;
import ai.elthoria.worldsim.model.Season;
import ai.elthoria.worldsim.model.SimKeys;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Updates regional economies, settlement development, and the kingdom-wide goods markets.
 * Port of simulationEngine.ts updateRegionalEconomies (lines 336–387) and updateKingdomEconomy,
 * plus settlementDevelopment.ts settlement update.
 */
@Component
public class EconomySystem {

    /**
     * Update all regional economies, settlements, and kingdom economy for one week.
     * Regions and settlements iterated in sorted-id order for determinism.
     */
    public void updateRegionalEconomies(WorldSimState state) {
        MacroWorldState macro = state.getMacro();
        KingdomEconomy ke = macro.getKingdomEconomy();

        double warPrev = macro.getWarPrevalence();
        double famine = macro.getFaminePressure();
        double plague = macro.getPlaguePressure();
        double refugee = macro.getRefugeePressure();

        // ---- Per-region pass ----
        for (String rid : state.sortedRegionIds()) {
            SimRegion r = state.getRegions().get(rid);

            double tradeAccess = SimMath.clamp01(macro.getTradeConnectivity() * (1 - r.getDevastation() * 0.35));

            // Supplies
            r.setGrainSupply(SimMath.clamp01(
                    r.getHarvestQuality() * (1 - r.getDevastation()) * tradeAccess * (1 - famine)));
            r.setLuxurySupply(SimMath.clamp01(tradeAccess * (1 - warPrev * 0.4)));
            r.setMedicineSupply(SimMath.clamp01(tradeAccess * (1 - plague * 0.5)));

            // Prices  — demand for grain uses population proxy; luxury uses noblePresence; medicine uses plague
            double grainDemand = 0.55 + famine * 0.3;
            double luxuryDemand = 0.35 + r.getNoblePresence() * 0.2;
            double medicineDemand = 0.4 + plague * 0.4;

            r.setGrainPrice(updatePrice(r.getGrainPrice(), grainDemand, r.getGrainSupply()));
            r.setLuxuryPrice(updatePrice(r.getLuxuryPrice(), luxuryDemand, r.getLuxurySupply()));
            r.setMedicinePrice(updatePrice(r.getMedicinePrice(), medicineDemand, r.getMedicineSupply()));

            // Climate-based harvest-quality drift
            double climateTarget;
            String climate = r.getClimate();
            if ("arctic".equals(climate) || "cold".equals(climate)) {
                climateTarget = 0.45;
            } else if ("tropical".equals(climate)) {
                climateTarget = 0.6;
            } else if ("arid".equals(climate)) {
                climateTarget = 0.4;
            } else {
                climateTarget = 0.65;
            }
            // Seasonal adjustment
            Season season = state.getSeason();
            if (season == Season.WINTER) {
                climateTarget = climateTarget - 0.1;
            } else if (season == Season.SUMMER) {
                climateTarget = climateTarget + 0.05;
            }
            r.setHarvestQuality(SimMath.moveUnitToward(r.getHarvestQuality(), climateTarget, 0.01, 0.01));

            // Local unrest
            r.setLocalUnrest(SimMath.clamp01(
                    r.getLocalUnrest() * 0.9 + r.getGrainPrice() * 0.06 + r.getRefugeeFlow() * 0.04));

            // Refugee flow tracks macro pressure
            r.setRefugeeFlow(SimMath.moveUnitToward(r.getRefugeeFlow(), refugee, 0.02, 0.02));

            // Region economy: per-good markets for dominantSpecialties
            SimRegion.Economy eco = r.getEconomy();
            for (String goodKey : eco.getDominantSpecialties()) {
                GoodsMarket gm = eco.getGoods().computeIfAbsent(goodKey, k -> new GoodsMarket());
                double production = SimMath.clamp01(0.4 + eco.getProductivity() * 0.4);
                gm.setSupply(SimMath.moveUnitToward(gm.getSupply(), production, 0.02, 0.02));
                gm.setPrice(updatePrice(gm.getPrice(), gm.getDemand(), gm.getSupply()));
                gm.setProduction(production);
            }
            eco.setLogisticsAccess(SimMath.moveUnitToward(eco.getLogisticsAccess(), macro.getTradeConnectivity(), 0.02, 0.02));
            eco.setWageIndex(SimMath.moveUnitToward(eco.getWageIndex(), ke.getWageIndex(), 0.02, 0.02));
        }

        // ---- Settlements pass ----
        for (String sid : state.sortedSettlementIds()) {
            SimSettlement s = state.getSettlements().get(sid);
            SimRegion r = state.getRegions().get(s.getRegionId());

            // Development
            double devBonus = (s.getMarketAccess() + s.getRoadAccess() + s.getEducationAccess()) / 3.0 * 0.004;
            double devPenalty = s.getUnrestRisk() * 0.003;
            s.setDevelopmentLevel(SimMath.clamp01(s.getDevelopmentLevel() + devBonus - devPenalty));

            // Modernity
            s.setModernityLevel(SimMath.moveUnitToward(
                    s.getModernityLevel(), s.getDevelopmentLevel() * 0.9, 0.005, 0.005));

            // Unrest risk (self-referencing)
            double regionUnrest = r != null ? r.getLocalUnrest() : 0.0;
            s.setUnrestRisk(SimMath.clamp01(
                    s.getUnrestRisk() * 0.9 + regionUnrest * 0.08 + s.getCostOfLiving() * 0.02));

            // Gossip density
            double regionGossip = r != null ? r.getLocalGossipHeat() : 0.0;
            s.setGossipDensity(SimMath.clamp01(s.getGossipDensity() * 0.95 + regionGossip * 0.05));
        }

        // ---- Kingdom economy ----
        updateKingdomEconomy(state);
    }

    // -----------------------------------------------------------------------

    private void updateKingdomEconomy(WorldSimState state) {
        MacroWorldState macro = state.getMacro();
        KingdomEconomy ke = macro.getKingdomEconomy();
        double warPrev = macro.getWarPrevalence();
        double famine = macro.getFaminePressure();
        double plague = macro.getPlaguePressure();
        double magic = macro.getMagicCatastrophePressure();

        // Ensure all 12 goods markets exist
        for (String goodKey : SimKeys.GOODS) {
            ke.getGoods().computeIfAbsent(goodKey, k -> new GoodsMarket());
        }

        // Update each goods market
        double totalDemand = 0.0;
        double totalSupply = 0.0;
        int count = 0;

        for (String goodKey : SimKeys.GOODS) {
            GoodsMarket gm = ke.getGoods().get(goodKey);
            double demand = computeGoodsDemand(goodKey, famine, plague, magic, warPrev);
            double targetSupply = gm.getProduction() * (0.6 + ke.getLogisticsQuality() * 0.4);
            gm.setDemand(demand);
            gm.setSupply(SimMath.moveUnitToward(gm.getSupply(), targetSupply, 0.03, 0.03));
            gm.setPrice(updatePrice(gm.getPrice(), demand, gm.getSupply()));
            gm.setScarcity(SimMath.clamp01(demand - gm.getSupply() + 0.2));
            totalDemand += demand;
            totalSupply += gm.getSupply();
            count++;
        }
        double demandAvg = count > 0 ? totalDemand / count : 0.5;
        double supplyAvg = count > 0 ? totalSupply / count : 0.5;

        // Aggregate region economy productivity
        List<Double> regionProductivities = new ArrayList<>();
        for (String rid : state.sortedRegionIds()) {
            regionProductivities.add(state.getRegions().get(rid).getEconomy().getProductivity());
        }
        double avgRegionProductivity = SimMath.average(regionProductivities);
        ke.setProductivity(SimMath.moveUnitToward(ke.getProductivity(), avgRegionProductivity, 0.01, 0.01));

        ke.setLogisticsQuality(SimMath.moveUnitToward(
                ke.getLogisticsQuality(), macro.getTradeConnectivity() * 0.9, 0.01, 0.01));

        // Education / technology slow drift scaled by average settlement educationAccess
        double avgSettlementEdAccess = 0.0;
        int settlementCount = state.sortedSettlementIds().size();
        if (settlementCount > 0) {
            for (String sid : state.sortedSettlementIds()) {
                avgSettlementEdAccess += state.getSettlements().get(sid).getEducationAccess();
            }
            avgSettlementEdAccess /= settlementCount;
        }
        ke.setEducationLevel(SimMath.clamp01(ke.getEducationLevel() + 0.0005 * avgSettlementEdAccess));
        ke.setTechnologyLevel(SimMath.clamp01(ke.getTechnologyLevel() + 0.0005 * avgSettlementEdAccess));

        // Security level
        List<Double> regionUnrests = new ArrayList<>();
        for (String rid : state.sortedRegionIds()) {
            regionUnrests.add(state.getRegions().get(rid).getLocalUnrest());
        }
        double avgUnrest = SimMath.average(regionUnrests);
        ke.setSecurityLevel(SimMath.moveUnitToward(
                ke.getSecurityLevel(),
                SimMath.clamp01(1.0 - warPrev * 0.5 - avgUnrest * 0.3),
                0.01, 0.01));

        // Wage index via labor
        ke.setWageIndex(SimMath.clamp01(ke.getWageIndex() * 0.94 + (demandAvg - supplyAvg + 0.5) * 0.06));
    }

    /**
     * Base demand for a kingdom-level goods key.
     * 0.45 plus a good-specific pressure modifier.
     */
    private double computeGoodsDemand(String key, double famine, double plague, double magic, double warPrev) {
        double base = 0.45;
        return switch (key) {
            case "grain" -> base + famine * 0.4;
            case "medicine" -> base + plague * 0.45;
            case "manaCrystals" -> base + magic * 0.3;
            case "luxuryGoods" -> base - warPrev * 0.2;
            case "iron", "timber", "stone" -> base + warPrev * 0.25;
            default -> base;
        };
    }

    /**
     * Price update formula as specified: weighted blend of old price and a
     * supply/demand balance proxy.
     * {@code clamp01(old*0.7 + clamp01(0.5 + (demand-supply)*0.6)*0.3)}
     */
    private double updatePrice(double oldPrice, double demand, double supply) {
        return SimMath.clamp01(oldPrice * 0.7 + SimMath.clamp01(0.5 + (demand - supply) * 0.6) * 0.3);
    }
}

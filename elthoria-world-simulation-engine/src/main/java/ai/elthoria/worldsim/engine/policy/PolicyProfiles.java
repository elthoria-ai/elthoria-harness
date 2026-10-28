package ai.elthoria.worldsim.engine.policy;

import ai.elthoria.worldsim.engine.SimMath;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.PolicyProfile;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.TableOracleState;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Derives a behavioral PolicyProfile for an agent from traits, needs, role, and
 * faction type — structural port of policyProfiles.ts. Deterministic (no rolls).
 */
public final class PolicyProfiles {

    private PolicyProfiles() {
    }

    public static PolicyProfile forAgent(WorldSimState state, SimAgent agent) {
        List<String> rationale = new ArrayList<>();

        double ambition = agent.trait("ambition");
        double cowardice = agent.trait("cowardice");
        double cruelty = agent.trait("cruelty");
        double curiosity = agent.trait("curiosity");
        double discipline = agent.trait("discipline");
        double dutyBias = agent.trait("dutyBias");
        double empathy = agent.trait("empathy");
        double opportunism = agent.trait("opportunism");
        double piety = agent.trait("piety");
        double pride = agent.trait("pride");

        PolicyProfile profile = PolicyProfile.builder()
                .riskTolerance(clamp01(0.25 + ambition * 0.35 + opportunism * 0.25 - cowardice * 0.35))
                .violenceTolerance(clamp01(cruelty * 0.7 + ambition * 0.15 - empathy * 0.25))
                .secrecyBias(clamp01(0.2 + agent.skill("stealth") * 0.4 + discipline * 0.2 - pride * 0.15))
                .compassion(clamp01(empathy * 0.75 + piety * 0.2))
                .chaosTolerance(clamp01(0.15 + curiosity * 0.3 + opportunism * 0.3 - discipline * 0.25))
                .directness(clamp01(0.3 + pride * 0.3 + ambition * 0.2 - agent.skill("stealth") * 0.25))
                .economicBias(clamp01(0.2 + agent.skill("commerce") * 0.5 + agent.need("wealth") * 0.25))
                .factionLoyalty(clamp01(0.25 + dutyBias * 0.45 + (agent.getFactionId() != null ? 0.15 : 0.0)))
                .informationBias(clamp01(0.2 + curiosity * 0.35 + agent.skill("intelligence") * 0.3))
                .socialBias(clamp01(0.2 + agent.skill("charisma") * 0.4 + agent.skill("etiquette") * 0.25))
                .pacingBias(0.5)
                .partyProtection(partyProtectionFor(agent))
                .build();

        applyFactionFlavor(state, agent, profile, rationale);

        String drive = dominantDrive(agent);
        profile.setPrimaryDrive(drive);
        profile.setLabel(labelFor(agent, drive, profile));
        rationale.add("drive=" + drive);
        rationale.add("role=" + agent.getRole());
        profile.setRationale(rationale);
        return profile;
    }

    private static double partyProtectionFor(SimAgent agent) {
        AgentRole role = agent.getRole();
        double base = switch (role) {
            case PARTY -> 1.0;
            case ALLY, FAMILY -> 0.75;
            case QUEST_TARGET -> 0.55;
            case FACTION_HEAD, SIDE_NPC -> 0.35;
            case RIVAL -> 0.2;
            case ANTAGONIST_CANDIDATE -> 0.08;
        };
        double predisposition = agent.getContinuity() != null
                ? agent.getContinuity().getPartyPredispositionScore() : 0.0;
        return clamp01(base + predisposition * 0.15);
    }

    private static void applyFactionFlavor(WorldSimState state, SimAgent agent,
                                           PolicyProfile profile, List<String> rationale) {
        SimFaction faction = agent.getFactionId() != null ? state.getFactions().get(agent.getFactionId()) : null;
        Map<String, Double> axes = new LinkedHashMap<>();
        if (faction != null) {
            String type = faction.getType() == null ? "guild" : faction.getType();
            rationale.add("faction=" + type);
            switch (type) {
                case "spy_network", "information_brokerage" -> {
                    axes.put("spycraft", 0.85);
                    axes.put("counterintelligence", 0.7);
                    axes.put("informationVerification", 0.6);
                    profile.setSecrecyBias(clamp01(profile.getSecrecyBias() + 0.2));
                    profile.setInformationBias(clamp01(profile.getInformationBias() + 0.2));
                }
                case "criminal_network" -> {
                    axes.put("betrayalReadiness", 0.6);
                    axes.put("witnessControl", 0.7);
                    axes.put("corruptionTolerance", 0.85);
                    profile.setViolenceTolerance(clamp01(profile.getViolenceTolerance() + 0.2));
                }
                case "temple" -> {
                    axes.put("legalism", 0.6);
                    axes.put("institutionalLoyalty", 0.7);
                    axes.put("publicLegibility", 0.65);
                    profile.setCompassion(clamp01(profile.getCompassion() + 0.15));
                }
                case "military" -> {
                    axes.put("orderCompliance", 0.8);
                    axes.put("institutionalLoyalty", 0.75);
                    profile.setDirectness(clamp01(profile.getDirectness() + 0.2));
                }
                case "merchant_guild", "guild", "creditor_circle" -> {
                    axes.put("debtLeverage", 0.7);
                    axes.put("patronageReliance", 0.55);
                    profile.setEconomicBias(clamp01(profile.getEconomicBias() + 0.25));
                }
                case "royal_court", "government", "province_government", "legal_office" -> {
                    axes.put("legalism", 0.7);
                    axes.put("jurisdictionalAggression", 0.55);
                    axes.put("publicLegibility", 0.6);
                    profile.setFactionLoyalty(clamp01(profile.getFactionLoyalty() + 0.1));
                }
                case "academy", "mage_tower" -> {
                    axes.put("informationVerification", 0.7);
                    profile.setInformationBias(clamp01(profile.getInformationBias() + 0.2));
                }
                case "noble_house", "vassal_network", "household_staff" -> {
                    axes.put("patronageReliance", 0.6);
                    axes.put("reputationHunger", 0.55);
                }
                default -> axes.put("reputationHunger", 0.4);
            }
            profile.setFactionLoyalty(clamp01(profile.getFactionLoyalty()
                    + faction.getMorale().getLoyalty() * 0.1));
        }
        if (agent.getRole() == AgentRole.ANTAGONIST_CANDIDATE) {
            axes.put("betrayalReadiness", Math.max(axes.getOrDefault("betrayalReadiness", 0.0), 0.55));
            axes.put("evidenceDiscipline", 0.6);
        }
        profile.setExtendedAxes(new TreeMap<>(axes));
    }

    private static String dominantDrive(SimAgent agent) {
        Map<String, Double> needs = new TreeMap<>(agent.getNeeds());
        String best = "stability";
        double bestValue = 0.45;
        for (Map.Entry<String, Double> entry : needs.entrySet()) {
            if (entry.getValue() != null && entry.getValue() > bestValue) {
                best = entry.getKey();
                bestValue = entry.getValue();
            }
        }
        return best;
    }

    private static String labelFor(SimAgent agent, String drive, PolicyProfile profile) {
        String temperament;
        if (profile.getViolenceTolerance() > 0.6) {
            temperament = "Ruthless";
        } else if (profile.getSecrecyBias() > 0.65) {
            temperament = "Covert";
        } else if (profile.getCompassion() > 0.65) {
            temperament = "Benevolent";
        } else if (profile.getRiskTolerance() > 0.65) {
            temperament = "Bold";
        } else if (profile.getEconomicBias() > 0.6) {
            temperament = "Mercantile";
        } else {
            temperament = "Measured";
        }
        String focus = switch (drive) {
            case "revenge" -> "Avenger";
            case "wealth" -> "Accumulator";
            case "status" -> "Climber";
            case "security" -> "Guardian";
            case "legitimacy" -> "Claimant";
            case "affection" -> "Devotee";
            case "autonomy" -> "Freeholder";
            case "certainty" -> "Schemer";
            default -> "Steward";
        };
        return temperament + " " + focus;
    }

    /**
     * Chaos factor for arbitration: profile chaos moderated by world volatility, then
     * shifted by the table oracle's global Mythic chaos factor (signed around chaos 5,
     * so the default oracle leaves temperaments untouched).
     */
    public static double chaosFactor(WorldSimState state, PolicyProfile profile, double roll) {
        double worldVolatility = SimMath.clamp01(
                state.getMacro().getWarPrevalence() * 0.4
                        + state.getMacro().getFaminePressure() * 0.3
                        + (state.primaryPolity() != null ? state.primaryPolity().getCollapseRisk() * 0.3 : 0.0));
        double chaos = SimMath.clamp01(
                profile.getChaosTolerance() * 0.55 + worldVolatility * 0.25 + roll * 0.2);

        TableOracleState oracle = state.getTableOracle();
        GameSettings settings = state.getGameSettings();
        GameSettings.Oracle oracleSettings = settings != null ? settings.getOracle() : null;
        if (oracle != null && oracleSettings != null && oracleSettings.isEnabled()) {
            chaos = SimMath.clamp01(chaos
                    + (oracle.chaosNorm() - 0.5) * oracleSettings.getChaosDecisionWeight());
        }
        return chaos;
    }
}

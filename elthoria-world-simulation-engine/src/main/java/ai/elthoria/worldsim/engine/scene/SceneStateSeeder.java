package ai.elthoria.worldsim.engine.scene;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.EntityState;
import ai.elthoria.worldsim.model.GlobalWorldState;
import ai.elthoria.worldsim.model.HiddenTracker;
import ai.elthoria.worldsim.model.LocationState;
import ai.elthoria.worldsim.model.OpenSchemaDimension;
import ai.elthoria.worldsim.model.OpenSchemaDimension.Changeability;
import ai.elthoria.worldsim.model.OpenSchemaProfile;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/**
 * Bootstraps the EvolvingWorld state layers (arXiv:2607.17250 §3.3.1) from whatever the
 * simulation already has.
 *
 * <p>The paper derives initial profiles, hidden trackers, global state and location states by
 * running an extraction LLM over a book. We have something better for our purposes: a fully
 * populated numeric world. So seeding is a projection — traits become disposition prose,
 * settlement type becomes a set of physical entities, macro state becomes global dimensions —
 * and the schema stays open, because any lore-intake or campaign sync can add dimensions the
 * seeder never wrote.
 *
 * <p>Seeding is idempotent and lazy: it runs per-agent and per-location on first use, so
 * existing saved simulations pick up the scene layer without a migration.
 */
@Component
public class SceneStateSeeder {

    private static final String MODULE = "sceneSeed";

    // -----------------------------------------------------------------------
    // Characters
    // -----------------------------------------------------------------------

    /** Derive an open-schema profile from the agent's numeric vectors, once. */
    public void ensureProfile(WorldSimState state, SimAgent agent) {
        if (agent == null) {
            return;
        }
        if (agent.getProfile() == null) {
            agent.setProfile(new OpenSchemaProfile());
        }
        OpenSchemaProfile profile = agent.getProfile();
        if (profile.isSeeded()) {
            return;
        }
        int week = state.getWeek();

        // Anchors: structural facts simulation must never rewrite.
        put(profile, "name", agent.getName(), Changeability.Anchor, week);
        put(profile, "standing", standingOf(state, agent), Changeability.Anchor, week);

        // Slow: who they are underneath.
        put(profile, "temperament", temperamentOf(agent), Changeability.Slow, week);
        put(profile, "core_drive", coreDriveOf(agent), Changeability.Slow, week);
        put(profile, "loyalty", loyaltyOf(state, agent), Changeability.Slow, week);

        // Moderate: how they are currently positioned.
        put(profile, "competence", competenceOf(agent), Changeability.Moderate, week);
        put(profile, "standing_pressure", pressureProseOf(agent), Changeability.Moderate, week);

        // Fast: what is true this week.
        put(profile, "mood", moodOf(agent), Changeability.Fast, week);
        put(profile, "immediate_intent", intentOf(agent), Changeability.Fast, week);

        profile.setSpeechMarkers(speechMarkersOf(agent));
        profile.setShortDescription(shortDescriptionOf(state, agent));
        profile.setLastUpdatedWeek(week);
        profile.setSeeded(true);
    }

    private String standingOf(WorldSimState state, SimAgent agent) {
        StringBuilder sb = new StringBuilder();
        sb.append(switch (agent.getRole()) {
            case PARTY -> "Bound to the party's fortunes";
            case FAMILY -> "Kin to someone who matters";
            case FACTION_HEAD -> "Head of a faction";
            case RIVAL -> "A standing rival";
            case ALLY -> "An ally, so far";
            case ANTAGONIST_CANDIDATE -> "Positioned to become a problem";
            case QUEST_TARGET -> "The subject of work the party has taken";
            default -> "One of the region's own";
        });
        SimFaction faction = agent.getFactionId() != null
                ? state.getFactions().get(agent.getFactionId()) : null;
        if (faction != null && faction.getName() != null) {
            sb.append(", tied to ").append(faction.getName());
        }
        return sb.append('.').toString();
    }

    private String temperamentOf(SimAgent agent) {
        List<String> parts = new ArrayList<>();
        if (agent.trait("pride") > 0.6) parts.add("proud");
        if (agent.trait("cowardice") > 0.6) parts.add("risk-averse");
        if (agent.trait("cruelty") > 0.6) parts.add("willing to be cruel");
        if (agent.trait("empathy") > 0.6) parts.add("quick to sympathy");
        if (agent.trait("discipline") > 0.6) parts.add("disciplined");
        if (agent.trait("curiosity") > 0.6) parts.add("incurably curious");
        if (agent.trait("piety") > 0.6) parts.add("devout");
        if (parts.isEmpty()) parts.add("even-tempered");
        return capitalize(String.join(", ", parts)) + ".";
    }

    private String coreDriveOf(SimAgent agent) {
        String need = dominant(agent.getNeeds(), "security");
        return switch (need) {
            case "status" -> "Wants to be counted among those who matter.";
            case "wealth" -> "Wants money enough to stop counting it.";
            case "revenge" -> "Carries a debt of injury they intend to collect.";
            case "legitimacy" -> "Wants their claim acknowledged out loud.";
            case "affection" -> "Wants someone in their corner who cannot be bought.";
            case "autonomy" -> "Wants out from under someone else's hand.";
            case "certainty" -> "Wants to stop guessing what happens next.";
            case "stress" -> "Is running closer to their limit than they admit.";
            default -> "Wants to get through the season intact.";
        };
    }

    private String loyaltyOf(WorldSimState state, SimAgent agent) {
        if (agent.getFactionId() != null) {
            SimFaction faction = state.getFactions().get(agent.getFactionId());
            if (faction != null && faction.getName() != null) {
                return "Answers to " + faction.getName()
                        + (agent.trait("dutyBias") > 0.6 ? ", and means it." : ", for now.");
            }
        }
        if (agent.getHouseId() != null) {
            return "Answers to their house before anyone else.";
        }
        return "Answers to themselves.";
    }

    private String competenceOf(SimAgent agent) {
        String skill = dominant(agent.getSkills(), "resilience");
        double level = agent.skill(skill);
        String band = level > 0.7 ? "genuinely good at" : level > 0.45 ? "competent at" : "passable at";
        return capitalize(band) + " " + humanize(skill) + ".";
    }

    private String pressureProseOf(SimAgent agent) {
        double stress = agent.need("stress");
        if (stress > 0.65) return "Under visible strain; people have started to notice.";
        if (stress > 0.4) return "Carrying more than they let on.";
        return "Holding steady.";
    }

    private String moodOf(SimAgent agent) {
        if (agent.need("stress") > 0.65) return "Frayed.";
        if (agent.need("revenge") > 0.6) return "Nursing a grievance.";
        if (agent.resource("reputation") > 0.65) return "Buoyant.";
        return "Guarded.";
    }

    private String intentOf(SimAgent agent) {
        if (!agent.getGoals().isEmpty() && agent.getGoals().get(0).getGoalId() != null) {
            return "Pursuing " + humanize(agent.getGoals().get(0).getGoalId()) + ".";
        }
        return "Waiting to see which way the week breaks.";
    }

    private List<String> speechMarkersOf(SimAgent agent) {
        List<String> markers = new ArrayList<>();
        if (agent.skill("etiquette") > 0.6) markers.add("formal");
        else if (agent.skill("etiquette") < 0.35) markers.add("blunt");
        if (agent.skill("charisma") > 0.6) markers.add("persuasive");
        if (agent.trait("pride") > 0.6) markers.add("never concedes first");
        if (agent.trait("cowardice") > 0.6) markers.add("hedges");
        if (agent.skill("politics") > 0.6) markers.add("speaks in implications");
        if (markers.isEmpty()) markers.add("plainspoken");
        return markers;
    }

    private String shortDescriptionOf(WorldSimState state, SimAgent agent) {
        return agent.getName() + " — " + standingOf(state, agent) + " " + moodOf(agent);
    }

    // -----------------------------------------------------------------------
    // Groups (factions and houses as acting units)
    // -----------------------------------------------------------------------

    /**
     * Derive an open-schema profile for a faction or house, once. Group ids are the same
     * {@code "faction:"} / {@code "house:"} keys the turn orchestrator forms blocs under, so a
     * bloc that acts in a scene resolves straight to the thing that owns the consequence.
     *
     * <p>Returns the profile, or {@code null} when the id names nothing that has its own story.
     */
    public OpenSchemaProfile ensureGroupProfile(WorldSimState state, String groupId) {
        SimFaction faction = factionOf(state, groupId);
        SimHouse house = houseOf(state, groupId);
        if (faction == null && house == null) {
            return null;
        }
        OpenSchemaProfile profile = faction != null ? faction.getProfile() : house.getProfile();
        if (profile == null) {
            profile = new OpenSchemaProfile();
            if (faction != null) {
                faction.setProfile(profile);
            } else {
                house.setProfile(profile);
            }
        }
        if (profile.isSeeded()) {
            return profile;
        }
        int week = state.getWeek();

        if (faction != null) {
            put(profile, "name", faction.getName(), Changeability.Anchor, week);
            put(profile, "kind", capitalize(humanize(faction.getType())) + ".",
                    Changeability.Anchor, week);
            put(profile, "creed", creedOf(faction), Changeability.Slow, week);
            put(profile, "standing", factionStandingOf(faction), Changeability.Slow, week);
            put(profile, "cohesion", cohesionOf(faction), Changeability.Moderate, week);
            put(profile, "posture", postureOf(faction), Changeability.Moderate, week);
            put(profile, "mood", factionMoodOf(faction), Changeability.Fast, week);
            put(profile, "immediate_intent", factionIntentOf(faction), Changeability.Fast, week);
            profile.setShortDescription(faction.getName() + " — " + creedOf(faction)
                    + " " + cohesionOf(faction));
        } else {
            put(profile, "name", house.getName(), Changeability.Anchor, week);
            put(profile, "kind", "A house, judged by what it can still pay for.",
                    Changeability.Anchor, week);
            put(profile, "creed", houseCreedOf(house), Changeability.Slow, week);
            put(profile, "standing", houseStandingOf(house), Changeability.Slow, week);
            put(profile, "cohesion", houseCohesionOf(house), Changeability.Moderate, week);
            put(profile, "posture", housePostureOf(house), Changeability.Moderate, week);
            put(profile, "mood", houseMoodOf(house), Changeability.Fast, week);
            put(profile, "immediate_intent", houseIntentOf(house), Changeability.Fast, week);
            profile.setShortDescription(house.getName() + " — " + houseStandingOf(house)
                    + " " + houseMoodOf(house));
        }
        profile.setLastUpdatedWeek(week);
        profile.setSeeded(true);
        return profile;
    }

    /**
     * Seed every faction and house, not just the ones that happened into a scene. A group has an
     * identity whether or not its people met this week, and the quiet ones are often the ones the
     * party has not reached yet — reading them as blank would be worse than reading them as they
     * stand. Idempotent, so this costs one flag check per group after the first week.
     */
    public void ensureGroupProfiles(WorldSimState state) {
        for (String factionId : new TreeSet<>(state.getFactions().keySet())) {
            ensureGroupProfile(state, "faction:" + factionId);
        }
        for (String houseId : new TreeSet<>(state.getHouses().keySet())) {
            ensureGroupProfile(state, "house:" + houseId);
        }
    }

    /** The hidden tracker for a group id, or {@code null} when the id names nothing. */
    public HiddenTracker groupTracker(WorldSimState state, String groupId) {
        SimFaction faction = factionOf(state, groupId);
        if (faction != null) {
            if (faction.getHiddenTracker() == null) {
                faction.setHiddenTracker(new HiddenTracker());
            }
            return faction.getHiddenTracker();
        }
        SimHouse house = houseOf(state, groupId);
        if (house != null) {
            if (house.getHiddenTracker() == null) {
                house.setHiddenTracker(new HiddenTracker());
            }
            return house.getHiddenTracker();
        }
        return null;
    }

    /** Display name for a group id, falling back to the id itself. */
    public String groupName(WorldSimState state, String groupId) {
        SimFaction faction = factionOf(state, groupId);
        if (faction != null && faction.getName() != null) {
            return faction.getName();
        }
        SimHouse house = houseOf(state, groupId);
        if (house != null && house.getName() != null) {
            return house.getName();
        }
        return groupId;
    }

    /** Resolve {@code "faction:x"} — and a bare id — to a faction. */
    public SimFaction factionOf(WorldSimState state, String groupId) {
        if (groupId == null) {
            return null;
        }
        if (groupId.startsWith("faction:")) {
            return state.getFactions().get(groupId.substring("faction:".length()));
        }
        return groupId.startsWith("house:") ? null : state.getFactions().get(groupId);
    }

    /** Resolve {@code "house:x"} — and a bare id — to a house. */
    public SimHouse houseOf(WorldSimState state, String groupId) {
        if (groupId == null) {
            return null;
        }
        if (groupId.startsWith("house:")) {
            return state.getHouses().get(groupId.substring("house:".length()));
        }
        return groupId.startsWith("faction:") ? null : state.getHouses().get(groupId);
    }

    private String creedOf(SimFaction faction) {
        String agenda = dominant(faction.getAgendaVector(), "survival");
        return switch (agenda) {
            case "wealth", "economic" -> "Believes the coin decides, and means to hold the purse.";
            case "territory", "expansion" -> "Believes what it holds is never enough.";
            case "order", "stability" -> "Believes order is worth what it costs to keep.";
            case "reform" -> "Believes the thing is rotten and says so out loud.";
            case "secrecy", "information" -> "Believes what is known is worth more than what is owned.";
            case "faith", "piety" -> "Believes it answers to something above the polity.";
            case "war" -> "Believes the matter will be settled by force, and would rather settle it early.";
            default -> "Believes chiefly in lasting the year.";
        };
    }

    private String factionStandingOf(SimFaction faction) {
        double power = faction.getPower();
        double legitimacy = faction.getLegitimacy();
        if (power > 0.65 && legitimacy > 0.55) return "Powerful and broadly accepted as such.";
        if (power > 0.65) return "Powerful, and resented for it.";
        if (legitimacy > 0.6) return "Respected past what its strength would justify.";
        if (power < 0.3) return "Weak enough that others plan around it rather than with it.";
        return "One power among several, holding its share.";
    }

    private String cohesionOf(SimFaction faction) {
        double cohesion = faction.getMorale() != null ? faction.getMorale().getCohesion() : 0.6;
        double grievance = faction.getMorale() != null ? faction.getMorale().getGrievance() : 0.1;
        if (cohesion > 0.7 && grievance < 0.3) return "Holds together; its people close ranks by instinct.";
        if (grievance > 0.55) return "Held together by need, not affection — the grievances are spoken now.";
        if (cohesion < 0.4) return "Coming apart at the seams in ways outsiders can already see.";
        return "Holds together well enough under ordinary weather.";
    }

    private String postureOf(SimFaction faction) {
        double hostility = faction.getPartyPerception() != null
                ? faction.getPartyPerception().getPerceivedHostility() : 0.0;
        double desperation = faction.getDesperation();
        if (desperation > 0.6) return "Cornered, and beginning to act like it.";
        if (hostility > 0.4) return "Treats the party as a problem to be managed.";
        if (faction.getOpportunity() > 0.6) return "Sees an opening and is positioning for it.";
        return "Watchful; committing to nothing it cannot walk back.";
    }

    private String factionMoodOf(SimFaction faction) {
        SimFaction.MoraleProfile morale = faction.getMorale();
        if (morale == null) return "Steady.";
        if (morale.getFear() > 0.55) return "Afraid, and the fear has started making its decisions.";
        if (morale.getGrievance() > 0.55) return "Aggrieved, and no longer quiet about it.";
        if (morale.getFatigue() > 0.6) return "Tired in a way that rest will not fix.";
        if (morale.getTrend() > 0.05) return "Rising, and it knows it.";
        if (morale.getTrend() < -0.05) return "Slipping, and the ranks feel it before the heads admit it.";
        return "Steady.";
    }

    private String factionIntentOf(SimFaction faction) {
        if (faction.getDesperation() > 0.6) return "Means to secure its position before the season turns.";
        if (faction.getOpportunity() > 0.6) return "Means to take the opening while it is open.";
        return "Means to hold what it has.";
    }

    private String houseCreedOf(SimHouse house) {
        if (house.getDebt() > 0.6) return "Believes the name will outlast the debts, and is testing that.";
        if (house.getStatus() > 0.6) return "Believes precedence is owed to it and should be visible.";
        if (house.getCourtAccess() > 0.6) return "Believes proximity to power is the only durable asset.";
        return "Believes in keeping the estate intact and the family quiet.";
    }

    private String houseStandingOf(SimHouse house) {
        if (house.getStatus() > 0.65) return "High-standing; invited before it asks.";
        if (house.getScandalExposure() > 0.55) return "Standing that survives on nobody saying the thing aloud.";
        if (house.getStatus() < 0.3) return "Minor, and treated as minor.";
        return "Established, unremarkable, secure enough.";
    }

    private String houseCohesionOf(SimHouse house) {
        if (house.getServantLoyalty() < 0.35) return "The household talks; nothing said indoors stays there.";
        if (house.getServantLoyalty() > 0.7) return "The household keeps its own counsel.";
        return "The household is loyal on ordinary days.";
    }

    private String housePostureOf(SimHouse house) {
        if (house.getCovertSchemeProgress() > 0.4) return "Has something running it would rather not explain.";
        if (house.getMarriagePressure() > 0.5) return "Shopping for an alliance and pretending otherwise.";
        if (house.getEstateSecurity() < 0.4) return "Defensive; the walls are thinner than the name suggests.";
        return "Correct in public, uncommitted in private.";
    }

    private String houseMoodOf(SimHouse house) {
        if (house.getFoodReserve() < 0.3) return "Hungry, and hiding it.";
        if (house.getDebt() > 0.6) return "Squeezed, and counting days to the next payment.";
        if (house.getScandalExposure() > 0.55) return "Waiting for something to become public.";
        return "Settled.";
    }

    private String houseIntentOf(SimHouse house) {
        if (house.getDebt() > 0.6) return "Means to find money before the creditors coordinate.";
        if (house.getCovertSchemeProgress() > 0.4) return "Means to finish what it started, quietly.";
        return "Means to get through the season without losing ground.";
    }

    // -----------------------------------------------------------------------
    // Places (settlements and regions as acting units)
    // -----------------------------------------------------------------------

    /**
     * Derive an open-schema profile for a settlement or region, once. Place ids take the form
     * {@code "settlement:x"} / {@code "region:x"}, matching the group ids one section up, so every
     * acting unit in the simulation is addressable the same way.
     *
     * <p>This is the paper's environment unit at the scale a campaign cares about. {@link
     * ai.elthoria.worldsim.model.LocationState} already tracks the room a scene happened in — the
     * barred door, the burnt ledger. What it cannot hold is the arc: a town that was sacked,
     * rebuilt, and now looks at strangers differently. That belongs to the settlement.
     *
     * <p>Returns the profile, or {@code null} when the id names nothing that has its own story.
     */
    public OpenSchemaProfile ensurePlaceProfile(WorldSimState state, String placeId) {
        SimSettlement settlement = settlementOf(state, placeId);
        SimRegion region = settlement == null ? regionOf(state, placeId) : null;
        if (settlement == null && region == null) {
            return null;
        }
        OpenSchemaProfile profile = settlement != null ? settlement.getProfile() : region.getProfile();
        if (profile == null) {
            profile = new OpenSchemaProfile();
            if (settlement != null) {
                settlement.setProfile(profile);
            } else {
                region.setProfile(profile);
            }
        }
        if (profile.isSeeded()) {
            return profile;
        }
        int week = state.getWeek();

        if (settlement != null) {
            put(profile, "name", settlement.getName(), Changeability.Anchor, week);
            put(profile, "kind", settlementKindOf(settlement), Changeability.Anchor, week);
            put(profile, "character", settlementCharacterOf(settlement), Changeability.Slow, week);
            put(profile, "reputation", settlementReputationOf(settlement), Changeability.Slow, week);
            put(profile, "safety", settlementSafetyOf(settlement), Changeability.Moderate, week);
            put(profile, "temper", settlementTemperOf(settlement), Changeability.Moderate, week);
            put(profile, "mood", settlementMoodOf(settlement), Changeability.Fast, week);
            put(profile, "street_talk", settlementTalkOf(settlement), Changeability.Fast, week);
            profile.setShortDescription(settlement.getName() + " — "
                    + stripStop(settlementCharacterOf(settlement)) + "; "
                    + settlementSafetyOf(settlement));
        } else {
            put(profile, "name", region.getName(), Changeability.Anchor, week);
            put(profile, "terrain", regionTerrainOf(region), Changeability.Anchor, week);
            put(profile, "character", regionCharacterOf(region), Changeability.Slow, week);
            put(profile, "allegiance", regionAllegianceOf(state, region), Changeability.Slow, week);
            put(profile, "order", regionOrderOf(region), Changeability.Moderate, week);
            put(profile, "prosperity", regionProsperityOf(region), Changeability.Moderate, week);
            put(profile, "mood", regionMoodOf(region), Changeability.Fast, week);
            put(profile, "immediate_concern", regionConcernOf(region), Changeability.Fast, week);
            profile.setShortDescription(region.getName() + " — "
                    + stripStop(regionCharacterOf(region)) + "; " + regionOrderOf(region));
        }
        profile.setLastUpdatedWeek(week);
        profile.setSeeded(true);
        return profile;
    }

    /**
     * Seed every settlement and region. Same reasoning as {@link #ensureGroupProfiles}: a town has
     * a character whether or not anything happened in it this week, and reading the untouched ones
     * as blank would be worse than reading them as they stand.
     */
    public void ensurePlaceProfiles(WorldSimState state) {
        for (String settlementId : new TreeSet<>(state.getSettlements().keySet())) {
            ensurePlaceProfile(state, "settlement:" + settlementId);
        }
        for (String regionId : new TreeSet<>(state.getRegions().keySet())) {
            ensurePlaceProfile(state, "region:" + regionId);
        }
    }

    /** The hidden tracker for a place id, or {@code null} when the id names nothing. */
    public HiddenTracker placeTracker(WorldSimState state, String placeId) {
        SimSettlement settlement = settlementOf(state, placeId);
        if (settlement != null) {
            if (settlement.getHiddenTracker() == null) {
                settlement.setHiddenTracker(new HiddenTracker());
            }
            return settlement.getHiddenTracker();
        }
        SimRegion region = regionOf(state, placeId);
        if (region != null) {
            if (region.getHiddenTracker() == null) {
                region.setHiddenTracker(new HiddenTracker());
            }
            return region.getHiddenTracker();
        }
        return null;
    }

    /** Display name for a place id, falling back to the id itself. */
    public String placeName(WorldSimState state, String placeId) {
        SimSettlement settlement = settlementOf(state, placeId);
        if (settlement != null && settlement.getName() != null) {
            return settlement.getName();
        }
        SimRegion region = regionOf(state, placeId);
        if (region != null && region.getName() != null) {
            return region.getName();
        }
        return placeId;
    }

    /** Resolve {@code "settlement:x"} — and a bare id — to a settlement. */
    public SimSettlement settlementOf(WorldSimState state, String placeId) {
        if (placeId == null) {
            return null;
        }
        if (placeId.startsWith("settlement:")) {
            return state.getSettlements().get(placeId.substring("settlement:".length()));
        }
        return placeId.startsWith("region:") ? null : state.getSettlements().get(placeId);
    }

    /** Resolve {@code "region:x"} — and a bare id — to a region. */
    public SimRegion regionOf(WorldSimState state, String placeId) {
        if (placeId == null) {
            return null;
        }
        if (placeId.startsWith("region:")) {
            return state.getRegions().get(placeId.substring("region:".length()));
        }
        return placeId.startsWith("settlement:") ? null : state.getRegions().get(placeId);
    }

    private String settlementKindOf(SimSettlement settlement) {
        return switch (settlement.getType()) {
            case Village -> "A village; everyone knows whose cart that is.";
            case MarketTown -> "A market town, and it thinks of itself that way first.";
            case PortCity -> "A port; half of what passes through never means to stay.";
            case FortressTown -> "A fortress town, built to be difficult.";
            case TempleTown -> "A temple town; the calendar here is the liturgical one.";
            case AcademyDistrict -> "An academy district, full of people paid to disagree.";
            case MiningTown -> "A mining town, and the ground under it is the point.";
            case CapitalWard -> "A ward of the capital, close enough to power to be nervous.";
            case MageEnclave -> "A mage enclave; the ordinary rules are negotiable here.";
            case FrontierHamlet -> "A frontier hamlet, out past where help arrives quickly.";
        };
    }

    private String settlementCharacterOf(SimSettlement settlement) {
        if (!settlement.getProductionSpecialties().isEmpty()) {
            return capitalize(humanize(settlement.getProductionSpecialties().get(0)))
                    + " is what it is known for, and what it argues about.";
        }
        if (settlement.getGuildPresence() > 0.6) return "Guild-run in everything but name.";
        if (settlement.getTemplePresence() > 0.6) return "Devout, and organised around it.";
        if (settlement.getMageInfrastructure() > 0.5) return "Used to the uncanny; it barely turns heads.";
        if (settlement.getDevelopmentLevel() < 0.3) return "Poor, and honest about it.";
        return "Ordinary, and would like to stay that way.";
    }

    private String settlementReputationOf(SimSettlement settlement) {
        if (settlement.getMarketAccess() > 0.65 && settlement.getRoadAccess() > 0.6) {
            return "Worth stopping at; travellers plan around it.";
        }
        if (settlement.getCostOfLiving() > 0.65) return "Known to be expensive, and unapologetic.";
        if (settlement.getSocialMobility() > 0.55) return "Somewhere a nobody can become somebody.";
        if (settlement.getRoadAccess() < 0.3) return "Out of the way, and largely left alone.";
        return "Spoken of neutrally, when spoken of at all.";
    }

    private String settlementSafetyOf(SimSettlement settlement) {
        double security = settlement.getSecurity();
        double law = settlement.getLawOrder();
        if (security > 0.65 && law > 0.6) return "Safe, and visibly policed.";
        if (law < 0.35) return "The law here is a suggestion after dark.";
        if (security < 0.35) return "Not safe, and everyone has adjusted their habits.";
        return "Safe enough by daylight.";
    }

    private String settlementTemperOf(SimSettlement settlement) {
        if (settlement.getUnrestRisk() > 0.5) return "Tense; it would not take much.";
        if (settlement.getGossipDensity() > 0.6) return "Talkative — nothing stays private for a day.";
        if (settlement.getWageLevel() < 0.3) return "Resentful about wages, and increasingly open about it.";
        return "Even-tempered.";
    }

    private String settlementMoodOf(SimSettlement settlement) {
        if (settlement.getUnrestRisk() > 0.6) return "On edge.";
        if (settlement.getSanitation() < 0.3) return "Sickly and short-tempered.";
        if (settlement.getProductivity() > 0.6) return "Busy.";
        return "Quiet.";
    }

    private String settlementTalkOf(SimSettlement settlement) {
        if (settlement.getUnrestRisk() > 0.5) return "Who is to blame, and who should answer for it.";
        if (settlement.getCostOfLiving() > 0.6) return "Prices, and who is setting them.";
        if (settlement.getGuildPresence() > 0.6) return "Guild business, in the tone of people who cannot change it.";
        return "Weather, work, and whoever came through last.";
    }

    private String regionTerrainOf(SimRegion region) {
        String terrain = region.getTerrainType() != null ? humanize(region.getTerrainType()) : "mixed country";
        String climate = region.getClimate() != null ? humanize(region.getClimate()) : "temperate";
        return capitalize(terrain) + ", " + climate + ".";
    }

    private String regionCharacterOf(SimRegion region) {
        if (region.getDevastation() > 0.5) return "Marked by what was done to it, and not recovered.";
        if (region.getNoblePresence() > 0.6) return "Held closely by its nobility, and run accordingly.";
        if (region.getTemplePresence() > 0.6) return "The temples set the rhythm of the year here.";
        if (region.getMerchantPresence() > 0.6) return "Money moves through it, and shapes what it values.";
        if (region.getMilitaryPresence() > 0.6) return "Garrisoned, and used to soldiers in the road.";
        return "Farming country that would rather not be interesting.";
    }

    private String regionAllegianceOf(WorldSimState state, SimRegion region) {
        SimFaction holder = region.getControllingFactionId() != null
                ? state.getFactions().get(region.getControllingFactionId()) : null;
        if (holder != null && holder.getName() != null) {
            return "Answers to " + holder.getName()
                    + (region.getLocalUnrest() > 0.4 ? ", and not gladly." : ".");
        }
        return "Owes no one clearly, which suits some people.";
    }

    private String regionOrderOf(SimRegion region) {
        if (region.getLawOrder() > 0.65 && region.getSafety() > 0.6) return "Orderly; the roads are kept.";
        if (region.getLocalUnrest() > 0.5) return "Restive, and the authorities know it.";
        if (region.getSafety() < 0.35) return "Dangerous to travel alone, and everyone says so.";
        return "Held together, mostly.";
    }

    private String regionProsperityOf(SimRegion region) {
        if (region.getHarvestQuality() > 0.65 && region.getGrainPrice() < 0.45) return "Well fed this season.";
        if (region.getGrainSupply() < 0.35) return "Short of grain, and the price says so.";
        if (region.getRefugeeFlow() > 0.3) return "Absorbing more people than it can feed.";
        return "Getting by on what it grows.";
    }

    private String regionMoodOf(SimRegion region) {
        if (region.getLocalFear() > 0.5) return "Frightened.";
        if (region.getLocalUnrest() > 0.5) return "Angry.";
        if (region.getLocalGossipHeat() > 0.5) return "Buzzing with something.";
        return "Watchful.";
    }

    private String regionConcernOf(SimRegion region) {
        if (region.getDevastation() > 0.4) return "Whether what was lost can be rebuilt before winter.";
        if (region.getGrainSupply() < 0.35) return "Where the next grain is coming from.";
        if (region.getRefugeeFlow() > 0.3) return "What to do about the people arriving on the roads.";
        return "Getting the season's work done before the weather turns.";
    }

    private String stripStop(String text) {
        return text != null && text.endsWith(".") ? text.substring(0, text.length() - 1) : text;
    }

    // -----------------------------------------------------------------------
    // Global world state
    // -----------------------------------------------------------------------

    /** Project the numeric macro state into open-schema global dimensions, once. */
    public void ensureGlobalState(WorldSimState state) {
        GlobalWorldState global = state.getGlobalWorldState();
        if (global == null) {
            global = new GlobalWorldState();
            state.setGlobalWorldState(global);
        }
        if (global.isSeeded()) {
            return;
        }
        int week = state.getWeek();
        global.put("era", "Week " + week + " of the current campaign, "
                + state.getSeason().name().toLowerCase(Locale.ROOT) + ".", Changeability.Fast, week);
        global.put("political_order", "Authority rests with the standing factions; no succession is settled.",
                Changeability.Slow, week);
        global.put("public_mood", "The common mood is watchful.", Changeability.Fast, week);
        global.put("open_conflicts", "No open war is being fought in the open.", Changeability.Moderate, week);
        global.put("economy", "Markets are functioning at their usual margins.", Changeability.Moderate, week);
        global.setLastUpdatedWeek(week);
        global.setSeeded(true);
    }

    // -----------------------------------------------------------------------
    // Locations
    // -----------------------------------------------------------------------

    /**
     * Ensure a scene-level location exists for a settlement, seeding its physical entities.
     * Falls back to a region-level location when the region has no settlements.
     */
    public LocationState ensureLocation(WorldSimState state, String settlementOrRegionId, SimRng rng) {
        if (settlementOrRegionId == null) {
            return null;
        }
        String locationId = "loc." + settlementOrRegionId;
        LocationState existing = state.getLocationStates().get(locationId);
        if (existing != null) {
            return existing;
        }

        SimSettlement settlement = state.getSettlements().get(settlementOrRegionId);
        SimRegion region = settlement != null
                ? state.getRegions().get(settlement.getRegionId())
                : state.getRegions().get(settlementOrRegionId);

        String name = settlement != null ? settlement.getName()
                : region != null ? region.getName() : settlementOrRegionId;

        LocationState location = LocationState.builder()
                .id(locationId)
                .name(name)
                .regionId(region != null ? region.getId() : null)
                .settlementId(settlement != null ? settlement.getId() : null)
                .hexCoordinate(settlement != null ? settlement.getHexCoordinate() : null)
                .description(describeLocation(settlement, region))
                .lastUpdatedWeek(state.getWeek())
                .build();

        location.getAttributes().put("crowding", crowdingOf(settlement, region));
        location.getAttributes().put("watch", watchOf(settlement, region));
        location.getAttributes().put("talk", talkOf(settlement, region));

        int budget = Math.max(1, state.getGameSettings().getSceneLayer().getEntitiesPerLocation());
        for (EntityState entity : seedEntities(settlement, region, budget, rng, locationId)) {
            location.getEntities().put(entity.getId(), entity);
        }

        state.getLocationStates().put(locationId, location);
        return location;
    }

    private String describeLocation(SimSettlement settlement, SimRegion region) {
        if (settlement == null) {
            return region != null
                    ? region.getName() + ", open country under " + (region.getTerrainType() != null
                        ? region.getTerrainType().toLowerCase(Locale.ROOT) : "mixed") + " terrain."
                    : "An unremarked stretch of the map.";
        }
        String base = switch (settlement.getType()) {
            case MarketTown -> "A market town whose square is the only place anything gets decided.";
            case PortCity -> "A port city that never fully quiets, tide-work running past dark.";
            case FortressTown -> "A fortress town built to be defended, not lived in comfortably.";
            case TempleTown -> "A temple town where the bells set the working hours.";
            case AcademyDistrict -> "An academy district thick with students and older grudges.";
            case MiningTown -> "A mining town with cut stone underfoot and dust in everything.";
            case CapitalWard -> "A capital ward where proximity to power is the local currency.";
            case MageEnclave -> "A mage enclave, quiet in a way that is not restful.";
            case FrontierHamlet -> "A frontier hamlet that survives by being unremarkable.";
            default -> "A village where everyone already knows everyone's business.";
        };
        if (settlement.getUnrestRisk() > 0.45) {
            base += " Lately it has felt one bad night away from trouble.";
        }
        return base;
    }

    private String crowdingOf(SimSettlement settlement, SimRegion region) {
        double share = settlement != null ? settlement.getPopulationShare()
                : region != null ? region.getPopulation() : 0.3;
        if (share > 0.6) return "Crowded enough that a conversation carries.";
        if (share > 0.3) return "Busy at the usual hours.";
        return "Thin of people; a stranger is noticed.";
    }

    private String watchOf(SimSettlement settlement, SimRegion region) {
        double order = settlement != null ? settlement.getLawOrder()
                : region != null ? region.getLawOrder() : 0.5;
        if (order > 0.65) return "The watch is present and awake.";
        if (order > 0.35) return "The watch passes through, eventually.";
        return "No one is coming if you shout.";
    }

    private String talkOf(SimSettlement settlement, SimRegion region) {
        double gossip = settlement != null ? settlement.getGossipDensity()
                : region != null ? region.getLocalGossipHeat() : 0.3;
        if (gossip > 0.6) return "Anything said here is repeated by evening.";
        if (gossip > 0.3) return "Talk travels, but slowly.";
        return "People keep their own counsel.";
    }

    /** Physical entities a scene can read from and act on, chosen from settlement character. */
    private List<EntityState> seedEntities(SimSettlement settlement, SimRegion region,
                                           int budget, SimRng rng, String locationId) {
        List<EntityState> pool = new ArrayList<>();
        SimSettlement.Type type = settlement != null ? settlement.getType() : SimSettlement.Type.Village;

        pool.add(entity("gate", "the gate", EntityState.Kind.Threshold,
                "Open during working hours, shut without ceremony after."));
        pool.add(entity("board", "the notice board", EntityState.Kind.Sign,
                "Layered with writs and older notices no one has scraped off."));
        pool.add(entity("well", "the common well", EntityState.Kind.Resource,
                "The place people end up standing next to each other."));

        switch (type) {
            case MarketTown, PortCity -> {
                pool.add(entity("scales", "the public scales", EntityState.Kind.Fixture,
                        "Certified, and everyone assumes shaved anyway."));
                pool.add(entity("stalls", "the stalls", EntityState.Kind.Fixture,
                        "Packed up and re-pitched daily; nothing here is fixed."));
            }
            case FortressTown -> {
                pool.add(entity("muster", "the muster yard", EntityState.Kind.Fixture,
                        "Boots have worn the ground bare in a rectangle."));
                pool.add(entity("armory", "the armory door", EntityState.Kind.Threshold,
                        "Locked, and the key list is short."));
            }
            case TempleTown -> {
                pool.add(entity("altar", "the altar", EntityState.Kind.Fixture,
                        "Kept clean; the offerings tell you what people are afraid of."));
                pool.add(entity("bells", "the bells", EntityState.Kind.Sign,
                        "Rung on a schedule everyone can hear and no one questions."));
            }
            case MiningTown -> {
                pool.add(entity("headframe", "the pit headframe", EntityState.Kind.Fixture,
                        "Cabling frayed at the top where nobody wants to climb."));
                pool.add(entity("spoil", "the spoil heap", EntityState.Kind.Hazard,
                        "Unstable after rain; children are told to stay off it."));
            }
            case MageEnclave -> {
                pool.add(entity("wards", "the boundary wards", EntityState.Kind.Hazard,
                        "Humming faintly, recently re-cut by someone in a hurry."));
                pool.add(entity("archive", "the archive door", EntityState.Kind.Threshold,
                        "Sealed to all but three names."));
            }
            case AcademyDistrict, CapitalWard -> {
                pool.add(entity("ledger", "the standing ledger", EntityState.Kind.Prop,
                        "Left open more often than it should be."));
                pool.add(entity("gallery", "the gallery", EntityState.Kind.Fixture,
                        "Built so that conversations below can be overheard from above."));
            }
            default -> {
                pool.add(entity("granary", "the granary", EntityState.Kind.Resource,
                        "Holding, if the season behaves."));
                pool.add(entity("hearth", "the common hearth", EntityState.Kind.Fixture,
                        "Where the village's arguments get had."));
            }
        }

        if (region != null && region.getDevastation() > 0.35) {
            pool.add(entity("ruin", "the burned row", EntityState.Kind.Remains,
                    "Not cleared yet. Nobody has decided whose job it is."));
        }
        if (settlement != null && settlement.getRoadAccess() > 0.55) {
            pool.add(entity("road", "the trade road", EntityState.Kind.Vehicle,
                    "Rutted, well used, and watched by more people than travel it."));
        }

        List<EntityState> picked = rng.shuffled(MODULE, locationId, "entities", pool);
        List<EntityState> out = new ArrayList<>();
        for (int i = 0; i < Math.min(budget, picked.size()); i++) {
            out.add(picked.get(i));
        }
        return out;
    }

    private EntityState entity(String id, String name, EntityState.Kind kind, String state) {
        return EntityState.builder()
                .id(id)
                .name(name)
                .kind(kind)
                .state(state)
                .build();
    }

    // -----------------------------------------------------------------------

    private void put(OpenSchemaProfile profile, String key, String value,
                     Changeability changeability, int week) {
        if (value == null || value.isBlank()) {
            return;
        }
        profile.getDimensions().put(key, OpenSchemaDimension.builder()
                .key(key)
                .value(value)
                .changeability(changeability)
                .confidence(0.6)
                .lastChangedWeek(week)
                .build());
    }

    /** Highest-valued key in a vector, ties broken by name so it stays deterministic. */
    static String dominant(Map<String, Double> vector, String fallback) {
        if (vector == null || vector.isEmpty()) {
            return fallback;
        }
        String best = null;
        double bestValue = Double.NEGATIVE_INFINITY;
        for (Map.Entry<String, Double> entry : new java.util.TreeMap<>(vector).entrySet()) {
            double value = entry.getValue() != null ? entry.getValue() : 0.0;
            if (value > bestValue) {
                bestValue = value;
                best = entry.getKey();
            }
        }
        return best != null ? best : fallback;
    }

    static String humanize(String camelOrSnake) {
        if (camelOrSnake == null || camelOrSnake.isBlank()) {
            return "";
        }
        String spaced = camelOrSnake.replaceAll("([a-z])([A-Z])", "$1 $2").replace('_', ' ');
        return spaced.toLowerCase(Locale.ROOT);
    }

    static String capitalize(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    /** Convenience for callers that want every active agent profiled up front. */
    public void ensureAllProfiles(WorldSimState state) {
        Map<String, SimAgent> agents = new LinkedHashMap<>(state.getAgents());
        for (SimAgent agent : agents.values()) {
            if (agent != null && agent.isActive()) {
                ensureProfile(state, agent);
            }
        }
    }

    /** Roles whose characters always warrant a profile even when off-screen. */
    static boolean isMajor(AgentRole role) {
        return role == AgentRole.PARTY || role == AgentRole.FACTION_HEAD
                || role == AgentRole.FAMILY || role == AgentRole.RIVAL
                || role == AgentRole.ALLY || role == AgentRole.ANTAGONIST_CANDIDATE
                || role == AgentRole.QUEST_TARGET;
    }
}

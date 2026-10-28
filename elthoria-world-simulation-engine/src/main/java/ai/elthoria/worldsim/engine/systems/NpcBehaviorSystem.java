package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.engine.policy.GeneCatalog;
import ai.elthoria.worldsim.engine.policy.PolicyCollisionSearch;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.AgentContinuity;
import ai.elthoria.worldsim.model.AgentGoal;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.IntrigueSecret;
import ai.elthoria.worldsim.model.PlanGene;
import ai.elthoria.worldsim.model.PolicyArbitration;
import ai.elthoria.worldsim.model.PolicyProposal;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSolver;
import ai.elthoria.worldsim.model.TableOracleState;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;
import static ai.elthoria.worldsim.engine.SimMath.moveUnitToward;

/**
 * Stateless NPC behaviour system: goal management, continuity phase, agent planning,
 * faction-head planning, and covert noble schemes.
 *
 * Module id for SimRng: "sim.npc"
 */
@Component
public class NpcBehaviorSystem {

    private static final String MODULE = "sim.npc";

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    /**
     * Decay / derive goals for every active non-party agent (sorted for determinism).
     * Goals with priority < 0.15 are dropped; new candidates are upserted (max priority);
     * cap at 4 goals (top by priority, tie-break by goalId ascending).
     */
    public void updateAgentGoals(WorldSimState state, SimRng rng) {
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (!agent.isActive() || agent.getRole() == AgentRole.PARTY) {
                continue;
            }

            // Decay
            agent.getGoals().forEach(g -> g.setPriority(g.getPriority() * 0.97));
            agent.getGoals().removeIf(g -> g.getPriority() < 0.15);

            // Collect candidate goals
            List<AgentGoal> candidates = new ArrayList<>();

            double revenge = agent.need("revenge");
            if (revenge > 0.55) {
                String targetId = strongestSuspicionTarget(state, agentId);
                String goalId = "goal.revenge." + (targetId != null ? targetId : "unknown");
                candidates.add(AgentGoal.builder()
                        .goalId(goalId)
                        .priority(revenge * 0.9)
                        .targetId(targetId)
                        .build());
            }

            double wealth = agent.need("wealth");
            double houseDebt = houseDebtOf(state, agent);
            if (wealth > 0.6 || houseDebt > 0.55) {
                candidates.add(AgentGoal.builder()
                        .goalId("goal.gain_wealth")
                        .priority(Math.max(wealth, houseDebt) * 0.8)
                        .build());
            }

            double security = agent.need("security");
            double regionUnrest = regionUnrestOf(state, agent);
            if (security > 0.6 || regionUnrest > 0.5) {
                candidates.add(AgentGoal.builder()
                        .goalId("goal.survive_pressure")
                        .priority(0.7)
                        .build());
            }

            if (agent.need("status") > 0.6) {
                candidates.add(AgentGoal.builder()
                        .goalId("goal.status_climb")
                        .priority(0.65)
                        .build());
            }

            if (agent.need("certainty") > 0.55) {
                candidates.add(AgentGoal.builder()
                        .goalId("goal.uncover_secret")
                        .priority(0.6)
                        .build());
            }

            // Reasoning-derived goals: react to the actor's own posteriors and current graph,
            // rather than waiting for generic need thresholds to happen to cross a boundary.
            Map.Entry<String, Double> betrayal = strongestPosterior(agent, "WillBetray(");
            if (betrayal != null && betrayal.getValue() > 0.6) {
                String targetId = posteriorTarget(betrayal.getKey());
                candidates.add(AgentGoal.builder()
                        .goalId("goal.investigate_betrayal." + targetId)
                        .priority(clamp01(0.45 + betrayal.getValue() * 0.4))
                        .targetId(targetId)
                        .build());
            }

            GraphSnapshot graph = state.getGraphSnapshot();
            if (graph != null) {
                double centrality = graph.getRankedNodes().stream()
                        .filter(node -> agentId.equals(node.getId()))
                        .mapToDouble(GraphSnapshot.RankedNode::getScore)
                        .findFirst().orElse(0.0);
                if (centrality > 0.65) {
                    candidates.add(AgentGoal.builder()
                            .goalId("goal.manage_pressure.network")
                            .priority(clamp01(0.35 + centrality * 0.45))
                            .targetId(agentId)
                            .build());
                }
                double accusationConflict = graph.getClaimReports().stream()
                        .filter(report -> report.getClaimAtom() != null
                                && report.getClaimAtom().contains(agentId))
                        .mapToDouble(GraphSnapshot.ClaimInconsistencyReport::getContension)
                        .max().orElse(0.0);
                if (accusationConflict > 0.2) {
                    candidates.add(AgentGoal.builder()
                            .goalId("goal.verify_accusation.self")
                            .priority(clamp01(0.5 + accusationConflict * 0.4))
                            .targetId(agentId)
                            .build());
                }

                graph.getClaimDossiers().stream()
                        .filter(dossier -> agentId.equals(dossier.getSubjectId())
                                || agentId.equals(dossier.getObjectId()))
                        .sorted(Comparator.comparingDouble((GraphSnapshot.ClaimDossierInsight dossier) ->
                                Math.abs(dossier.getFusedScore() - 0.5)).reversed()
                                .thenComparing(dossier -> String.valueOf(dossier.getPredicate())))
                        .findFirst()
                        .ifPresent(dossier -> {
                            String predicate = normalizedGoalPart(dossier.getPredicate());
                            String otherId = agentId.equals(dossier.getSubjectId())
                                    ? dossier.getObjectId() : dossier.getSubjectId();
                            boolean disputed = !dossier.getSupporting().isEmpty()
                                    && !dossier.getRefuting().isEmpty();
                            if (disputed || Math.abs(dossier.getFusedScore() - 0.5) < 0.2) {
                                candidates.add(AgentGoal.builder()
                                        .goalId("goal.verify_claim." + predicate)
                                        .priority(clamp01(0.5 + dossier.getSupporting().size() * 0.04
                                                + dossier.getRefuting().size() * 0.06))
                                        .targetId(otherId)
                                        .build());
                            } else if (dossier.getFusedScore() < 0.35
                                    && !dossier.getRefuting().isEmpty()) {
                                candidates.add(AgentGoal.builder()
                                        .goalId("goal.repair_reputation." + predicate)
                                        .priority(clamp01(0.55 + (0.35 - dossier.getFusedScore()) * 0.7))
                                        .targetId(otherId)
                                        .build());
                            }
                        });

                graph.getAttributions().stream()
                        .filter(attribution -> agentId.equals(attribution.getTargetNodeId()))
                        .filter(attribution -> attribution.getDecayedScore() > 0.35)
                        .max(Comparator.comparingDouble(GraphSnapshot.Attribution::getDecayedScore)
                                .thenComparing(attribution -> String.valueOf(attribution.getCauseEventId()),
                                        Comparator.reverseOrder()))
                        .ifPresent(attribution -> candidates.add(AgentGoal.builder()
                                .goalId("goal.investigate_cause."
                                        + normalizedGoalPart(attribution.getCauseEventId()))
                                .priority(clamp01(0.45 + attribution.getDecayedScore() * 0.45))
                                .targetId(attribution.getCauseEventId())
                                .build()));
            }

            if (agent.getRole() == AgentRole.ANTAGONIST_CANDIDATE) {
                SimAgent party = state.partyAgent();
                if (party != null) {
                    candidates.add(AgentGoal.builder()
                            .goalId("goal.undermine_rival." + party.getId())
                            .priority(0.6)
                            .targetId(party.getId())
                            .build());
                }
            }

            if (agent.getRole() == AgentRole.QUEST_TARGET) {
                candidates.add(AgentGoal.builder()
                        .goalId("goal.quest.survive")
                        .priority(0.55)
                        .build());
            }

            // Oracle-injected concepts: this week's table events seed goal candidates
            // for their deterministically chosen agents, scaled by the table's
            // magnitude and the global chaos factor.
            TableOracleState oracle = state.getTableOracle();
            if (oracle != null && !oracle.getCurrentWeekEvents().isEmpty()) {
                GameSettings.Oracle oracleSettings = state.getGameSettings() != null
                        && state.getGameSettings().getOracle() != null
                        ? state.getGameSettings().getOracle() : new GameSettings.Oracle();
                for (TableOracleState.OracleEvent event : oracle.getCurrentWeekEvents()) {
                    if (!event.getConceptAgentIds().contains(agentId)) {
                        continue;
                    }
                    String seed = event.getConcept() != null && !event.getConcept().isBlank()
                            ? event.getConcept()
                            : (event.getEntry() != null ? event.getEntry() : event.getMeaning());
                    String oracleTargetId = event.getTargetId() != null
                            && !agentId.equals(event.getTargetId())
                            && state.getAgents().containsKey(event.getTargetId())
                            ? event.getTargetId() : null;
                    candidates.add(AgentGoal.builder()
                            .goalId("goal.oracle." + normalizedGoalPart(seed))
                            .priority(clamp01(event.getMagnitude()
                                    * oracleSettings.getNpcGoalPriorityScale()
                                    + oracle.chaosNorm() * 0.2))
                            .targetId(oracleTargetId)
                            .build());
                }
            }

            // Upsert into goal map (update priority to max)
            Map<String, AgentGoal> goalMap = new LinkedHashMap<>();
            for (AgentGoal existing : agent.getGoals()) {
                goalMap.put(existing.getGoalId(), existing);
            }
            boolean goalsChanged = false;
            for (AgentGoal candidate : candidates) {
                AgentGoal existing = goalMap.get(candidate.getGoalId());
                if (existing != null) {
                    if (candidate.getPriority() > existing.getPriority()) {
                        existing.setPriority(candidate.getPriority());
                    }
                } else {
                    goalMap.put(candidate.getGoalId(), candidate);
                    goalsChanged = true;
                }
            }

            // Ensure ANTAGONIST_CANDIDATE undermine goal priority >= 0.6
            if (agent.getRole() == AgentRole.ANTAGONIST_CANDIDATE) {
                SimAgent party = state.partyAgent();
                if (party != null) {
                    String key = "goal.undermine_rival." + party.getId();
                    AgentGoal g = goalMap.get(key);
                    if (g != null && g.getPriority() < 0.6) {
                        g.setPriority(0.6);
                    }
                }
            }

            // Cap 4 goals: top by priority desc, then goalId asc
            List<AgentGoal> ranked = new ArrayList<>(goalMap.values());
            ranked.sort(Comparator.comparingDouble(AgentGoal::getPriority).reversed()
                    .thenComparing(AgentGoal::getGoalId));
            if (ranked.size() > 4) {
                ranked = new ArrayList<>(ranked.subList(0, 4));
            }

            // Detect new goals vs previous set
            Set<String> previousIds = new HashSet<>();
            agent.getGoals().forEach(g -> previousIds.add(g.getGoalId()));
            for (AgentGoal g : ranked) {
                if (!previousIds.contains(g.getGoalId())) {
                    goalsChanged = true;
                    break;
                }
            }

            agent.setGoals(ranked);

            if (goalsChanged) {
                state.appendEvent(SimEvent.builder()
                        .type(SimEvent.Type.AGENT_GOAL_UPDATED)
                        .actorId(agentId)
                        .visibility(0.1)
                        .build());
            }
        }
    }

    /**
     * Advance continuity phase for every active agent (sorted). Accumulates friction,
     * decays momentum, clears phase when friction exceeds threshold, and recomputes
     * partyPredisposition.
     */
    public void updateAgentContinuityPhase(WorldSimState state) {
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (!agent.isActive()) {
                continue;
            }
            AgentContinuity c = agent.getContinuity();

            c.setWeeksInState(c.getWeeksInState() + 1);
            double frictionInc = c.getWeeksInState() > 3 ? 0.04 : 0.015;
            c.setFriction(clamp01(c.getFriction() + frictionInc));
            c.setMomentum(clamp01(c.getMomentum() * 0.93));

            if (c.getFriction() > 0.6) {
                // Save current before clearing
                c.setPreviousActionLabel(c.getCurrentActionLabel());
                c.setPreviousActionState(c.getCurrentActionState());
                c.setCurrentActionState(AgentContinuity.ActionState.Idle);
                c.setCurrentActionLabel("Reassessing");
                c.setFriction(0.2);
                c.setMomentum(0.3);
                c.setStartedWeek(state.getWeek());
                c.setWeeksInState(0);

                state.appendEvent(SimEvent.builder()
                        .type(SimEvent.Type.NPC_CONTINUITY_UPDATED)
                        .actorId(agentId)
                        .visibility(0.1)
                        .build());
            }

            // Recompute partyPredisposition
            double score = partyScore(state, agent);
            c.setPartyPredispositionScore(score);
            double fearToParty = partyFear(state, agent);
            c.setPartyPredisposition(predispositionFromScore(score, fearToParty));
        }
    }

    /**
     * Run full planning for each faction's living tier-A/B head agent (sorted by faction id).
     * Results are stored on the head agent and a NPC_PLAN_SELECTED event is emitted.
     */
    public void runFactionAgentPlanning(WorldSimState state, SimRng rng) {
        for (String factionId : state.sortedFactionIds()) {
            SimFaction faction = state.getFactions().get(factionId);
            if (faction.getHeadAgentId() == null) {
                continue;
            }
            SimAgent head = state.getAgents().get(faction.getHeadAgentId());
            if (head == null || !head.isActive()) {
                continue;
            }
            if (head.getTier() != ActorTier.A && head.getTier() != ActorTier.B) {
                continue;
            }

            PolityState polity = state.primaryPolity();
            double collapseRisk = polity != null ? polity.getCollapseRisk() : 0.0;

            double avgPacketMagnitude = state.getPressurePackets().stream()
                    .filter(pp -> pp.getAffectedAgents().contains(faction.getHeadAgentId()))
                    .mapToDouble(PressurePacket::getMagnitude)
                    .average().orElse(0.0);

            double pressure = clamp01(faction.getDesperation() * 0.5
                    + collapseRisk * 0.3
                    + avgPacketMagnitude * 0.2);

            PolicyArbitration arbitration = PolicyCollisionSearch.arbitrate(state, head, rng, pressure);
            head.setLastArbitration(arbitration);

            List<PlanGene> genes = PolicyCollisionSearch.selectedGenes(arbitration);
            applyPlanEffects(state, head, genes, rng);

            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.NPC_PLAN_SELECTED)
                    .actorId(faction.getHeadAgentId())
                    .visibility(0.15)
                    .payload(Map.of("solver", String.valueOf(arbitration.getSelectedSolver())))
                    .build());
        }
    }

    /**
     * Run planning for all remaining active non-party agents (sorted), excluding faction heads
     * already handled by runFactionAgentPlanning. Tier-C agents or those with no goals get
     * ambient continuity; tier-A/B agents run full policy arbitration.
     */
    public void runAgentPlanning(WorldSimState state, SimRng rng) {
        // Collect faction heads already planned this week (tier A/B, active)
        Set<String> alreadyPlanned = new HashSet<>();
        for (String factionId : state.sortedFactionIds()) {
            SimFaction faction = state.getFactions().get(factionId);
            if (faction.getHeadAgentId() == null) {
                continue;
            }
            SimAgent head = state.getAgents().get(faction.getHeadAgentId());
            if (head != null && head.isActive()
                    && (head.getTier() == ActorTier.A || head.getTier() == ActorTier.B)) {
                alreadyPlanned.add(faction.getHeadAgentId());
            }
        }

        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (!agent.isActive() || agent.getRole() == AgentRole.PARTY) {
                continue;
            }
            if (alreadyPlanned.contains(agentId)) {
                continue;
            }

            AgentContinuity c = agent.getContinuity();

            if (agent.getTier() == ActorTier.C || agent.getGoals().isEmpty()) {
                // Ambient: derive action state from dominant need
                AgentContinuity.ActionState prevState = c.getCurrentActionState();
                AgentContinuity.ActionState newState = ambientStateFromNeeds(agent);
                String newLabel = newState.name();

                if (newState != prevState) {
                    c.setCurrentActionState(newState);
                    c.setCurrentActionLabel(newLabel);
                    state.appendEvent(SimEvent.builder()
                            .type(SimEvent.Type.NPC_AMBIENT_REACTION)
                            .actorId(agentId)
                            .visibility(0.05)
                            .build());
                }
                continue;
            }

            // Tier A/B with goals — full planning
            double avgPacketMagnitude = state.getPressurePackets().stream()
                    .filter(pp -> pp.getAffectedAgents().contains(agentId))
                    .mapToDouble(PressurePacket::getMagnitude)
                    .average().orElse(0.0);
            double houseDebt = houseDebtOf(state, agent);
            double pressure = clamp01(avgPacketMagnitude + houseDebt * 0.3);

            PolicyArbitration arbitration = PolicyCollisionSearch.arbitrate(state, agent, rng, pressure);
            agent.setLastArbitration(arbitration);

            if (arbitration.getSelectedSolver() != SimSolver.AMBIENT_REACTION) {
                List<PlanGene> genes = PolicyCollisionSearch.selectedGenes(arbitration);
                applyPlanEffects(state, agent, genes, rng);

                // Update continuity from selected genes
                if (!genes.isEmpty()) {
                    c.setCurrentActionLabel(genes.get(0).name());
                    c.setCurrentActionState(stateFromGroup(GeneCatalog.meta(genes.get(0)).getGroup()));
                }

                String prevGoalId = c.getCurrentGoalId();
                c.setCurrentGoalId(arbitration.getSelectedGoalId());
                c.setTargetId(proposalTargetId(arbitration));
                c.setMomentum(clamp01(c.getMomentum() + 0.15));
                c.setLastPlanId(arbitration.getSelectedProposalId());

                if (!Objects.equals(prevGoalId, arbitration.getSelectedGoalId())) {
                    c.setStartedWeek(state.getWeek());
                    c.setWeeksInState(0);
                }
            }

            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.NPC_PLAN_SELECTED)
                    .actorId(agentId)
                    .visibility(0.12)
                    .payload(Map.of("solver", String.valueOf(arbitration.getSelectedSolver())))
                    .build());

            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.POLICY_ARBITRATION_RESOLVED)
                    .actorId(agentId)
                    .visibility(0.05)
                    .build());
        }
    }

    /**
     * Advance covert schemes for noble houses (sorted). Antagonist-candidate heads with low
     * wealth that have no active scheme will start one targeting the party house. Schemes
     * that reach progress >= 1.0 fire: scandal and debt applied to the target house, a
     * pressure packet is created, and a COVERT_INFO_LEAK event is appended.
     */
    public void advanceCovertNobleSchemes(WorldSimState state, SimRng rng) {
        String partyHouseId = state.getParty() != null ? state.getParty().getPartyHouseId() : null;

        for (String houseId : state.sortedHouseIds()) {
            SimHouse house = state.getHouses().get(houseId);

            if (house.getCovertSchemeProgress() <= 0.0) {
                // Check if this house should start a new scheme
                if (house.getHeadAgentId() == null) {
                    continue;
                }
                SimAgent head = state.getAgents().get(house.getHeadAgentId());
                if (head == null || !head.isActive()
                        || head.getRole() != AgentRole.ANTAGONIST_CANDIDATE
                        || house.getWealth() >= 0.4) {
                    continue;
                }
                house.setCovertSchemeProgress(0.1);
                house.setCovertSchemeTargetId(partyHouseId);
            }

            double roll = rng.rollFloat(MODULE, houseId, "scheme");
            house.setCovertSchemeProgress(house.getCovertSchemeProgress() + 0.08 + roll * 0.06);

            if (house.getCovertSchemeProgress() >= 1.0) {
                String targetId = house.getCovertSchemeTargetId();
                SimHouse targetHouse = targetId != null ? state.getHouses().get(targetId) : null;
                if (targetHouse != null) {
                    targetHouse.setScandalExposure(clamp01(targetHouse.getScandalExposure() + 0.15));
                    targetHouse.setDebt(clamp01(targetHouse.getDebt() + 0.05));
                }

                PressurePacket pp = PressurePacket.builder()
                        .id("pp.scheme." + houseId + ".w" + state.getWeek())
                        .source(PressurePacket.Source.scheme)
                        .magnitude(0.55)
                        .tags(List.of("covert_scheme", "house:" + (targetId != null ? targetId : "unknown")))
                        .createdWeek(state.getWeek())
                        .build();
                state.getPressurePackets().add(pp);

                house.setCovertSchemeProgress(0.0);

                state.appendEvent(SimEvent.builder()
                        .type(SimEvent.Type.COVERT_INFO_LEAK)
                        .actorId(houseId)
                        .targetId(targetId)
                        .severity(0.55)
                        .visibility(0.3)
                        .build());
            }
        }
    }

    // -----------------------------------------------------------------------
    // Private helpers
    // -----------------------------------------------------------------------

    /**
     * Apply small deterministic world effects for the selected plan genes.
     * One NPC_POLICY_EFFECT_APPLIED event is appended per agent per call.
     */
    private void applyPlanEffects(WorldSimState state, SimAgent agent,
                                  List<PlanGene> genes, SimRng rng) {
        if (genes.isEmpty()) {
            return;
        }

        for (PlanGene gene : genes) {
            GeneCatalog.GeneMeta meta = GeneCatalog.meta(gene);
            GeneCatalog.Group group = meta.getGroup();

            if (group == GeneCatalog.Group.INFORMATION) {
                // information resource += 0.05
                double cur = agent.getResources().getOrDefault("information", 0.3);
                agent.getResources().put("information", clamp01(cur + 0.05));

            } else if (gene == PlanGene.SpreadRumor) {
                // boost virality of top-utility rumor, or create a small new rumor
                String topRumorId = highestPoliticalUtilityRumor(state);
                if (topRumorId != null) {
                    Rumor r = state.getRumors().get(topRumorId);
                    r.setVirality(clamp01(r.getVirality() + 0.05));
                } else {
                    String targetId = proposalTargetId(agent.getLastArbitration());
                    if (targetId == null) {
                        targetId = agent.getFactionId() != null ? agent.getFactionId() : agent.getId();
                    }
                    String rumorId = "rum." + state.getWeek() + "." + state.getRumors().size();
                    Rumor newRumor = Rumor.builder()
                            .id(rumorId)
                            .subject(targetId)
                            .claimType(Rumor.ClaimType.partial_truth)
                            .virality(0.2)
                            .scandalValue(0.2)
                            .truthValue(0.5)
                            .decayRate(0.07)
                            .emotionality(0.3)
                            .summary("Word spreads of recent dealings involving "
                                    + (agent.getName() != null ? agent.getName() : agent.getId()) + ".")
                            .createdWeek(state.getWeek())
                            .build();
                    state.getRumors().put(rumorId, newRumor);
                }

            } else if (gene == PlanGene.Blackmail || gene == PlanGene.ThreatenRival) {
                String targetId = proposalTargetId(agent.getLastArbitration());
                if (targetId != null) {
                    RelationshipVector rel = state.relationshipOrCreate(agent.getId(), targetId);
                    rel.setFear(clamp01(rel.getFear() + 0.06));
                    rel.setObligation(clamp01(rel.getObligation() + 0.04));
                    double secrecyRoll = rng.rollFloat(MODULE, agent.getId(),
                            "coerce_leak." + gene.name());
                    if (secrecyRoll < meta.getRisk() * 0.3) {
                        state.appendEvent(SimEvent.builder()
                                .type(SimEvent.Type.COVERT_INFO_LEAK)
                                .actorId(agent.getId())
                                .targetId(targetId)
                                .severity(meta.getRisk())
                                .visibility(0.1)
                                .build());
                    }
                }

            } else if (gene == PlanGene.ProtectTarget || gene == PlanGene.BodyguardEscort) {
                String targetId = proposalTargetId(agent.getLastArbitration());
                if (targetId != null) {
                    SimAgent target = state.getAgents().get(targetId);
                    if (target != null) {
                        double cur = target.getNeeds().getOrDefault("security", 0.5);
                        target.getNeeds().put("security", clamp01(cur + 0.06));
                    }
                }

            } else if (group == GeneCatalog.Group.FINANCE) {
                SimHouse house = agent.getHouseId() != null
                        ? state.getHouses().get(agent.getHouseId()) : null;
                if (house != null) {
                    house.setWealth(clamp01(house.getWealth() + 0.02));
                    house.setDebt(clamp01(house.getDebt() - 0.015));
                }

            } else if (group == GeneCatalog.Group.RELIEF) {
                if (agent.getLocationId() != null) {
                    SimRegion region = state.getRegions().get(agent.getLocationId());
                    if (region != null) {
                        region.setLocalUnrest(clamp01(region.getLocalUnrest() - 0.02));
                    }
                }
                state.getFeedback().add("commonerUnrestPressure", -0.02);

            } else if (group == GeneCatalog.Group.FACTION_POLITICS) {
                if (agent.getFactionId() != null) {
                    SimFaction faction = state.getFactions().get(agent.getFactionId());
                    if (faction != null) {
                        faction.setOpportunity(clamp01(faction.getOpportunity() + 0.03));
                    }
                }

            } else if (group == GeneCatalog.Group.SUBTERFUGE) {
                if (agent.getFactionId() != null) {
                    SimFaction faction = state.getFactions().get(agent.getFactionId());
                    if (faction != null) {
                        faction.getCorruption().setBriberyExposure(
                                clamp01(faction.getCorruption().getBriberyExposure() + 0.02));
                    }
                }
                // Leak first held secret
                for (String sid : state.sortedSecretIds()) {
                    IntrigueSecret secret = state.getIntrigueSecrets().get(sid);
                    if (secret.getHolderIds().contains(agent.getId())) {
                        secret.setLeakiness(clamp01(secret.getLeakiness() + 0.02));
                        break;
                    }
                }
            }
        }

        // One effect event per agent
        List<String> geneNames = genes.stream().map(Enum::name).toList();
        state.appendEvent(SimEvent.builder()
                .type(SimEvent.Type.NPC_POLICY_EFFECT_APPLIED)
                .actorId(agent.getId())
                .visibility(0.08)
                .payload(Map.of("genes", geneNames))
                .build());
    }

    // ---- Relationship / score helpers ----

    private String strongestSuspicionTarget(WorldSimState state, String agentId) {
        Map<String, RelationshipVector> outgoing = state.getRelationships().get(agentId);
        if (outgoing == null || outgoing.isEmpty()) {
            return null;
        }
        String best = null;
        double bestSusp = -1.0;
        for (String toId : new TreeSet<>(outgoing.keySet())) {
            RelationshipVector rv = outgoing.get(toId);
            if (rv != null && rv.getSuspicion() > bestSusp) {
                bestSusp = rv.getSuspicion();
                best = toId;
            }
        }
        return best;
    }

    private Map.Entry<String, Double> strongestPosterior(SimAgent agent, String prefix) {
        return agent.getLastPosteriors().entrySet().stream()
                .filter(entry -> entry.getKey().startsWith(prefix))
                .max(Map.Entry.<String, Double>comparingByValue()
                        .thenComparing(Map.Entry::getKey, Comparator.reverseOrder()))
                .orElse(null);
    }

    private String posteriorTarget(String atom) {
        int open = atom.indexOf('(');
        int close = atom.lastIndexOf(')');
        return open >= 0 && close > open ? atom.substring(open + 1, close) : atom;
    }

    private String normalizedGoalPart(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        return value.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9._-]+", "_");
    }

    private double partyScore(WorldSimState state, SimAgent agent) {
        SimAgent party = state.partyAgent();
        if (party == null) {
            return 0.0;
        }
        RelationshipVector rel = state.relationship(agent.getId(), party.getId());
        if (rel == null) {
            return 0.0;
        }
        return (rel.getTrust() - 0.5) * 0.6
                + (rel.getAffinity() - 0.5) * 0.4
                - rel.getFear() * 0.3
                - rel.getSuspicion() * 0.2;
    }

    private double partyFear(WorldSimState state, SimAgent agent) {
        SimAgent party = state.partyAgent();
        if (party == null) {
            return 0.0;
        }
        RelationshipVector rel = state.relationship(agent.getId(), party.getId());
        return rel != null ? rel.getFear() : 0.0;
    }

    private AgentContinuity.PartyPredisposition predispositionFromScore(double score,
                                                                         double fearToParty) {
        if (fearToParty > 0.6) {
            return AgentContinuity.PartyPredisposition.Fearful;
        }
        if (score > 0.6) return AgentContinuity.PartyPredisposition.Devoted;
        if (score > 0.25) return AgentContinuity.PartyPredisposition.Friendly;
        if (score > -0.2) return AgentContinuity.PartyPredisposition.Neutral;
        if (score > -0.45) return AgentContinuity.PartyPredisposition.Wary;
        if (score > -0.7) return AgentContinuity.PartyPredisposition.Rivalrous;
        return AgentContinuity.PartyPredisposition.Hostile;
    }

    // ---- Planning helpers ----

    private AgentContinuity.ActionState ambientStateFromNeeds(SimAgent agent) {
        if (agent.need("stress") > 0.6) return AgentContinuity.ActionState.Recovering;
        if (agent.need("security") > 0.6) return AgentContinuity.ActionState.Guarding;
        if (agent.need("certainty") > 0.6) return AgentContinuity.ActionState.Investigating;
        if (agent.need("status") > 0.6) return AgentContinuity.ActionState.SocialPositioning;
        return AgentContinuity.ActionState.Idle;
    }

    private AgentContinuity.ActionState stateFromGroup(GeneCatalog.Group group) {
        return switch (group) {
            case INFORMATION -> AgentContinuity.ActionState.Investigating;
            case SOCIAL -> AgentContinuity.ActionState.SocialPositioning;
            case RUMOR -> AgentContinuity.ActionState.Scheming;
            case COERCION -> AgentContinuity.ActionState.Opposing;
            case FINANCE -> AgentContinuity.ActionState.ManagingResources;
            case PROTECTION -> AgentContinuity.ActionState.Guarding;
            case SUBTERFUGE -> AgentContinuity.ActionState.Scheming;
            case FACTION_POLITICS -> AgentContinuity.ActionState.SocialPositioning;
            case RELIEF -> AgentContinuity.ActionState.Supporting;
            case SUCCESSION -> AgentContinuity.ActionState.Scheming;
            case TIMING -> AgentContinuity.ActionState.Investigating;
        };
    }

    private String proposalTargetId(PolicyArbitration arb) {
        if (arb == null || arb.getSelectedProposalId() == null) {
            return null;
        }
        return arb.getProposals().stream()
                .filter(p -> arb.getSelectedProposalId().equals(p.getProposalId()))
                .findFirst()
                .map(PolicyProposal::getTargetId)
                .orElse(null);
    }

    private String highestPoliticalUtilityRumor(WorldSimState state) {
        String best = null;
        double bestUtil = -1.0;
        for (String rid : state.sortedRumorIds()) {
            Rumor r = state.getRumors().get(rid);
            if (r != null && r.getPoliticalUtility() > bestUtil) {
                bestUtil = r.getPoliticalUtility();
                best = rid;
            }
        }
        return best;
    }

    // ---- State accessors ----

    private double houseDebtOf(WorldSimState state, SimAgent agent) {
        if (agent.getHouseId() == null) {
            return 0.0;
        }
        SimHouse house = state.getHouses().get(agent.getHouseId());
        return house != null ? house.getDebt() : 0.0;
    }

    private double regionUnrestOf(WorldSimState state, SimAgent agent) {
        if (agent.getLocationId() == null) {
            return 0.0;
        }
        SimRegion region = state.getRegions().get(agent.getLocationId());
        return region != null ? region.getLocalUnrest() : 0.0;
    }
}

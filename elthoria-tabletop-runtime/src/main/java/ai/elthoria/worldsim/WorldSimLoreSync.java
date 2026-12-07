package ai.elthoria.worldsim;

import ai.elthoria.models.Lorebook;
import ai.elthoria.models.LorebookEntry;
import ai.elthoria.repositories.LorebookEntryRepository;
import ai.elthoria.repositories.LorebookRepository;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.TableOracleState;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Keeps a campaign-scoped "Living World" lorebook in sync with the game's primary
 * world simulation. Entries are keyed by entity names, so the existing keyword
 * activation pipeline (LorebookActivationService) injects current world state into
 * the AI GM and every other lore-aware surface whenever a faction, region,
 * settlement, or NPC is mentioned in conversation.
 */
@Slf4j
@Component
public class WorldSimLoreSync {

    /** Marker stored in the lorebook description so the sync can find its own book. */
    private static final String MARKER_PREFIX = "[world-sim:";

    @Autowired
    private LorebookRepository lorebookRepository;
    @Autowired
    private LorebookEntryRepository lorebookEntryRepository;

    @Autowired(required = false)
    private PlatformTransactionManager transactionManager;

    /** Opens the isolated transaction the rebuild runs in; see {@link #syncLore}. */
    private TransactionTemplate isolatedWrite;

    @PostConstruct
    void buildIsolatedWriteTemplate() {
        if (transactionManager != null) {
            isolatedWrite = new TransactionTemplate(transactionManager);
            isolatedWrite.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        }
    }

    /**
     * Rebuild the sim's lorebook from current state (no-op when writeLore is off).
     *
     * <p>The rebuild gets its own transaction, committed inside the try block. The lorebook is a
     * derived artifact and must never be able to undo a week: a failed write joins the
     * <em>caller's</em> transaction and marks it rollback-only, so {@code advanceWeek} dies at
     * commit with "Transaction silently rolled back because it has been marked as rollback-only"
     * even though the exception was caught here. Annotating this method {@code REQUIRES_NEW}
     * would only move that commit outside the catch — see {@link WorldSimEventLogService#record}.
     */
    public void syncLore(WorldSimulation sim, WorldSimState state) {
        if (!state.isWriteLore()) {
            return;
        }
        try {
            isolated(() -> rebuildLorebook(sim, state));
        } catch (RuntimeException e) {
            // Stack trace included: a bare message hid a NOT NULL violation for weeks.
            log.warn("World sim {}: lore sync failed: {}", sim.getId(), e.getMessage(), e);
        }
    }

    private void rebuildLorebook(WorldSimulation sim, WorldSimState state) {
        Lorebook book = findManagedBook(sim);
        if (book == null) {
            book = new Lorebook();
            book.setScope(Lorebook.LorebookScope.CAMPAIGN);
            book.setCampaignId(sim.getGameId());
            book.setTokenBudget(2500);
        }
        book.setName("Living World — " + sim.getName());
        book.setDescription("Auto-maintained by the world simulation (week " + state.getWeek()
                + "). Entries refresh after every advance. " + marker(sim));
        book.setEnabled(true);
        book = lorebookRepository.save(book);

        lorebookEntryRepository.deleteByLorebookId(book.getId());
        List<LorebookEntry> entries = buildEntries(book.getId(), state);
        lorebookEntryRepository.saveAll(entries);
        log.info("World sim {}: lorebook '{}' synced with {} entries",
                sim.getId(), book.getName(), entries.size());
    }

    /**
     * Run the rebuild in its own transaction when there is a transaction manager to open one
     * with. Mirrors {@link WorldSimEventLogService}: the commit has to happen inside the caller's
     * try block for the failure to be absorbable.
     */
    private void isolated(Runnable work) {
        TransactionTemplate template = isolatedWrite;
        if (template == null) {
            work.run();
            return;
        }
        template.execute(status -> {
            work.run();
            return null;
        });
    }

    /** Disable the sim's lorebook (sim lost primary status or was deleted). */
    @Transactional
    public void disableLore(WorldSimulation sim) {
        Lorebook book = findManagedBook(sim);
        if (book != null && book.isEnabled()) {
            book.setEnabled(false);
            lorebookRepository.save(book);
        }
    }

    private Lorebook findManagedBook(WorldSimulation sim) {
        return lorebookRepository
                .findByScopeAndCampaignId(Lorebook.LorebookScope.CAMPAIGN, sim.getGameId()).stream()
                .filter(book -> book.getDescription() != null && book.getDescription().contains(marker(sim)))
                .findFirst()
                .orElse(null);
    }

    private String marker(WorldSimulation sim) {
        return MARKER_PREFIX + sim.getId() + "]";
    }

    // ------------------------------------------------------------------
    // Entry construction
    // ------------------------------------------------------------------

    private List<LorebookEntry> buildEntries(Long bookId, WorldSimState state) {
        List<LorebookEntry> entries = new ArrayList<>();
        int order = 10;

        entries.add(entry(bookId, "world,realm,kingdom", overviewContent(state),
                "world-sim:overview", true, order));
        order += 10;

        entries.add(entry(bookId, "oracle,chaos,omen,fate,portent", oracleContent(state),
                "world-sim:oracle", true, order));
        order += 10;

        List<SimFaction> factions = state.getFactions().values().stream()
                .sorted(Comparator.comparingDouble(SimFaction::getPower).reversed()
                        .thenComparing(SimFaction::getId))
                .limit(12).toList();
        for (SimFaction faction : factions) {
            entries.add(entry(bookId, faction.getName(), factionContent(state, faction),
                    "world-sim:faction:" + faction.getId(), false, order));
            order += 5;
        }

        List<SimRegion> regions = state.getRegions().values().stream()
                .sorted(Comparator.comparing(SimRegion::getId))
                .limit(12).toList();
        for (SimRegion region : regions) {
            entries.add(entry(bookId, region.getName(), regionContent(state, region),
                    "world-sim:region:" + region.getId(), false, order));
            order += 5;
        }

        List<SimSettlement> settlements = state.getSettlements().values().stream()
                .sorted(Comparator.comparingDouble(SimSettlement::getDevelopmentLevel).reversed()
                        .thenComparing(SimSettlement::getId))
                .limit(10).toList();
        for (SimSettlement settlement : settlements) {
            entries.add(entry(bookId, settlement.getName(), settlementContent(state, settlement),
                    "world-sim:settlement:" + settlement.getId(), false, order));
            order += 5;
        }

        List<SimAgent> notables = state.getAgents().values().stream()
                .filter(SimAgent::isActive)
                .filter(agent -> !agent.getId().equals(state.getParty().getPartyAgentId()))
                .sorted(Comparator.comparing((SimAgent agent) -> agent.getTier().ordinal())
                        .thenComparing(SimAgent::getId))
                .limit(14).toList();
        for (SimAgent agent : notables) {
            entries.add(entry(bookId, agent.getName(), agentContent(state, agent),
                    "world-sim:agent:" + agent.getId(), false, order));
            order += 5;
        }
        return entries;
    }

    private LorebookEntry entry(Long bookId, String keys, String content,
                                String comment, boolean constant, int order) {
        LorebookEntry entry = new LorebookEntry();
        entry.setLorebookId(bookId);
        // Keys come from entity names, and a nameless faction/region must not sink the sync:
        // fall back to the marker comment so the row is still written and still readable.
        entry.setKeys(keys == null || keys.isBlank() ? comment : keys);
        entry.setContent(content);
        entry.setComment(comment);
        entry.setConstant(constant);
        entry.setEnabled(true);
        entry.setInsertionOrder(order);
        return entry;
    }

    private String overviewContent(WorldSimState state) {
        StringBuilder sb = new StringBuilder();
        sb.append("Living world status (week ").append(state.getWeek())
                .append(", ").append(state.getSeason()).append("). ");
        var polity = state.primaryPolity();
        if (polity != null) {
            sb.append("Realm stability ").append(pct(polity.getStability()))
                    .append(", collapse risk ").append(pct(polity.getCollapseRisk()))
                    .append(", war ").append(pct(state.getMacro().getWarPrevalence()))
                    .append(", famine ").append(pct(state.getMacro().getFaminePressure()))
                    .append(". ");
        }
        sb.append("Party reputation ").append(pct(state.getParty().getReputation())).append(". ");
        GraphSnapshot graph = state.getGraphSnapshot();
        if (graph != null && graph.getUnifiedGraphMeta() != null) {
            Object loreNodes = graph.getUnifiedGraphMeta().get("loreNodeCount");
            Object loreEdges = graph.getUnifiedGraphMeta().get("loreEdgeCount");
            if (loreNodes != null || loreEdges != null) {
                sb.append("Graph-linked lore nodes ").append(loreNodes == null ? 0 : loreNodes)
                        .append(", lore relevance edges ").append(loreEdges == null ? 0 : loreEdges).append(". ");
            }
        }
        List<Rumor> hot = state.getRumors().values().stream()
                .sorted(Comparator.comparingDouble(Rumor::getVirality).reversed()
                        .thenComparing(Rumor::getId))
                .limit(4).toList();
        if (!hot.isEmpty()) {
            sb.append("Current rumors: ");
            for (Rumor rumor : hot) {
                sb.append(rumor.getSummary()).append("; ");
            }
        }
        return sb.toString().trim();
    }

    private String oracleContent(WorldSimState state) {
        TableOracleState oracle = state.getTableOracle();
        if (oracle == null) {
            return "Table oracle: chaos factor 5/9, steady. No tables injected.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Table oracle: chaos factor ").append(oracle.getChaosFactor()).append("/9");
        if (oracle.getLastChaosDelta() > 0) {
            sb.append(", rising");
        } else if (oracle.getLastChaosDelta() < 0) {
            sb.append(", easing");
        } else {
            sb.append(", steady");
        }
        sb.append(". High chaos means a turbulent world and bolder NPCs; low chaos means stability. ");
        if (oracle.getTables().isEmpty()) {
            sb.append("No tables injected. ");
        } else {
            sb.append("Active table concepts: ");
            oracle.getTables().stream().limit(6).forEach(table ->
                    sb.append(table.getConcept() == null ? table.getName() : table.getConcept())
                            .append(" (").append(pct(table.getMagnitude())).append("); "));
        }
        if (!oracle.getCurrentWeekEvents().isEmpty()) {
            sb.append("This week the oracle decreed: ");
            oracle.getCurrentWeekEvents().stream().limit(3).forEach(event -> {
                sb.append('"').append(event.getEntry() != null ? event.getEntry() : event.getMeaning())
                        .append("\" (").append(event.getFocus());
                if (event.getTargetName() != null) {
                    sb.append(", touching ").append(event.getTargetName());
                }
                sb.append("); ");
            });
        }
        sb.append("Resolve open yes/no questions with the fate_check tool; rulings become canon.");
        return sb.toString().trim();
    }

    private String factionContent(WorldSimState state, SimFaction faction) {
        String content = faction.getName() + " (" + faction.getType() + "): power " + pct(faction.getPower())
                + ", wealth " + pct(faction.getWealth())
                + ", public support " + pct(faction.getPublicSupport())
                + ", desperation " + pct(faction.getDesperation())
                + (faction.getHeadAgentId() != null ? ", led by " + faction.getHeadAgentId() : "")
                + ". Current sim-tracked stance; may shift weekly.";
        return content + graphLoreSuffix(state, faction.getId());
    }

    private String regionContent(WorldSimState state, SimRegion region) {
        StringBuilder sb = new StringBuilder();
        sb.append(region.getName()).append(": ")
                .append(region.getClimate() == null ? "" : region.getClimate() + " ")
                .append(region.getTerrainType() == null ? "region" : region.getTerrainType())
                .append(", safety ").append(pct(region.getSafety()))
                .append(", unrest ").append(pct(region.getLocalUnrest()))
                .append(", devastation ").append(pct(region.getDevastation())).append(".");
        if (!region.getSettlementIds().isEmpty()) {
            sb.append(" Settlements: ");
            region.getSettlementIds().stream().limit(5).forEach(id -> {
                SimSettlement settlement = state.getSettlements().get(id);
                if (settlement != null) {
                    sb.append(settlement.getName()).append(", ");
                }
            });
        }
        return sb.toString().replaceAll(", $", "") + graphLoreSuffix(state, region.getId());
    }

    private String settlementContent(WorldSimState state, SimSettlement settlement) {
        SimRegion region = settlement.getRegionId() != null
                ? state.getRegions().get(settlement.getRegionId()) : null;
        String content = settlement.getName() + " (" + settlement.getType() + ")"
                + (region != null ? " in " + region.getName() : "")
                + (settlement.getHexCoordinate() != null ? " at hex " + settlement.getHexCoordinate() : "")
                + ": development " + pct(settlement.getDevelopmentLevel())
                + ", security " + pct(settlement.getSecurity())
                + ", unrest risk " + pct(settlement.getUnrestRisk()) + ".";
        return content + graphLoreSuffix(state, settlement.getId());
    }

    private String agentContent(WorldSimState state, SimAgent agent) {
        SimRegion region = agent.getLocationId() != null
                ? state.getRegions().get(agent.getLocationId()) : null;
        SimFaction faction = agent.getFactionId() != null
                ? state.getFactions().get(agent.getFactionId()) : null;
        String action = agent.getContinuity() != null
                && agent.getContinuity().getCurrentActionLabel() != null
                ? agent.getContinuity().getCurrentActionLabel() : "biding time";
        String disposition = agent.getContinuity() != null
                && agent.getContinuity().getPartyPredisposition() != null
                ? agent.getContinuity().getPartyPredisposition().name() : "Neutral";
        String content = agent.getName() + " — " + agent.getRole()
                + (faction != null ? " of " + faction.getName() : "")
                + (region != null ? ", currently in " + region.getName() : "")
                + ". Disposition to party: " + disposition
                + ". Currently: " + action + ".";
        return content + graphLoreSuffix(state, agent.getId());
    }

    private String graphLoreSuffix(WorldSimState state, String entityId) {
        List<String> refs = graphLoreReferences(state, entityId);
        return refs.isEmpty() ? "" : " Graph-linked lore: " + String.join("; ", refs) + ".";
    }

    private List<String> graphLoreReferences(WorldSimState state, String entityId) {
        if (state == null || entityId == null || state.getGraphSnapshot() == null) {
            return List.of();
        }
        GraphSnapshot snapshot = state.getGraphSnapshot();
        Map<String, GraphSnapshot.Node> loreNodes = snapshot.getNodes().stream()
                .filter(node -> "lore".equals(node.getType()) || "npc_lore".equals(node.getType()))
                .collect(java.util.stream.Collectors.toMap(
                        GraphSnapshot.Node::getId,
                        node -> node,
                        (left, right) -> left,
                        java.util.LinkedHashMap::new));
        List<String> refs = new ArrayList<>();
        for (GraphSnapshot.Edge edge : snapshot.getEdges()) {
            boolean linked = entityId.equals(edge.getTo())
                    && ("lore_relevance".equals(edge.getType()) || "source_lore".equals(edge.getType()));
            if (!linked) {
                continue;
            }
            GraphSnapshot.Node lore = loreNodes.get(edge.getFrom());
            if (lore == null || lore.getLabel() == null || lore.getLabel().isBlank()) {
                continue;
            }
            String label = lore.getLabel();
            if (!refs.contains(label)) {
                refs.add(label);
            }
            if (refs.size() >= 4) {
                break;
            }
        }
        return refs;
    }

    private String pct(double value) {
        return Math.round(value * 100) + "%";
    }
}

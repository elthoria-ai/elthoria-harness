package ai.elthoria.mcp.server;

import ai.elthoria.mcp.ElthoriaMcpProviders;
import ai.elthoria.mcp.McpToolRegistry;
import ai.elthoria.mcp.PlayConnectionMcpTools;
import ai.elthoria.services.board.HexBoardService;
import ai.elthoria.services.board.TacticalBoardService;
import ai.elthoria.services.combat.CombatCommandService;
import ai.elthoria.services.content.ContentWorkbenchService;
import ai.elthoria.worldsim.WorldSimulationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that elthoria-mcp-server boots a full, self-contained headless tabletop runtime
 * (JPA + H2 + Board/Combat/WorldSim/Content Workbench + 300+ MCP tools) directly from
 * elthoria-harness without any external game application jar on the classpath.
 */
@SpringBootTest(
        classes = StandaloneMcpServerApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.main.allow-circular-references=true",
                "spring.datasource.url=jdbc:h2:mem:harness-self-contained;DB_CLOSE_DELAY=-1",
                "spring.datasource.driverClassName=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=password",
                "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "spring.session.store-type=none",
                "spring.h2.console.enabled=false",
                "mcp.server.enabled=true",
                "mcp.server.transport=sse",
                "mcp.autoconfig.enabled=false",
                "kompile.remote.enabled=false",
                "kompile.local.enabled=false",
                "elthoria.worldsim.auto-advance.enabled=false",
                "campaignbuilder.wal.enabled=false",
                "campaignbuilder.wal.archive.scheduled=false"
        }
)
class SelfContainedTabletopServerTest {

    @Autowired
    private ElthoriaMcpProviders mcpProviders;

    @Autowired
    private McpToolRegistry toolRegistry;

    @Autowired
    private PlayConnectionMcpTools playConnectionTools;

    @Autowired
    private TacticalBoardService tacticalBoardService;

    @Autowired
    private HexBoardService hexBoardService;

    @Autowired
    private CombatCommandService combatCommandService;

    @Autowired
    private WorldSimulationService worldSimulationService;

    @Autowired
    private ContentWorkbenchService contentWorkbenchService;

    @Test
    void bootsFullHeadlessRuntimeAndRegistersCompleteMcpToolSurface() {
        assertNotNull(playConnectionTools);
        assertNotNull(tacticalBoardService);
        assertNotNull(hexBoardService);
        assertNotNull(combatCommandService);
        assertNotNull(worldSimulationService);
        assertNotNull(contentWorkbenchService);

        Set<String> providerToolNames = mcpProviders.getToolSpecifications().stream()
                .map(spec -> spec.tool().name())
                .collect(Collectors.toSet());

        assertTrue(providerToolNames.size() >= 250,
                "Expected full self-contained MCP tool surface (>=250 tools), got " + providerToolNames.size());
        assertTrue(providerToolNames.contains("get_play_connection"), "Missing get_play_connection");
        assertTrue(providerToolNames.contains("get_play_dashboard"), "Missing get_play_dashboard");
        assertTrue(providerToolNames.contains("roll_dice"), "Missing roll_dice");
        assertTrue(providerToolNames.contains("inspect_obsidian_vault"), "Missing inspect_obsidian_vault");
        assertTrue(providerToolNames.contains("import_obsidian_statblocks"), "Missing import_obsidian_statblocks");
        assertTrue(providerToolNames.contains("import_obsidian_roll_tables"), "Missing import_obsidian_roll_tables");
        int totalRegistered = toolRegistry.aggregateSpecifications().size();
        assertTrue(totalRegistered >= 250,
                "Expected McpToolRegistry to expose >=250 tools, got " + totalRegistered);
    }
}

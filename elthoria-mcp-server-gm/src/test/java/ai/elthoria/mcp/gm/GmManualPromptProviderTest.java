package ai.elthoria.mcp.gm;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.Map;

/**
 * Contract test for the GM playbook prompts: an MCP harness acting as Game
 * Master discovers these prompts through the protocol and loads them into its
 * system context. Verifies the manual teaches real tool names, the bootstrap
 * sequence, and stays stable in shape.
 */
class GmManualPromptProviderTest {

    private final GmManualPromptProvider provider = new GmManualPromptProvider();

    @Test
    void exposesManualAndQuickstartPrompts() {
        var specs = provider.getPromptSpecifications();
        org.junit.jupiter.api.Assertions.assertEquals(2, specs.size());
        org.junit.jupiter.api.Assertions.assertEquals("elthoria_gm_manual", specs.get(0).prompt().name());
        org.junit.jupiter.api.Assertions.assertEquals("elthoria_gm_quickstart", specs.get(1).prompt().name());
    }

    @Test
    void manualTeachesRealToolNames() {
        var specs = provider.getPromptSpecifications();
        String manual = render(specs.get(0));

        // every named tool below must exist on the server surface
        org.junit.jupiter.api.Assertions.assertTrue(manual.contains("OPTIONAL DELEGATION"));
        org.junit.jupiter.api.Assertions.assertTrue(manual.contains("not the normal turn"));

        for (String tool : new String[]{
                "elthoria_start_session", "elthoria_set_context", "elthoria_chat",
                "roll_dice", "roll_skill_check", "roll_attack", "roll_saving_throw",
                "fate_check", "lookup_chaos_factor", "roll_random_event",
                "get_world_sim_overview", "get_world_latest_week", "advance_world_week",
                "list_world_entities", "search_tools", "list_tool_categories", "get_tool_details"}) {
            org.junit.jupiter.api.Assertions.assertTrue(manual.contains(tool),
                    "manual must teach real tool: " + tool);
        }
    }

    @Test
    void quickstartDocumentsExternalGmOwnership() {
        String quick = render(provider.getPromptSpecifications().get(1));
        org.junit.jupiter.api.Assertions.assertTrue(quick.contains("You are the GM"));
        org.junit.jupiter.api.Assertions.assertTrue(quick.contains("optional nested-AI delegation"));
        org.junit.jupiter.api.Assertions.assertTrue(quick.contains("roll_dice"));
    }

    @Test
    void promptsDescribeTheGenericOracleWithoutProprietaryRulesClaims() {
        var specs = provider.getPromptSpecifications();
        String manual = render(specs.get(0));
        org.junit.jupiter.api.Assertions.assertTrue(manual.contains("generic percentile oracle"));
        org.junit.jupiter.api.Assertions.assertTrue(manual.contains("original neutral examples"));
        org.junit.jupiter.api.Assertions.assertTrue(manual.contains("roll_custom_table"));
        for (var spec : specs) {
            org.junit.jupiter.api.Assertions.assertFalse(
                    render(spec).toLowerCase(java.util.Locale.ROOT).contains("mythic"));
            org.junit.jupiter.api.Assertions.assertFalse(
                    spec.prompt().description().toLowerCase(java.util.Locale.ROOT).contains("mythic"));
        }
    }

    @Test
    void promptResultsCarryUserMessageContent() {
        var specs = provider.getPromptSpecifications();
        var result = specs.get(0).promptHandler().apply(null,
                new io.modelcontextprotocol.spec.McpSchema.GetPromptRequest("elthoria_gm_manual", Map.of()));
        org.junit.jupiter.api.Assertions.assertFalse(result.messages().isEmpty());
        org.junit.jupiter.api.Assertions.assertEquals(
                io.modelcontextprotocol.spec.McpSchema.Role.USER,
                result.messages().get(0).role());
        org.junit.jupiter.api.Assertions.assertTrue(
                ((io.modelcontextprotocol.spec.McpSchema.TextContent) result.messages().get(0).content())
                        .text().length() > 500,
                "manual must be substantive");
    }

    private String render(io.modelcontextprotocol.server.McpServerFeatures.SyncPromptSpecification spec) {
        var result = spec.promptHandler().apply(null,
                new io.modelcontextprotocol.spec.McpSchema.GetPromptRequest("elthoria_gm_quickstart", Map.of()));
        return ((io.modelcontextprotocol.spec.McpSchema.TextContent) result.messages().get(0).content()).text();
    }
}

package ai.elthoria.mcp;

import ai.elthoria.mcp.spi.McpPromptProvider;
import ai.elthoria.mcp.spi.McpResourceProvider;
import ai.elthoria.mcp.spi.McpToolProvider;
import io.modelcontextprotocol.server.McpServerFeatures;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Host adapter that contributes every Campaign Builder MCP tool, resource, and
 * prompt class to the reusable MCP server runtime
 * ({@code elthoria-mcp-server-core}) through the provider SPI.
 *
 * <p>The tool classes themselves live in this host because they are wired to
 * host services (characters, combat, world simulation, ...); the transport and
 * registration plumbing is host-neutral and comes from core.</p>
 */
@Component
@Lazy
public class ElthoriaMcpProviders implements McpToolProvider, McpResourceProvider, McpPromptProvider {

    private final List<Supplier<List<McpServerFeatures.SyncToolSpecification>>> toolSuppliers = new ArrayList<>();
    private final List<Supplier<List<McpServerFeatures.SyncResourceSpecification>>> resourceSuppliers = new ArrayList<>();
    private final List<Supplier<List<McpServerFeatures.SyncPromptSpecification>>> promptSuppliers = new ArrayList<>();

    @Lazy
    public ElthoriaMcpProviders(
            CharacterMcpTools characterTools,
            BonusCalculationMcpTools bonusTools,
            CombatMcpTools combatTools,
            EquipmentMcpTools equipmentTools,
            SpellMcpTools spellTools,
            NpcMcpTools npcTools,
            DiceMcpTools diceTools,
            GridMcpTools gridTools,
            TableRollerMcpTools tableRollerTools,
            SearchMcpTools searchTools,
            MapMcpTools mapTools,
            BuffMcpTools buffTools,
            GameMechanicsMcpTools gameMechanicsTools,
            CombatActionMcpTools combatActionTools,
            ToolDiscoveryMcpTools toolDiscoveryTools,
            UndoMcpTools undoTools,
            PromptTemplateMcpTools promptTemplateTools,
            JournalMcpTools journalTools,
            HexMcpTools hexTools,
            HexBoardMcpTools hexBoardTools,
            TacticalBoardMcpTools tacticalBoardTools,
            BoardVisionMcpTools boardVisionTools,
            KompileRagMcpTools kompileRagTools,
            EncounterGenerationMcpTools encounterGenTools,
            SessionContextMcpTools sessionContextTools,
            PlayDashboardMcpTools playDashboardTools,
            PlayConnectionMcpTools playConnectionTools,
            LorebookMcpTools lorebookTools,
            NpcAgentMcpTools npcAgentTools,
            WorldSimMcpTools worldSimTools,
            WorldNarrativeMcpTools worldNarrativeTools,
            SceneExperienceMcpTools sceneExperienceTools,
            MediaAssetMcpTools mediaAssetTools,
            ContentWorkbenchMcpTools contentWorkbenchTools,
            StealthNpcMcpTools stealthNpcTools,
            ObsidianMcpTools obsidianTools,
            CharacterMcpResources characterResources,
            RulesMcpResources rulesResources,
            CombatMcpResources combatResources,
            GmAssistantMcpPrompts gmPrompts,
            CharacterMcpPrompts characterPrompts,
            CombatMcpPrompts combatPrompts) {
        toolSuppliers.add(characterTools::getToolSpecifications);
        toolSuppliers.add(bonusTools::getToolSpecifications);
        toolSuppliers.add(combatTools::getToolSpecifications);
        toolSuppliers.add(equipmentTools::getToolSpecifications);
        toolSuppliers.add(spellTools::getToolSpecifications);
        toolSuppliers.add(npcTools::getToolSpecifications);
        toolSuppliers.add(diceTools::getToolSpecifications);
        toolSuppliers.add(gridTools::getToolSpecifications);
        toolSuppliers.add(tableRollerTools::getToolSpecifications);
        toolSuppliers.add(searchTools::getToolSpecifications);
        toolSuppliers.add(mapTools::getToolSpecifications);
        toolSuppliers.add(buffTools::getToolSpecifications);
        toolSuppliers.add(gameMechanicsTools::getToolSpecifications);
        toolSuppliers.add(combatActionTools::getToolSpecifications);
        toolSuppliers.add(toolDiscoveryTools::getToolSpecifications);
        toolSuppliers.add(undoTools::getToolSpecifications);
        toolSuppliers.add(promptTemplateTools::getToolSpecifications);
        toolSuppliers.add(journalTools::getToolSpecifications);
        toolSuppliers.add(hexTools::getToolSpecifications);
        toolSuppliers.add(hexBoardTools::getToolSpecifications);
        toolSuppliers.add(tacticalBoardTools::getToolSpecifications);
        toolSuppliers.add(boardVisionTools::getToolSpecifications);
        toolSuppliers.add(kompileRagTools::getToolSpecifications);
        toolSuppliers.add(encounterGenTools::getToolSpecifications);
        toolSuppliers.add(sessionContextTools::getToolSpecifications);
        toolSuppliers.add(playDashboardTools::getToolSpecifications);
        toolSuppliers.add(playConnectionTools::getToolSpecifications);
        toolSuppliers.add(lorebookTools::getToolSpecifications);
        toolSuppliers.add(npcAgentTools::getToolSpecifications);
        toolSuppliers.add(worldSimTools::getToolSpecifications);
        toolSuppliers.add(worldNarrativeTools::getToolSpecifications);
        toolSuppliers.add(sceneExperienceTools::getToolSpecifications);
        toolSuppliers.add(mediaAssetTools::getToolSpecifications);
        toolSuppliers.add(contentWorkbenchTools::getToolSpecifications);
        toolSuppliers.add(stealthNpcTools::getToolSpecifications);
        toolSuppliers.add(obsidianTools::getToolSpecifications);
        resourceSuppliers.add(characterResources::getResourceSpecifications);
        resourceSuppliers.add(rulesResources::getResourceSpecifications);
        resourceSuppliers.add(combatResources::getResourceSpecifications);
        promptSuppliers.add(gmPrompts::getPromptSpecifications);
        promptSuppliers.add(characterPrompts::getPromptSpecifications);
        promptSuppliers.add(combatPrompts::getPromptSpecifications);
    }

    @Override
    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        List<McpServerFeatures.SyncToolSpecification> all = new ArrayList<>();
        for (Supplier<List<McpServerFeatures.SyncToolSpecification>> supplier : toolSuppliers) {
            List<McpServerFeatures.SyncToolSpecification> specs = supplier.get();
            if (specs != null && !specs.isEmpty()) {
                all.addAll(specs);
            }
        }
        return all;
    }

    @Override
    public List<McpServerFeatures.SyncResourceSpecification> getResourceSpecifications() {
        List<McpServerFeatures.SyncResourceSpecification> all = new ArrayList<>();
        for (Supplier<List<McpServerFeatures.SyncResourceSpecification>> supplier : resourceSuppliers) {
            List<McpServerFeatures.SyncResourceSpecification> specs = supplier.get();
            if (specs != null && !specs.isEmpty()) {
                all.addAll(specs);
            }
        }
        return all;
    }

    @Override
    public List<McpServerFeatures.SyncPromptSpecification> getPromptSpecifications() {
        List<McpServerFeatures.SyncPromptSpecification> all = new ArrayList<>();
        for (Supplier<List<McpServerFeatures.SyncPromptSpecification>> supplier : promptSuppliers) {
            List<McpServerFeatures.SyncPromptSpecification> specs = supplier.get();
            if (specs != null && !specs.isEmpty()) {
                all.addAll(specs);
            }
        }
        return all;
    }
}

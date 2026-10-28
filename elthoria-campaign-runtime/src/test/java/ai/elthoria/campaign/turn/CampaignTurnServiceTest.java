package ai.elthoria.campaign.turn;

import ai.elthoria.application.port.ActionParsingPort;
import ai.elthoria.application.port.AgentExecutionPort;
import ai.elthoria.application.port.AgentLimitsPort;
import ai.elthoria.application.port.AgentRegistryPort;
import ai.elthoria.application.port.ChatMessageWritePort;
import ai.elthoria.application.port.ChatPromptPort;
import ai.elthoria.application.port.ChatSessionLifecyclePort;
import ai.elthoria.application.port.ChatSessionPreferencesPort;
import ai.elthoria.application.port.McpToolCatalogPort;
import ai.elthoria.application.port.NarrationGroundingPort;
import ai.elthoria.application.port.NarrativeExtractionPort;
import ai.elthoria.application.port.PromptContextPort;
import ai.elthoria.application.port.PromptTemplatePort;
import ai.elthoria.application.port.WorldContextPort;
import ai.elthoria.contracts.agents.AgentExecutionEvent;
import ai.elthoria.contracts.agents.AgentExecutionResult;
import ai.elthoria.contracts.agents.AgentLimitStatus;
import ai.elthoria.contracts.agents.AgentProviderDefinition;
import ai.elthoria.contracts.chat.CampaignParticipant;
import ai.elthoria.contracts.chat.CampaignTurnCommand;
import ai.elthoria.contracts.chat.ChatActionDefinition;
import ai.elthoria.contracts.chat.ChatMessageSummary;
import ai.elthoria.contracts.prompt.PromptContextOptions;
import ai.elthoria.memory.CampaignTurnMemoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CampaignTurnServiceTest {

    private final ChatMessageWritePort messageWritePort = mock(ChatMessageWritePort.class);
    private final ChatPromptPort chatPromptPort = mock(ChatPromptPort.class);
    private final ChatSessionLifecyclePort sessionLifecyclePort = mock(ChatSessionLifecyclePort.class);
    private final ChatSessionPreferencesPort sessionPreferencesPort =
            mock(ChatSessionPreferencesPort.class);
    private final PromptTemplatePort promptTemplatePort = mock(PromptTemplatePort.class);
    private final PromptContextPort promptContextPort = mock(PromptContextPort.class);
    private final ActionParsingPort actionParsingPort = mock(ActionParsingPort.class);
    private final NarrativeExtractionPort narrativeExtractionPort =
            mock(NarrativeExtractionPort.class);
    private final McpToolCatalogPort mcpToolCatalogPort = mock(McpToolCatalogPort.class);
    private final NarrationGroundingPort narrationGroundingPort =
            mock(NarrationGroundingPort.class);
    private final WorldContextPort worldContextPort = mock(WorldContextPort.class);
    private final AgentRegistryPort agentRegistryPort = mock(AgentRegistryPort.class);
    private final AgentExecutionPort agentExecutionPort = mock(AgentExecutionPort.class);
    private final AgentLimitsPort agentLimitsPort = mock(AgentLimitsPort.class);
    private final CampaignTurnMemoryPort turnMemoryPort = mock(CampaignTurnMemoryPort.class);

    private CampaignTurnService service;
    private AgentProviderDefinition agent;

    @BeforeEach
    void setUp() {
        service = new CampaignTurnService(
                messageWritePort,
                chatPromptPort,
                sessionLifecyclePort,
                sessionPreferencesPort,
                promptTemplatePort,
                promptContextPort,
                actionParsingPort,
                narrativeExtractionPort,
                mcpToolCatalogPort,
                narrationGroundingPort,
                worldContextPort,
                agentRegistryPort,
                agentExecutionPort,
                agentLimitsPort,
                turnMemoryPort);

        agent = new AgentProviderDefinition(
                7L,
                "codex",
                "Codex",
                null,
                "codex",
                null,
                false,
                List.of(),
                Map.of(),
                null,
                true,
                true,
                30_000L,
                300_000L,
                300_000L);
        when(agentRegistryPort.defaultProvider()).thenReturn(Optional.of(agent));
        when(agentRegistryPort.provider("codex")).thenReturn(Optional.of(agent));
        when(turnMemoryPort.recall(any())).thenReturn("REMEMBERED TURN");
    }

    @Test
    void ownsTheCompleteTurnPipelineAndEmitsTransportNeutralActivity() throws Exception {
        PromptContextOptions contextOptions = PromptContextOptions.defaults();
        when(promptContextPort.buildContext(55L, null, List.of(10L), contextOptions))
                .thenReturn("CHARACTER CONTEXT");
        when(worldContextPort.forCampaign(55L)).thenReturn("WORLD STATE");
        when(narrationGroundingPort.consumePendingAlert(3L)).thenReturn("PREVIOUS ALERT");
        when(mcpToolCatalogPort.injectionPrefix("worldsim")).thenReturn("TOOLS\n");

        when(chatPromptPort.build(eq(3L), eq("Open the gate"), anyString(), eq(List.of("gm"))))
                .thenAnswer(invocation -> "PROMPT\n" + invocation.getArgument(2));
        when(messageWritePort.user(3L, "Clean player request")).thenReturn(userMessage());

        AgentExecutionResult providerResult = new AgentExecutionResult(
                "The gate opens.\n\n```action\n"
                        + "{\"type\":\"ROLL_DICE\",\"dice\":\"1d20\"}\n```",
                42,
                250L,
                true,
                null,
                true,
                "Provider quota reached",
                List.of("scene.json"),
                240,
                0.02,
                2,
                "proc-1");

        when(agentExecutionPort.execute(
                eq(agent),
                anyString(),
                org.mockito.ArgumentMatchers.<Consumer<String>>any(),
                org.mockito.ArgumentMatchers.<BiConsumer<String, AgentExecutionEvent>>any()))
                .thenAnswer(invocation -> {
                    Consumer<String> chunkHandler = invocation.getArgument(2);
                    chunkHandler.accept("The gate ");
                    return CompletableFuture.completedFuture(providerResult);
                });

        ChatActionDefinition action = new ChatActionDefinition(
                "ROLL_DICE",
                "{\"type\":\"ROLL_DICE\",\"dice\":\"1d20\"}",
                "PENDING",
                0,
                false);
        when(actionParsingPort.parse(providerResult.content())).thenReturn(List.of(action));
        when(narrativeExtractionPort.extractNarrative(providerResult.content()))
                .thenReturn("The gate opens.");

        ChatMessageSummary stored = assistantMessage("The gate opens.");
        when(messageWritePort.assistant(
                3L,
                "The gate opens.",
                providerResult.content(),
                "codex",
                42,
                250L,
                List.of(action))).thenReturn(stored);

        Map<String, Object> grounding = Map.of("issues", List.of("Gate state needs confirmation"));
        when(narrationGroundingPort.validateAndTrack(3L, 55L, "The gate opens."))
                .thenReturn(grounding);
        when(agentLimitsPort.status("codex")).thenReturn(
                new AgentLimitStatus("codex", true, "quota", "12:00", 15L));

        RecordingObserver observer = new RecordingObserver();
        CampaignTurnResult result = service.execute(command(contextOptions), observer);

        assertSame(stored, result.message());
        assertEquals(List.of(action), result.actions());
        assertEquals("The gate opens.", result.narration());
        assertEquals(grounding, result.grounding());
        assertEquals(List.of("The gate "), observer.chunks);
        assertEquals(List.of(action), observer.actions);
        assertEquals(List.of("scene.json"), observer.modifiedFiles);
        assertEquals(grounding, observer.grounding);
        assertEquals("Provider quota reached", observer.rateLimit.message());

        verify(messageWritePort).user(3L, "Clean player request");
        verify(sessionPreferencesPort).updateTemplates(3L, List.of("gm"));
        verify(turnMemoryPort, never()).remember(any());

        ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
        verify(agentExecutionPort).execute(
                eq(agent),
                promptCaptor.capture(),
                any(),
                any());
        String prompt = promptCaptor.getValue();
        assertTrue(prompt.startsWith("TOOLS\nPROMPT"));
        assertTrue(prompt.contains("PREVIOUS ALERT"));
        assertTrue(prompt.contains("Current campaign ID: 55"));
        assertTrue(prompt.contains("REMEMBERED TURN"));
        assertTrue(prompt.contains("CHARACTER CONTEXT"));
        assertTrue(prompt.contains("WORLD STATE"));
        assertTrue(prompt.contains("Active grid ID: 8"));
        assertTrue(prompt.contains("Active hex campaign map ID: 13"));
        assertTrue(prompt.contains("Aria (PC)"));
    }

    @Test
    void successfulGroundedTurnWritesProviderNeutralMemoryWithCleanPlayerText() throws Exception {
        ChatMessageSummary stored = stubMinimalSuccessfulTurn(Map.of("issues", List.of()));

        CampaignTurnResult result = service.execute(command(PromptContextOptions.defaults()));

        assertSame(stored, result.message());
        verify(turnMemoryPort).remember(new CampaignTurnMemoryPort.CompletedTurn(
                55L,
                3L,
                11L,
                12L,
                "Clean player request",
                "The gate opens.",
                "codex"));
    }

    @Test
    void memoryRecallAndWriteFailuresNeverFailThePlayerTurn() throws Exception {
        ChatMessageSummary stored = stubMinimalSuccessfulTurn(Map.of());
        when(turnMemoryPort.recall(any())).thenThrow(new IllegalStateException("memory offline"));
        doThrow(new IllegalStateException("memory offline")).when(turnMemoryPort).remember(any());

        CampaignTurnResult result = service.execute(command(PromptContextOptions.defaults()));

        assertSame(stored, result.message());
        verify(agentExecutionPort).execute(eq(agent), anyString(), any(), any());
    }

    @Test
    void groundingFailureIsNonFatalButSuppressesUnverifiedMemoryWrite() throws Exception {
        ChatMessageSummary stored = stubMinimalSuccessfulTurn(Map.of());
        when(narrationGroundingPort.validateAndTrack(3L, 55L, "The gate opens."))
                .thenThrow(new IllegalStateException("grounding offline"));

        CampaignTurnResult result = service.execute(command(PromptContextOptions.defaults()));

        assertSame(stored, result.message());
        assertTrue(result.grounding().isEmpty());
        verify(turnMemoryPort, never()).remember(any());
    }

    @Test
    void nullGroundingReportSuppressesUnverifiedMemoryWrite() throws Exception {
        ChatMessageSummary stored = stubMinimalSuccessfulTurn(Map.of());
        when(narrationGroundingPort.validateAndTrack(3L, 55L, "The gate opens."))
                .thenReturn(null);

        CampaignTurnResult result = service.execute(command(PromptContextOptions.defaults()));

        assertSame(stored, result.message());
        assertTrue(result.grounding().isEmpty());
        verify(turnMemoryPort, never()).remember(any());
    }

    @Test
    void formatsParticipantContextAsAReusablePureRuntimeComponent() {
        String formatted = new ParticipantContextFormatter().format(List.of(
                new CampaignParticipant(
                        1L, "Aria", "character", "A wandering knight",
                        "Patient", "Protect the village", true),
                new CampaignParticipant(
                        2L, "Marek", "npc", "The gatekeeper",
                        "Suspicious", "Keep order", null),
                new CampaignParticipant(
                        3L, "Hidden", "npc", "Should not appear",
                        null, null, false)));

        assertTrue(formatted.contains("Aria (PC)"));
        assertTrue(formatted.contains("Marek (NPC)"));
        assertTrue(formatted.contains("Interaction Guidelines"));
        assertTrue(!formatted.contains("Hidden"));
    }

    private ChatMessageSummary stubMinimalSuccessfulTurn(Map<String, Object> grounding) {
        PromptContextOptions contextOptions = PromptContextOptions.defaults();
        when(promptContextPort.buildContext(55L, null, List.of(10L), contextOptions)).thenReturn("");
        when(worldContextPort.forCampaign(55L)).thenReturn("");
        when(narrationGroundingPort.consumePendingAlert(3L)).thenReturn(null);
        when(chatPromptPort.build(eq(3L), eq("Open the gate"), anyString(), eq(List.of("gm"))))
                .thenAnswer(invocation -> "PROMPT\n" + invocation.getArgument(2));
        when(messageWritePort.user(3L, "Clean player request")).thenReturn(userMessage());

        AgentExecutionResult providerResult = new AgentExecutionResult(
                "The gate opens.",
                12,
                50L,
                true,
                null,
                false,
                null,
                List.of(),
                50,
                0.0,
                1,
                "proc-2");
        when(agentExecutionPort.execute(eq(agent), anyString(), any(), any()))
                .thenReturn(CompletableFuture.completedFuture(providerResult));
        when(actionParsingPort.parse(providerResult.content())).thenReturn(List.of());
        when(narrativeExtractionPort.extractNarrative(providerResult.content()))
                .thenReturn("The gate opens.");
        ChatMessageSummary stored = assistantMessage("The gate opens.");
        when(messageWritePort.assistant(
                3L,
                "The gate opens.",
                providerResult.content(),
                "codex",
                12,
                50L,
                List.of())).thenReturn(stored);
        when(narrationGroundingPort.validateAndTrack(3L, 55L, "The gate opens."))
                .thenReturn(grounding);
        return stored;
    }

    private ChatMessageSummary userMessage() {
        return new ChatMessageSummary(
                11L,
                3L,
                "user",
                "Clean player request",
                null,
                null,
                null,
                null,
                Set.of(),
                null,
                null,
                null,
                false);
    }

    private ChatMessageSummary assistantMessage(String content) {
        return new ChatMessageSummary(
                12L,
                3L,
                "assistant",
                content,
                content,
                null,
                null,
                "codex",
                Set.of(),
                42,
                250L,
                null,
                false);
    }

    private CampaignTurnCommand command(PromptContextOptions contextOptions) {
        return new CampaignTurnCommand(
                3L,
                "Open the gate",
                "Clean player request",
                null,
                55L,
                8L,
                13L,
                List.of(10L),
                contextOptions,
                true,
                List.of(new CampaignParticipant(
                        1L,
                        "Aria",
                        "character",
                        "A wandering knight",
                        "Patient",
                        "Protect the village",
                        true)),
                true,
                List.of("gm"),
                false,
                "summary",
                null);
    }

    private static final class RecordingObserver implements CampaignTurnObserver {
        private final List<String> chunks = new ArrayList<>();
        private final List<ChatActionDefinition> actions = new ArrayList<>();
        private List<String> modifiedFiles = List.of();
        private Map<String, Object> grounding = Map.of();
        private CampaignRateLimitNotice rateLimit;

        @Override
        public void onTextChunk(String chunk, boolean structuredJson) {
            chunks.add(chunk);
        }

        @Override
        public void onAction(ChatActionDefinition action) {
            actions.add(action);
        }

        @Override
        public void onFilesModified(List<String> modifiedFiles) {
            this.modifiedFiles = modifiedFiles;
        }

        @Override
        public void onGrounding(Map<String, Object> grounding) {
            this.grounding = grounding;
        }

        @Override
        public void onRateLimit(CampaignRateLimitNotice notice) {
            this.rateLimit = notice;
        }
    }
}

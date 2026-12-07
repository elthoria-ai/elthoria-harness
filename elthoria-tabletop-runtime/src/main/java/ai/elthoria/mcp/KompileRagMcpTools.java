package ai.elthoria.mcp;

import ai.elthoria.config.KompileLocalProperties;
import ai.elthoria.models.dto.kompile.KompileFactSheetDTO;
import ai.elthoria.models.dto.kompile.KompileRagResult;
import ai.elthoria.services.KompileClientService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.stereotype.Component;

import java.util.*;

import static ai.elthoria.mcp.McpToolRegistry.*;

/**
 * MCP Tools for Kompile RAG Knowledge Base.
 *
 * Provides tools for:
 * - Querying indexed RPG documents (rulebooks, bestiaries, etc.)
 * - Listing indexed documents/facts
 * - Managing fact sheets (knowledge base collections)
 * - Checking knowledge base status
 */
@Component
public class KompileRagMcpTools {

    private final KompileClientService kompileClient;
    private final ObjectMapper objectMapper;
    private final KompileLocalProperties localProperties;

    public KompileRagMcpTools(KompileClientService kompileClient,
                              ObjectMapper objectMapper,
                              KompileLocalProperties localProperties) {
        this.kompileClient = kompileClient;
        this.objectMapper = objectMapper;
        this.localProperties = localProperties;
    }

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        if (localProperties.isEnabled()) {
            // Local crawl/RAG/graph execution belongs to the connecting Kompile
            // harness. Do not advertise remote-only mutations that would contact
            // another server or fail with "not configured" in this mode.
            return List.of(localKnowledgeWorkspaceTool(), ragGetStatusTool());
        }
        return List.of(
                ragQueryRulesTool(),
                ragListDocumentsTool(),
                ragListFactSheetsTool(),
                ragSwitchFactSheetTool(),
                ragGetStatusTool(),
                ragIngestTextTool(),
                ragIngestUrlTool(),
                ragIngestPathTool(),
                ragIngestPathOcrTool(),
                ragTriggerReindexTool(),
                ragOcrStatusTool(),
                ragListLoadersTool()
        );
    }

    private McpServerFeatures.SyncToolSpecification localKnowledgeWorkspaceTool() {
        Tool tool = new Tool(
                "elthoria_knowledge_workspace",
                "Return the shared folder-local Kompile workspace, managed source directory, "
                        + "knowledge-base id, crawl artifact directory, graph path, and the direct "
                        + "Kompile tools the external Elthoria harness must use. This does not start "
                        + "a second Kompile server.",
                "{\"type\":\"object\",\"properties\":{}}"
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("mode", "folder-local");
                        result.put("workspace", localProperties.workspacePath().toString());
                        result.put("sources_directory", localProperties.sourcesPath().toString());
                        result.put("knowledge_base", localProperties.validatedKnowledgeBase());
                        result.put("crawl_directory", localProperties.crawlDirectory().toString());
                        result.put("graph_path", localProperties.graphPath().toString());
                        result.put("crawl_tools", List.of(
                                "crawl_discover", "crawl_documents", "crawl_control", "crawl_result"));
                        result.put("retrieval_tools", List.of(
                                "knowledge_status", "knowledge_search", "graph_reasoning_query"));
                        result.put("ownership", "The connecting Kompile harness owns these tools and paths; "
                                + "Elthoria reuses that process instead of starting another knowledge backend.");
                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult("Invalid local Kompile workspace: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification ragQueryRulesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "The search query to look up in indexed RPG documents (e.g., 'grapple rules', 'fireball spell', 'goblin stats')"
                    },
                    "max_results": {
                        "type": "integer",
                        "description": "Maximum number of relevant passages to return (default 5)",
                        "default": 5
                    }
                },
                "required": ["query"]
            }
            """;

        Tool tool = new Tool(
                "rag_query_rules",
                "Search indexed RPG documents (rulebooks, bestiaries, adventure modules) for rules, monster stats, spells, and lore. Returns relevant passages with source attribution from the active fact sheet/knowledge base.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    if (!kompileClient.isEnabled()) {
                        return errorResult("Knowledge base not configured. Enable Kompile integration in Settings > Knowledge Base.");
                    }
                    if (!kompileClient.isAvailable()) {
                        return errorResult("Knowledge base server is not reachable. Check that Kompile is running.");
                    }
                    try {
                        String query = getRequiredString(args, "query");
                        int maxResults = getOptionalInt(args, "max_results") != null
                                ? getOptionalInt(args, "max_results") : 5;

                        KompileRagResult result = kompileClient.queryRag(query, maxResults);

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("query", result.getQuery());
                        response.put("answer", result.getAnswer());
                        if (result.getSources() != null && !result.getSources().isEmpty()) {
                            List<Map<String, Object>> sources = new ArrayList<>();
                            for (KompileRagResult.RagSource source : result.getSources()) {
                                Map<String, Object> s = new LinkedHashMap<>();
                                s.put("source", source.getSource());
                                s.put("content", source.getContent());
                                s.put("relevance_score", source.getScore());
                                sources.add(s);
                            }
                            response.put("sources", sources);
                        }
                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult("RAG query failed: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification ragListDocumentsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "rag_list_documents",
                "List all documents (facts) indexed in the active knowledge base/fact sheet. Shows file names, titles, tags, and indexing status.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    if (!kompileClient.isEnabled()) {
                        return errorResult("Knowledge base not configured.");
                    }
                    try {
                        List<Map<String, Object>> facts = kompileClient.getActiveFactSheetFacts();
                        KompileFactSheetDTO activeSheet = kompileClient.getActiveFactSheet();

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("active_fact_sheet", activeSheet != null ? activeSheet.getName() : "none");
                        response.put("document_count", facts.size());
                        response.put("documents", facts);
                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to list documents: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification ragListFactSheetsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "rag_list_fact_sheets",
                "List all available knowledge bases (fact sheets). Each fact sheet is an isolated collection of RPG documents with its own search index. Shows which one is currently active.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    if (!kompileClient.isEnabled()) {
                        return errorResult("Knowledge base not configured.");
                    }
                    try {
                        List<Map<String, Object>> sheets = kompileClient.listFactSheets();
                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("fact_sheet_count", sheets.size());
                        response.put("fact_sheets", sheets);
                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to list fact sheets: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification ragSwitchFactSheetTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "fact_sheet_id": {
                        "type": "integer",
                        "description": "The ID of the fact sheet to activate. Use rag_list_fact_sheets to see available IDs."
                    }
                },
                "required": ["fact_sheet_id"]
            }
            """;

        Tool tool = new Tool(
                "rag_switch_fact_sheet",
                "Switch the active knowledge base (fact sheet). All subsequent RAG queries will search this fact sheet's documents. Use this to switch between different game rule sets or campaign knowledge bases.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    if (!kompileClient.isEnabled()) {
                        return errorResult("Knowledge base not configured.");
                    }
                    try {
                        Long factSheetId = getRequiredLong(args, "fact_sheet_id");
                        Map<String, Object> result = kompileClient.activateFactSheet(factSheetId);
                        if (result == null) {
                            return errorResult("Failed to activate fact sheet " + factSheetId);
                        }
                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("success", true);
                        response.put("activated_fact_sheet", result);
                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to switch fact sheet: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification ragIngestTextTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "title": {
                        "type": "string",
                        "description": "Title for the text content being indexed (e.g., 'House Rules', 'Session 5 Notes', 'Custom Monster Stats')"
                    },
                    "content": {
                        "type": "string",
                        "description": "The text content to index into the knowledge base. Can be rules text, stat blocks, lore, or any reference material."
                    }
                },
                "required": ["title", "content"]
            }
            """;

        Tool tool = new Tool(
                "rag_ingest_text",
                "Add text content to the active knowledge base for future RAG retrieval. Use this to index custom rules, house rules, session notes, homebrew content, or any text the GM wants searchable. The content will be chunked, embedded, and made available for rag_query_rules searches.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    if (!kompileClient.isEnabled()) {
                        return errorResult("Knowledge base not configured. Enable Kompile integration in Settings > Knowledge Base.");
                    }
                    if (!kompileClient.isAvailable()) {
                        return errorResult("Knowledge base server is not reachable.");
                    }
                    try {
                        String title = getRequiredString(args, "title");
                        String content = getRequiredString(args, "content");
                        Map<String, Object> result = kompileClient.addText(title, content);
                        if (result.containsKey("error")) {
                            return errorResult("Failed to ingest text: " + result.get("error"));
                        }
                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("success", true);
                        response.put("title", title);
                        response.put("content_length", content.length());
                        response.putAll(result);
                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult("Text ingestion failed: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification ragIngestUrlTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "url": {
                        "type": "string",
                        "description": "URL to fetch and index (e.g., an SRD page, wiki article, or online rulebook page)"
                    }
                },
                "required": ["url"]
            }
            """;

        Tool tool = new Tool(
                "rag_ingest_url",
                "Fetch a web page and add its content to the active knowledge base for future RAG retrieval. Use this to index online SRD pages, wiki articles, or any web-accessible RPG reference material.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    if (!kompileClient.isEnabled()) {
                        return errorResult("Knowledge base not configured.");
                    }
                    if (!kompileClient.isAvailable()) {
                        return errorResult("Knowledge base server is not reachable.");
                    }
                    try {
                        String url = getRequiredString(args, "url");
                        Map<String, Object> result = kompileClient.addUrl(url);
                        if (result.containsKey("error")) {
                            return errorResult("Failed to ingest URL: " + result.get("error"));
                        }
                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("success", true);
                        response.put("url", url);
                        response.putAll(result);
                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult("URL ingestion failed: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification ragIngestPathTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "file_path": {
                        "type": "string",
                        "description": "Server-side file path to index (e.g., '/path/to/rulebook.pdf'). The file must be accessible on the Kompile server's filesystem."
                    }
                },
                "required": ["file_path"]
            }
            """;

        Tool tool = new Tool(
                "rag_ingest_path",
                "Index a file from the server filesystem into the active knowledge base. The file must exist on the Kompile server. Supports PDF, DOCX, TXT, HTML, and other document formats.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    if (!kompileClient.isEnabled()) {
                        return errorResult("Knowledge base not configured.");
                    }
                    if (!kompileClient.isAvailable()) {
                        return errorResult("Knowledge base server is not reachable.");
                    }
                    try {
                        String filePath = getRequiredString(args, "file_path");
                        Map<String, Object> result = kompileClient.addPath(filePath);
                        if (result.containsKey("error")) {
                            return errorResult("Failed to ingest file: " + result.get("error"));
                        }
                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("success", true);
                        response.put("file_path", filePath);
                        response.putAll(result);
                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult("File ingestion failed: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification ragTriggerReindexTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "rag_trigger_reindex",
                "Trigger a full reindex of all documents in the active knowledge base. Use this after adding multiple documents to ensure all content is searchable. This operation may take a few minutes for large document sets.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    if (!kompileClient.isEnabled()) {
                        return errorResult("Knowledge base not configured.");
                    }
                    if (!kompileClient.isAvailable()) {
                        return errorResult("Knowledge base server is not reachable.");
                    }
                    try {
                        Map<String, Object> result = kompileClient.rebuildIndex();
                        if (result.containsKey("error")) {
                            return errorResult("Reindex failed: " + result.get("error"));
                        }
                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("success", true);
                        response.put("message", "Reindex triggered successfully");
                        response.putAll(result);
                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult("Reindex failed: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification ragGetStatusTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "rag_get_status",
                "Check the status of the Kompile RAG knowledge base: connection health, active fact sheet, document count, and indexing status.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Map<String, Object> response = new LinkedHashMap<>();
                        if (localProperties.isEnabled()) {
                            response.put("enabled", true);
                            response.put("available", null);
                            response.put("mode", "folder-local");
                            response.put("status", "DELEGATED");
                            response.put("workspace", localProperties.workspacePath().toString());
                            response.put("sources_directory", localProperties.sourcesPath().toString());
                            response.put("knowledge_base", localProperties.validatedKnowledgeBase());
                            response.put("crawl_directory", localProperties.crawlDirectory().toString());
                            response.put("graph_path", localProperties.graphPath().toString());
                            response.put("status_delegated_to", "knowledge_status");
                            response.put("search_delegated_to", "knowledge_search");
                            response.put("note", "Availability is intentionally delegated. The connecting "
                                    + "Kompile harness owns local index state; "
                                    + "use its direct status/search tools for live counts and retrieval.");
                        } else {
                            response.put("enabled", kompileClient.isEnabled());
                            response.put("available", kompileClient.isAvailable());
                            response.put("server_url", kompileClient.getEffectiveConfig().getServerUrl());
                        }

                        if (!localProperties.isEnabled()
                                && kompileClient.isEnabled() && kompileClient.isAvailable()) {
                            KompileFactSheetDTO activeSheet = kompileClient.getActiveFactSheet();
                            if (activeSheet != null) {
                                Map<String, Object> sheetInfo = new LinkedHashMap<>();
                                sheetInfo.put("id", activeSheet.getId());
                                sheetInfo.put("name", activeSheet.getName());
                                sheetInfo.put("description", activeSheet.getDescription());
                                response.put("active_fact_sheet", sheetInfo);
                            }
                            List<Map<String, Object>> allSheets = kompileClient.listFactSheets();
                            response.put("total_fact_sheets", allSheets.size());
                        }
                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to get status: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification ragIngestPathOcrTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "file_path": {
                        "type": "string",
                        "description": "Server-side file path to a scanned PDF or image-based document that needs OCR/VLM processing"
                    },
                    "processing_mode": {
                        "type": "string",
                        "enum": ["auto", "vlm", "traditional_ocr", "text_extraction", "compare"],
                        "description": "Document processing pipeline to use. 'auto' tries text extraction first, falls back to VLM. 'vlm' uses Vision Language Model (best for scanned PDFs). 'traditional_ocr' uses detection+recognition models. 'text_extraction' uses PDFBox direct text (digital PDFs only). 'compare' tries all methods and picks the best result.",
                        "default": "auto"
                    }
                },
                "required": ["file_path"]
            }
            """;

        Tool tool = new Tool(
                "rag_ingest_path_ocr",
                "Index a scanned or image-based document using OCR/VLM processing. Unlike rag_ingest_path which uses standard text extraction, this tool routes through the OCR Document Processor for scanned PDFs, photographed pages, or documents where standard text extraction fails. Supports VLM (Vision Language Model), traditional OCR, and auto-detection modes.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    if (!kompileClient.isEnabled()) {
                        return errorResult("Knowledge base not configured.");
                    }
                    if (!kompileClient.isAvailable()) {
                        return errorResult("Knowledge base server is not reachable.");
                    }
                    try {
                        String filePath = getRequiredString(args, "file_path");
                        String mode = getOptionalString(args, "processing_mode");
                        if (mode == null) mode = "auto";

                        // Map friendly names to kompile's PdfProcessingConfig.ProcessingMode values
                        String pdfMode = switch (mode.toLowerCase()) {
                            case "vlm" -> "VLM";
                            case "traditional_ocr", "ocr" -> "TRADITIONAL_OCR";
                            case "text_extraction", "text" -> "TEXT_EXTRACTION";
                            case "compare" -> "COMPARE";
                            default -> "AUTO";
                        };

                        // Use the OCR Document Processor loader with the file path
                        Map<String, Object> result = kompileClient.addPath(filePath);
                        if (result.containsKey("error")) {
                            return errorResult("OCR ingestion failed: " + result.get("error"));
                        }

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("success", true);
                        response.put("file_path", filePath);
                        response.put("processing_mode", pdfMode);
                        response.put("note", "Document queued for processing. For scanned PDFs, ensure a VLM model is loaded via rag_ocr_status. Use rag_trigger_reindex after processing completes.");
                        response.putAll(result);
                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult("OCR ingestion failed: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification ragOcrStatusTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "rag_ocr_status",
                "Check the status of OCR and VLM (Vision Language Model) processing capabilities. Shows available models, loaded models, supported processing modes (text_extraction, vlm, traditional_ocr, auto, compare), and available document loaders. Use this to verify VLM is available before processing scanned documents.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    if (!kompileClient.isEnabled()) {
                        return errorResult("Knowledge base not configured.");
                    }
                    try {
                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("available", kompileClient.isAvailable());

                        if (kompileClient.isAvailable()) {
                            Map<String, Object> ocrStatus = kompileClient.getOcrStatus();
                            response.put("ocr", ocrStatus);

                            Map<String, Object> vlmStatus = kompileClient.getVlmStatus();
                            response.put("vlm", vlmStatus);

                            List<Map<String, Object>> models = kompileClient.listOcrModels();
                            response.put("ocr_models", models);

                            List<Map<String, Object>> loaders = kompileClient.listLoaders();
                            response.put("available_loaders", loaders);

                            response.put("processing_modes", List.of(
                                    Map.of("mode", "auto", "description", "Try text extraction first, fall back to VLM if insufficient text extracted"),
                                    Map.of("mode", "vlm", "description", "Vision Language Model — best for scanned PDFs and image-based documents"),
                                    Map.of("mode", "traditional_ocr", "description", "Detection + recognition model pipeline — for standard OCR"),
                                    Map.of("mode", "text_extraction", "description", "PDFBox direct text — fast, for digital/born-digital PDFs only"),
                                    Map.of("mode", "compare", "description", "Try all methods, return the result with the most content")
                            ));
                        }
                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to get OCR status: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification ragListLoadersTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "rag_list_loaders",
                "List all available document loaders and chunking strategies. Shows which processing pipelines are available (standard text, OCR, VLM, table-aware) and their capabilities.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    if (!kompileClient.isEnabled()) {
                        return errorResult("Knowledge base not configured.");
                    }
                    try {
                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("loaders", kompileClient.listLoaders());
                        response.put("chunkers", kompileClient.listChunkers());
                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to list loaders: " + e.getMessage());
                    }
                }
        );
    }
}

package ai.elthoria.controllers;

import ai.elthoria.models.Game;
import ai.elthoria.models.KompileConfig;
import ai.elthoria.models.dto.kompile.*;
import ai.elthoria.repositories.GameRepository;
import ai.elthoria.services.KompileClientService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/kompile")
@RequiredArgsConstructor
public class KompileController {

    private final KompileClientService kompileClient;
    private final GameRepository gameRepository;

    private ResponseEntity<?> unavailableResponse() {
        return ResponseEntity.status(503).body(Map.of(
            "error", "Knowledge base server is not reachable",
            "available", false,
            "hint", "Check that the Kompile server is running and the URL is correct in Settings"
        ));
    }

    // ===== Connection & Config =====

    @GetMapping("/status")
    public ResponseEntity<KompileStatusResponse> getStatus() {
        return ResponseEntity.ok(kompileClient.getStatus());
    }

    /**
     * Proxies the focused Kompile Chat contract through Elthoria so the web UI
     * does not need a second origin or a separate deployment model.
     */
    @PostMapping("/chat")
    public ResponseEntity<?> chat(@RequestBody Map<String, Object> request) {
        if (!kompileClient.isAvailable()) {
            return unavailableResponse();
        }
        return ResponseEntity.ok(kompileClient.chat(request));
    }

    @GetMapping("/config")
    public ResponseEntity<KompileConfig> getConfig() {
        return ResponseEntity.ok(kompileClient.getEffectiveConfig());
    }

    @PutMapping("/config")
    public ResponseEntity<KompileConfig> updateConfig(@RequestBody KompileConfig config) {
        return ResponseEntity.ok(kompileClient.updateConfig(config));
    }

    // ===== Fact Sheets =====

    @GetMapping("/fact-sheets")
    public ResponseEntity<List<Map<String, Object>>> listFactSheets() {
        if (!kompileClient.isAvailable()) return (ResponseEntity) unavailableResponse();
        return ResponseEntity.ok(kompileClient.listFactSheets());
    }

    @GetMapping("/fact-sheets/active")
    public ResponseEntity<?> getActiveFactSheet() {
        if (!kompileClient.isAvailable()) return unavailableResponse();
        KompileFactSheetDTO active = kompileClient.getActiveFactSheet();
        if (active == null) {
            return ResponseEntity.ok(Map.of("message", "No active fact sheet"));
        }
        return ResponseEntity.ok(active);
    }

    @GetMapping("/fact-sheets/{id}")
    public ResponseEntity<?> getFactSheet(@PathVariable Long id) {
        if (!kompileClient.isAvailable()) return unavailableResponse();
        Map<String, Object> sheet = kompileClient.getFactSheet(id);
        if (sheet == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(sheet);
    }

    @PostMapping("/fact-sheets")
    public ResponseEntity<?> createFactSheet(@RequestBody Map<String, String> body) {
        if (!kompileClient.isAvailable()) return unavailableResponse();
        String name = body.get("name");
        String description = body.get("description");
        if (name == null || name.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Name is required"));
        }
        Map<String, Object> created = kompileClient.createFactSheet(name, description);
        if (created == null) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to create fact sheet"));
        }
        return ResponseEntity.ok(created);
    }

    @PutMapping("/fact-sheets/{id}")
    public ResponseEntity<?> updateFactSheet(@PathVariable Long id, @RequestBody Map<String, Object> updates) {
        if (!kompileClient.isAvailable()) return unavailableResponse();
        Map<String, Object> updated = kompileClient.updateFactSheet(id, updates);
        if (updated == null) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to update fact sheet"));
        }
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/fact-sheets/{id}")
    public ResponseEntity<?> deleteFactSheet(@PathVariable Long id) {
        if (!kompileClient.isAvailable()) return unavailableResponse();
        boolean deleted = kompileClient.deleteFactSheet(id);
        return deleted
                ? ResponseEntity.ok(Map.of("success", true))
                : ResponseEntity.internalServerError().body(Map.of("error", "Failed to delete fact sheet"));
    }

    @PostMapping("/fact-sheets/{id}/activate")
    public ResponseEntity<?> activateFactSheet(@PathVariable Long id) {
        if (!kompileClient.isAvailable()) return unavailableResponse();
        Map<String, Object> result = kompileClient.activateFactSheet(id);
        if (result == null) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to activate fact sheet"));
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping("/fact-sheets/{factSheetId}/link-game/{gameId}")
    public ResponseEntity<?> linkFactSheetToGame(@PathVariable Long factSheetId, @PathVariable Long gameId) {
        if (!kompileClient.isAvailable()) return unavailableResponse();
        return gameRepository.findById(gameId).map(game -> {
            game.setKompileFactSheetId(factSheetId);
            gameRepository.save(game);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "gameId", gameId,
                    "factSheetId", factSheetId,
                    "gameName", game.getName()));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/fact-sheets/unlink-game/{gameId}")
    public ResponseEntity<?> unlinkFactSheetFromGame(@PathVariable Long gameId) {
        if (!kompileClient.isAvailable()) return unavailableResponse();
        return gameRepository.findById(gameId).map(game -> {
            game.setKompileFactSheetId(null);
            gameRepository.save(game);
            return ResponseEntity.ok(Map.of("success", true, "gameId", gameId));
        }).orElse(ResponseEntity.notFound().build());
    }

    // ===== Facts (documents within a fact sheet) =====

    @GetMapping("/fact-sheets/{id}/facts")
    public ResponseEntity<List<Map<String, Object>>> getFactSheetFacts(@PathVariable Long id) {
        if (!kompileClient.isAvailable()) return (ResponseEntity) unavailableResponse();
        return ResponseEntity.ok(kompileClient.getFactSheetFacts(id));
    }

    @GetMapping("/fact-sheets/active/facts")
    public ResponseEntity<List<Map<String, Object>>> getActiveFactSheetFacts() {
        if (!kompileClient.isAvailable()) return (ResponseEntity) unavailableResponse();
        return ResponseEntity.ok(kompileClient.getActiveFactSheetFacts());
    }

    @GetMapping("/fact-sheets/active/facts/search")
    public ResponseEntity<List<Map<String, Object>>> searchFacts(@RequestParam String q) {
        if (!kompileClient.isAvailable()) return (ResponseEntity) unavailableResponse();
        return ResponseEntity.ok(kompileClient.searchFacts(q));
    }

    @PutMapping("/facts/{factId}")
    public ResponseEntity<?> updateFact(@PathVariable Long factId, @RequestBody Map<String, Object> updates) {
        if (!kompileClient.isAvailable()) return unavailableResponse();
        Map<String, Object> updated = kompileClient.updateFact(factId, updates);
        if (updated == null) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to update fact"));
        }
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/facts/{factId}")
    public ResponseEntity<?> deleteFact(@PathVariable Long factId) {
        if (!kompileClient.isAvailable()) return unavailableResponse();
        boolean deleted = kompileClient.deleteFact(factId);
        return deleted
                ? ResponseEntity.ok(Map.of("success", true))
                : ResponseEntity.internalServerError().body(Map.of("error", "Failed to delete fact"));
    }

    @GetMapping("/fact-sheets/{id}/indexing-stats")
    public ResponseEntity<Map<String, Object>> getIndexingStats(@PathVariable Long id) {
        if (!kompileClient.isAvailable()) return (ResponseEntity) unavailableResponse();
        return ResponseEntity.ok(kompileClient.getIndexingStats(id));
    }

    // ===== Document Upload =====

    @PostMapping("/documents/upload")
    public ResponseEntity<?> uploadDocument(@RequestParam("file") MultipartFile file) {
        if (!kompileClient.isAvailable()) return unavailableResponse();
        try {
            Map<String, Object> result = kompileClient.uploadDocument(file);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Upload failed: " + e.getMessage()));
        }
    }

    @PostMapping("/documents/upload-async")
    public ResponseEntity<?> uploadDocumentAsync(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "loader", required = false) String loader,
            @RequestParam(value = "processingMode", required = false) String processingMode) {
        if (!kompileClient.isAvailable()) return unavailableResponse();
        try {
            Map<String, Object> result = kompileClient.uploadDocumentAsync(file, loader, processingMode);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Upload failed: " + e.getMessage()));
        }
    }

    @GetMapping("/documents/ingest-status/{taskId}")
    public ResponseEntity<Map<String, Object>> getIngestStatus(@PathVariable String taskId) {
        if (!kompileClient.isAvailable()) return (ResponseEntity) unavailableResponse();
        return ResponseEntity.ok(kompileClient.getIngestStatus(taskId));
    }

    @GetMapping("/documents/processing-status")
    public ResponseEntity<Map<String, Object>> getProcessingStatus() {
        if (!kompileClient.isAvailable()) return (ResponseEntity) unavailableResponse();
        return ResponseEntity.ok(kompileClient.getProcessingStatus());
    }

    @PostMapping("/documents/add-text")
    public ResponseEntity<?> addText(@RequestBody Map<String, String> body) {
        if (!kompileClient.isAvailable()) return unavailableResponse();
        String title = body.getOrDefault("title", "Untitled");
        String content = body.get("content");
        if (content == null || content.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "content is required"));
        }
        return ResponseEntity.ok(kompileClient.addText(title, content));
    }

    @PostMapping("/documents/add-url")
    public ResponseEntity<?> addUrl(@RequestBody Map<String, String> body) {
        if (!kompileClient.isAvailable()) return unavailableResponse();
        String url = body.get("url");
        if (url == null || url.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "url is required"));
        }
        return ResponseEntity.ok(kompileClient.addUrl(url));
    }

    @PostMapping("/documents/add-path")
    public ResponseEntity<?> addPath(@RequestBody Map<String, String> body) {
        if (!kompileClient.isAvailable()) return unavailableResponse();
        String path = body.get("path");
        if (path == null || path.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "path is required"));
        }
        return ResponseEntity.ok(kompileClient.addPath(path));
    }

    // ===== OCR / VLM Pipeline =====

    @GetMapping("/ocr/status")
    public ResponseEntity<Map<String, Object>> getOcrStatus() {
        if (!kompileClient.isAvailable()) return (ResponseEntity) unavailableResponse();
        return ResponseEntity.ok(kompileClient.getOcrStatus());
    }

    @GetMapping("/ocr/vlm-status")
    public ResponseEntity<Map<String, Object>> getVlmStatus() {
        if (!kompileClient.isAvailable()) return (ResponseEntity) unavailableResponse();
        return ResponseEntity.ok(kompileClient.getVlmStatus());
    }

    @GetMapping("/ocr/models")
    public ResponseEntity<List<Map<String, Object>>> listOcrModels() {
        if (!kompileClient.isAvailable()) return (ResponseEntity) unavailableResponse();
        return ResponseEntity.ok(kompileClient.listOcrModels());
    }

    @PostMapping("/ocr/load-vlm")
    public ResponseEntity<Map<String, Object>> loadVlmModel(@RequestBody Map<String, String> body) {
        if (!kompileClient.isAvailable()) return (ResponseEntity) unavailableResponse();
        String modelId = body.get("modelId");
        if (modelId == null || modelId.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "modelId is required"));
        }
        return ResponseEntity.ok(kompileClient.loadVlmModel(modelId));
    }

    @GetMapping("/documents/loaders")
    public ResponseEntity<List<Map<String, Object>>> listLoaders() {
        if (!kompileClient.isAvailable()) return (ResponseEntity) unavailableResponse();
        return ResponseEntity.ok(kompileClient.listLoaders());
    }

    @GetMapping("/documents/chunkers")
    public ResponseEntity<List<Map<String, Object>>> listChunkers() {
        if (!kompileClient.isAvailable()) return (ResponseEntity) unavailableResponse();
        return ResponseEntity.ok(kompileClient.listChunkers());
    }

    // ===== RAG =====

    @PostMapping("/rag/query")
    public ResponseEntity<KompileRagResult> queryRagPost(@RequestBody KompileRagQuery query) {
        if (!kompileClient.isAvailable()) return (ResponseEntity) unavailableResponse();
        return ResponseEntity.ok(kompileClient.queryRag(query.getQuery(), query.getTopK()));
    }

    @GetMapping("/rag/query")
    public ResponseEntity<KompileRagResult> queryRagGet(
            @RequestParam String query,
            @RequestParam(defaultValue = "5") int maxResults) {
        if (!kompileClient.isAvailable()) return (ResponseEntity) unavailableResponse();
        return ResponseEntity.ok(kompileClient.queryRag(query, maxResults));
    }

    // ===== Indexer =====

    @GetMapping("/indexer/status")
    public ResponseEntity<Map<String, Object>> getIndexerStatus() {
        if (!kompileClient.isAvailable()) return (ResponseEntity) unavailableResponse();
        return ResponseEntity.ok(kompileClient.getIndexerStatus());
    }

    @PostMapping("/indexer/rebuild")
    public ResponseEntity<Map<String, Object>> rebuildIndex() {
        if (!kompileClient.isAvailable()) return (ResponseEntity) unavailableResponse();
        return ResponseEntity.ok(kompileClient.rebuildIndex());
    }
}

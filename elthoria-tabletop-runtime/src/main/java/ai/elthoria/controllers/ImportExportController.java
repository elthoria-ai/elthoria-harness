package ai.elthoria.controllers;

import ai.elthoria.application.port.GameMechanicUsagePort;
import ai.elthoria.application.port.ImportExportPort;
import ai.elthoria.application.port.ImportValidationPort;
import ai.elthoria.contentio.ContentArchive;
import ai.elthoria.contentio.ContentArchiveActivationPlan;
import ai.elthoria.contentio.ContentArchiveActivationPlanner;
import ai.elthoria.contentio.ContentArchiveError;
import ai.elthoria.contentio.ContentArchiveException;
import ai.elthoria.contentio.ContentArchiveRuntime;
import ai.elthoria.contentio.ContentBundle;
import ai.elthoria.contentio.ContentBundleCodec;
import ai.elthoria.contentio.ContentBundleCodecException;
import ai.elthoria.contentio.ContentBundleDiffException;
import ai.elthoria.contentio.ContentBundleDiffer;
import ai.elthoria.contentio.ContentBundleDocument;
import ai.elthoria.contentio.ContentDiffSchema;
import ai.elthoria.contentio.ContentIoRuntime;
import ai.elthoria.contentio.ContentPayloadSchema;
import ai.elthoria.contentio.ContentSource;
import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.models.dto.*;
import ai.elthoria.models.dto.importexport.*;
import ai.elthoria.services.importexport.AuthoringImportApplicationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/import-export/")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class ImportExportController {
    
    @Autowired
    private ImportExportPort importExportService;
    
    @Autowired
    private GameMechanicUsagePort usageService;
    
    @Autowired
    private ImportValidationPort validationService;

    @Autowired
    private ContentIoRuntime contentIo;

    @Autowired
    private ContentSource contentSource;

    @Autowired
    private ContentBundleCodec contentBundleCodec;

    @Autowired
    private ContentArchiveRuntime contentArchiveRuntime;

    @Autowired
    private ContentArchiveActivationPlanner contentArchiveActivationPlanner;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ContentBundleDiffer contentBundleDiffer;

    @Autowired
    private ContentDiffSchema contentDiffSchema;

    @Autowired
    private ContentPayloadSchema contentPayloadSchema;

    @Autowired
    private AuthoringImportApplicationService authoringImportApplicationService;
    
    // ============= EXPORT (GET) ENDPOINTS =============
    
    @GetMapping("/rpg-classes")
    public ResponseEntity<List<RPGClassDTO>> exportRPGClasses() {
        List<RPGClassDTO> classes = importExportService.getAllRPGClasses();
        return ResponseEntity.ok(classes);
    }
    
    @GetMapping("/races")
    public ResponseEntity<List<RaceDTO>> exportRaces() {
        List<RaceDTO> races = importExportService.getAllRaces();
        return ResponseEntity.ok(races);
    }
    
    @GetMapping("/feats")
    public ResponseEntity<List<FeatDTO>> exportFeats() {
        List<FeatDTO> feats = importExportService.getAllFeats();
        return ResponseEntity.ok(feats);
    }
    
    @GetMapping("/spells")
    public ResponseEntity<List<SpellDTO>> exportSpells() {
        List<SpellDTO> spells = importExportService.getAllSpells();
        return ResponseEntity.ok(spells);
    }
    
    @GetMapping("/buffs")
    public ResponseEntity<List<BuffDTO>> exportBuffs() {
        List<BuffDTO> buffs = importExportService.getAllBuffs();
        return ResponseEntity.ok(buffs);
    }
    
    @GetMapping("/items")
    public ResponseEntity<List<ItemDTO>> exportItems() {
        List<ItemDTO> items = importExportService.getAllItems();
        return ResponseEntity.ok(items);
    }
    
    @GetMapping("/weapons")
    public ResponseEntity<List<WeaponDTO>> exportWeapons() {
        List<WeaponDTO> weapons = importExportService.getAllWeapons();
        return ResponseEntity.ok(weapons);
    }
    
    @GetMapping("/armors")
    public ResponseEntity<List<ArmorDTO>> exportArmors() {
        List<ArmorDTO> armors = importExportService.getAllArmors();
        return ResponseEntity.ok(armors);
    }
    
    @GetMapping("/accessories")
    public ResponseEntity<List<AccessoryDTO>> exportAccessories() {
        List<AccessoryDTO> accessories = importExportService.getAllAccessories();
        return ResponseEntity.ok(accessories);
    }
    
    @GetMapping("/class-features")
    public ResponseEntity<List<ClassFeatureDTO>> exportClassFeatures() {
        List<ClassFeatureDTO> classFeatures = importExportService.getAllClassFeatures();
        return ResponseEntity.ok(classFeatures);
    }

    /**
     * Exports selected mechanics as one deterministic archive. Omitting
     * {@code types} exports all ten supported content families.
     */
    @GetMapping("/archive")
    public ResponseEntity<?> exportArchive(
            @RequestParam(required = false) List<String> types) {
        try {
            return ResponseEntity.ok(
                    contentIo.export(parseTypes(types), contentSource).sections());
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(exception.getMessage());
        }
    }

    /**
     * Exports a durable, versioned JSON bundle suitable for files, tools, and
     * external integrations. The legacy plain archive endpoint remains intact.
     */
    @GetMapping("/archive/v1")
    public void exportBundleDocument(
            @RequestParam(required = false) List<String> types,
            HttpServletResponse response) throws IOException {
        try {
            byte[] document = contentBundleCodec.encodeBytes(
                    contentIo.export(parseTypes(types), contentSource));
            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentType(ContentBundleCodec.MEDIA_TYPE);
            response.setHeader(
                    HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=\"elthoria-content-bundle-v1.json\"");
            response.setContentLength(document.length);
            response.getOutputStream().write(document);
        } catch (IllegalArgumentException exception) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    exception.getMessage());
        }
    }

    /**
     * Captures the current repository projection as an immutable, portable archive.
     */
    @PostMapping(
            value = "/archive/v1/snapshots",
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> createBundleSnapshot(
            @RequestParam String label,
            @RequestParam(required = false) List<String> types) {
        try {
            ContentBundle current = contentIo.export(parseTypes(types), contentSource);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(contentArchiveRuntime.create(label, current));
        } catch (ContentArchiveException exception) {
            return archiveError(exception);
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(exception.getMessage());
        }
    }

    @GetMapping(
            value = "/archive/v1/snapshots",
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> listBundleSnapshots() {
        try {
            return ResponseEntity.ok(contentArchiveRuntime.list());
        } catch (ContentArchiveException exception) {
            return archiveError(exception);
        }
    }

    @GetMapping(
            value = "/archive/v1/snapshots/{archiveId}/activation-preview",
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> previewBundleSnapshotActivation(
            @PathVariable String archiveId,
            @RequestParam(defaultValue = "replace") String mode) {
        try {
            return ResponseEntity.ok(activationPlanResponse(
                    contentArchiveActivationPlanner.plan(
                            archiveId,
                            mode,
                            contentPayloadSchema,
                            contentSource,
                            contentDiffSchema)));
        } catch (ContentArchiveException exception) {
            return archiveError(exception);
        } catch (ContentBundleCodecException exception) {
            return codecError(exception);
        } catch (ContentBundleDiffException exception) {
            return diffError(exception);
        }
    }

    @PostMapping(
            value = "/archive/v1/snapshots/{archiveId}/activate",
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> activateBundleSnapshot(
            @PathVariable String archiveId,
            @RequestParam(defaultValue = "replace") String mode) {
        try {
            ContentArchiveActivationPlan plan = contentArchiveActivationPlanner.plan(
                    archiveId,
                    mode,
                    contentPayloadSchema,
                    contentSource,
                    contentDiffSchema);
            Map<String, Object> response = activationPlanResponse(plan);
            response.put(
                    "result",
                    authoringImportApplicationService.activateArchive(
                            plan.target(),
                            plan.mode().wireValue()));
            return ResponseEntity.ok(response);
        } catch (ContentArchiveException exception) {
            return archiveError(exception);
        } catch (ContentBundleCodecException exception) {
            return codecError(exception);
        } catch (ContentBundleDiffException exception) {
            return diffError(exception);
        }
    }

    @GetMapping("/archive/v1/snapshots/{archiveId}")
    public void downloadBundleSnapshot(
            @PathVariable String archiveId,
            HttpServletResponse response) throws IOException {
        try {
            ContentArchive archive = contentArchiveRuntime.load(archiveId);
            byte[] content = archive.content();
            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentType(ContentBundleCodec.MEDIA_TYPE);
            response.setContentLength(content.length);
            response.setHeader(
                    HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=\"" + archive.metadata().id() + ".json\"");
            response.setHeader("X-Elthoria-Archive-Id", archive.metadata().id());
            response.getOutputStream().write(content);
        } catch (ContentArchiveException exception) {
            writeArchiveError(response, exception);
        }
    }

    @DeleteMapping("/archive/v1/snapshots/{archiveId}")
    public ResponseEntity<?> deleteBundleSnapshot(@PathVariable String archiveId) {
        try {
            if (!contentArchiveRuntime.delete(archiveId)) {
                return archiveError(new ContentArchiveException(
                        ContentArchiveError.NOT_FOUND,
                        archiveId,
                        "Content archive not found: " + archiveId));
            }
            return ResponseEntity.noContent().build();
        } catch (ContentArchiveException exception) {
            return archiveError(exception);
        }
    }

    /**
     * Decodes, validates, and imports a versioned JSON bundle through the same
     * transaction and persistence policies as the established single-family APIs.
     */
    @PostMapping(
            value = "/archive/v1/import",
            consumes = {
                    MediaType.APPLICATION_JSON_VALUE,
                    ContentBundleCodec.MEDIA_TYPE
            },
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> importBundleDocument(
            HttpServletRequest request,
            @RequestParam(defaultValue = "add") String mode) {
        try {
            ContentBundleDocument decoded =
                    contentBundleCodec.decode(
                            request.getInputStream().readAllBytes(),
                            contentPayloadSchema);
            return ResponseEntity.ok(
                    authoringImportApplicationService.importArchive(
                            decoded.bundle(),
                            mode));
        } catch (ContentBundleCodecException exception) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("code", exception.error().name());
            error.put("path", exception.path());
            error.put("message", exception.getMessage());
            return ResponseEntity.badRequest().body(error);
        } catch (IOException exception) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("code", "INVALID_JSON");
            error.put("path", "$");
            error.put("message", "Could not read content bundle request");
            return ResponseEntity.badRequest().body(error);
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(exception.getMessage());
        }
    }

    /**
     * Compares an incoming versioned bundle with the current repository projection
     * without mutating persisted content. Only sections present in the submitted
     * bundle participate in the preview.
     */
    @PostMapping(
            value = "/archive/v1/diff",
            consumes = {
                    MediaType.APPLICATION_JSON_VALUE,
                    ContentBundleCodec.MEDIA_TYPE
            },
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> diffBundleDocument(HttpServletRequest request) {
        try {
            ContentBundleDocument decoded =
                    contentBundleCodec.decode(
                            request.getInputStream().readAllBytes(),
                            contentPayloadSchema);
            Set<ContentType> selectedTypes = new LinkedHashSet<>();
            for (String wireType : decoded.bundle().sections().keySet()) {
                selectedTypes.add(ContentType.require(wireType));
            }
            ContentBundle current = selectedTypes.isEmpty()
                    ? new ContentBundle(Map.of())
                    : contentIo.export(selectedTypes, contentSource);
            return ResponseEntity.ok(
                    contentBundleDiffer.diff(
                            current,
                            decoded.bundle(),
                            contentDiffSchema));
        } catch (ContentBundleCodecException exception) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("code", exception.error().name());
            error.put("path", exception.path());
            error.put("message", exception.getMessage());
            return ResponseEntity.badRequest().body(error);
        } catch (ContentBundleDiffException exception) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("code", exception.error().name());
            error.put("path", exception.path());
            error.put("message", exception.getMessage());
            return ResponseEntity.badRequest().body(error);
        } catch (IOException exception) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("code", "INVALID_JSON");
            error.put("path", "$");
            error.put("message", "Could not read content bundle request");
            return ResponseEntity.badRequest().body(error);
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(exception.getMessage());
        }
    }
    
    // ============= USAGE CHECKING ENDPOINTS =============
    
    /**
     * Check usage of a single game mechanic
     * @param type The type of mechanic (rpgClasses, feats, spells, etc.)
     * @param id The ID of the mechanic
     * @return Usage information for the mechanic
     */
    @GetMapping("/check-usage/{type}/{id}")
    public ResponseEntity<GameMechanicUsageDTO> checkUsage(
            @PathVariable String type,
            @PathVariable Long id,
            @RequestParam(required = false) String name) {
        
        GameMechanicUsageDTO usage;
        
        switch (type) {
            case "rpgClasses":
                usage = usageService.checkRPGClassUsage(id, name != null ? name : "Unknown");
                break;
            case "races":
                usage = usageService.checkRaceUsage(id, name != null ? name : "Unknown");
                break;
            case "feats":
                usage = usageService.checkFeatUsage(id, name != null ? name : "Unknown");
                break;
            case "spells":
                usage = usageService.checkSpellUsage(id, name != null ? name : "Unknown");
                break;
            case "buffs":
                usage = usageService.checkBuffUsage(id, name != null ? name : "Unknown");
                break;
            case "items":
                usage = usageService.checkItemUsage(id, name != null ? name : "Unknown");
                break;
            case "weapons":
                usage = usageService.checkWeaponUsage(id, name != null ? name : "Unknown");
                break;
            case "armors":
                usage = usageService.checkArmorUsage(id, name != null ? name : "Unknown");
                break;
            case "accessories":
                usage = usageService.checkAccessoryUsage(id, name != null ? name : "Unknown");
                break;
            case "classFeatures":
                usage = usageService.checkClassFeatureUsage(id, name != null ? name : "Unknown");
                break;
            default:
                return ResponseEntity.badRequest().build();
        }
        
        return ResponseEntity.ok(usage);
    }
    
    /**
     * Check usage of multiple game mechanics at once
     * @param request Bulk usage check request containing list of mechanics
     * @return Usage information for all requested mechanics
     */
    @PostMapping("/check-bulk-usage")
    public ResponseEntity<BulkUsageCheckResponse> checkBulkUsage(
            @RequestBody BulkUsageCheckRequest request) {
        
        return ResponseEntity.ok(usageService.checkBulkUsage(request));
    }
    
    /**
     * Validate an import without applying changes (dry-run)
     * @param request Import validation request
     * @return Validation results showing what would happen
     */
    @PostMapping("/validate-import")
    public ResponseEntity<ImportValidationResponse> validateImport(
            @RequestBody ImportValidationRequest request) {
        
        ImportValidationResponse response = validationService.validateImport(request);
        
        return ResponseEntity.ok(response);
    }
    
    // ============= IMPORT (POST) ENDPOINTS =============
    
    // Import RPG Classes
    @PostMapping("/import/rpg-classes")
    public ResponseEntity<Map<String, Object>> importRPGClasses(
            @RequestBody ImportRequest<RPGClassDTO> request) {
        Map<String, Object> result = importExportService.importRPGClasses(request.getData(), request.getMode());
        return ResponseEntity.ok(result);
    }
    
    // Import Races
    @PostMapping("/import/races")
    public ResponseEntity<Map<String, Object>> importRaces(
            @RequestBody ImportRequest<RaceDTO> request) {
        Map<String, Object> result = importExportService.importRaces(request.getData(), request.getMode());
        return ResponseEntity.ok(result);
    }
    
    // Import Feats
    @PostMapping("/import/feats")
    public ResponseEntity<Map<String, Object>> importFeats(
            @RequestBody ImportRequest<FeatDTO> request) {
        Map<String, Object> result = importExportService.importFeats(request.getData(), request.getMode());
        return ResponseEntity.ok(result);
    }
    
    // Import Spells
    @PostMapping("/import/spells")
    public ResponseEntity<Map<String, Object>> importSpells(
            @RequestBody ImportRequest<SpellDTO> request) {
        Map<String, Object> result = importExportService.importSpells(request.getData(), request.getMode());
        return ResponseEntity.ok(result);
    }
    
    // Import Buffs
    @PostMapping("/import/buffs")
    public ResponseEntity<Map<String, Object>> importBuffs(
            @RequestBody ImportRequest<BuffDTO> request) {
        Map<String, Object> result = importExportService.importBuffs(request.getData(), request.getMode());
        return ResponseEntity.ok(result);
    }
    
    // Import Items
    @PostMapping("/import/items")
    public ResponseEntity<Map<String, Object>> importItems(
            @RequestBody ImportRequest<ItemDTO> request) {
        Map<String, Object> result = importExportService.importItems(request.getData(), request.getMode());
        return ResponseEntity.ok(result);
    }
    
    // Import Weapons
    @PostMapping("/import/weapons")
    public ResponseEntity<Map<String, Object>> importWeapons(
            @RequestBody ImportRequest<WeaponDTO> request) {
        Map<String, Object> result = importExportService.importWeapons(request.getData(), request.getMode());
        return ResponseEntity.ok(result);
    }
    
    // Import Armors
    @PostMapping("/import/armors")
    public ResponseEntity<Map<String, Object>> importArmors(
            @RequestBody ImportRequest<ArmorDTO> request) {
        Map<String, Object> result = importExportService.importArmors(request.getData(), request.getMode());
        return ResponseEntity.ok(result);
    }
    
    // Import Accessories
    @PostMapping("/import/accessories")
    public ResponseEntity<Map<String, Object>> importAccessories(
            @RequestBody ImportRequest<AccessoryDTO> request) {
        Map<String, Object> result = importExportService.importAccessories(request.getData(), request.getMode());
        return ResponseEntity.ok(result);
    }
    
    // Import Class Features
    @PostMapping("/import/class-features")
    public ResponseEntity<Map<String, Object>> importClassFeatures(
            @RequestBody ImportRequest<ClassFeatureDTO> request) {
        Map<String, Object> result = importExportService.importClassFeatures(request.getData(), request.getMode());
        return ResponseEntity.ok(result);
    }

    private static Map<String, Object> activationPlanResponse(
            ContentArchiveActivationPlan plan) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("archive", plan.archive());
        response.put("mode", plan.mode().wireValue());
        response.put("preview", plan.preview());
        return response;
    }

    private static ResponseEntity<Map<String, Object>> codecError(
            ContentBundleCodecException exception) {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("code", exception.error().name());
        error.put("path", exception.path());
        error.put("message", exception.getMessage());
        return ResponseEntity.badRequest().body(error);
    }

    private static ResponseEntity<Map<String, Object>> diffError(
            ContentBundleDiffException exception) {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("code", exception.error().name());
        error.put("path", exception.path());
        error.put("message", exception.getMessage());
        return ResponseEntity.badRequest().body(error);
    }

    private static ResponseEntity<Map<String, Object>> archiveError(
            ContentArchiveException exception) {
        return ResponseEntity.status(archiveStatus(exception)).body(archiveErrorBody(exception));
    }

    private void writeArchiveError(
            HttpServletResponse response,
            ContentArchiveException exception) throws IOException {
        response.reset();
        response.setStatus(archiveStatus(exception).value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), archiveErrorBody(exception));
    }

    private static HttpStatus archiveStatus(ContentArchiveException exception) {
        return switch (exception.error()) {
            case INVALID_LABEL, INVALID_ARCHIVE_ID, INVALID_ACTIVATION_MODE ->
                    HttpStatus.BAD_REQUEST;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case ALREADY_EXISTS -> HttpStatus.CONFLICT;
            case CORRUPT_ARCHIVE, STORE_FAILURE -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }

    private static Map<String, Object> archiveErrorBody(ContentArchiveException exception) {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("code", exception.error().name());
        if (exception.archiveId() != null) {
            error.put("archiveId", exception.archiveId());
        }
        error.put("message", exception.getMessage());
        return error;
    }

    private static Set<ContentType> parseTypes(List<String> types) {
        Set<ContentType> selected = new LinkedHashSet<>();
        if (types != null) {
            for (String type : types) {
                selected.add(ContentType.require(type));
            }
        }
        return selected;
    }
    
}

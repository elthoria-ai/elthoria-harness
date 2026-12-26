package ai.elthoria.controllers;

import ai.elthoria.contracts.board.BoardCalibrationProfile;
import ai.elthoria.contracts.board.BoardVisionContracts.*;
import ai.elthoria.contracts.board.MiniVisualBinding;
import ai.elthoria.services.board.vision.BoardSyncReconciliationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Headless REST API mirroring BoardVisionMcpTools for play panels and companion apps. */
@RestController
@RequestMapping("/api/board-vision")
public class BoardVisionController {

    private final BoardSyncReconciliationService service;

    public BoardVisionController(BoardSyncReconciliationService service) {
        this.service = service;
    }

    @PostMapping("/{savedGridId}/calibrate")
    public ResponseEntity<BoardCalibrationProfile> calibrate(
            @PathVariable long savedGridId,
            @RequestBody BoardCalibrationProfile request) {
        BoardCalibrationProfile bound = new BoardCalibrationProfile(
                request.schemaVersion(), savedGridId, request.campaignId(), request.sourceKind(),
                request.width(), request.height(), request.feetPerCell(),
                request.corners(), request.arucoCornerIds(), null);
        return ResponseEntity.ok(service.calibrateBoard(bound));
    }

    @GetMapping("/{savedGridId}/minis")
    public ResponseEntity<Map<String, Object>> listMinis(
            @PathVariable long savedGridId,
            @RequestParam long campaignId) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("calibration", service.getCalibration(campaignId, savedGridId));
        out.put("minis", service.listMinis(campaignId, savedGridId));
        return ResponseEntity.ok(out);
    }

    @PostMapping("/{savedGridId}/minis")
    public ResponseEntity<MiniVisualBinding> registerMini(
            @PathVariable long savedGridId,
            @RequestParam long campaignId,
            @RequestBody MiniVisualBinding binding) {
        return ResponseEntity.ok(service.registerMini(campaignId, savedGridId, binding));
    }

    @PostMapping("/{savedGridId}/prepare-frame")
    public ResponseEntity<FramePrepResult> prepareFrame(
            @PathVariable long savedGridId,
            @RequestParam long campaignId,
            @RequestParam String sourceImagePath,
            @RequestParam(required = false) Integer focusCellX,
            @RequestParam(required = false) Integer focusCellY,
            @RequestParam(defaultValue = "64") int cellPx) throws Exception {
        return ResponseEntity.ok(service.prepareFrame(
                campaignId, savedGridId, Path.of(sourceImagePath), focusCellX, focusCellY, cellPx));
    }

    @PostMapping("/{savedGridId}/observe")
    public ResponseEntity<BoardSyncProposal> observe(
            @PathVariable long savedGridId,
            @RequestBody BoardObservationRequest request) {
        BoardObservationRequest bound = new BoardObservationRequest(
                savedGridId, request.campaignId(), request.mode(), request.trackerId(),
                request.simulationId(), request.replayFrameId(), request.sourceImagePath(),
                request.playerUtterance(), request.occupants());
        return ResponseEntity.ok(service.ingestObservation(bound));
    }

    @PostMapping("/{savedGridId}/commit")
    public ResponseEntity<BoardSyncCommitResult> commit(
            @PathVariable long savedGridId,
            @RequestBody BoardSyncCommitRequest request) {
        BoardSyncCommitRequest bound = new BoardSyncCommitRequest(
                savedGridId, request.campaignId(), request.proposalId(), request.approvedDeltaIds(),
                request.recordJournal(), request.actId(), request.syncWorldSim(), request.gmNotes());
        return ResponseEntity.ok(service.commitSync(bound));
    }

    @GetMapping("/{savedGridId}/session-log")
    public ResponseEntity<List<SessionLogEntry>> sessionLog(
            @PathVariable long savedGridId,
            @RequestParam long campaignId,
            @RequestParam(defaultValue = "50") int limit) {
        return ResponseEntity.ok(service.getSessionLog(campaignId, savedGridId, limit));
    }
}

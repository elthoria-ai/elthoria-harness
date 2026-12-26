package ai.elthoria.services.board.vision;

import ai.elthoria.contracts.board.BoardCalibrationProfile;
import ai.elthoria.contracts.board.BoardVisionContracts.BoardSyncProposal;
import ai.elthoria.contracts.board.BoardVisionContracts.SessionLogEntry;
import ai.elthoria.contracts.board.MiniVisualBinding;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;

/**
 * File-backed persisted store for board camera/VTT calibrations, mini visual registries,
 * staged sync proposals, last rectified frame pointers, and synchronized session replay logs.
 */
@Service
public class BoardVisionStateStore {

    public static final class GridVisionState {
        public BoardCalibrationProfile calibration;
        public Map<String, MiniVisualBinding> minis = new LinkedHashMap<>();
        public Map<String, BoardSyncProposal> proposals = new LinkedHashMap<>();
        public String lastRectifiedFramePath;
        public List<SessionLogEntry> sessionLog = new ArrayList<>();
        public long nextSequence = 1L;
    }

    private final Path rootDir;
    private final ObjectMapper mapper;

    @Autowired
    public BoardVisionStateStore(@Value("${elthoria.data.dir:data}") String dataDir) {
        this(Path.of(dataDir, "board-vision"));
    }

    public BoardVisionStateStore(Path rootDir) {
        this.rootDir = rootDir;
        this.mapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .enable(SerializationFeature.INDENT_OUTPUT);
    }

    public Path framesDir(long campaignId, long savedGridId) throws IOException {
        Path dir = rootDir.resolve("campaign-" + campaignId).resolve("grid-" + savedGridId).resolve("frames");
        Files.createDirectories(dir);
        return dir;
    }

    public synchronized GridVisionState load(long campaignId, long savedGridId) {
        Path file = statePath(campaignId, savedGridId);
        if (!Files.isRegularFile(file)) {
            return new GridVisionState();
        }
        try {
            GridVisionState loaded = mapper.readValue(file.toFile(), GridVisionState.class);
            if (loaded.minis == null) loaded.minis = new LinkedHashMap<>();
            if (loaded.proposals == null) loaded.proposals = new LinkedHashMap<>();
            if (loaded.sessionLog == null) loaded.sessionLog = new ArrayList<>();
            if (loaded.nextSequence <= 0) loaded.nextSequence = loaded.sessionLog.size() + 1L;
            return loaded;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read board vision state: " + file, e);
        }
    }

    public synchronized void save(long campaignId, long savedGridId, GridVisionState state) {
        Path file = statePath(campaignId, savedGridId);
        try {
            Files.createDirectories(file.getParent());
            while (state.proposals.size() > 64) {
                String oldest = state.proposals.keySet().iterator().next();
                state.proposals.remove(oldest);
            }
            while (state.sessionLog.size() > 500) {
                state.sessionLog.remove(0);
            }
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            mapper.writeValue(tmp.toFile(), state);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to persist board vision state: " + file, e);
        }
    }

    private Path statePath(long campaignId, long savedGridId) {
        return rootDir.resolve("campaign-" + campaignId).resolve("grid-" + savedGridId + ".json");
    }
}

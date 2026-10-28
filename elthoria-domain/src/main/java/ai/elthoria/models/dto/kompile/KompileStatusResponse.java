package ai.elthoria.models.dto.kompile;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** DTO for Kompile service status. */
@Data @Builder @AllArgsConstructor @NoArgsConstructor
public class KompileStatusResponse {
    private boolean available;
    private String version;
    private String status;
    private String serverUrl;
    private KompileFactSheetDTO activeFactSheet;
}

package ai.elthoria.application.port;

import ai.elthoria.models.dto.importexport.ImportValidationRequest;
import ai.elthoria.models.dto.importexport.ImportValidationResponse;

/**
 * Application boundary for dry-run validation of authoring imports.
 */
public interface ImportValidationPort {

    ImportValidationResponse validateImport(ImportValidationRequest request);
}

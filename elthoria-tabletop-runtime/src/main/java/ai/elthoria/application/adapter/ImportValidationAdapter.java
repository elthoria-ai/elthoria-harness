package ai.elthoria.application.adapter;

import ai.elthoria.application.port.ImportValidationPort;
import ai.elthoria.models.dto.importexport.ImportValidationRequest;
import ai.elthoria.models.dto.importexport.ImportValidationResponse;
import ai.elthoria.services.importexport.ImportValidationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Compatibility adapter that keeps import dry-run validation behind the
 * authoring application boundary.
 */
@Service
@RequiredArgsConstructor
public class ImportValidationAdapter implements ImportValidationPort {

    private final ImportValidationService validationService;

    @Override
    public ImportValidationResponse validateImport(ImportValidationRequest request) {
        return validationService.validateImport(request);
    }
}

package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ContentType;

import java.util.List;
import java.util.Set;

/**
 * Reusable content bundle export and validated import workflow.
 */
public interface ContentIoRuntime {

    /**
     * Exports selected families in canonical order. Null or empty selection
     * means every supported content family.
     */
    ContentBundle export(Set<ContentType> selectedTypes, ContentSource source);

    /**
     * Imports every present bundle section in canonical order.
     */
    ContentImportResult importBundle(
            ContentBundle bundle,
            String mode,
            List<ContentImportBinding<?>> bindings);
}

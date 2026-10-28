package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ContentType;

import java.util.List;

/**
 * Host adapter boundary for loading export-ready content payloads.
 */
@FunctionalInterface
public interface ContentSource {

    List<?> load(ContentType type);
}

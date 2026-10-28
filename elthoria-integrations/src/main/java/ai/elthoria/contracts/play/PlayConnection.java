package ai.elthoria.contracts.play;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Local same-runtime attachment metadata, not credentials or a player authorization grant. */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record PlayConnection(String schemaVersion, Status status, String apiBaseUrl,
        String runtimeId, String transport, String lifecycle, boolean localOnly,
        String authentication, String tacticalAudience, boolean tacticalPlayerSafe,
        boolean uiStarted, String note) {
    public static final String SCHEMA_VERSION = "elthoria.play-connection.v1";

    public enum Status { READY, NOT_READY, LOCAL_ATTACH_UNAVAILABLE }
}

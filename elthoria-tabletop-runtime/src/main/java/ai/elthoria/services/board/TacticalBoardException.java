package ai.elthoria.services.board;

/** Safe transport-independent local GM board failure. */
public class TacticalBoardException extends RuntimeException {
    private final int status;
    private final String code;
    public TacticalBoardException(int status, String code, String message) {
        super(message); this.status = status; this.code = code;
    }
    public int status() { return status; }
    public String code() { return code; }
}

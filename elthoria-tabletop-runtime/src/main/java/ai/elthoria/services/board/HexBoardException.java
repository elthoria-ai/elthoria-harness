package ai.elthoria.services.board;

/** Transport-neutral, deliberately non-sensitive error. Never includes persisted raw map data. */
public class HexBoardException extends RuntimeException {
    private final int status;
    private final String code;

    public HexBoardException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public int status() { return status; }
    public String code() { return code; }
}

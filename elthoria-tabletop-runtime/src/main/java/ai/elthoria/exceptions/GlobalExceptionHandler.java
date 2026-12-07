package ai.elthoria.exceptions;

import org.apache.catalina.connector.ClientAbortException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;

import java.io.IOException;
import java.util.Map;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Client disconnected mid-response (user navigated away, canceled, etc.).
     * Not a server error — log quietly and return 204.
     */
    @ExceptionHandler(ClientAbortException.class)
    public ResponseEntity<Void> handleClientAbort(ClientAbortException ex, WebRequest request) {
        if (logger.isDebugEnabled()) {
            logger.debug("Client aborted request: {}, message={}", request.getDescription(false), ex.getMessage());
        }
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    /**
     * Some code paths surface a plain IOException with "Broken pipe".
     * Treat it the same as a client abort.
     */
    @ExceptionHandler(IOException.class)
    public ResponseEntity<Void> handleIoException(IOException ex, WebRequest request) {
        String msg = ex.getMessage();
        if (msg != null && msg.toLowerCase().contains("broken pipe")) {
            if (logger.isDebugEnabled()) {
                logger.debug("Broken pipe during response write: {}, message={}", request.getDescription(false), msg);
            }
            return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
        }
        // Other IOExceptions fall through to a 500.
        logger.error("I/O error: {}, Request Details: {}", ex.getMessage(), request.getDescription(false), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Object> handleIllegalArgumentException(IllegalArgumentException ex, WebRequest request) {
        logger.error("Invalid argument: {}, Request Details: {}", ex.getMessage(), request.getDescription(false), ex);
        return new ResponseEntity<>("Invalid argument", HttpStatus.BAD_REQUEST);
    }

    /** Keep deliberate HTTP failures ahead of the catch-all; never echo private reasons. */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Object> handleStatus(ResponseStatusException ex, WebRequest request) {
        return new ResponseEntity<>(Map.of("code", "http_" + ex.getStatus().value(),
                "message", ex.getStatus().getReasonPhrase()), ex.getStatus());
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class,
            MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<Object> handleMalformedRequest(Exception ex, WebRequest request) {
        return new ResponseEntity<>(Map.of("code", "invalid_request", "message", "Invalid request"), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleAllExceptions(Exception ex, WebRequest request) {
        logger.error("Exception occurred: {}, Request Details: {}", ex.getMessage(), request.getDescription(false), ex);
        return new ResponseEntity<>(Map.of("code", "request_failed", "message", "Request failed"),
                HttpStatus.INTERNAL_SERVER_ERROR);
    }
}

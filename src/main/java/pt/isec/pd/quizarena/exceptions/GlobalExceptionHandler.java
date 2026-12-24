package pt.isec.pd.quizarena.exceptions;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import pt.isec.pd.quizarena.dto.ApiError;
import pt.isec.pd.quizarena.dto.ErrorDetail;
import pt.isec.pd.quizarena.dto.RegisterRequest;
import pt.isec.pd.quizarena.events.EventBroadcaster;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Turns every exception thrown while handling a request into the ApiError JSON of the contract
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final EventBroadcaster events;

    @Autowired
    public GlobalExceptionHandler(EventBroadcaster events) {
        this.events = events;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> handleApiException(ApiException ex) {
        return buildError(ex.getStatus(), ex.getCode(), ex.getMessage(), List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
        // @Valid fails before AuthService.register runs, so the failed registration event is sent here
        if (ex.getTarget() instanceof RegisterRequest req) {
            events.broadcast("AUTH_REGISTER", req.email(), "FAILURE", "Invalid fields");
        }

        // One entry for each invalid field of the request body
        List<ErrorDetail> details = new ArrayList<>();
        for (FieldError err : ex.getBindingResult().getFieldErrors()) {
            String issue = err.getDefaultMessage() != null ? err.getDefaultMessage() : "Invalid value";
            details.add(new ErrorDetail(err.getField(), issue));
        }
        return buildError(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Validation failed for request fields.", details);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiError> handleBadCredentials(BadCredentialsException ex) {
        return buildError(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Wrong email or password.", List.of());
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ApiError> handleDisabled(DisabledException ex) {
        return buildError(HttpStatus.FORBIDDEN, "USER_BLOCKED", "User account has been blocked by an administrator.", List.of());
    }

    // ----- Errors thrown by Spring before our code runs (bad request format) -----

    // Body missing or not valid JSON
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableBody(HttpMessageNotReadableException ex) {
        return buildError(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                "Request body is missing or is not valid JSON.", List.of());
    }

    // Required query parameter missing (e.g. ?subjectId=)
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> handleMissingParam(MissingServletRequestParameterException ex) {
        return buildError(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Required parameter is missing.",
                List.of(new ErrorDetail(ex.getParameterName(), "is required")));
    }

    // Required multipart part missing (e.g. the "file" of an upload)
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApiError> handleMissingPart(MissingServletRequestPartException ex) {
        return buildError(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Required parameter is missing.",
                List.of(new ErrorDetail(ex.getRequestPartName(), "is required")));
    }

    // Parameter with the wrong type (e.g. ?page=abc)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return buildError(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Parameter has an invalid value.",
                List.of(new ErrorDetail(ex.getName(), "has an invalid value")));
    }

    // Upload bigger than spring.servlet.multipart.max-file-size (10MB)
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiError> handleFileTooLarge(MaxUploadSizeExceededException ex) {
        return buildError(HttpStatus.CONTENT_TOO_LARGE, "FILE_TOO_LARGE",
                "File exceeds the 10 MiB limit.", List.of());
    }

    // Content-Type not accepted by the endpoint (e.g. text/plain instead of application/json)
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiError> handleMediaType(HttpMediaTypeNotSupportedException ex) {
        return buildError(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_FILE_TYPE",
                "Content type is not supported by this endpoint.", List.of());
    }

    // URL that does not exist
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleNoResource(NoResourceFoundException ex) {
        return buildError(HttpStatus.NOT_FOUND, "NOT_FOUND", "Endpoint not found.", List.of());
    }

    // URL exists but not with this HTTP method (e.g. PATCH /rooms)
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> handleMethod(HttpRequestMethodNotSupportedException ex) {
        return buildError(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED",
                "HTTP method not allowed for this endpoint.", List.of());
    }

    // Any other unexpected error: 500 without the stack trace (it only goes to the server log)
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return buildError(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Unexpected server error.", List.of());
    }

    private ResponseEntity<ApiError> buildError(HttpStatus status, String code, String message, List<ErrorDetail> details) {
        String requestId = "req-" + UUID.randomUUID().toString().substring(0, 8);
        ApiError body = new ApiError(code, message, requestId, details);
        return ResponseEntity.status(status).body(body);
    }
}
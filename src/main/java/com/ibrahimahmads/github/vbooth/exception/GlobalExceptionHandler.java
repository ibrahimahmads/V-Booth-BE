package com.ibrahimahmads.github.vbooth.exception;

import com.ibrahimahmads.github.vbooth.dto.response.ErrorResponse;
import com.ibrahimahmads.github.vbooth.exception.custom.*;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    @ExceptionHandler(DataNotFoundException.class)
    ResponseEntity<ErrorResponse> notFound(DataNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "DATA_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(DataAlreadyExistException.class)
    ResponseEntity<ErrorResponse> alreadyExist(DataAlreadyExistException ex) {
        return build(HttpStatus.CONFLICT, "DATA_ALREADY_EXIST", ex.getMessage());
    }

    @ExceptionHandler(BusinessRuleException.class)
    ResponseEntity<ErrorResponse> businessRule(BusinessRuleException ex) {
        return build(HttpStatus.UNPROCESSABLE_CONTENT, "BUSINESS_RULE_VIOLATION", ex.getMessage());
    }

    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<ErrorResponse> badCredentials(BadCredentialsException ex) {
        log.warn("Login gagal: {}", ex.getMessage());
        return build(HttpStatus.UNAUTHORIZED, "LOGIN_FAILED", "Username atau password salah");
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ErrorResponse> accessDenied() {
        return build(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Anda tidak memiliki akses");
    }

    @ExceptionHandler(AuthenticationFailedException.class)
    ResponseEntity<ErrorResponse> authFailed(AuthenticationFailedException ex) {
        return build(HttpStatus.UNAUTHORIZED, "AUTH_FAILED", ex.getMessage());
    }

    @ExceptionHandler(ForbiddenBussinessRuleException.class)
    ResponseEntity<ErrorResponse> forbidden(ForbiddenBussinessRuleException ex) {
        return build(HttpStatus.FORBIDDEN, "FORBIDDEN", ex.getMessage());
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(
            @NonNull MaxUploadSizeExceededException ex, @NonNull HttpHeaders headers,
            @NonNull HttpStatusCode status, @NonNull WebRequest request) {
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
                .body(ErrorResponse.of(413, "FILE_TOO_LARGE", "Ukuran file terlalu besar"));
    }

    @ExceptionHandler(ExternalServiceException.class)
    ResponseEntity<ErrorResponse> external(ExternalServiceException ex) {
        log.error("Layanan eksternal gagal", ex);
        return build(HttpStatus.BAD_GATEWAY, "EXTERNAL_SERVICE_ERROR", ex.getMessage());
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, @NonNull HttpHeaders headers,
            @NonNull HttpStatusCode status, @NonNull WebRequest request) {

        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(fe.getField(), fe.getDefaultMessage());
        }
        String message = errors.values().stream().findFirst().orElse("Data tidak valid");

        ErrorResponse body = new ErrorResponse(400, "VALIDATION_FAILED", message, errors, java.time.Instant.now());
        return ResponseEntity.badRequest().body(body);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            @NonNull Exception ex, Object body, @NonNull HttpHeaders headers,
            @NonNull HttpStatusCode status, @NonNull WebRequest request) {

        String message = (body instanceof ProblemDetail pd && pd.getDetail() != null)
                ? pd.getDetail()
                : HttpStatus.valueOf(status.value()).getReasonPhrase();

        return ResponseEntity.status(status)
                .headers(headers)
                .body(ErrorResponse.of(status.value(), "HTTP_" + status.value(), message));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorResponse> unknown(Exception ex) {
        log.error("Unhandled exception", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Terjadi kesalahan pada server");
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(ErrorResponse.of(status.value(), code, message));
    }
}

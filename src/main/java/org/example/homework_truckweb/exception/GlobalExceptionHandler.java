package org.example.homework_truckweb.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@RestControllerAdvice
public class GlobalExceptionHandler {
  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  public record ErrorResponse(
      Instant timestamp,
      int status,
      String code,
      String message,
      String path,
      Map<String, String> fields) {}

  @ExceptionHandler(AppException.class)
  ResponseEntity<ErrorResponse> handleAppException(
      AppException exception, HttpServletRequest request) {
    log.warn(
        "Application exception. code={} path={} message={}",
        exception.getErrorCode(),
        request.getRequestURI(),
        exception.getMessage());
    return response(exception.getErrorCode(), exception.getMessage(), request, Map.of());
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ErrorResponse> handleValidation(
      MethodArgumentNotValidException exception, HttpServletRequest request) {
    log.warn("Validation failed. path={}", request.getRequestURI());
    Map<String, String> fields = new LinkedHashMap<>();
    for (FieldError error : exception.getBindingResult().getFieldErrors()) {
      fields.put(error.getField(), error.getDefaultMessage());
    }
    return response(ErrorCode.VALIDATION_ERROR, "Request validation failed", request, fields);
  }

  @ExceptionHandler(MissingServletRequestPartException.class)
  ResponseEntity<ErrorResponse> handleMissingPart(
      MissingServletRequestPartException exception, HttpServletRequest request) {
    log.warn(
        "Required multipart part missing. part={} path={}",
        exception.getRequestPartName(),
        request.getRequestURI());
    return response(
        ErrorCode.BAD_REQUEST,
        "Required multipart part '" + exception.getRequestPartName() + "' is missing",
        request,
        Map.of());
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  ResponseEntity<ErrorResponse> handleIntegrity(
      DataIntegrityViolationException exception, HttpServletRequest request) {
    log.warn("Database integrity violation. path={}", request.getRequestURI());
    return response(
        ErrorCode.BAD_REQUEST, "The request conflicts with existing data", request, Map.of());
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<ErrorResponse> handleUnexpected(Exception exception, HttpServletRequest request) {
    log.error("Unexpected exception. path={}", request.getRequestURI(), exception);
    return response(ErrorCode.INTERNAL_ERROR, "An unexpected error occurred", request, Map.of());
  }

  private ResponseEntity<ErrorResponse> response(
      ErrorCode errorCode, String message, HttpServletRequest request, Map<String, String> fields) {
    ErrorResponse body =
        new ErrorResponse(
            Instant.now(),
            errorCode.getStatus().value(),
            errorCode.getCode(),
            message,
            request.getRequestURI(),
            fields);
    return ResponseEntity.status(errorCode.getStatus()).body(body);
  }
}

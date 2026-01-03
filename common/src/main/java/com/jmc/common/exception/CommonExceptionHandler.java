package com.jmc.common.exception;

import com.jmc.rest.model.ErrorResponse;
import java.time.OffsetDateTime;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.context.request.WebRequest;

@RestControllerAdvice
@Slf4j
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
public class CommonExceptionHandler {

  @ExceptionHandler({AccountNotFoundException.class,
      PredictionNotFoundException.class})
  public ResponseEntity<ErrorResponse> handleNotFound(
      Exception ex, WebRequest request) {

    log.warn("Not found: {}", ex.getMessage());

    ErrorResponse error = ErrorResponse.builder()
        .timestamp(OffsetDateTime.now())
        .status(HttpStatus.NOT_FOUND.value())
        .error(HttpStatus.NOT_FOUND.getReasonPhrase())
        .message(ex.getMessage())
        .path(request.getContextPath())
        .build();

    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
  }

  @ExceptionHandler(HttpClientErrorException.class)
  public ResponseEntity<ErrorResponse> handleClientError(
      HttpClientErrorException ex, WebRequest request) {

    log.warn("Got client error: {}", ex.getMessage());

    ErrorResponse error;
    try {
      error = ex.getResponseBodyAs(ErrorResponse.class);
    } catch (Exception e) {
      log.debug("Can't decode client error", e);
      error = ErrorResponse.builder()
          .timestamp(OffsetDateTime.now())
          .status(HttpStatus.NOT_FOUND.value())
          .error(HttpStatus.NOT_FOUND.getReasonPhrase())
          .message(ex.getMessage())
          .path(request.getContextPath())
          .build();
    }

    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
  }

  @ExceptionHandler(ValidationException.class)
  public ResponseEntity<ErrorResponse> handleValidation(
      ValidationException ex, WebRequest request) {

    log.warn("Validation error: {}", ex.getMessage());

    ErrorResponse error = ErrorResponse.builder()
        .timestamp(OffsetDateTime.now())
        .status(HttpStatus.BAD_REQUEST.value())
        .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
        .message(ex.getMessage())
        .path(request.getContextPath())
        .build();

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  @ExceptionHandler(InsufficientDataException.class)
  public ResponseEntity<ErrorResponse> handleInsufficientData(
      InsufficientDataException ex, WebRequest request) {

    log.warn("Insufficient data: {}", ex.getMessage());

    ErrorResponse error = ErrorResponse.builder()
        .timestamp(OffsetDateTime.now())
        .status(HttpStatus.BAD_REQUEST.value())
        .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
        .message(ex.getMessage())
        .path(request.getContextPath())
        .build();

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex, WebRequest request) {

    String errors = ex.getBindingResult()
        .getFieldErrors()
        .stream()
        .map(f -> f.getField() + " " + f.getDefaultMessage())
        .collect(Collectors.joining(", "));

    log.warn("Validation failed: {}", errors);

    ErrorResponse error = ErrorResponse.builder()
        .timestamp(OffsetDateTime.now())
        .status(HttpStatus.BAD_REQUEST.value())
        .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
        .message("Validation failed: " + errors)
        .path(request.getContextPath())
        .build();

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleGeneral(
      Exception ex, WebRequest request) {

    log.error("Unexpected error", ex);

    ErrorResponse error = ErrorResponse.builder()
        .timestamp(OffsetDateTime.now())
        .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
        .error(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase())
        .message("An unexpected error occurred: " + ex.getMessage())
        .path(request.getContextPath())
        .build();

    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
  }
}
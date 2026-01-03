package com.jmc.gateway.exception;

import com.jmc.rest.model.ErrorResponse;
import java.time.OffsetDateTime;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@ControllerAdvice
@Slf4j
public class RestExceptionHandler {

  @ExceptionHandler(RestClientResponseException.class)
  public ResponseEntity<ErrorResponse> handleHttpStatusException(
      RestClientResponseException ex,
      WebRequest request) {

    log.warn("Client exception: {}", ex.getMessage());

    ErrorResponse error = decodeErrorResponse(ex, request.getContextPath());

    return ResponseEntity.status(ex.getStatusCode()).body(error);
  }

  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<ErrorResponse> handleNotFoundGeneral(
      NoResourceFoundException ex,
      WebRequest request) {

    log.warn("Bad request: {}", ex.getMessage());

    ErrorResponse error = ErrorResponse.builder()
        .timestamp(OffsetDateTime.now())
        .status(HttpStatus.NOT_FOUND.value())
        .error(HttpStatus.NOT_FOUND.getReasonPhrase())
        .message(ex.getMessage())
        .path(request.getContextPath())
        .build();

    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
  }

  @ExceptionHandler({HttpRequestMethodNotSupportedException.class,
      MissingServletRequestParameterException.class,
      MethodArgumentTypeMismatchException.class})
  public ResponseEntity<ErrorResponse> handleBadRestCallException(
      Exception ex,
      WebRequest request) {

    log.warn("Bad request: {}", ex.getMessage());

    ErrorResponse error = ErrorResponse.builder()
        .timestamp(OffsetDateTime.now())
        .status(HttpStatus.BAD_REQUEST.value())
        .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
        .message(ex.getMessage())
        .path(request.getContextPath())
        .build();

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  @ExceptionHandler(ResourceAccessException.class)
  public ResponseEntity<ErrorResponse> handleServiceUnavailable(
      ResourceAccessException ex,
      WebRequest request) {

    log.error("Service unavailable", ex);

    ErrorResponse error = ErrorResponse.builder()
        .timestamp(OffsetDateTime.now())
        .status(HttpStatus.SERVICE_UNAVAILABLE.value())
        .error(HttpStatus.SERVICE_UNAVAILABLE.getReasonPhrase())
        .message("Service temporarily unavailable: " + ex.getMessage())
        .path(request.getContextPath())
        .build();

    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(error);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleGeneral(
      Exception ex,
      WebRequest request) {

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

  private static ErrorResponse decodeErrorResponse(RestClientResponseException ex, String path) {
    try {
      return ex.getResponseBodyAs(ErrorResponse.class);
    } catch (Exception e) {
      log.debug("Can't decode client error", e);
      return ErrorResponse.builder()
          .timestamp(OffsetDateTime.now())
          .status(ex.getStatusCode().value())
          .error(ex.getStatusText())
          .message(ex.getMessage())
          .path(path)
          .build();
    }
  }
}
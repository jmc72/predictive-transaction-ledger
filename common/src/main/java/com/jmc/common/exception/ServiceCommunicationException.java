package com.jmc.common.exception;

import java.io.Serial;

public class ServiceCommunicationException extends RuntimeException {
  @Serial
  private static final long serialVersionUID = 1L;

  public ServiceCommunicationException(String message, Throwable cause) {
    super(message, cause);
  }
}
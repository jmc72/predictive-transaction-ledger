package com.jmc.common.exception;

import java.io.Serial;

public class PredictionNotFoundException extends RuntimeException {
  @Serial
  private static final long serialVersionUID = 1L;

  public PredictionNotFoundException(String msg) {
    super(msg);
  }
}

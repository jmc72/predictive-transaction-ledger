package com.jmc.common.exception;

import java.io.Serial;

public class InsufficientDataException extends RuntimeException {
  @Serial
  private static final long serialVersionUID = 1L;

  public InsufficientDataException(String message) {
    super(message);
  }

  public static InsufficientDataException forPrediction(int transactionCount, int required) {
    return new InsufficientDataException(
        "Insufficient historical data for prediction. Found " + transactionCount +
            " transactions, minimum " + required + " required.");
  }
}
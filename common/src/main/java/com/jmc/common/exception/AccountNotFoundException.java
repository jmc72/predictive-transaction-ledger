package com.jmc.common.exception;

import java.io.Serial;

public class AccountNotFoundException extends RuntimeException {
  @Serial
  private static final long serialVersionUID = 1L;

  public AccountNotFoundException(String msg) {
    super(msg);
  }
}

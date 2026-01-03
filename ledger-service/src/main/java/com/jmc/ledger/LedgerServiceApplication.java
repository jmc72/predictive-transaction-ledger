package com.jmc.ledger;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SuppressWarnings("PMD")
@SpringBootApplication
@ComponentScan(basePackages = {
    "com.jmc.ledger",
    "com.jmc.common.exception"
})
public class LedgerServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(LedgerServiceApplication.class, args);
  }
}

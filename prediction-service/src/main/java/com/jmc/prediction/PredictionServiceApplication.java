package com.jmc.prediction;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SuppressWarnings("PMD")
@SpringBootApplication
@ComponentScan(basePackages = {
    "com.jmc.prediction",
    "com.jmc.common.exception"
})
public class PredictionServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(PredictionServiceApplication.class, args);
  }
}
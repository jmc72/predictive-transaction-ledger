package com.jmc.accuracy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SuppressWarnings("PMD")
@SpringBootApplication
@ComponentScan(basePackages = {
    "com.jmc.accuracy",
    "com.jmc.common.exception"
})
public class AccuracyServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(AccuracyServiceApplication.class, args);
  }
}
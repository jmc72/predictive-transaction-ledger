package com.jmc.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SuppressWarnings("PMD")
@SpringBootApplication
@ComponentScan(basePackages = {
    "com.jmc.gateway",
    "com.jmc.rest.server.gateway"
})
public class ApiGatewayApplication {

  public static void main(String[] args) {
    SpringApplication.run(ApiGatewayApplication.class, args);
  }
}
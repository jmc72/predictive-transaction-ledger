package com.jmc.gateway.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  @Value("${server.port:8080}")
  private int serverPort;

  @Bean
  public OpenAPI customOpenAPI() {
    return new OpenAPI()
        .info(new Info()
            .title("Transaction Ledger API Gateway")
            .version("1.0.0")
            .description("Unified API Gateway for Predictive Transaction Ledger Microservices")
            .contact(new Contact()
                .name("API Support")
                .email("support@example.com")))
        .servers(List.of(
            new Server()
                .url("http://localhost:" + serverPort)
                .description("Local development"),
            new Server()
                .url("http://api-gateway.ledger.svc.cluster.local")
                .description("Kubernetes cluster")
        ));
  }
}
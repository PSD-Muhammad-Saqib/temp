package com.portfolio.streamingplatform.auth.infrastructure.security;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;

@Component
@ConfigurationProperties(prefix = "app.security")
@Validated
@Getter
@Setter
public class SecurityProperties {

    @NotBlank
    private String username = "admin";

    @NotBlank
    private String password = "ChangeMe123!";

    private List<String> roles = new ArrayList<>(List.of("ADMIN"));

    private List<String> allowedOrigins = new ArrayList<>(List.of(
            "http://localhost:5173",
            "http://localhost:4173",
            "http://127.0.0.1:4173"
    ));
}

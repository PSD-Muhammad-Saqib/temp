package com.portfolio.streamingplatform.auth.api;

import com.portfolio.streamingplatform.auth.api.response.AuthLoginResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auth")
@Slf4j
public class AuthController {

    @GetMapping("/login")
    public AuthLoginResponse login(Authentication authentication) {
        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        log.info("Authentication verified for username={}", authentication.getName());
        return new AuthLoginResponse(authentication.getName(), roles);
    }
}

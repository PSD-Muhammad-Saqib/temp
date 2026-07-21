package com.portfolio.streamingplatform.shared.infrastructure.ratelimiting;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.streamingplatform.shared.api.ApiErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
@Slf4j
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    private final RateLimitProperties properties;
    private final ObjectMapper objectMapper;
    private final Clock clock = Clock.systemUTC();
    private final Map<String, TokenBucket> buckets = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        RateLimitRule rule = matchRule(request);
        if (rule == null) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientId = extractClientIdentifier(request);
        String bucketKey = rule.name() + ":" + clientId;
        TokenBucket bucket = buckets.computeIfAbsent(bucketKey, key -> newBucket(rule.properties()));

        if (!bucket.tryConsume()) {
            log.warn(
                    "Rate limit exceeded rule={} clientId={} method={} path={}",
                    rule.name(),
                    clientId,
                    request.getMethod(),
                    request.getRequestURI()
            );
            writeRateLimitResponse(response, rule.name());
            return;
        }

        filterChain.doFilter(request, response);
    }

    private RateLimitRule matchRule(HttpServletRequest request) {
        String path = request.getRequestURI();
        String method = request.getMethod();

        if (HttpMethod.GET.matches(method) && PATH_MATCHER.match("/api/v1/auth/login", path)) {
            return new RateLimitRule("login", properties.getLogin());
        }

        if (HttpMethod.POST.matches(method) && PATH_MATCHER.match("/api/v1/movies/*/video", path)) {
            return new RateLimitRule("admin", properties.getAdmin());
        }

        if ((HttpMethod.POST.matches(method) || HttpMethod.PUT.matches(method) || HttpMethod.DELETE.matches(method))
                && PATH_MATCHER.match("/api/v1/movies/**", path)) {
            return new RateLimitRule("admin", properties.getAdmin());
        }

        return null;
    }

    private TokenBucket newBucket(RateLimitProperties.BucketProperties bucketProperties) {
        return new TokenBucket(
                bucketProperties.getCapacity(),
                bucketProperties.getRefillTokens(),
                Duration.ofMinutes(bucketProperties.getRefillDurationMinutes()),
                clock
        );
    }

    private String extractClientIdentifier(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private void writeRateLimitResponse(HttpServletResponse response, String ruleName) throws IOException {
        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(clock),
                HttpStatus.TOO_MANY_REQUESTS.value(),
                HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase(),
                "Rate limit exceeded",
                List.of("Too many requests for rule: " + ruleName)
        );

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), body);
    }

    private record RateLimitRule(String name, RateLimitProperties.BucketProperties properties) {
    }
}

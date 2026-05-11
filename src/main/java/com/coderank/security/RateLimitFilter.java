package com.coderank.security;

import com.coderank.config.SecurityProperties;
import com.coderank.user.AppUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private final SecurityProperties.RateLimit properties;
    private final Clock clock = Clock.systemUTC();
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    public RateLimitFilter(SecurityProperties securityProperties) {
        this.properties = securityProperties.rateLimit();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !("POST".equals(request.getMethod()) && "/api/execute".equals(request.getRequestURI()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String key = authentication != null && authentication.getPrincipal() instanceof AppUser user
                ? user.getUsername()
                : request.getRemoteAddr();

        Bucket bucket = buckets.computeIfAbsent(key, ignored -> new Bucket(properties.capacity(), clock.millis()));
        if (!bucket.tryConsume(properties, clock.millis())) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType("application/json");
            response.getWriter().write("{\"message\":\"Rate limit exceeded\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private static final class Bucket {
        private int tokens;
        private long lastRefillMs;

        private Bucket(int tokens, long lastRefillMs) {
            this.tokens = tokens;
            this.lastRefillMs = lastRefillMs;
        }

        private synchronized boolean tryConsume(SecurityProperties.RateLimit properties, long nowMs) {
            long refillWindowMs = properties.refillDurationSeconds() * 1000;
            long windows = (nowMs - lastRefillMs) / refillWindowMs;
            if (windows > 0) {
                long replenished = windows * properties.refillTokens();
                tokens = (int) Math.min(properties.capacity(), tokens + replenished);
                lastRefillMs += windows * refillWindowMs;
            }
            if (tokens <= 0) {
                return false;
            }
            tokens--;
            return true;
        }
    }
}

package com.softlend.backend.config;

import com.softlend.backend.ratelimit.RateLimitProperties;
import com.softlend.backend.ratelimit.RateLimitResult;
import com.softlend.backend.ratelimit.RateLimiter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Rejects over-limit requests with 429 before they reach Spring MVC,
 * controllers, or the database. This is intentional for latency and load:
 * a rejected request should cost a map lookup and a CAS, not a trip
 * through validation, a service method, and a DB connection checkout.
 *
 * Ordered HIGHEST_PRECEDENCE so it runs before {@link LoggingFilter} -
 * rate-limited requests still get logged, just after the cheapest possible
 * check has already happened.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiter rateLimiter;
    private final RateLimitProperties props;

    public RateLimitFilter(RateLimiter rateLimiter, RateLimitProperties props) {
        this.rateLimiter = rateLimiter;
        this.props = props;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                     FilterChain filterChain) throws ServletException, IOException {
        if (!props.isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        String key = resolveClientKey(request);
        RateLimitResult result = rateLimiter.tryConsume(key);

        response.setHeader("X-RateLimit-Limit", String.valueOf(props.getCapacity()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(result.remainingTokens()));

        if (!result.allowed()) {
            response.setHeader("Retry-After", String.valueOf(result.retryAfterSeconds()));
            response.setStatus(429);
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"error\":\"Rate limit exceeded. Retry after " + result.retryAfterSeconds()
                            + "s.\",\"code\":\"RATE_LIMIT_EXCEEDED\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Default strategy keys by client IP so unauthenticated callers are still
     * rate-limited. If an X-API-Key header is present and key-strategy is set
     * to "api-key", that takes priority - useful once this API has real
     * per-customer credentials, since it limits per-tenant rather than per
     * NAT'd IP (which can over-throttle many users sharing one office IP).
     */
    private String resolveClientKey(HttpServletRequest request) {
        if ("api-key".equalsIgnoreCase(props.getKeyStrategy())) {
            String apiKey = request.getHeader("X-API-Key");
            if (apiKey != null && !apiKey.isBlank()) {
                return "key:" + apiKey;
            }
        }
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            // First entry is the original client; rest are intermediate proxies.
            return "ip:" + forwardedFor.split(",")[0].trim();
        }
        return "ip:" + request.getRemoteAddr();
    }
}

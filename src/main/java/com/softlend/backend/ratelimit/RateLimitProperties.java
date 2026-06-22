package com.softlend.backend.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Binds {@code app.rate-limit.*} so every knob is tunable from
 * application.yml / .env without touching code - same requirement the spec
 * applies to DB config.
 */
@Component
@ConfigurationProperties(prefix = "app.rate-limit")
public class RateLimitProperties {

    /** Master switch - set false to disable entirely (e.g. in tests). */
    private boolean enabled = true;

    /** Max burst size: how many requests a client can fire back-to-back. */
    private long capacity = 20;

    /** Tokens added back per refill period (sustained throughput). */
    private long refillTokens = 20;

    /** Length of one refill period, in seconds. */
    private long refillPeriodSeconds = 1;

    /** How long an idle client's bucket sits in memory before being evicted. */
    private long idleEvictionMinutes = 10;

    /** "ip" (default) or "api-key" (reads X-API-Key header). */
    private String keyStrategy = "ip";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public long getCapacity() {
        return capacity;
    }

    public void setCapacity(long capacity) {
        this.capacity = capacity;
    }

    public long getRefillTokens() {
        return refillTokens;
    }

    public void setRefillTokens(long refillTokens) {
        this.refillTokens = refillTokens;
    }

    public long getRefillPeriodSeconds() {
        return refillPeriodSeconds;
    }

    public void setRefillPeriodSeconds(long refillPeriodSeconds) {
        this.refillPeriodSeconds = refillPeriodSeconds;
    }

    public long getIdleEvictionMinutes() {
        return idleEvictionMinutes;
    }

    public void setIdleEvictionMinutes(long idleEvictionMinutes) {
        this.idleEvictionMinutes = idleEvictionMinutes;
    }

    public String getKeyStrategy() {
        return keyStrategy;
    }

    public void setKeyStrategy(String keyStrategy) {
        this.keyStrategy = keyStrategy;
    }
}

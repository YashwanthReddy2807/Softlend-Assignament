package com.softlend.backend.ratelimit;

import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * One token bucket per client key (IP or API key), held in a
 * ConcurrentHashMap. This is the right choice for a single instance:
 * O(1) lookups, no locking across unrelated clients (each bucket is its
 * own independent CAS domain), and no network round trip per request.
 *
 * It does NOT share state across instances. If this service is scaled to
 * multiple nodes behind a load balancer, each node enforces its own limit
 * independently, so the effective limit becomes (per-node limit x node
 * count) unless requests are sticky-routed per client. That's an explicit,
 * known trade-off - not an oversight. See README for the swap-in Redis
 * design that fixes it without changing this class's call sites, since
 * everything depends on the {@link RateLimiter} interface, not this class.
 */
@Component
public class InMemoryRateLimiter implements RateLimiter {

    private final ConcurrentHashMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();
    private final RateLimitProperties props;
    private final ScheduledExecutorService cleaner;

    public InMemoryRateLimiter(RateLimitProperties props) {
        this.props = props;
        this.cleaner = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "ratelimit-bucket-cleaner");
            t.setDaemon(true);
            return t;
        });
        // Bounds memory growth: without this, a flood of distinct IPs (or a
        // scraper rotating source addresses) would leak buckets forever.
        long every = Math.max(1, props.getIdleEvictionMinutes());
        cleaner.scheduleAtFixedRate(this::evictIdleBuckets, every, every, TimeUnit.MINUTES);
    }

    @Override
    public RateLimitResult tryConsume(String key) {
        TokenBucket bucket = buckets.computeIfAbsent(key, k -> new TokenBucket(
                props.getCapacity(),
                props.getRefillTokens(),
                Duration.ofSeconds(props.getRefillPeriodSeconds()).toNanos()));

        boolean allowed = bucket.tryConsume();
        long remaining = bucket.getAvailableTokens();
        long retryAfter = allowed
                ? 0
                : Math.max(1, props.getRefillPeriodSeconds() / Math.max(1, props.getRefillTokens()));
        return new RateLimitResult(allowed, remaining, retryAfter);
    }

    private void evictIdleBuckets() {
        long thresholdNanos = Duration.ofMinutes(props.getIdleEvictionMinutes()).toNanos();
        buckets.entrySet().removeIf(e -> e.getValue().idleNanos() > thresholdNanos);
    }

    @PreDestroy
    void shutdown() {
        cleaner.shutdownNow();
    }
}

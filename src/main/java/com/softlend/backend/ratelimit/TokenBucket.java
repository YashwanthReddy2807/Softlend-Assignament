package com.softlend.backend.ratelimit;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Lock-free token bucket.
 *
 * Why this algorithm: it allows short bursts up to {@code capacity} while
 * enforcing a steady-state rate of {@code refillTokens} per
 * {@code refillPeriodNanos}, with O(1) memory and O(1) time per request.
 *
 * Why lock-free: under concurrent load (many threads handling many requests
 * per second), a synchronized block would serialize every request through
 * this object. The CAS retry loop here lets independent requests race
 * without blocking each other - the only cost of contention is a few extra
 * CAS retries, never a thread parked waiting on a lock. This is what makes
 * the limiter scale with core count instead of becoming a bottleneck.
 */
public class TokenBucket {

    private final long capacity;
    private final long refillTokens;
    private final long refillPeriodNanos;

    private final AtomicLong availableTokens;
    private final AtomicLong lastRefillNanos;
    private final AtomicLong lastAccessNanos;

    public TokenBucket(long capacity, long refillTokens, long refillPeriodNanos) {
        this.capacity = capacity;
        this.refillTokens = refillTokens;
        this.refillPeriodNanos = refillPeriodNanos;
        this.availableTokens = new AtomicLong(capacity);
        long now = System.nanoTime();
        this.lastRefillNanos = new AtomicLong(now);
        this.lastAccessNanos = new AtomicLong(now);
    }

    /** Attempts to consume one token. Returns true if allowed. */
    public boolean tryConsume() {
        lastAccessNanos.set(System.nanoTime());
        refill();
        while (true) {
            long current = availableTokens.get();
            if (current <= 0) {
                return false;
            }
            if (availableTokens.compareAndSet(current, current - 1)) {
                return true;
            }
            // Another thread won the CAS race - re-read and retry, no blocking.
        }
    }

    public long getAvailableTokens() {
        refill();
        return Math.max(0, availableTokens.get());
    }

    public long idleNanos() {
        return System.nanoTime() - lastAccessNanos.get();
    }

    private void refill() {
        long now = System.nanoTime();
        long last = lastRefillNanos.get();
        long elapsed = now - last;
        if (elapsed < refillPeriodNanos) {
            return;
        }
        long periodsElapsed = elapsed / refillPeriodNanos;
        long advanceBy = periodsElapsed * refillPeriodNanos;
        // Only one thread should "win" advancing the refill clock for a given
        // window; losers simply skip the refill this call (it'll catch up on
        // their next tryConsume, since tokens are monotonically non-decreasing
        // up to capacity).
        if (lastRefillNanos.compareAndSet(last, last + advanceBy)) {
            long tokensToAdd = periodsElapsed * refillTokens;
            availableTokens.updateAndGet(t -> Math.min(capacity, t + tokensToAdd));
        }
    }
}

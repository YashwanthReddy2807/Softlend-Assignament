package com.softlend.backend.ratelimit;

/**
 * Abstraction over "is this client allowed to make a request right now".
 *
 * Kept as an interface (rather than depending on {@link InMemoryRateLimiter}
 * directly from the filter) so the storage backend can change without
 * touching any calling code. See README "Scaling the rate limiter past one
 * instance" for the Redis-backed implementation this is designed to slot in.
 */
public interface RateLimiter {

    RateLimitResult tryConsume(String key);
}

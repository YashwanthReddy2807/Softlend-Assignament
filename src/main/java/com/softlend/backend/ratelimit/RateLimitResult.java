package com.softlend.backend.ratelimit;

/**
 * @param allowed          whether the request may proceed
 * @param remainingTokens  tokens left in the bucket after this check (for X-RateLimit-Remaining)
 * @param retryAfterSeconds suggested wait before retrying, only meaningful when !allowed
 */
public record RateLimitResult(boolean allowed, long remainingTokens, long retryAfterSeconds) {
}

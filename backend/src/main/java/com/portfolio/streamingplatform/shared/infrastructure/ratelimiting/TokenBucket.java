package com.portfolio.streamingplatform.shared.infrastructure.ratelimiting;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

public class TokenBucket {

    private final long capacity;
    private final long refillTokens;
    private final Duration refillDuration;
    private final Clock clock;

    private long availableTokens;
    private Instant lastRefillAt;

    public TokenBucket(long capacity, long refillTokens, Duration refillDuration, Clock clock) {
        this.capacity = capacity;
        this.refillTokens = refillTokens;
        this.refillDuration = refillDuration;
        this.clock = clock;
        this.availableTokens = capacity;
        this.lastRefillAt = clock.instant();
    }

    public synchronized boolean tryConsume() {
        refill();
        if (availableTokens == 0) {
            return false;
        }
        availableTokens--;
        return true;
    }

    private void refill() {
        Instant now = clock.instant();
        long elapsedPeriods = Duration.between(lastRefillAt, now).dividedBy(refillDuration);
        if (elapsedPeriods <= 0) {
            return;
        }

        long replenishedTokens = elapsedPeriods * refillTokens;
        availableTokens = Math.min(capacity, availableTokens + replenishedTokens);
        lastRefillAt = lastRefillAt.plus(refillDuration.multipliedBy(elapsedPeriods));
    }
}

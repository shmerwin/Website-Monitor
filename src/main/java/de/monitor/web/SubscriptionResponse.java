package de.monitor.web;

import de.monitor.comparison.ComparisonMode;
import de.monitor.subscription.Subscription;

import java.time.Instant;

/**
 * JSON representation of a subscription. The stored page content is left out on purpose: it can be
 * hundreds of kilobytes and is an internal detail.
 */
public record SubscriptionResponse(
        long id,
        String name,
        String url,
        int checkIntervalMinutes,
        ComparisonMode comparisonMode,
        Instant lastCheckedAt,
        Instant nextCheckAt,
        Instant lastChangedAt,
        String lastError,
        Instant createdAt) {

    public static SubscriptionResponse from(Subscription subscription) {
        return new SubscriptionResponse(
                subscription.getId(),
                subscription.getName(),
                subscription.getUrl(),
                subscription.getCheckIntervalMinutes(),
                subscription.getComparisonMode(),
                subscription.getLastCheckedAt(),
                subscription.getNextCheckAt(),
                subscription.getLastChangedAt(),
                subscription.getLastError(),
                subscription.getCreatedAt());
    }
}

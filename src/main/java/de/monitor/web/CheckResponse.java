package de.monitor.web;

/**
 * Result of a manually triggered check.
 *
 * @param changed      whether the check detected a change
 * @param subscription the subscription after the check (last check time, last error, ...)
 */
public record CheckResponse(boolean changed, SubscriptionResponse subscription) {
}

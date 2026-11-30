package de.monitor.subscription;

import de.monitor.comparison.ComparisonMode;

/**
 * The user-editable fields of a subscription, used for creating and updating one.
 */
public record SubscriptionSettings(String name, String url, int checkIntervalMinutes, ComparisonMode comparisonMode) {
}

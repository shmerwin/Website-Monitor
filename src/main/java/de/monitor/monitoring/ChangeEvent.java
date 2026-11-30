package de.monitor.monitoring;

import java.time.Instant;

/**
 * Describes a detected change of a monitored page.
 *
 * @param url        the page that changed
 * @param detectedAt when the change was detected
 * @param details    human-readable description of the change
 */
public record ChangeEvent(String url, Instant detectedAt, String details) {
}

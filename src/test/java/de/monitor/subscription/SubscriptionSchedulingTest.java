package de.monitor.subscription;

import de.monitor.comparison.ComparisonMode;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit tests for how a subscription computes its next check time. */
class SubscriptionSchedulingTest {

    private static final Instant T0 = Instant.parse("2026-01-01T12:00:00Z");

    private final Subscription subscription =
            new Subscription("Example", "https://example.com", 30, ComparisonMode.TEXT, T0);

    @Test
    void newSubscriptionIsDueImmediately() {
        assertThat(subscription.getNextCheckAt()).isEqualTo(T0);
    }

    @Test
    void everyCheckSchedulesTheNextOneAfterTheInterval() {
        subscription.recordBaseline("v1", T0);
        assertThat(subscription.getNextCheckAt()).isEqualTo(T0.plus(Duration.ofMinutes(30)));

        Instant t1 = T0.plus(Duration.ofMinutes(31));
        subscription.recordFailedCheck("timeout", t1);
        assertThat(subscription.getNextCheckAt()).isEqualTo(t1.plus(Duration.ofMinutes(30)));
    }

    @Test
    void changingTheIntervalReschedulesFromTheLastCheck() {
        subscription.recordBaseline("v1", T0);

        subscription.updateSettings("Example", "https://example.com", 5, ComparisonMode.TEXT, T0.plusSeconds(60));

        assertThat(subscription.getNextCheckAt()).isEqualTo(T0.plus(Duration.ofMinutes(5)));
        assertThat(subscription.getLastContent()).isEqualTo("v1");
    }

    @Test
    void changingTheUrlResetsTheBaselineAndChecksAgainRightAway() {
        subscription.recordBaseline("v1", T0);
        Instant now = T0.plusSeconds(60);

        subscription.updateSettings("Example", "https://example.org", 30, ComparisonMode.TEXT, now);

        assertThat(subscription.getLastContent()).isNull();
        assertThat(subscription.getNextCheckAt()).isEqualTo(now);
    }
}
